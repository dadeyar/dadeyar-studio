package com.dadeyar.studio.quality

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class QualityReportCategory(val labelFa: String, val badgeEmoji: String) {
    APP_CRASH("خطای بحرانی / کرش اپلیکیشن", "🔴"),
    SERVICE_UNAVAILABLE("عدم دسترسی به سرویس خارجی", "🟠"),
    MEDIA_RENDER("خطای رندر صدا / ویدئو / تصویر", "🟣"),
    SETTINGS_OR_API("خطای تنظیمات یا کلید API", "🟡"),
    USER_FEEDBACK("گزارش و بازخورد کاربر", "🔵")
}

@Serializable
enum class QualitySeverity(val labelFa: String) {
    CRITICAL("بحرانی"),
    ERROR("خطا"),
    WARNING("هشدار"),
    INFO("اطلاعاتی")
}

@Serializable
data class QualityLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val tehranTimeLabel: String = "",
    val category: QualityReportCategory,
    val severity: QualitySeverity = QualitySeverity.ERROR,
    val component: String,
    val title: String,
    val causeSummary: String,
    val technicalDetails: String = "",
    val deviceId: String = "",
    val appVersion: String = "",
    val sentToBale: Boolean = false,
    val includedInEmailDigest: Boolean = false
)
