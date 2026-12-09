package com.dadeyar.studio

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.CharacterOutfitPresets
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.ui.screens.tools.StudioAboutInfo
import com.dadeyar.studio.quality.BaleAndEmailReporter
import com.dadeyar.studio.quality.QualityLogEntry
import com.dadeyar.studio.quality.QualityReportCategory
import com.dadeyar.studio.quality.QualitySeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class QualityAndCharacterUpgradeTests {

    @Test
    fun characterOutfitResolverUsesDefaultAndOverrideCorrectly() {
        assertEquals(8, CharacterOutfitPresets.ALL.size)

        val charPreset = CharacterPreset(
            name = "سارا استودیو",
            flowPromptEn = "28-year-old Iranian female host with warm smile",
            lockedVisualDnaEn = "Locked oval face, warm olive skin tone, dark arched eyebrows, light brown eyes",
            defaultOutfitFa = "کت رسمی اداری",
            defaultOutfitEn = "tailored navy blazer and crisp white shirt"
        )

        val defaultResolved = CharacterOutfitPresets.resolveCharacterPromptWithOutfit(
            character = charPreset,
            overrideOutfitEn = "",
            overrideOutfitFa = ""
        )
        assertTrue(defaultResolved.contains("Locked oval face"))
        assertTrue(defaultResolved.contains("tailored navy blazer"))

        val overridden = CharacterOutfitPresets.resolveCharacterPromptWithOutfit(
            character = charPreset,
            overrideOutfitEn = "white clinical coat over beige turtleneck",
            overrideOutfitFa = "روپوش سفید پزشکی"
        )
        assertTrue(overridden.contains("Locked oval face"))
        assertTrue(overridden.contains("white clinical coat over beige turtleneck"))
        assertFalse(overridden.contains("tailored navy blazer"))
    }

    @Test
    fun sanitizeSensitiveTextRedactsBotTokensApiKeysAndPasswords() {
        val dirty = """
            Failed POST https://tapi.bale.ai/bot459556406:PGFnfRkTXT7W6lw8jzje3ZFXnTojJYIyFxM/sendMessage
            key=AIzaSyDummyGoogleSecretKey1234567890
            Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.payload.sig
            openai=sk-proj-secret1234567890123456
            hf=hf_AbCdEfGhIjKlMnOpQrStUv
            appPassword=abcd efgh
        """.trimIndent()

        val clean = BaleAndEmailReporter.sanitizeSensitiveText(dirty)
        assertFalse(clean.contains("PGFnfRkTXT"))
        assertFalse(clean.contains("AIzaSyDummy"))
        assertFalse(clean.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertFalse(clean.contains("sk-proj-secret"))
        assertFalse(clean.contains("hf_AbCdEfGhIjKlMnOpQrStUv"))
        assertFalse(clean.contains("abcd"))
        assertTrue(clean.contains("REDACTED"))
    }

    @Test
    fun baleMessageAndEmailDigestAreStructuredAndCategorized() {
        val crash = QualityLogEntry(
            timestampEpochMs = 1_796_360_000_000L,
            category = QualityReportCategory.APP_CRASH,
            severity = QualitySeverity.CRITICAL,
            component = "Thread:main",
            title = "کرش آزمایشی",
            causeSummary = "NullPointerException at renderer",
            technicalDetails = "token=sk-secret-key-999999999999999",
            deviceId = "DEV-01",
            appVersion = "1.1.0"
        )
        val serviceErr = QualityLogEntry(
            timestampEpochMs = 1_796_360_100_000L,
            category = QualityReportCategory.SERVICE_UNAVAILABLE,
            severity = QualitySeverity.ERROR,
            component = "ElevenLabsService",
            title = "سرویس کلون صدا در دسترس نیست",
            causeSummary = "HTTP 503",
            deviceId = "DEV-01",
            appVersion = "1.1.0"
        )
        val userFeedback = QualityLogEntry(
            timestampEpochMs = 1_796_360_200_000L,
            category = QualityReportCategory.USER_FEEDBACK,
            severity = QualitySeverity.INFO,
            component = "VoiceClone",
            title = "پیشنهاد کاربر",
            causeSummary = "عالی کار می‌کند",
            deviceId = "DEV-01",
            appVersion = "1.1.0"
        )

        val baleText = BaleAndEmailReporter.formatSingleBaleMessage(crash)
        assertTrue(baleText.contains(QualityReportCategory.APP_CRASH.labelFa))
        assertTrue(baleText.contains("Thread:main"))
        assertTrue(baleText.contains("تهران"))
        assertFalse(baleText.contains("sk-secret-key-999999999999999"))

        val digest = BaleAndEmailReporter.formatDailyEmailDigest(
            entries = listOf(crash, serviceErr, userFeedback),
            deviceId = "DEV-01",
            appVersion = "1.1.0",
            windowLabel = "نوبت ۱۴:۰۰"
        )
        assertTrue(digest.contains("تعداد کل رویدادهای ثبت‌شده: 3"))
        assertTrue(digest.contains("${QualityReportCategory.APP_CRASH.labelFa}: 1 مورد"))
        assertTrue(digest.contains("${QualityReportCategory.SERVICE_UNAVAILABLE.labelFa}: 1 مورد"))
        assertTrue(digest.contains("${QualityReportCategory.USER_FEEDBACK.labelFa}: 1 مورد"))
        assertTrue(digest.contains("سرویس کلون صدا در دسترس نیست"))
    }

    @Test
    fun computeNextDigestDelayMsHitsTehran8_14_20Boundaries() {
        fun tehranEpoch(hour: Int, minute: Int): Long {
            return Calendar.getInstance(BaleAndEmailReporter.TEHRAN_TIME_ZONE).apply {
                set(2026, Calendar.DECEMBER, 4, hour, minute, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        // 06:00 -> 08:00 (+2 hours)
        assertEquals(
            TimeUnit.HOURS.toMillis(2),
            BaleAndEmailReporter.computeNextDigestDelayMs(tehranEpoch(6, 0))
        )

        // 10:30 -> 14:00 (+3.5 hours)
        assertEquals(
            TimeUnit.MINUTES.toMillis(210),
            BaleAndEmailReporter.computeNextDigestDelayMs(tehranEpoch(10, 30))
        )

        // 16:15 -> 20:00 (+3h45m)
        assertEquals(
            TimeUnit.MINUTES.toMillis(225),
            BaleAndEmailReporter.computeNextDigestDelayMs(tehranEpoch(16, 15))
        )

        // 21:00 -> next day 08:00 (+11 hours)
        assertEquals(
            TimeUnit.HOURS.toMillis(11),
            BaleAndEmailReporter.computeNextDigestDelayMs(tehranEpoch(21, 0))
        )
    }

    @Test
    fun aboutInfoAndDefaultReportEmailMatchSpecification() {
        assertEquals("ehanalvandi1984@gmail.com", StudioAboutInfo.SUPPORT_EMAIL)
        assertEquals("ehanalvandi1984@gmail.com", AppSettings().reportEmail)
        assertEquals("راهکار های داده یار", StudioAboutInfo.BRAND_NAME_FA)
        assertEquals("راهکار های نوین داده یار", StudioAboutInfo.COMPANY_NAME_FA)
        assertEquals("راهکار های داده یار", AppSettings().defaultBrandName)
        assertEquals("www.dadeyarsolutions.ir", AppSettings().defaultBrandHandle)
        assertEquals("احسان الوندی", StudioAboutInfo.AUTHOR_NAME_FA)
        assertEquals("@ehsanalvandi", StudioAboutInfo.TELEGRAM_HANDLE)
        assertEquals("https://t.me/ehsanalvandi", StudioAboutInfo.TELEGRAM_URL)
        assertEquals("www.dadeyarsolutions.ir", StudioAboutInfo.WEBSITE_DISPLAY)
        assertEquals("https://www.dadeyarsolutions.ir", StudioAboutInfo.WEBSITE_URL)
    }
}
