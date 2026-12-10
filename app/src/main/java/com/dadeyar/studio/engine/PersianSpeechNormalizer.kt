package com.dadeyar.studio.engine

import com.dadeyar.studio.data.VoiceConfig

/**
 * Normalizes Persian text specifically for natural, fluent **contemporary Iranian (Tehrani) Persian**
 * speech synthesis across Edge-TTS, Google Gemini Audio, ElevenLabs, and Android offline TTS,
 * eliminating Arabic glyph variants, robotic over-diacritization (sukoon/tatweel), and Afghan Dari phrasing.
 */
object PersianSpeechNormalizer {

    const val IRANIAN_PERSIAN_DIACRITIC_SYSTEM_RULE = """
You are an expert Iranian Persian (Tehrani Broadcast fa-IR) phonetics and TTS specialist.
STRICT DIALECT & ACCENT RULE:
- Output STRICTLY contemporary standard Iranian Tehrani Persian (فارسی معیار و محاورهٔ تهرانی ایران ONLY).
- NEVER use Afghan Dari, Tajik, or Arabic phrasing, vocabulary, or pronunciation markers.
ORTHOGRAPHY & NATURAL PRONUNCIATION RULE:
- Write in clean, natural contemporary Persian orthography WITHOUT cluttering words with harakat (`َ ُ ِ ْ`).
- NEVER force harakat onto ordinary verbs or nouns (especially never distort کردن into کُردَن/کُردُن, or شدن into شُدُن). Neural TTS reads clean unvocalized standard Iranian Persian accurately when phrasing is natural.
- Keep ONLY standard Persian adverbial tanwin where natural (مثل «حتماً»، «لطفاً»، «مثلاً»، «کاملاً») and ZWNJ نیم‌فاصله in compounds (مثل «می‌شود»، «بلیت‌فروشی»، «شرکت‌های»).
- CRITICAL GRAMMAR FIX: NEVER output awkward "اسم + ی نکره + صفت" (like "انتخابی خاص") when "یک + اسم + صفت" sounds clearer (مثل «یک انتخاب خاص» یا «یک فروشگاه معتبر»).
- Return ONLY the final clean Iranian Persian text with natural punctuation and no quotes or explanation.
"""

    private val tatweelAndInvisibleRegex = Regex("[\\u0640\\u200B\\uFEFF]")
    private val heavyNonIranianTtsMarks = Regex("[\\u064B\\u064C\\u064D\\u0652]") // except keeping Fathatan via placeholder if needed
    private val overheavyKeepOnlyTanwinA = Regex("[\\u064C\\u064D\\u0652\\u0670]")
    // Azure/Edge fa-IR neural voices handle natural Iranian prosody best with clean connected script;
    // inline Fatha/Damma/Kasra/Shadda harakat break syllable rhythm into robotic choppy fragments.
    private val edgeBreakingHarakatRegex = Regex("[\\u064C\\u064D\\u064E\\u064F\\u0650\\u0651\\u0652\\u0670]")
    private val anyHarakatExceptTanwinRegex = Regex("[\\u064C\\u064D\\u064E\\u064F\\u0650\\u0651\\u0652\\u0670]")
    private val multiSpaceRegex = Regex("[ \\t\\xA0]+")
    private val spaceBeforePunctRegex = Regex("\\s+([،؛؟!.])")
    private val spaceAfterPunctRegex = Regex("([،؛؟!])([^\\s\\d«»\"'])")

    private val dariLexiconReplacements = listOf(
        Regex("\\bبسیار زیاد خوب\\b") to "خیلی خوب",
        Regex("\\bچی قسم\\b") to "چطور",
        Regex("\\bتشکر زیاد\\b") to "خیلی ممنون",
        Regex("\\bگپ زدن\\b") to "صحبت کردن",
        Regex("\\bگپ بزن\\b") to "صحبت کن",
        Regex("\\bموتورسایکل\\b") to "موتورسیکلت",
        Regex("\\bتیلفون\\b") to "تلفن",
        Regex("\\bپوهنتون\\b") to "دانشگاه"
    )

    fun normalizePersianGlyphs(raw: String): String {
        if (raw.isBlank()) return ""
        var s = raw
            .replace('\u064A', '\u06CC') // Arabic Yeh -> Persian Yeh
            .replace('\u0649', '\u06CC') // Alef Maksura -> Persian Yeh
            .replace('\u0643', '\u06A9') // Arabic Kaf -> Persian Kaf
            .replace('\u0629', '\u0647') // Teh Marbuta -> Heh
            .replace('\u06C0', '\u0647') // Heh with Yeh -> clean Heh
            .replace('\r', '\n')
        s = tatweelAndInvisibleRegex.replace(s, "")
        for ((pattern, replacement) in dariLexiconReplacements) {
            s = pattern.replace(s, replacement)
        }
        return s.lines()
            .joinToString("\n") { line ->
                var clean = multiSpaceRegex.replace(line, " ").trim()
                clean = spaceBeforePunctRegex.replace(clean, "$1")
                clean = spaceAfterPunctRegex.replace(clean, "$1 $2")
                clean
            }
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    /**
     * Cleans LLM-hallucinated or overly dense Arabic vowel marks (`َ ُ ِ ّ ْ`, e.g., `کُردَن` / `کُردُن`)
     * from Persian translations while preserving standard tanwin (`حتماً`) and sparse single-word disambiguation.
     */
    fun sanitizeBrokenHarakat(raw: String): String {
        val normalized = normalizePersianGlyphs(raw)
        if (normalized.isBlank()) return ""
        val tokens = normalized.split(Regex("(?<=\\s)|(?=\\s)"))
        val cleanedTokens = tokens.map { tok ->
            if (tok.isBlank()) return@map tok
            val harakatCount = anyHarakatExceptTanwinRegex.findAll(tok).count()
            // Strip any multi-diacritic word (e.g. کُردُن, کُردَن, بِهْتَرین) or known broken verb vocalizations
            val looksBrokenVerb = tok.contains(Regex("^ک[\u064E\u064F\u0650]رد[\u064E\u064F\u0650]?ن")) ||
                tok.contains(Regex("[\u064F\u064E\u0650]{1}.*[\u064F\u064E\u0650]"))
            if (harakatCount >= 2 || looksBrokenVerb || tok.contains('\u0652')) {
                anyHarakatExceptTanwinRegex.replace(tok, "")
            } else {
                tok
            }
        }
        return cleanedTokens.joinToString("").trim()
    }

    /**
     * Prepares crisp, smooth, natural-sounding Iranian Persian input for Microsoft Edge-TTS
     * (`fa-IR-DilaraNeural` / `fa-IR-FaridNeural`): strips inline harakat clutter, fixes
     * robotic breaks (colons, dashes, parentheses, line-wraps, percentages), and adds gentle
     * clause breath commas on long unbroken phrases so Azure neural prosody sounds warm & human.
     */
    fun prepareForEdgeTts(raw: String): String {
        val normalized = normalizePersianGlyphs(raw)
        if (normalized.isBlank()) return ""
        var smooth = edgeBreakingHarakatRegex.replace(normalized, "")
            .replace('؛', '،')
            .replace(';', '،')
            .replace(':', '،')
            .replace('—', '،')
            .replace('–', '،')
            .replace("...", "،")
            .replace('«', ' ')
            .replace('»', ' ')
            .replace('"', ' ')
            .replace('(', '،')
            .replace(')', '،')
            .replace(Regex("(\\d+)\\s*%"), "$1 درصد")
            .replace("%", " درصد ")
            // Merge accidental soft line-wraps within a paragraph into smooth spaces
            .replace(Regex("(?<![.؟!\\n])\\n+(?!\\n)"), " ")

        // Convert mid-sentence '!' or '؟' (followed by more words on the same line) to '،'
        // so Edge-TTS takes a natural 180ms breath instead of a jarring ~950ms dead stop.
        smooth = smooth.replace(Regex("([!؟])(?=\\s+\\S)"), "،")

        // Insert a gentle breath comma before Persian subordinating conjunctions in long comma-less stretches
        // (Avoid unbounded lookbehind syntax because Android ICU regex requires bounded lookbehinds.)
        val conjunctions = Regex("(\\S{2,})\\s+(اما|ولی|چون|زیرا|بنابراین|همچنین)\\s+")
        smooth = smooth.replace(conjunctions) { m ->
            val wordBefore = m.groupValues[1]
            val conj = m.groupValues[2]
            val conjPos = m.range.first + wordBefore.length
            val recentSlice = smooth.substring((conjPos - 24).coerceAtLeast(0), conjPos)
            if (conjPos > 24 && !recentSlice.contains('،')) {
                "$wordBefore، $conj "
            } else {
                m.value
            }
        }

        return smooth
            .replace(Regex("[ ]{2,}"), " ")
            .replace(Regex("\\s+([،.!؟])"), "$1")
            .replace(Regex("[،]{2,}"), "،")
            .replace(Regex("،\\s*([.!؟])"), "$1")
            .trim()
            .trimStart('،')
            .trim()
    }

    /**
     * Keeps targeted light vowels when desired for Google Flow prompts or offline Android TTS.
     */
    fun prepareLightDiacritized(raw: String): String {
        val normalized = normalizePersianGlyphs(raw)
        if (normalized.isBlank()) return ""
        return overheavyKeepOnlyTanwinA.replace(normalized, "").trim()
    }

    /**
     * Builds explicit Iranian Tehrani speech direction prompt for Google Gemini Native Audio TTS
     * (`responseModalities: ["AUDIO"]`), stripping LLM-corrupted harakat like `کُردُن` first so
     * pronunciation stays authentic Iranian Tehrani Persian.
     */
    fun prepareForGeminiAudio(raw: String, voiceConfig: VoiceConfig): String {
        val cleaned = sanitizeBrokenHarakat(raw)
        val effSpeed = voiceConfig.resolvedSpeedMultiplier()
        val paceTag = when {
            voiceConfig.speedMultiplierOverride != null && effSpeed >= 1.16f -> "brisk lively pace"
            voiceConfig.speedMultiplierOverride != null && effSpeed >= 1.07f -> "upbeat fluid natural pace"
            voiceConfig.speedMultiplierOverride != null && effSpeed <= 0.92f -> "slightly slow warm pace"
            else -> voiceConfig.speed.ttsTag
        }
        return if (WavUtils.containsPersianOrArabic(cleaned)) {
            "TTS Audio Generation ONLY (read the exact transcript aloud verbatim; do NOT reply, answer, or output text). Voice style: contemporary Iranian Tehrani Persian (Iran fa-IR accent ONLY — NEVER Afghan Dari, NEVER Tajik, NEVER Arabic accent), crisp accurate Persian phonetics and natural word stress, smooth conversational phrasing without choppy breaks, ${voiceConfig.mood.ttsTag}, $paceTag.\nTranscript:\n$cleaned"
        } else {
            "TTS Audio Generation ONLY (read the exact transcript aloud verbatim; do NOT reply, answer, or output text). Voice style: expressive natural fluent pronunciation, ${voiceConfig.mood.ttsTag}, $paceTag.\nTranscript:\n$cleaned"
        }
    }
}
