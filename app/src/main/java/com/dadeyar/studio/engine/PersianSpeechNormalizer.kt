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
DIACRITIC ACCURACY RULE:
- Use targeted, light, natural Persian diacritics (فقط کسره‌ی اضافه «ِ»، تشدید «ّ»، و حرکتِ رفعِ ابهام در واژه‌هایی مثل «مُدِل»، «سَبک»، «شُد»، «یِک») so speech engines sound smooth, warm, and conversational.
- NEVER place Arabic sukoon (ْ), redundant harakat on every consonant, or unnecessary tanwin (ٌ ٍ) that make Iranian TTS sound robotic or Arabic/Dari.
- Keep standard Persian adverbial tanwin only where natural (مثل «حتماً»، «لطفاً»، «مثلاً»، «کاملاً»).
- CRITICAL GRAMMAR FIX: NEVER output "اسم + ی نکره + صفت" (like "انتخابی خاص" or "فروشگاهی معتبر") which speech engines misread without ezafe; ALWAYS rewrite it as "یِک + اسمِ + صفت" (like "یِک اِنتِخابِ خاص" or "یِک فروشگاهِ مُعتَبَر").
- Return ONLY the final clean Iranian Persian text with natural punctuation and no quotes or explanation.
"""

    private val tatweelAndInvisibleRegex = Regex("[\\u0640\\u200B\\uFEFF]")
    private val heavyNonIranianTtsMarks = Regex("[\\u064B\\u064C\\u064D\\u0652]") // except keeping Fathatan via placeholder if needed
    private val overheavyKeepOnlyTanwinA = Regex("[\\u064C\\u064D\\u0652\\u0670]")
    // Azure/Edge fa-IR neural voices handle natural Iranian prosody best with clean connected script;
    // inline Fatha/Damma/Kasra/Shadda harakat break syllable rhythm into robotic choppy fragments.
    private val edgeBreakingHarakatRegex = Regex("[\\u064C\\u064D\\u064E\\u064F\\u0650\\u0651\\u0652\\u0670]")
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
     * Prepares crisp, smooth, natural-sounding Iranian Persian input for Microsoft Edge-TTS
     * (`fa-IR-DilaraNeural` / `fa-IR-FaridNeural`): strips inline short-vowel harakat
     * (`َ ُ ِ ّ ْ`) that force neural TTS into stiff syllable-by-syllable choppy rhythm,
     * replaces jarring semicolons with flowing commas, and preserves natural Persian wording.
     */
    fun prepareForEdgeTts(raw: String): String {
        val normalized = normalizePersianGlyphs(raw)
        if (normalized.isBlank()) return ""
        val stripped = edgeBreakingHarakatRegex.replace(normalized, "")
            .replace('؛', '،')
            .replace(';', '،')
        // Convert mid-sentence '!' or '؟' (followed by more words on the same line) to '،'
        // so Edge-TTS takes a natural 180ms breath instead of a jarring ~950ms dead stop.
        val smoothFlow = stripped.replace(Regex("([!؟])(?=\\s+\\S)"), "،")
        return smoothFlow
            .replace(Regex("[،]{2,}"), "،")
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
     * (`responseModalities: ["AUDIO"]`), strictly preventing Dari/Tajik/Arabic accent drift.
     */
    fun prepareForGeminiAudio(raw: String, voiceConfig: VoiceConfig): String {
        val cleaned = normalizePersianGlyphs(raw)
        val effSpeed = voiceConfig.resolvedSpeedMultiplier()
        val paceTag = when {
            voiceConfig.speedMultiplierOverride != null && effSpeed >= 1.10f -> "brisk lively pace"
            voiceConfig.speedMultiplierOverride != null && effSpeed <= 0.92f -> "slightly slow warm pace"
            else -> voiceConfig.speed.ttsTag
        }
        return if (WavUtils.containsPersianOrArabic(cleaned)) {
            "TTS Audio Generation ONLY (read the exact transcript aloud verbatim; do NOT reply, answer, or output text). Voice style: contemporary Iranian Tehrani Persian (Iran fa-IR accent ONLY — NEVER Afghan Dari, NEVER Tajik, NEVER Arabic accent), expressive natural human flow, ${voiceConfig.mood.ttsTag}, $paceTag.\nTranscript:\n$cleaned"
        } else {
            "TTS Audio Generation ONLY (read the exact transcript aloud verbatim; do NOT reply, answer, or output text). Voice style: expressive natural fluent pronunciation, ${voiceConfig.mood.ttsTag}, $paceTag.\nTranscript:\n$cleaned"
        }
    }
}
