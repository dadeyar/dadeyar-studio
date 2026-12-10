package com.dadeyar.studio.network

import android.util.Base64
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.DubSegment
import com.dadeyar.studio.data.DubTargetLanguage
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.VoiceGender
import com.dadeyar.studio.engine.PersianSpeechNormalizer
import com.dadeyar.studio.engine.VideoAnalyzer
import com.dadeyar.studio.engine.WavUtils
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.math.roundToInt

data class CharacterPromptBundle(
    val name: String,
    val summaryFa: String,
    val portraitPromptEn: String,
    val bodyPromptEn: String,
    val suggestedFlowVoice: String
)

class StudioAiWorkflows(private val aiService: AiProviderService) {

    suspend fun diacritizePersianForSpeech(settings: AppSettings, rawPersianText: String): Result<String> {
        val cleanInput = PersianSpeechNormalizer.normalizePersianGlyphs(rawPersianText)
        if (cleanInput.isBlank()) {
            return Result.failure(IllegalArgumentException("متن برای اعراب‌گذاری خالی است."))
        }
        return aiService.generateText(
            settings = settings,
            systemPrompt = PersianSpeechNormalizer.IRANIAN_PERSIAN_DIACRITIC_SYSTEM_RULE.trimIndent(),
            userPrompt = cleanInput,
            temperature = 0.2f
        ).map { raw -> PersianSpeechNormalizer.sanitizeBrokenHarakat(raw) }
    }

    /**
     * Resilient Gateway-first Speech-to-Text:
     *  1) Priority 1: `/v1/audio/transcriptions` on Dadeyar Gateway (with automatic 45s WAV chunking
     *     so long recordings and 20MB+ videos never hit size limits or timeouts).
     *  2) Priority 2 (Fallback): Multimodal LLM audio transcription (`<= 12MB`).
     *  Optional Iranian Persian light diacritization applied cleanly on output.
     */
    suspend fun transcribeAudio(
        settings: AppSettings,
        wavFile16k: File,
        addPersianDiacritics: Boolean
    ): Result<String> {
        if (!wavFile16k.exists() || wavFile16k.length() < 100) {
            return Result.failure(IllegalArgumentException("فایل صوتی برای تبدیل به متن یافت نشد."))
        }

        val lang = if (addPersianDiacritics) "fa" else ""
        val hint = if (addPersianDiacritics) "Standard Iranian Persian spoken speech with natural punctuation" else ""

        // Priority 1: Gateway /v1/audio/transcriptions (chunked for audio >48s or >1.5MB)
        val hasGeminiKeyPool = ApiChannelResolver.resolveExplicitGeminiKeyPool(settings).isNotEmpty()
        val chunkedRes = transcribeWithGatewayChunking(
            settings = settings,
            wavFile16k = wavFile16k,
            language = lang,
            promptHint = hint,
            suppressQualityReport = hasGeminiKeyPool
        )
        if (chunkedRes.isSuccess) {
            val rawTranscript = chunkedRes.getOrThrow().joinToString(" ") { it.second.trim() }.trim()
            if (!addPersianDiacritics) return Result.success(PersianSpeechNormalizer.normalizePersianGlyphs(rawTranscript))
            val diacritized = diacritizePersianForSpeech(settings, rawTranscript).getOrNull()
            return Result.success(diacritized?.takeIf { it.isNotBlank() } ?: PersianSpeechNormalizer.normalizePersianGlyphs(rawTranscript))
        }
        val apiSttErr = chunkedRes.exceptionOrNull()

        // Priority 2 (Gateway Multimodal) -> Priority 3 (ZeroGPU-free Gemini Flash key-pool relay)
        var mmErrMsg: String? = null
        if (wavFile16k.length() <= MAX_MULTIMODAL_AUDIO_BYTES) {
            val b64 = Base64.encodeToString(wavFile16k.readBytes(), Base64.NO_WRAP)
            val prompt = if (addPersianDiacritics) {
                """
                    Transcribe the speech in this audio accurately.
                    ${PersianSpeechNormalizer.IRANIAN_PERSIAN_DIACRITIC_SYSTEM_RULE.trimIndent()}
                    Return ONLY the final transcribed text with no markdown or extra commentary.
                """.trimIndent()
            } else {
                "Transcribe the speech in this audio accurately with clean punctuation. Return ONLY the transcribed text."
            }
            val multimodalRes = aiService.generateMultimodal(
                settings = settings,
                prompt = prompt,
                mimeType = "audio/wav",
                base64Data = b64,
                suppressQualityReport = hasGeminiKeyPool,
                temperature = 0.15f
            )
            if (multimodalRes.isSuccess) {
                return multimodalRes.map { PersianSpeechNormalizer.sanitizeBrokenHarakat(it) }
            }
            if (hasGeminiKeyPool) {
                val gemSttRes = aiService.generateAudioViaGeminiKeyPool(settings, prompt, b64, temperature = 0.15f)
                if (gemSttRes.isSuccess) {
                    return gemSttRes.map { PersianSpeechNormalizer.sanitizeBrokenHarakat(it) }
                }
                mmErrMsg = gemSttRes.exceptionOrNull()?.localizedMessage ?: multimodalRes.exceptionOrNull()?.localizedMessage
            } else {
                mmErrMsg = multimodalRes.exceptionOrNull()?.localizedMessage
            }
        }

        val combined = listOfNotNull(
            apiSttErr?.localizedMessage,
            mmErrMsg?.takeIf { !AiProviderService.isBinaryUnsupportedError(it) }
        ).distinct().joinToString(" | ")
        return Result.failure(
            RuntimeException(
                combined.ifBlank { "سرویس تبدیل صوت به متن (/v1/audio/transcriptions) در دسترس نبود." }
            )
        )
    }

    /**
     * Dubbing extraction & translation:
     *  1) Priority 1: Gateway `/v1/audio/transcriptions` chunked every 45 seconds (works reliably even on 20MB+ videos)
     *     followed by LLM timed segmenting & Iranian Persian diacritized translation.
     *  2) Priority 2 (Fallback): Multimodal direct audio extraction if compact (`<= 12MB`) and STT endpoint failed.
     */
    suspend fun transcribeAndTranslateForDubbing(
        settings: AppSettings,
        wavFile16k: File,
        targetLanguage: DubTargetLanguage
    ): Result<List<DubSegment>> {
        if (!wavFile16k.exists() || wavFile16k.length() < 100) {
            return Result.failure(IllegalArgumentException("فایل صوتی ویدئو یافت نشد."))
        }

        val durSec = WavUtils.getWavDurationSec(wavFile16k).coerceAtLeast(2.0f)

        // Priority 1: Chunked Gateway /v1/audio/transcriptions + LLM segment translation
        val hasGeminiKeyPool = ApiChannelResolver.resolveExplicitGeminiKeyPool(settings).isNotEmpty()
        val sttChunksRes = transcribeWithGatewayChunking(
            settings = settings,
            wavFile16k = wavFile16k,
            language = "",
            promptHint = "Accurate spoken dialogue transcript",
            suppressQualityReport = hasGeminiKeyPool
        )
        if (sttChunksRes.isSuccess) {
            val timestampedTranscript = sttChunksRes.getOrThrow().joinToString("\n") { (window, text) ->
                "[${"%.1f".format(window.first)}s - ${"%.1f".format(window.second)}s]: $text"
            }
            val segSysPrompt = buildDubbingPrompt(durSec, targetLanguage, isTranscriptInput = true)
            val segRes = aiService.generateText(
                settings = settings,
                systemPrompt = segSysPrompt,
                userPrompt = "Total duration: ${"%.1f".format(durSec)}s\nTranscript chunks:\n$timestampedTranscript",
                temperature = 0.2f
            ).mapCatching { raw ->
                finalizeAndBalanceDubSegments(settings, raw, durSec, targetLanguage)
            }
            if (segRes.isSuccess) return segRes
        }

        // Priority 2 (Gateway Multimodal) -> Priority 3 (ZeroGPU-free Gemini Flash key-pool relay)
        if (wavFile16k.length() <= MAX_MULTIMODAL_AUDIO_BYTES) {
            val b64 = Base64.encodeToString(wavFile16k.readBytes(), Base64.NO_WRAP)
            val prompt = buildDubbingPrompt(durSec, targetLanguage, isTranscriptInput = false)
            val directRes = aiService.generateMultimodal(
                settings = settings,
                prompt = prompt,
                mimeType = "audio/wav",
                base64Data = b64,
                suppressQualityReport = hasGeminiKeyPool,
                temperature = 0.2f
            )
            if (directRes.isSuccess) {
                val parsed = runCatching {
                    finalizeAndBalanceDubSegments(settings, directRes.getOrThrow(), durSec, targetLanguage)
                }
                if (parsed.isSuccess) return parsed
            }
            var poolErr: Throwable? = null
            if (hasGeminiKeyPool) {
                val gemDirectRes = aiService.generateAudioViaGeminiKeyPool(
                    settings = settings,
                    prompt = prompt,
                    wavBytesBase64 = b64,
                    temperature = 0.2f
                )
                if (gemDirectRes.isSuccess) {
                    val parsedGem = runCatching {
                        finalizeAndBalanceDubSegments(settings, gemDirectRes.getOrThrow(), durSec, targetLanguage)
                    }
                    if (parsedGem.isSuccess) return parsedGem
                    poolErr = parsedGem.exceptionOrNull()
                } else {
                    poolErr = gemDirectRes.exceptionOrNull()
                }
            }
            return Result.failure(
                poolErr
                    ?: sttChunksRes.exceptionOrNull()
                    ?: directRes.exceptionOrNull()
                    ?: RuntimeException("تبدیل و بخش‌بندی صوت ناموفق بود.")
            )
        }

        return Result.failure(
            sttChunksRes.exceptionOrNull() ?: RuntimeException("تبدیل صوت فایل حجیم ناموفق بود؛ اتصال به /v1/audio/transcriptions را بررسی کنید.")
        )
    }

    private fun buildDubbingPrompt(
        durSec: Float,
        targetLanguage: DubTargetLanguage,
        isTranscriptInput: Boolean
    ): String {
        val (minWords, maxWords) = computeDubbingWordBudget(durSec)
        val sourceLine = if (isTranscriptInput) {
            "Transform the timestamped transcript below into timed dubbing segments inside 0.0 to ${"%.1f".format(durSec)} seconds."
        } else {
            "Listen carefully to this audio track (total ${"%.1f".format(durSec)} seconds) and transcribe + break all spoken dialogue into timed segments."
        }
        return """
            You are a senior Iranian broadcast dubbing scriptwriter and voice director.
            $sourceLine
            Translate each segment into: ${targetLanguage.promptInstruction}.
            CRITICAL FIDELITY, WORD-BUDGET & TIMING RULES:
            1. FULL FAITHFUL MEANING (NO OMISSIONS): Translate 100% of the core information, actions, entities, and second half of every sentence faithfully — NEVER truncate or drop important facts just to make a sentence ultra-short.
            2. MATCH SPOKEN VIDEO DURATION: Target a total of $minWords to $maxWords words across the whole clip (~2.1 to 2.6 natural spoken words per second inside each segment's (endSec - startSec) window) by choosing crisp everyday spoken phrasing instead of wordy bureaucratic fillers, so audio aligns naturally with the ${"%.1f".format(durSec)}s video.
            3. NATURAL SEGMENTATION: Merge short adjacent 1-3 word fragments from the same speaker into flowing complete sentences (typically 2.5s to 8.0s each) unless separated by a >0.6s pause.
            4. CLEAN PERSIAN ORTHOGRAPHY & PROSODY (if Persian target):
               - Use warm, lively contemporary Iranian Tehrani Persian (NEVER Afghan Dari/Tajik terms, NEVER stiff word-for-word phrasing).
               - Write clean standard Persian WITHOUT harakat/diacritics on ordinary words (NEVER place َ ُ ِ ْ on کردن، شدن، رفتن؛ keep only natural tanwin like حتماً/لطفاً).
               - Replace awkward loanwords (ایرلاین/رزرو) with fluent native words (شرکت‌های هواپیمایی، پروازها، بلیت).
               - Use smooth commas (،) between clauses and end punctuation only at the end.
            Output STRICT JSON array ONLY (no markdown):
            [{"startSec": 0.2, "endSec": 7.6, "originalText": "...", "translatedText": "..."}]
        """.trimIndent()
    }

    private suspend fun finalizeAndBalanceDubSegments(
        settings: AppSettings,
        rawJson: String,
        durSec: Float,
        targetLanguage: DubTargetLanguage
    ): List<DubSegment> {
        val rawSegs = parseDubSegmentsJson(rawJson)
        if (rawSegs.isEmpty()) throw IllegalStateException("گفتاری در صوت ویدئو تشخیص داده نشد.")
        val cleaned = rawSegs.map { seg ->
            seg.copy(
                translatedText = if (targetLanguage == DubTargetLanguage.PERSIAN) {
                    PersianSpeechNormalizer.sanitizeBrokenHarakat(seg.translatedText)
                } else {
                    PersianSpeechNormalizer.normalizePersianGlyphs(seg.translatedText)
                }
            )
        }
        val issue = checkDubbingWordBudgetMismatch(cleaned, durSec) ?: return cleaned
        val (minWords, maxWords) = computeDubbingWordBudget(durSec)
        val inputJson = cleaned.joinToString(",\n", prefix = "[\n", postfix = "\n]") { seg ->
            """{"startSec": ${seg.startSec}, "endSec": ${seg.endSec}, "originalText": ${jsonEscape(seg.originalText)}, "translatedText": ${jsonEscape(seg.translatedText)}}"""
        }
        val direction = if (issue < 0) {
            "The current translation is INCOMPLETE (too short / dropped facts). Expand translatedText so 100% of originalText meaning is preserved cleanly in $minWords..$maxWords total words."
        } else {
            "The current translation is TOO WORDY for ${"%.1f".format(durSec)}s. Tighten verbose filler phrasing cleanly while keeping 100% of factual meaning so total words stay inside $minWords..$maxWords."
        }
        val refineSys = """
            You are a bilingual broadcast dubbing editor. Target language: ${targetLanguage.promptInstruction}.
            $direction
            Keep exact same segment count (${cleaned.size}) and timestamps. Do NOT add harakat (`َ ُ ِ ْ`) to ordinary Persian words.
            Output STRICT JSON array ONLY with fields startSec, endSec, originalText, translatedText.
        """.trimIndent()
        val refined = aiService.generateText(
            settings = settings,
            systemPrompt = refineSys,
            userPrompt = inputJson,
            temperature = 0.15f
        ).mapCatching { parseDubSegmentsJson(it) }.getOrNull()
        if (refined != null && refined.size == cleaned.size) {
            return refined.map { seg ->
                seg.copy(
                    translatedText = if (targetLanguage == DubTargetLanguage.PERSIAN) {
                        PersianSpeechNormalizer.sanitizeBrokenHarakat(seg.translatedText)
                    } else {
                        PersianSpeechNormalizer.normalizePersianGlyphs(seg.translatedText)
                    }
                )
            }
        }
        return cleaned
    }

    private suspend fun transcribeWithGatewayChunking(
        settings: AppSettings,
        wavFile16k: File,
        language: String,
        promptHint: String,
        suppressQualityReport: Boolean = false
    ): Result<List<Pair<Pair<Float, Float>, String>>> {
        val totalDur = WavUtils.getWavDurationSec(wavFile16k).coerceAtLeast(1.0f)
        val windows = computeSttChunkWindows(totalDur, chunkSec = STT_CHUNK_SEC)
        if (windows.size <= 1 && wavFile16k.length() <= MAX_SINGLE_STT_BYTES) {
            val singleRes = aiService.transcribeAudioFile(
                settings = settings,
                audioFile = wavFile16k,
                language = language,
                promptHint = promptHint,
                suppressQualityReport = suppressQualityReport
            )
            return singleRes.map { txt -> listOf((0f to totalDur) to txt.trim()) }
        }

        val workDir = wavFile16k.parentFile ?: File(System.getProperty("java.io.tmpdir") ?: ".")
        val chunkResults = mutableListOf<Pair<Pair<Float, Float>, String>>()
        val tempChunks = mutableListOf<File>()
        try {
            for ((idx, win) in windows.withIndex()) {
                if (idx > 0) delay(300L)
                val chunkFile = File(workDir, "stt_chunk_${idx}_${System.currentTimeMillis()}.wav")
                tempChunks.add(chunkFile)
                val trimDur = (win.second - win.first).coerceAtLeast(1.0f)
                val trimRes = VideoAnalyzer.trimWavFile(wavFile16k, chunkFile, startSec = win.first, durationSec = trimDur)
                val targetFile = if (trimRes.isSuccess && chunkFile.exists()) chunkFile else continue
                val res = aiService.transcribeAudioFile(
                    settings = settings,
                    audioFile = targetFile,
                    language = language,
                    promptHint = promptHint,
                    suppressQualityReport = suppressQualityReport
                )
                if (res.isFailure) {
                    return Result.failure(res.exceptionOrNull() ?: RuntimeException("خطا در تبدیل بخش ${idx + 1} صوت"))
                }
                val chunkTxt = res.getOrThrow().trim()
                if (chunkTxt.isNotBlank()) {
                    chunkResults.add(win to chunkTxt)
                }
            }
            if (chunkResults.isEmpty()) {
                return Result.failure(IllegalStateException("متنی از بخش‌های صوتی استخراج نشد."))
            }
            return Result.success(chunkResults)
        } finally {
            tempChunks.forEach { runCatching { it.delete() } }
        }
    }

    suspend fun extractEnvironmentFromKeyframes(
        settings: AppSettings,
        keyframesBase64: List<String>,
        userHintFa: String,
        thumbnailPath: String
    ): Result<EnvironmentPreset> {
        val mediaParts = keyframesBase64.map { "image/jpeg" to it }
        val prompt = """
            Analyze the environment, location, architecture, props, lighting direction, color palette, and lens depth of field shown in these sample video frames.
            User note: ${userHintFa.ifBlank { "none" }}
            Output STRICT JSON object only:
            {
              "name": "نام کوتاه و گویای محیط به فارسی",
              "descriptionFa": "توضیح کوتاه محیط و نورپردازی به فارسی",
              "flowPromptEn": "Detailed reusable English environment & lighting description for Google Flow commercial prompts (no people mentioned)"
            }
        """.trimIndent()
        val mmRes = aiService.generateMultimodalParts(settings, prompt, mediaParts)
        if (mmRes.isSuccess) {
            return mmRes.mapCatching { raw -> parseEnvironmentExtractJson(raw, thumbnailPath) }
        }
        val err = mmRes.exceptionOrNull()
        if (!AiProviderService.isBinaryUnsupportedError(err?.localizedMessage)) {
            return Result.failure(err ?: RuntimeException("خطا در استخراج محیط"))
        }
        val textPrompt = """
            Create a commercial video background environment preset based on this client description:
            "${userHintFa.ifBlank { "Modern bright Iranian luxury retail boutique with natural daylight" }}"
            Output STRICT JSON object only:
            {
              "name": "نام کوتاه و گویای محیط به فارسی",
              "descriptionFa": "توضیح کوتاه محیط و نورپردازی به فارسی (توجه: مدل متنی بود، از روی توضیح شما ساخته شد)",
              "flowPromptEn": "Detailed reusable English environment & lighting description for commercial prompts (no people mentioned)"
            }
        """.trimIndent()
        return aiService.generateText(settings, "You are a commercial set designer.", textPrompt)
            .mapCatching { raw -> parseEnvironmentExtractJson(raw, thumbnailPath) }
    }

    suspend fun extractCharacterFromKeyframes(
        settings: AppSettings,
        keyframesBase64: List<String>,
        userHintFa: String,
        thumbnailPath: String
    ): Result<CharacterPreset> {
        val mediaParts = keyframesBase64.map { "image/jpeg" to it }
        val prompt = """
            Analyze the main human character shown in these sample video frames (gender, approximate age, facial structure, eyes, skin tone, hair/headscarf style, outfit details, distinctive visual traits) so we can recreate a consistent character in Google Flow Characters (Nano Banana 2.1).
            User note: ${userHintFa.ifBlank { "none" }}
            Output STRICT JSON object only:
            {
              "name": "نام کوتاه کاراکتر به فارسی یا انگلیسی",
              "gender": "FEMALE or MALE",
              "appearanceSummaryFa": "خلاصه ظاهر و پوشش کاراکتر به فارسی",
              "flowPromptEn": "Ultra-realistic studio portrait photo prompt for Google Flow Characters describing this exact character clearly, front-facing, 85mm lens, plain light-grey background",
              "suggestedFlowVoice": "Despina or Aoede or Kore or Puck or Charon or Orion"
            }
        """.trimIndent()
        val mmRes = aiService.generateMultimodalParts(settings, prompt, mediaParts)
        if (mmRes.isSuccess) {
            return mmRes.mapCatching { raw -> parseCharacterExtractJson(raw, thumbnailPath) }
        }
        val err = mmRes.exceptionOrNull()
        if (!AiProviderService.isBinaryUnsupportedError(err?.localizedMessage)) {
            return Result.failure(err ?: RuntimeException("خطا در استخراج کاراکتر"))
        }
        val textPrompt = """
            Create a consistent Iranian commercial presenter character preset based on this description:
            "${userHintFa.ifBlank { "Stylish warm Iranian presenter around 30 years old in smart studio outfit" }}"
            Output STRICT JSON object only:
            {
              "name": "نام کوتاه کاراکتر به فارسی",
              "gender": "FEMALE or MALE",
              "appearanceSummaryFa": "خلاصه ظاهر و پوشش کاراکتر به فارسی (توجه: مدل فعلی متنی بود، بر اساس توضیح شما ساخته شد)",
              "flowPromptEn": "Ultra-realistic front-facing studio portrait photo prompt describing this presenter clearly, 85mm lens, plain light-grey background",
              "suggestedFlowVoice": "Despina or Charon"
            }
        """.trimIndent()
        return aiService.generateText(settings, "You are a commercial casting director.", textPrompt)
            .mapCatching { raw -> parseCharacterExtractJson(raw, thumbnailPath) }
    }

    suspend fun generateCharacterPrompts(
        settings: AppSettings,
        descriptionOrAnswersFa: String,
        gender: VoiceGender
    ): Result<CharacterPromptBundle> {
        val sys = """
            You are an expert commercial casting prompt engineer for Google Flow Characters (Nano Banana 2.1).
            Generate BOTH:
            1) portraitPromptEn: Ultra-realistic front-facing studio portrait prompt (head and shoulders, neutral expression, plain light-grey background, 85mm lens, natural skin texture, distinctive consistent features).
            2) bodyPromptEn: Full-body studio photo prompt ("Full-body studio photo of the exact same person...") matching the exact outfit and style for Flow's "Create body" step.
            Output STRICT JSON object only:
            {
              "name": "نام کوتاه کاراکتر",
              "summaryFa": "خلاصه ویژگی‌ها به فارسی",
              "portraitPromptEn": "...",
              "bodyPromptEn": "...",
              "suggestedFlowVoice": "${if (gender == VoiceGender.FEMALE) "Despina" else "Charon"}"
            }
        """.trimIndent()
        return aiService.generateText(settings, sys, "جنسیت: ${gender.titleFa}\nتوضیحات:\n$descriptionOrAnswersFa")
            .mapCatching { raw -> parseCharacterPromptBundleJson(raw, gender) }
    }

    companion object {
        const val STT_CHUNK_SEC = 45f
        const val MAX_MULTIMODAL_AUDIO_BYTES = 12_000_000L
        private const val MAX_SINGLE_STT_BYTES = 1_600_000L
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        /**
         * Splits long audio duration into [startSec, endSec] windows of up to `chunkSec` seconds
         * so `/v1/audio/transcriptions` stays fast and never exceeds Gateway upload limits on 20MB+ videos.
         */
        fun computeSttChunkWindows(totalDurationSec: Float, chunkSec: Float = STT_CHUNK_SEC): List<Pair<Float, Float>> {
            val safeTotal = totalDurationSec.coerceAtLeast(0.5f)
            val step = chunkSec.coerceIn(15f, 55f)
            if (safeTotal <= step + 4f) return listOf(0f to safeTotal)
            val out = mutableListOf<Pair<Float, Float>>()
            var cursor = 0f
            while (cursor < safeTotal - 0.5f) {
                val end = (cursor + step).coerceAtMost(safeTotal)
                out.add(cursor to end)
                if (end >= safeTotal - 0.1f) break
                cursor = end
            }
            return out
        }

        fun computeDubbingWordBudget(durSec: Float): Pair<Int, Int> {
            val safeDur = durSec.coerceAtLeast(2.0f)
            val minWords = (safeDur * 1.75f).roundToInt().coerceAtLeast(3)
            val maxWords = (safeDur * 2.75f).roundToInt().coerceAtLeast(minWords + 5)
            return minWords to maxWords
        }

        /**
         * Returns `-1` if translation severely dropped content, `+1` if too verbose for video duration,
         * or `null` when word density matches the video timeline cleanly (~1.75 to 3.1 words/sec).
         */
        fun checkDubbingWordBudgetMismatch(segments: List<DubSegment>, totalDurSec: Float): Int? {
            if (segments.isEmpty()) return null
            val safeDur = totalDurSec.coerceAtLeast(2.0f)
            val origWords = segments.sumOf { s -> s.originalText.trim().split(Regex("\\s+")).count { it.isNotBlank() } }
            val transWords = segments.sumOf { s -> s.translatedText.trim().split(Regex("\\s+")).count { it.isNotBlank() } }
            val (minWords, _) = computeDubbingWordBudget(safeDur)
            if (origWords >= 10 && transWords < minWords && transWords < (origWords * 0.55f).roundToInt()) {
                return -1
            }
            if (transWords > (safeDur * 3.10f).roundToInt()) {
                return 1
            }
            return null
        }

        private fun jsonEscape(raw: String): String =
            "\"" + raw
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "")
                .replace("\t", "\\t") + "\""

        fun parseDubSegmentsJson(rawText: String): List<DubSegment> {
            val clean = stripCodeFences(rawText)
            val start = clean.indexOf('[')
            val end = clean.lastIndexOf(']')
            if (start < 0 || end <= start) return emptyList()
            val arr = json.parseToJsonElement(clean.substring(start, end + 1)).jsonArray
            return arr.mapIndexedNotNull { idx, elem ->
                val obj = elem.jsonObject
                val s = obj["startSec"]?.jsonPrimitive?.floatOrNull ?: return@mapIndexedNotNull null
                val e = obj["endSec"]?.jsonPrimitive?.floatOrNull ?: (s + 3f)
                val orig = obj["originalText"]?.jsonPrimitive?.content.orEmpty().trim()
                val trans = obj["translatedText"]?.jsonPrimitive?.content.orEmpty().trim()
                if (trans.isBlank() && orig.isBlank()) return@mapIndexedNotNull null
                DubSegment(
                    id = "seg_${idx + 1}",
                    startSec = s.coerceAtLeast(0f),
                    endSec = e.coerceAtLeast(s + 0.5f),
                    originalText = orig,
                    translatedText = trans.ifBlank { orig }
                )
            }
        }

        fun parseEnvironmentExtractJson(rawText: String, thumbnailPath: String = ""): EnvironmentPreset {
            val obj = extractFirstJsonObject(rawText)
            return EnvironmentPreset(
                name = obj["name"]?.jsonPrimitive?.content?.trim().orEmpty().ifBlank { "الگوی محیطی استخراج‌شده" },
                descriptionFa = obj["descriptionFa"]?.jsonPrimitive?.content?.trim().orEmpty(),
                flowPromptEn = obj["flowPromptEn"]?.jsonPrimitive?.content?.trim().orEmpty(),
                mediaPath = thumbnailPath,
                isVideoBackground = false,
                sourceTag = "الگو از ویدئو"
            )
        }

        fun parseCharacterExtractJson(rawText: String, thumbnailPath: String = ""): CharacterPreset {
            val obj = extractFirstJsonObject(rawText)
            val genderRaw = obj["gender"]?.jsonPrimitive?.content?.uppercase().orEmpty()
            val gender = if (genderRaw.contains("MALE") && !genderRaw.contains("FEMALE")) {
                VoiceGender.MALE
            } else {
                VoiceGender.FEMALE
            }
            return CharacterPreset(
                name = obj["name"]?.jsonPrimitive?.content?.trim().orEmpty().ifBlank { "کاراکتر استخراج‌شده" },
                gender = gender,
                appearanceSummaryFa = obj["appearanceSummaryFa"]?.jsonPrimitive?.content?.trim().orEmpty(),
                flowPromptEn = obj["flowPromptEn"]?.jsonPrimitive?.content?.trim().orEmpty(),
                portraitImagePath = thumbnailPath,
                assignedFlowVoice = obj["suggestedFlowVoice"]?.jsonPrimitive?.content?.trim().orEmpty()
                    .ifBlank { if (gender == VoiceGender.FEMALE) "Despina" else "Charon" },
                sourceTag = "الگو از ویدئو"
            )
        }

        fun parseCharacterPromptBundleJson(rawText: String, fallbackGender: VoiceGender): CharacterPromptBundle {
            val obj = extractFirstJsonObject(rawText)
            return CharacterPromptBundle(
                name = obj["name"]?.jsonPrimitive?.content?.trim().orEmpty().ifBlank { "کاراکتر جدید" },
                summaryFa = obj["summaryFa"]?.jsonPrimitive?.content?.trim().orEmpty(),
                portraitPromptEn = obj["portraitPromptEn"]?.jsonPrimitive?.content?.trim().orEmpty(),
                bodyPromptEn = obj["bodyPromptEn"]?.jsonPrimitive?.content?.trim().orEmpty(),
                suggestedFlowVoice = obj["suggestedFlowVoice"]?.jsonPrimitive?.content?.trim().orEmpty()
                    .ifBlank { if (fallbackGender == VoiceGender.FEMALE) "Despina" else "Charon" }
            )
        }

        private fun extractFirstJsonObject(rawText: String) =
            stripCodeFences(rawText).let { clean ->
                val s = clean.indexOf('{')
                val e = clean.lastIndexOf('}')
                require(s >= 0 && e > s) { "پاسخ معتبر JSON از هوش مصنوعی دریافت نشد." }
                json.parseToJsonElement(clean.substring(s, e + 1)).jsonObject
            }

        private val codeFenceRegex = Regex("""```(?:json)?\s*([\s\S]*?)```""", RegexOption.IGNORE_CASE)

        private fun stripCodeFences(raw: String): String {
            val trimmed = raw.trim()
            val match = codeFenceRegex.find(trimmed)
            return (match?.groupValues?.getOrNull(1) ?: trimmed)
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
        }
    }
}
