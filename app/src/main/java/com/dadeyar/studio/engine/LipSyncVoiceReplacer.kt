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
        outWavFile: File,
        useSeparateVoiceover: Boolean = false
    ): Result<VoiceReplacementResult> = withContext(Dispatchers.IO) {
        if (!flowClipFile.exists()) {
            return@withContext Result.failure(IllegalArgumentException("ابتدا کلیپ ویدئوی شات را برای این سکانس انتخاب یا تولید کنید."))
        }
        if (!targetVoiceSampleWav.exists()) {
            return@withContext Result.failure(IllegalArgumentException("فایل نمونه صدای کلون‌شده یافت نشد."))
        }

        workDir.mkdirs()
        val extractedFlowWav = File(workDir, "flow_orig_${System.currentTimeMillis()}.wav")
        val decRes = AudioDecoder.decodeFileToMono44100Wav(flowClipFile, extractedFlowWav)
        val hasAudioTrack = decRes.isSuccess && extractedFlowWav.exists() && extractedFlowWav.length() > 44
        val origMonoOpt = if (hasAudioTrack) runCatching { WavUtils.toMono44100(WavUtils.readWav(extractedFlowWav)) }.getOrNull() else null
        val clipHasSpeech = origMonoOpt != null && TimeSyncAudioEngine.hasSpeech(origMonoOpt)

        val relayConfig = com.dadeyar.studio.network.GatewayRelayConfig.fromSettings(settings)

        // Method 1: Auto-discovered Seed-VC only when clip actually has speech AND user asked for lip-sync replacement
        if (!useSeparateVoiceover && hasAudioTrack && clipHasSpeech) {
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
        }

        // Method 2: Seamless Fallback via OmniVoice (synthetic natural pace + ambient bed)
        if (dialogueTextDiacritized.isBlank()) {
            extractedFlowWav.delete()
            return@withContext Result.failure(
                RuntimeException("متن دیالوگ سکانس خالی است؛ برای تولید صدای گوینده، متن فارسی سکانس را در تب «دیالوگ و سناریو» وارد کنید.")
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
                omniRes.exceptionOrNull() ?: RuntimeException("تبدیل صدا با Seed-VC و OmniVoice ناموفق بود.")
            )
        }

        val newMono = WavUtils.toMono44100(WavUtils.readWav(rawClonedSpeech))
        if (origMonoOpt != null && origMonoOpt.isNotEmpty() && !useSeparateVoiceover) {
            TimeSyncAudioEngine.replaceSpeechWindowKeepingSfx(origMonoOpt, newMono, outWavFile)
        } else {
            WavUtils.writeWav(outWavFile, WavUtils.normalizeAndSoftLimit(newMono), TimeSyncAudioEngine.SAMPLE_RATE, 1)
        }

        extractedFlowWav.delete()
        rawClonedSpeech.delete()

        Result.success(
            VoiceReplacementResult(
                outputWavFile = outWavFile,
                methodLabelFa = if (useSeparateVoiceover || !clipHasSpeech) {
                    "گوینده کلون‌شده OmniVoice (سرعت طبیعی)"
                } else {
                    "OmniVoice + همگام‌سازی زمانی WSOLA"
                },
                discoveredOmniVoiceUrl = com.dadeyar.studio.network.GatewayRelayConfig.extractOriginalHfSubdomainUrl(omniBase)
            )
        )
    }
}
