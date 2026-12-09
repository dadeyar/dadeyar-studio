package com.dadeyar.studio

import com.dadeyar.studio.data.AiProviderType
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.ProjectType
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.VideoGenSource
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.security.ActivationOutcome
import com.dadeyar.studio.security.LicenseCrypto
import com.dadeyar.studio.security.LicenseDuration
import com.dadeyar.studio.security.LicenseManager
import com.dadeyar.studio.security.LicenseStateStore
import com.dadeyar.studio.security.LicenseStatus
import com.dadeyar.studio.security.PersistedLicenseState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DadeyarStudioCoreTests {

    private class InMemoryLicenseStore : LicenseStateStore {
        private var current = PersistedLicenseState()
        override fun load(): PersistedLicenseState = current
        override fun save(state: PersistedLicenseState) {
            current = state
        }
    }

    private val baseEpoch = 1_796_375_000L

    @Test
    fun licenseManagerActivatesOneMonthExpiresAfter30DaysAndBlocksReplay() {
        val store = InMemoryLicenseStore()
        val manager = LicenseManager(store) { "XIAOMI-PAD7-TEST-SEED" }
        val devId = manager.getDeviceId()
        assertEquals(LicenseStatus.Unactivated, manager.getLicenseStatus(baseEpoch))

        val code = LicenseCrypto.generateOneTimeCode(devId, LicenseDuration.ONE_MONTH, sequenceNonce = 1, epochSeconds = baseEpoch)
        val outcome = manager.activateWithCode(code, baseEpoch)
        assertTrue(outcome is ActivationOutcome.Success)

        val active = manager.getLicenseStatus(baseEpoch + 10 * 86400L)
        assertTrue(active is LicenseStatus.Active)
        assertEquals(20, (active as LicenseStatus.Active).daysRemaining)

        // Same one-time code must be rejected if replayed
        val replay = manager.activateWithCode(code, baseEpoch + 15L)
        assertTrue(replay is ActivationOutcome.Failure)

        // After 30 days it must expire
        val expired = manager.getLicenseStatus(baseEpoch + 30 * 86400L + 1L)
        assertEquals(LicenseStatus.Expired(LicenseDuration.ONE_MONTH), expired)
    }

    @Test
    fun licenseManagerLifetimeNeverExpiresAndDetectsClockRollback() {
        val store1 = InMemoryLicenseStore()
        val mgrLifetime = LicenseManager(store1) { "SEED-LIFE-001" }
        val lifeCode = LicenseCrypto.generateOneTimeCode(mgrLifetime.getDeviceId(), LicenseDuration.LIFETIME, 2, baseEpoch)
        assertTrue(mgrLifetime.activateWithCode(lifeCode, baseEpoch) is ActivationOutcome.Success)
        val tenYearsLater = mgrLifetime.getLicenseStatus(baseEpoch + 10L * 365L * 86400L)
        assertTrue(tenYearsLater is LicenseStatus.Active)

        val store2 = InMemoryLicenseStore()
        val mgrYear = LicenseManager(store2) { "SEED-YEAR-002" }
        val yearCode = LicenseCrypto.generateOneTimeCode(mgrYear.getDeviceId(), LicenseDuration.ONE_YEAR, 4, baseEpoch)
        assertTrue(mgrYear.activateWithCode(yearCode, baseEpoch) is ActivationOutcome.Success)
        // Advance lastSeen
        assertTrue(mgrYear.getLicenseStatus(baseEpoch + 20 * 86400L) is LicenseStatus.Active)
        // Roll back clock by 10 days -> must flag ClockTampered
        assertEquals(LicenseStatus.ClockTampered, mgrYear.getLicenseStatus(baseEpoch + 10 * 86400L))
    }

    @Test
    fun licenseManagerRejectsWrongDeviceAndTamperedStateSignature() {
        val store = InMemoryLicenseStore()
        val mgrA = LicenseManager(store) { "DEVICE-A" }
        val codeForB = LicenseCrypto.generateOneTimeCode("ZZZZ-9999", LicenseDuration.THREE_MONTHS, 1, baseEpoch)
        assertTrue(mgrA.activateWithCode(codeForB, baseEpoch) is ActivationOutcome.Failure)

        val validCode = LicenseCrypto.generateOneTimeCode(mgrA.getDeviceId(), LicenseDuration.ONE_MONTH, 1, baseEpoch)
        assertTrue(mgrA.activateWithCode(validCode, baseEpoch) is ActivationOutcome.Success)

        // Tamper persisted plan to LIFETIME without valid signature
        store.save(store.load().copy(planCode = LicenseDuration.LIFETIME.code))
        assertEquals(LicenseStatus.Unactivated, mgrA.getLicenseStatus(baseEpoch + 10L))
    }

    @Test
    fun aiProviderServiceBuildsEndpointsAndParsesGeminiAndOpenAiResponses() {
        val geminiUrl = AiProviderService.buildGeminiEndpoint("models/gemini-4-hydrogen", "KEY123", "")
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-4-hydrogen:generateContent?key=KEY123",
            geminiUrl
        )

        val customOpenAiUrl = AiProviderService.buildOpenAiEndpoint("https://proxy.example.com/v1/")
        assertEquals("https://proxy.example.com/v1/chat/completions", customOpenAiUrl)

        val geminiResp = """{"candidates":[{"content":{"parts":[{"text":"OK"}]}}]}"""
        assertEquals("OK", AiProviderService.extractGeminiCandidateText(geminiResp))

        val openAiResp = """{"choices":[{"message":{"content":"سلام"}}]}"""
        assertEquals("سلام", AiProviderService.extractOpenAiMessageText(openAiResp))
    }

    @Test
    fun elevenLabsParsesVoicesAndStudioModelsMigrateLegacyJsonCleanly() {
        val raw = """{"voices":[{"voice_id":"el_v1","name":"صدای روشا","category":"cloned"}]}"""
        val parsed = ElevenLabsService.parseVoicesJson(raw)
        assertEquals(1, parsed.size)
        assertEquals("el_v1", parsed[0].voiceId)
        assertEquals("صدای روشا", parsed[0].name)

        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val settings = AppSettings(
            aiProviderType = AiProviderType.GEMINI,
            aiModelName = "gemini-4-hydrogen",
            defaultAspectRatio = AspectRatio.LANDSCAPE_16_9
        )
        val proj = StudioProject(
            name = "عطر بلو لیدی",
            clientName = "گالری کیان",
            projectType = ProjectType.COMMERCIAL_AD,
            aspectRatio = AspectRatio.LANDSCAPE_16_9
        )
        val decodedSettings = json.decodeFromString<AppSettings>(json.encodeToString(settings))
        val decodedProj = json.decodeFromString<StudioProject>(json.encodeToString(proj))
        assertEquals("gemini-4-hydrogen", decodedSettings.aiModelName)
        assertEquals(AspectRatio.LANDSCAPE_16_9, decodedProj.aspectRatio)

        // Legacy saved settings from HF/Colab era migrate safely to OFFLINE_KEN_BURNS
        val legacySettingsJson = """{"defaultVideoGenSource":"HF_FREE_VIDEO_SPACE","aiApiKey":"sk-keep"}"""
        val migrated = json.decodeFromString<AppSettings>(legacySettingsJson)
        assertEquals(VideoGenSource.OFFLINE_KEN_BURNS, migrated.defaultVideoGenSource)
        assertEquals("sk-keep", migrated.aiApiKey)
    }
}
