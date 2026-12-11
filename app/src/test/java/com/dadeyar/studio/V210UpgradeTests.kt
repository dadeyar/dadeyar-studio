package com.dadeyar.studio

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.engine.ParametricMusicEngine
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.motion.model.AgentOutputKind
import com.dadeyar.studio.motion.model.AgentSession
import com.dadeyar.studio.motion.model.CustomMusicRecipe
import com.dadeyar.studio.motion.model.CustomThemeSpec
import com.dadeyar.studio.motion.model.LearnedVideoSkill
import com.dadeyar.studio.motion.model.MotionEasingStyle
import com.dadeyar.studio.motion.model.MotionEntranceDirection
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionShapeMotif
import com.dadeyar.studio.motion.model.SkillMotionProfile
import com.dadeyar.studio.motion.model.SkillTemplateBlueprint
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.AgentOrchestrator
import com.dadeyar.studio.network.ApiChannelResolver
import com.dadeyar.studio.network.GatewayRateLimitSupport
import com.dadeyar.studio.network.GeminiAudioTtsService
import com.dadeyar.studio.network.GeminiKeyPoolTracker
import com.dadeyar.studio.network.GeminiModelQuotaState
import com.dadeyar.studio.network.GeminiTtsService
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

class V210UpgradeTests {

    @Test
    fun gatewayRateLimitDistinguishesZeroLimitAndPerDayVsShortRpm() {
        val zeroLimitBody = """{"error":{"code":429,"message":"Quota exceeded: limit: 0","details":[{"violations":[{"quotaId":"GenerateRequestsPerDayPerProjectPerModel-FreeTier"}]}]}}"""
        assertTrue(GatewayRateLimitSupport.isZeroLimitQuota(zeroLimitBody))
        assertTrue(GatewayRateLimitSupport.isLongQuotaLockout(zeroLimitBody))

        val shortRpmBody = """{"error":{"code":429,"status":"RESOURCE_EXHAUSTED","details":[{"retryDelay":"18s"}]}}"""
        assertFalse(GatewayRateLimitSupport.isZeroLimitQuota(shortRpmBody))
        assertFalse(GatewayRateLimitSupport.isLongQuotaLockout(shortRpmBody))
        assertEquals(18L, GatewayRateLimitSupport.parseGoogleRetryDelaySec(shortRpmBody))

        val delayMs = GatewayRateLimitSupport.computeRetryDelayMs(
            code = 429,
            retryAfterHeader = null,
            rateLimitReasonHeader = null,
            bodyStr = shortRpmBody,
            attemptIndex = 0
        )
        assertEquals(18_600L, delayMs)

        val perDayBody = """{"error":{"code":429,"status":"RESOURCE_EXHAUSTED","details":[{"quotaMetric":"generate_requests_per_model_per_day","retryDelay":"3600s"}]}}"""
        assertTrue(GatewayRateLimitSupport.isLongQuotaLockout(perDayBody))
    }

    @Test
    fun geminiKeyPoolTrackerQuarantinesZeroLimitPersistsAndReportsHealth() {
        val tmpDir = createTempDirectory("gemini_pool_test").toFile()
        try {
            GeminiKeyPoolTracker.reset()
            val cacheFile = File(tmpDir, "quota_cache.txt")
            GeminiKeyPoolTracker.attachQuotaCacheFile(cacheFile)

            val key = "AIzaPoolKeyA"
            GeminiKeyPoolTracker.markModelKeyFailure(
                key = key,
                model = "gemini-2.5-pro-preview-tts",
                httpCode = 429,
                responseBody = """{"error":{"message":"Quota exceeded for quota metric 'free_tier_requests', limit: 0"}}"""
            )
            GeminiKeyPoolTracker.markModelKeyFailure(
                key = key,
                model = "gemini-3.8-flash-tts",
                httpCode = 429,
                responseBody = """{"error":{"status":"RESOURCE_EXHAUSTED","details":[{"retryDelay":"14s"}]}}"""
            )

            val health = GeminiKeyPoolTracker.inspectPoolHealth(
                keys = listOf(key),
                models = listOf("gemini-3.8-flash-lite-tts", "gemini-3.8-flash-tts", "gemini-2.5-pro-preview-tts")
            )
            assertEquals(1, health.keys.size)
            assertEquals(1, health.keys.first().readyModels)
            val states = health.keys.first().modelStates.associateBy { it.model }
            assertEquals(GeminiModelQuotaState.QuotaHealth.READY, states["gemini-3.8-flash-lite-tts"]?.status)
            assertEquals(GeminiModelQuotaState.QuotaHealth.SHORT_COOLDOWN, states["gemini-3.8-flash-tts"]?.status)
            assertEquals(GeminiModelQuotaState.QuotaHealth.ZERO_LIMIT, states["gemini-2.5-pro-preview-tts"]?.status)

            // Cache file written cleanly & reloads across attach calls
            assertTrue(cacheFile.exists() && cacheFile.length() > 10)
            GeminiKeyPoolTracker.attachQuotaCacheFile(cacheFile)
            val reloaded = GeminiKeyPoolTracker.inspectPoolHealth(listOf(key), listOf("gemini-2.5-pro-preview-tts"))
            assertEquals(GeminiModelQuotaState.QuotaHealth.ZERO_LIMIT, reloaded.keys.first().modelStates.first().status)

            GeminiKeyPoolTracker.setDiscoveredModels(listOf("gemini-3.8-flash-lite-tts", "gemini-3.8-flash-tts"))
            val built = GeminiAudioTtsService.buildModelCandidates("gemini-3.8-flash-tts", GeminiKeyPoolTracker.getDiscoveredModels())
            assertEquals("gemini-3.8-flash-tts", built.first())
            assertTrue("gemini-3.8-flash-lite-tts" in built)
        } finally {
            GeminiKeyPoolTracker.reset()
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun apiChannelResolverBuildsListModelsRequestViaGatewayRelay() {
        val settings = AppSettings(
            aiApiKey = "dd_user_key",
            geminiTtsApiKeys = listOf("AIzaTestPersonalKey"),
            geminiTtsUseGatewayRelay = true
        )
        val req = ApiChannelResolver.resolveGeminiListModelsRequest(settings, "AIzaTestPersonalKey")
        assertTrue(req.usesGatewayRelay)
        assertTrue(req.url.endsWith("/v1/relay/gemini/v1beta/models?pageSize=100"))
        assertEquals("Bearer dd_user_key", req.headers["Authorization"])
        assertEquals("AIzaTestPersonalKey", req.headers["X-Upstream-Goog-Api-Key"])
    }

    @Test
    fun wavUtilsAudioCacheSignatureDetectsHitsAndInvalidatesCleanly() {
        val tmpDir = createTempDirectory("wav_cache_test").toFile()
        try {
            val wav = File(tmpDir, "scene1.wav")
            val pcm = ShortArray(2048) { ((sin(it * 0.05) * 12000.0)).roundToInt().toShort() }
            WavUtils.writeWav(wav, pcm, sampleRate = 44100, channels = 1)

            val k1 = WavUtils.computeAudioCacheKey("سلام دنیا", "GEMINI_AUDIO_TTS", "Despina", "EXCITED")
            val k2 = WavUtils.computeAudioCacheKey("سلام دنیای جدید", "GEMINI_AUDIO_TTS", "Despina", "EXCITED")
            assertNotEquals(k1, k2)

            WavUtils.writeAudioCacheTag(wav, k1)
            assertTrue(WavUtils.isAudioCacheHit(wav, k1))
            assertFalse(WavUtils.isAudioCacheHit(wav, k2))

            WavUtils.clearAudioCacheTag(wav)
            assertFalse(WavUtils.isAudioCacheHit(wav, k1))
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun parametricMusicEngineLoadsAndLoopsExtractedRealWav() {
        val tmpDir = createTempDirectory("real_music_loop").toFile()
        try {
            val srcWav = File(tmpDir, "extracted.wav")
            // 1 second of distinctive 880 Hz pure sine wave
            val oneSec = ShortArray(44100) { i ->
                (sin(2.0 * PI * 880.0 * (i / 44100.0)) * 22000.0).roundToInt().toShort()
            }
            WavUtils.writeWav(srcWav, oneSec, sampleRate = 44100, channels = 1)

            val recipe = CustomMusicRecipe(
                titleFa = "موسیقی کپی‌شده از ویدئو",
                wavFilePath = srcWav.absolutePath,
                isCopiedFromVideo = true
            )
            val rendered = ParametricMusicEngine.generateStereo44100(recipe, durationSec = 2.5f)
            assertEquals((44100 * 2.5f).roundToInt() * 2, rendered.size)

            // Verify middle of second loop (~1.5s = sample index 66150) contains strong signal from extracted WAV
            val midIdx = (1.5f * 44100).roundToInt() * 2
            var maxAmp = 0
            for (k in 0 until 200) {
                val amp = kotlin.math.abs(rendered[midIdx + k].toInt())
                if (amp > maxAmp) maxAmp = amp
            }
            assertTrue("Expected looped real WAV amplitude > 10000, got $maxAmp", maxAmp > 10000)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun shotCountsAndDeepMotionProfileSerializeAndResolveProperly() {
        val studioDefault = StudioProject(name = "پروژه تبلیغ", targetDurationSec = 48, targetShotCount = 0)
        assertEquals(6, studioDefault.resolvedShotCount())
        val studioExplicit = studioDefault.copy(targetShotCount = 9, targetDurationSec = 72)
        assertEquals(9, studioExplicit.resolvedShotCount())

        val profile = SkillMotionProfile(
            easingStyle = MotionEasingStyle.SPRING_POP,
            entranceDirection = MotionEntranceDirection.RIGHT_SLIDE,
            shapeMotif = MotionShapeMotif.HEXAGON_TECH,
            kineticTempo = 1.25f,
            cornerRadiusPx = 18f,
            identityDescriptionFa = "شخصیت مدرس تکنولوژی با پالت آبی",
            visualElementsFa = "شش‌ضلعی‌های تکنولوژی و تایپوگرافی پرکنتراست",
            presentationLogicFa = "قلاب سریع -> آمار -> جمع‌بندی",
            animationNotesFa = "ورود فنری از راست"
        )
        val skill = LearnedVideoSkill(
            nameFa = "مهارت عمیق آزمایشی",
            themeSpec = CustomThemeSpec(titleFa = "تم مهارت", motionProfile = profile),
            templateBlueprint = SkillTemplateBlueprint(nameFa = "قالب مهارت", motionProfile = profile),
            musicRecipe = CustomMusicRecipe(titleFa = "آهنگ کپی", isCopiedFromVideo = true)
        )
        val serializer = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val decoded = serializer.decodeFromString<LearnedVideoSkill>(serializer.encodeToString(skill))
        assertEquals(MotionEasingStyle.SPRING_POP, decoded.themeSpec.motionProfile?.easingStyle)
        assertEquals(MotionShapeMotif.HEXAGON_TECH, decoded.templateBlueprint.motionProfile?.shapeMotif)
        assertTrue(decoded.musicRecipe?.isCopiedFromVideo == true)

        val motionProj = MotionProject(customTheme = decoded.themeSpec)
        assertNotNull(motionProj.resolvedMotionProfile())
        assertEquals(MotionEntranceDirection.RIGHT_SLIDE, motionProj.resolvedMotionProfile()?.entranceDirection)
    }

    @Test
    fun agentStandardPromptEnhancerAndSessionConfirmationWorkOffline() = runBlocking {
        val orch = AgentOrchestrator(AiProviderService(), GeminiTtsService())
        val promptRes = orch.enhanceToStandardVideoPrompt(
            rawPrompt = "معرفی ابزار حسابداری ابری برای کسب‌وکارهای کوچک با لحن دوستانه",
            outputKind = AgentOutputKind.MOTION_GRAPHICS,
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            requestedShotCount = 4,
            settings = AppSettings(aiApiKey = "")
        )
        assertTrue(promptRes.isSuccess)
        val stdText = promptRes.getOrThrow()
        assertTrue(stdText.contains("موضوع و هدف ویدئو"))
        assertTrue(stdText.contains("موسیقی پس‌زمینه"))
        assertTrue(stdText.contains("شخصیت و لحن صحبت راوی"))
        assertTrue(stdText.contains("سکانس 4"))

        val sess = AgentSession(
            title = "پرامپت جدید",
            userPrompt = "خام",
            standardizedPrompt = stdText,
            requestedShotCount = 4
        )
        assertEquals(4, sess.requestedShotCount)
        assertTrue(sess.standardizedPrompt.contains("حسابداری ابری"))
    }
}
