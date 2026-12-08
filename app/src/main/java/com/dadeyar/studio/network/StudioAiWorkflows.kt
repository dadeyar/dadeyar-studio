package com.dadeyar.studio.network

import android.util.Base64
import com.dadeyar.studio.data.AiProviderType
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.DubSegment
import com.dadeyar.studio.data.DubTargetLanguage
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.VoiceGender
import com.dadeyar.studio.engine.WavUtils
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

data class CharacterPromptBundle(
    val name: String,
    val summaryFa: String,
    val portraitPromptEn: String,
    val bodyPromptEn: String,
    val suggestedFlowVoice: String
)

class StudioAiWorkflows(private val aiService: AiProviderService) {

    suspend fun diacritizePersianForSpeech(settings: AppSettings, rawPersianText: String): Result<String> {
        val sys = """
            You are a Persian phonetics and TTS specialist.
            Add accurate Persian diacritics (فتحه، کسره، ضمه، تشدید و کسره‌ی اضافه) to the given Iranian Persian text so speech engines pronounce every word naturally.
            CRITICAL RULE: Avoid "اسم + ی نکره + صفت" (like "انتخابی خاص") which AI models misread with ezafe; rewrite such phrases naturally as "یِک + اسمِ + صفت" (like "یِک اِنتِخابِ خاص").
            Return ONLY the final diacritized Persian text with no explanations or quotes.
        """.trimIndent()
        return aiService.generateText(settings, sys, rawPersianText.trim())
    }

    suspend fun transcribeAudio(
        settings: AppSettings,
        wavFile16k: File,
        addPersianDiacritics: Boolean
    ): Result<String> {
        if (!wavFile16k.exists()) {
            return Result.failure(IllegalArgumentException("فایل صوتی برای تبدیل به متن یافت نشد."))
        }
        var hfTried = false
        var hfErr: Throwable? = null
        if (settings.preferFreeHfWhisperStt || ApiChannelResolver.resolveAudioChannel(settings).apiKey.isBlank()) {
            hfTried = true
            val hfRes = aiService.transcribeViaFreeHfWhisper(settings, wavFile16k)
            if (hfRes.isSuccess) {
                val rawTranscript = hfRes.getOrThrow()
                if (!addPersianDiacritics || settings.aiApiKey.isBlank()) return Result.success(rawTranscript)
                val diacritized = diacritizePersianForSpeech(settings, rawTranscript).getOrNull()
                return Result.success(diacritized?.takeIf { it.isNotBlank() } ?: rawTranscript)
            }
            hfErr = hfRes.exceptionOrNull()
            if (ApiChannelResolver.resolveAudioChannel(settings).apiKey.isBlank()) {
                return hfRes
            }
        }
        var apiSttErr: Throwable? = null
        if (settings.aiProviderType == AiProviderType.OPENAI_COMPATIBLE) {
            val sttRes = aiService.transcribeAudioFile(
                settings = settings,
                audioFile = wavFile16k,
                language = if (addPersianDiacritics) "fa" else "",
                promptHint = if (addPersianDiacritics) "Persian or Kurdish spoken speech with accurate punctuation" else ""
            )
            if (sttRes.isSuccess) {
                val rawTranscript = sttRes.getOrThrow()
                if (!addPersianDiacritics) return Result.success(rawTranscript)
                val diacritized = diacritizePersianForSpeech(settings, rawTranscript).getOrNull()
                return Result.success(diacritized?.takeIf { it.isNotBlank() } ?: rawTranscript)
            }
            apiSttErr = sttRes.exceptionOrNull()
        }
        var mmErrMsg: String? = null
        if (wavFile16k.length() <= 6_000_000L) {
            val b64 = Base64.encodeToString(wavFile16k.readBytes(), Base64.NO_WRAP)
            val diacriticRule = if (addPersianDiacritics) {
                "If the speech is Persian, output clean punctuated Iranian Persian WITH full Persian diacritics (اعراب کامل: فتحه، کسره، ضمه، تشدید و کسره اضافه) and prefer 'یِک + اسمِ + صفت' over 'اسم+ی+صفت'."
            } else {
                "Output clean, properly punctuated text in the spoken language."
            }
            val prompt = """
                Transcribe the speech in this audio accurately.
                $diacriticRule
                Return ONLY the transcribed text, with no markdown or extra commentary.
            """.trimIndent()
            val multimodalRes = aiService.generateMultimodal(settings, prompt, "audio/wav", b64)
            if (multimodalRes.isSuccess) return multimodalRes
            mmErrMsg = multimodalRes.exceptionOrNull()?.localizedMessage
        }

        if (!hfTried) {
            val hfFallback = aiService.transcribeViaFreeHfWhisper(settings, wavFile16k)
            if (hfFallback.isSuccess) {
                val rawTranscript = hfFallback.getOrThrow()
                if (!addPersianDiacritics || settings.aiApiKey.isBlank()) return Result.success(rawTranscript)
                val diacritized = diacritizePersianForSpeech(settings, rawTranscript).getOrNull()
                return Result.success(diacritized?.takeIf { it.isNotBlank() } ?: rawTranscript)
            }
            hfErr = hfFallback.exceptionOrNull()
        }

        val combined = listOfNotNull(
            hfErr?.localizedMessage,
            apiSttErr?.localizedMessage,
            mmErrMsg?.takeIf { !AiProviderService.isBinaryUnsupportedError(it) }
        ).distinct().joinToString(" | ")
        return Result.failure(
            RuntimeException(
                combined.ifBlank { "سرویس تبدیل صوت به متن (STT) موقتاً در دسترس نبود." }
            )
        )
    }

    suspend fun transcribeAndTranslateForDubbing(
        settings: AppSettings,
        wavFile16k: File,
        targetLanguage: DubTargetLanguage
    ): Result<List<DubSegment>> {
        if (!wavFile16k.exists()) {
            return Result.failure(IllegalArgumentException("فایل صوتی ویدئو یافت نشد."))
        }
        var multimodalFailure: Throwable? = null
        if (!settings.preferFreeHfWhisperStt && wavFile16k.length() <= 6_000_000L) {
            val b64 = Base64.encodeToString(wavFile16k.readBytes(), Base64.NO_WRAP)
            val prompt = """
                Listen carefully to this video audio track and break all spoken dialogue into natural timed segments.
                Translate each segment into: ${targetLanguage.promptInstruction}.
                Keep each translated segment concise so it fits cleanly inside (endSec - startSec) when spoken aloud!
                If target language is Persian, avoid "اسم+ی+صفت" and use "یِک + اسمِ + صفت" with accurate Persian diacritics.
                Output STRICT JSON array only (no markdown explanation):
                [
                  {"startSec": 0.5, "endSec": 4.2, "originalText": "...", "translatedText": "..."}
                ]
            """.trimIndent()
            val directRes = aiService.generateMultimodal(settings, prompt, "audio/wav", b64)
            if (directRes.isSuccess) {
                val parsed = runCatching {
                    val segs = parseDubSegmentsJson(directRes.getOrThrow())
                    if (segs.isEmpty()) throw IllegalStateException("گفتاری در صوت ویدئو تشخیص داده نشد.")
                    segs
                }
                if (parsed.isSuccess) return parsed
            }
            multimodalFailure = directRes.exceptionOrNull()
        }

        // 2-stage resilient pipeline: Free HF Whisper (or OpenAI /v1/audio/transcriptions) + active LLM translation
        val sttRes = if (settings.preferFreeHfWhisperStt || AiProviderService.isBinaryUnsupportedError(multimodalFailure?.localizedMessage)) {
            val hfStt = aiService.transcribeViaFreeHfWhisper(settings, wavFile16k)
            if (hfStt.isSuccess) hfStt else aiService.transcribeAudioFile(settings, wavFile16k, language = "")
        } else {
            val apiStt = aiService.transcribeAudioFile(settings, wavFile16k, language = "")
            if (apiStt.isSuccess) apiStt else aiService.transcribeViaFreeHfWhisper(settings, wavFile16k)
        }
        if (sttRes.isFailure) {
            return Result.failure(
                sttRes.exceptionOrNull()
                    ?: multimodalFailure
                    ?: RuntimeException("تبدیل و بخش‌بندی صوت ناموفق بود.")
            )
        }
        val transcript = sttRes.getOrThrow()
        val durSec = WavUtils.getWavDurationSec(wavFile16k).coerceAtLeast(2.0f)
        val segSysPrompt = """
            You are an expert dubbing scriptwriter and translator.
            Split the provided transcript into natural timed spoken segments distributed logically within total audio duration 0.0 to ${"%.1f".format(durSec)} seconds, and translate each segment into: ${targetLanguage.promptInstruction}.
            Keep each translated segment concise so it fits naturally inside (endSec - startSec).
            If target language is Persian, avoid "اسم+ی+صفت" and use "یِک + اسمِ + صفت" with accurate Persian diacritics.
            Output STRICT JSON array only:
            [{"startSec": 0.5, "endSec": 4.2, "originalText": "...", "translatedText": "..."}]
        """.trimIndent()
        return aiService.generateText(
            settings = settings,
            systemPrompt = segSysPrompt,
            userPrompt = "Total audio duration: ${"%.1f".format(durSec)}s\nTranscript:\n$transcript"
        ).mapCatching { raw ->
            val segs = parseDubSegmentsJson(raw)
            if (segs.isEmpty()) throw IllegalStateException("گفتاری در صوت ویدئو تشخیص داده نشد.")
            segs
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
        // Fallback when provider is text-only (422): generate rich structured preset from user's note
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
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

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
