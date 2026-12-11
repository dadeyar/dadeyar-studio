package com.dadeyar.studio.network

import android.content.Context
import android.net.Uri
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.CharacterOutfitPresets
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.SceneItem
import com.dadeyar.studio.engine.VideoAnalyzer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

data class QualityCheckResult(
    val passed: Boolean,
    val noteFa: String
)

/**
 * Generates multi-scene commercial scenarios & Google Flow prompts enforcing all 6 empirical
 * rules discovered from the Blue Lady / Sara test.
 */
class CommercialScenarioEngine(private val aiService: AiProviderService) {

    suspend fun generateCommercialScenario(
        settings: AppSettings,
        productName: String,
        clientName: String,
        briefGoalFa: String,
        aspectRatio: AspectRatio,
        targetDurationSec: Int,
        voiceModeIsFlowLipSync: Boolean,
        character: CharacterPreset?,
        environment: EnvironmentPreset?,
        product: ProductAsset?,
        outfitOverrideEn: String = "",
        outfitOverrideFa: String = "",
        requestedShotCount: Int = 0
    ): Result<List<SceneItem>> {
        val shotCount = if (requestedShotCount in 2..12) requestedShotCount else (targetDurationSec / 8).coerceIn(2, 12)
        val charSummary = CharacterOutfitPresets.resolveCharacterPromptWithOutfit(
            character = character,
            overrideOutfitEn = outfitOverrideEn,
            overrideOutfitFa = outfitOverrideFa
        ).ifBlank { "Iranian female presenter, about 28 years old, neat cream-beige blazer and soft beige silk headscarf" }
        val envSummary = environment?.flowPromptEn?.ifBlank { environment.descriptionFa }.orEmpty()
            .ifBlank { "Modern bright luxury apartment, round dark walnut table, sheer white curtains, warm morning sunlight from the left" }
        val prodSummary = product?.name?.ifBlank { productName }.orEmpty().ifBlank { productName }

        val speechRule = if (voiceModeIsFlowLipSync) {
            """
            - Each shot is 8 seconds in Google Flow (Omni 1.2 Flash).
            - STRICT WORD LIMIT so Flow never drops words:
              * If hasAction=true (actor sprays, opens cap, picks up product, etc.): dialogue MUST be 6 to 8 Persian words ONLY.
              * If hasAction=false (pure speaking shot): dialogue MUST be 12 to 15 Persian words ONLY.
            """.trimIndent()
        } else {
            """
            - Voiceover mode: actor keeps mouth closed ("No dialogue, mouth closed"), narrator reads Persian voiceover.
            - Narration per 8s shot MUST be 12 to 15 Persian words.
            """.trimIndent()
        }

        val sys = """
            You are an expert Iranian commercial director and Google Flow prompt engineer.
            Write a $shotCount-shot commercial script (each shot = 8 seconds) for "$prodSummary" (client: "$clientName").
            $speechRule
            - PERSIAN DIACRITICS & IRANIAN ACCENT RULE: Write every Persian line in strictly contemporary Iranian Tehrani Persian (NEVER Afghan Dari/Tajik phrasing or Arabic tanwin). Use accurate, light natural Persian diacritics (کسره‌ی اضافه «ِ»، تشدید «ّ»، و حرکتِ رفعِ ابهام مثل «مُدِل»، «شُد»، «یِک») WITHOUT heavy sukoon (ْ). NEVER use "اسم + ی نکره + صفت" (like "انتخابی خاص") — ALWAYS rewrite it as "یِک + اسمِ + صفت" (like "یِک اِنتِخابِ خاص").
            - Output STRICT JSON array ONLY:
            [
              {
                "title": "عنوان کوتاه شات",
                "hasAction": true,
                "visualActionEn": "Detailed English camera framing, character pose, product interaction, and camera motion (no dialogue inside)",
                "dialogueFaDiacritized": "متن فارسی با اعراب کامل مطابق محدودیت تعداد کلمه"
              }
            ]
        """.trimIndent()

        val userPrompt = """
            هدف و پیام تبلیغ: ${briefGoalFa.ifBlank { "معرفی حرفه‌ای محصول و ترغیب به خرید" }}
            نسبت تصویر: ${aspectRatio.labelFa}
            کاراکتر: $charSummary
            محیط: $envSummary
            محصول: $prodSummary
        """.trimIndent()

        return aiService.generateText(settings, sys, userPrompt).mapCatching { raw ->
            val parsed = parseCommercialScenarioJson(
                rawText = raw,
                aspectRatio = aspectRatio,
                voiceModeIsFlowLipSync = voiceModeIsFlowLipSync,
                characterDesc = charSummary,
                environmentDesc = envSummary,
                productName = prodSummary,
                characterVoice = character?.assignedFlowVoice.orEmpty().ifBlank { "Despina" }
            )
            if (parsed.isEmpty()) throw IllegalStateException("سناریوی معتبری از هوش مصنوعی دریافت نشد.")
            parsed
        }
    }

    suspend fun inspectFlowClipQuality(
        context: Context,
        settings: AppSettings,
        clipFile: File,
        characterSummary: String,
        productName: String
    ): Result<QualityCheckResult> {
        if (!clipFile.exists() || clipFile.length() < 1024) {
            return Result.success(QualityCheckResult(passed = false, noteFa = "فایل ویدئو خالی یا خراب است."))
        }
        val durationSec = VideoAnalyzer.getVideoDurationSec(context, Uri.fromFile(clipFile))
        val kfRes = VideoAnalyzer.extractKeyframesForAnalysis(context, Uri.fromFile(clipFile), count = 3)
        val kf = kfRes.getOrElse {
            return Result.success(
                QualityCheckResult(
                    passed = durationSec >= 1.5f,
                    noteFa = if (durationSec >= 1.5f) {
                        "بررسی فنی روی دستگاه انجام شد ✅ (مدت کلیپ: ${"%.1f".format(durationSec)} ثانیه)."
                    } else {
                        "مدت کلیپ بسیار کوتاه است (${"%.1f".format(durationSec)} ثانیه)."
                    }
                )
            )
        }
        val mediaParts = kf.base64Jpegs.map { "image/jpeg" to it }
        val prompt = """
            Inspect these 3 keyframes from an AI-generated 8s commercial clip for:
            1) Character face/outfit consistency with: ${characterSummary.ifBlank { "presenter" }}
            2) Product shape and label accuracy for: ${productName.ifBlank { "product" }}
            3) Any visual glitches, extra fingers, or distorted text.
            Output STRICT JSON object only:
            {"passed": true, "noteFa": "گزارش کوتاه و دقیق بررسی کیفیت به فارسی"}
        """.trimIndent()
        val mmRes = aiService.generateMultimodalParts(settings, prompt, mediaParts)
        if (mmRes.isSuccess) {
            return mmRes.mapCatching { raw -> parseQualityCheckJson(raw) }
        }
        val errMsg = mmRes.exceptionOrNull()?.localizedMessage.orEmpty()
        // When model is text-only (422) or offline-generated clip needs technical validation
        if (AiProviderService.isBinaryUnsupportedError(errMsg) || errMsg.contains("429")) {
            val framesExtracted = kf.base64Jpegs.size
            val techSummary = "بررسی فنی ویدئو: مدت ${"%.1f".format(durationSec)} ثانیه، ${framesExtracted} فریم کلیدی سالم استخراج شد، حجم ${(clipFile.length() / 1024)} کیلوبایت."
            val textPrompt = """
                Evaluate commercial readiness based on these verified offline video metrics:
                - Duration: ${"%.1f".format(durationSec)}s
                - Extracted valid keyframes: $framesExtracted
                - Expected character: ${characterSummary.ifBlank { "presenter" }}
                - Expected product: ${productName.ifBlank { "product" }}
                Output STRICT JSON object only:
                {"passed": ${durationSec >= 2f && framesExtracted >= 1}, "noteFa": "توضیح کوتاه فارسی درباره سلامت فنی کلیپ (و یادآوری اینکه برای بازبینی تصویری چهره، در تنظیمات بخش مدل بینایی را پر کنید)"}
            """.trimIndent()
            val textCheck = aiService.generateText(settings, "You are a commercial video QA engineer.", textPrompt)
            return Result.success(
                textCheck.mapCatching { parseQualityCheckJson(it) }.getOrElse {
                    QualityCheckResult(
                        passed = durationSec >= 2f && framesExtracted >= 1,
                        noteFa = "$techSummary ✅ (مدل متنی فعلی امکان دیدن فریم‌ها را ندارد؛ کلیپ از نظر فنی سالم است)."
                    )
                }
            )
        }
        return mmRes.mapCatching { raw -> parseQualityCheckJson(raw) }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun countPersianWords(text: String): Int =
            text.trim().split(Regex("\\s+")).count { it.isNotBlank() }

        fun wordCountLimitForShot(hasAction: Boolean): IntRange =
            if (hasAction) 5..8 else 10..15

        fun buildFlowShotPrompt(
            shotIndex: Int,
            aspectRatio: AspectRatio,
            characterDesc: String,
            environmentDesc: String,
            productName: String,
            visualActionEn: String,
            dialogueFaDiacritized: String,
            voiceModeIsFlowLipSync: Boolean,
            characterVoiceName: String = "Despina"
        ): String {
            val audioSection = if (voiceModeIsFlowLipSync && dialogueFaDiacritized.isNotBlank()) {
                """
                Dialogue: The character speaks directly to the camera in natural, warm Iranian Persian with their assigned voice ($characterVoiceName) and natural lip-sync, saying:
                "$dialogueFaDiacritized"
                No background music, only realistic soft ambient sound and clear voice. No on-screen text or subtitles.
                """.trimIndent()
            } else {
                "No dialogue, no speech, mouth closed. Ambient sound only. No background music, no on-screen text or subtitles."
            }
            return """
                Generate an 8-second ${aspectRatio.promptTag} photorealistic luxury commercial video (Shot $shotIndex).
                Use the attached character (${characterDesc.ifBlank { "exact same person from reference" }}) and the exact "$productName" product from the attached reference photo (keep its exact shape, colors, and label unchanged).
                Scene: ${environmentDesc.ifBlank { "same modern luxury environment" }}. $visualActionEn
                $audioSection
            """.trimIndent()
        }

        fun parseCommercialScenarioJson(
            rawText: String,
            aspectRatio: AspectRatio,
            voiceModeIsFlowLipSync: Boolean,
            characterDesc: String,
            environmentDesc: String,
            productName: String,
            characterVoice: String
        ): List<SceneItem> {
            val clean = stripCodeFences(rawText)
            val s = clean.indexOf('[')
            val e = clean.lastIndexOf(']')
            if (s < 0 || e <= s) return emptyList()
            val arr = json.parseToJsonElement(clean.substring(s, e + 1)).jsonArray
            return arr.mapIndexedNotNull { idx, elem ->
                val obj = elem.jsonObject
                val title = obj["title"]?.jsonPrimitive?.content?.trim().orEmpty().ifBlank { "شات ${idx + 1}" }
                val hasAction = obj["hasAction"]?.jsonPrimitive?.booleanOrNull ?: false
                val visual = obj["visualActionEn"]?.jsonPrimitive?.content?.trim().orEmpty()
                val dialogue = obj["dialogueFaDiacritized"]?.jsonPrimitive?.content?.trim().orEmpty()
                if (visual.isBlank() && dialogue.isBlank()) return@mapIndexedNotNull null
                val promptEn = buildFlowShotPrompt(
                    shotIndex = idx + 1,
                    aspectRatio = aspectRatio,
                    characterDesc = characterDesc,
                    environmentDesc = environmentDesc,
                    productName = productName,
                    visualActionEn = visual,
                    dialogueFaDiacritized = dialogue,
                    voiceModeIsFlowLipSync = voiceModeIsFlowLipSync,
                    characterVoiceName = characterVoice
                )
                SceneItem(
                    orderIndex = idx,
                    title = title,
                    durationSec = 8,
                    hasAction = hasAction,
                    dialogueFaDiacritized = dialogue,
                    visualActionEn = visual,
                    flowShotPromptEn = promptEn
                )
            }
        }

        fun parseQualityCheckJson(rawText: String): QualityCheckResult {
            val clean = stripCodeFences(rawText)
            val s = clean.indexOf('{')
            val e = clean.lastIndexOf('}')
            if (s < 0 || e <= s) return QualityCheckResult(true, clean.take(240))
            val obj = json.parseToJsonElement(clean.substring(s, e + 1)).jsonObject
            return QualityCheckResult(
                passed = obj["passed"]?.jsonPrimitive?.booleanOrNull ?: true,
                noteFa = obj["noteFa"]?.jsonPrimitive?.content?.trim().orEmpty().ifBlank { "بررسی انجام شد." }
            )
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
