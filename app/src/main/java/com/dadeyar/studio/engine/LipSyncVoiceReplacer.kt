package com.dadeyar.studio.engine

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.network.HuggingFaceSpaceResolver
import com.dadeyar.studio.network.OmniVoiceSpaceService
import com.dadeyar.studio.network.SeedVcService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class VoiceReplacementResult(
    val outputWavFile: File,
    val methodLabelFa: String,
    val discoveredSeedVcUrl: String? = null,
    val discoveredOmniVoiceUrl: String? = null
)

/**
 * Replaces a Flow video clip's character voice with a cloned voice while preserving lip-sync:
 * 1) Tries Seed-VC on HuggingFace (auto-discovering a running Space) for 100% prosody/lip-sync match.
 * 2) Falls back seamlessly to OmniVoice + WSOLA Time-Sync inside the Flow clip's speech window.
 */
class LipSyncVoiceReplacer(
    private val resolver: HuggingFaceSpaceResolver = HuggingFaceSpaceResolver(),
    private val seedVcService: SeedVcService = SeedVcService(resolver),
    private val omniVoiceService: OmniVoiceSpaceService = OmniVoiceSpaceService()
) {

    suspend fun replaceClipVoice(
        settings: AppSettings,
        flowClipFile: File,
        dialogueTextDiacritized: String,
        targetVoiceSampleWav: File,
        targetVoiceRefText: String,
        workDir: File,
        outWavFile: File
    ): Result<VoiceReplacementResult> = withContext(Dispatchers.IO) {
        if (!flowClipFile.exists()) {
            return@withContext Result.failure(IllegalArgumentException("ابتدا کلیپ خروجی Google Flow را برای این سکانس انتخاب کنید."))
        }
        if (!targetVoiceSampleWav.exists()) {
            return@withContext Result.failure(IllegalArgumentException("فایل نمونه صدای کلون‌شده یافت نشد."))
        }

        workDir.mkdirs()
        val extractedFlowWav = File(workDir, "flow_orig_${System.currentTimeMillis()}.wav")
        val decRes = AudioDecoder.decodeFileToMono44100Wav(flowClipFile, extractedFlowWav)
        if (decRes.isFailure) {
            return@withContext Result.failure(
                decRes.exceptionOrNull() ?: RuntimeException("امکان استخراج صوت از ویدئوی Flow وجود ندارد.")
            )
        }

        val relayConfig = com.dadeyar.studio.network.GatewayRelayConfig.fromSettings(settings)

        // Method 1: Auto-discovered Seed-VC (100% timing & intonation preservation)
        val seedVcRes = seedVcService.convertVoicePreservingTiming(
            preferredSpaceUrl = settings.seedVcSpaceUrl,
            sourceSpeechWav = extractedFlowWav,
            targetVoiceSampleWav = targetVoiceSampleWav,
            outWavFile = outWavFile,
            relayConfig = relayConfig
        )
        if (seedVcRes.isSuccess) {
            val res = seedVcRes.getOrThrow()
            extractedFlowWav.delete()
            return@withContext Result.success(
                VoiceReplacementResult(
                    outputWavFile = outWavFile,
                    methodLabelFa = "Seed-VC (حفظ ۱۰۰٪ لب‌خوانی و لحن)",
                    discoveredSeedVcUrl = com.dadeyar.studio.network.GatewayRelayConfig.extractOriginalHfSubdomainUrl(res.usedSpaceUrl)
                )
            )
        }

        // Method 2: Seamless Fallback via OmniVoice + on-device WSOLA time-sync
        if (dialogueTextDiacritized.isBlank()) {
            extractedFlowWav.delete()
            return@withContext Result.failure(
                RuntimeException("Seed-VC موقتاً در دسترس نبود و متن دیالوگ سکانس برای روش پشتیبان OmniVoice خالی است.")
            )
        }

        val resolvedOmni = resolver.resolveWorkingSpace(
            searchQuery = "omnivoice",
            preferredUrl = settings.omniVoiceSpaceUrl,
            fallbackUrls = listOf(
                "https://k2-fsa-omnivoice.hf.space",
                "https://debpalash-omnivoice.hf.space"
            ),
            preferredEndpoints = listOf("/_clone_fn"),
            relayConfig = relayConfig
        )
        val omniBase = resolvedOmni.getOrNull()?.baseUrl ?: settings.omniVoiceSpaceUrl

        val rawClonedSpeech = File(workDir, "omni_raw_${System.currentTimeMillis()}.wav")
        val omniRes = omniVoiceService.cloneAndSynthesize(
            spaceBaseUrl = omniBase,
            targetText = dialogueTextDiacritized,
            refAudioFile = targetVoiceSampleWav,
            refText = targetVoiceRefText,
            speed = 1.0f,
            outWavFile = rawClonedSpeech,
            relayConfig = relayConfig
        )
        if (omniRes.isFailure) {
            extractedFlowWav.delete()
            rawClonedSpeech.delete()
            return@withContext Result.failure(
                omniRes.exceptionOrNull() ?: RuntimeException("تبدیل صدا در هر دو روش Seed-VC و OmniVoice ناموفق بود.")
            )
        }

        val origMono = WavUtils.toMono44100(WavUtils.readWav(extractedFlowWav))
        val newMono = WavUtils.toMono44100(WavUtils.readWav(rawClonedSpeech))
        TimeSyncAudioEngine.replaceSpeechWindowKeepingSfx(origMono, newMono, outWavFile)

        extractedFlowWav.delete()
        rawClonedSpeech.delete()

        Result.success(
            VoiceReplacementResult(
                outputWavFile = outWavFile,
                methodLabelFa = "OmniVoice + همگام‌سازی زمانی WSOLA (حفظ افکت‌های محیط)",
                discoveredOmniVoiceUrl = com.dadeyar.studio.network.GatewayRelayConfig.extractOriginalHfSubdomainUrl(omniBase)
            )
        )
    }
}
