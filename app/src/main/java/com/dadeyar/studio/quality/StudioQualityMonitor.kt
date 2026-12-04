package com.dadeyar.studio.quality

import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.dadeyar.studio.BuildConfig
import com.dadeyar.studio.data.StudioStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

data class DigestSendOutcome(
    val sentSilentlyViaSmtp: Boolean,
    val messageFa: String,
    val fallbackEmailIntent: Intent? = null
)

object StudioQualityMonitor {

    private const val DIGEST_WORK_NAME = "dadeyar_quality_email_digest"

    @Volatile
    private var appCtx: Context? = null

    @Volatile
    private var deviceIdCached: String = ""

    @Volatile
    private var initialized: Boolean = false

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun init(context: Context, deviceId: String) {
        appCtx = context.applicationContext
        deviceIdCached = deviceId
        if (!initialized) {
            initialized = true
            installCrashHandler()
        }
        scheduleNextEmailDigest(context.applicationContext)
        flushUnsentBaleAsync(context.applicationContext)
    }

    fun scheduleNextEmailDigest(context: Context) {
        val delayMs = BaleAndEmailReporter.computeNextDigestDelayMs(System.currentTimeMillis())
        val req = OneTimeWorkRequestBuilder<QualityEmailDigestWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        runCatching {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                DIGEST_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }

    fun reportError(
        category: QualityReportCategory,
        component: String,
        title: String,
        throwable: Throwable? = null,
        causeSummary: String? = null,
        severity: QualitySeverity = QualitySeverity.ERROR,
        contextOverride: Context? = null
    ) {
        val ctx = (contextOverride ?: appCtx)?.applicationContext ?: return
        val now = System.currentTimeMillis()
        val rawCause = causeSummary?.takeIf { it.isNotBlank() }
            ?: throwable?.localizedMessage
            ?: throwable?.javaClass?.simpleName
            ?: title
        val stack = throwable?.stackTraceToString()?.take(1800).orEmpty()

        val entry = QualityLogEntry(
            timestampEpochMs = now,
            tehranTimeLabel = BaleAndEmailReporter.formatTehranTimestamp(now),
            category = category,
            severity = severity,
            component = component,
            title = BaleAndEmailReporter.sanitizeSensitiveText(title),
            causeSummary = BaleAndEmailReporter.sanitizeSensitiveText(rawCause),
            technicalDetails = BaleAndEmailReporter.sanitizeSensitiveText(stack),
            deviceId = deviceIdCached,
            appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
        )

        QualityTelemetryStorage(ctx).appendLog(entry)
        dispatchSingleToBaleAsync(ctx, entry)
    }

    fun submitUserFeedback(
        context: Context,
        component: String,
        title: String,
        description: String,
        severity: QualitySeverity = QualitySeverity.INFO
    ) {
        val ctx = context.applicationContext
        val now = System.currentTimeMillis()
        val entry = QualityLogEntry(
            timestampEpochMs = now,
            tehranTimeLabel = BaleAndEmailReporter.formatTehranTimestamp(now),
            category = QualityReportCategory.USER_FEEDBACK,
            severity = severity,
            component = component.ifBlank { "گزارش مستقیم کاربر" },
            title = BaleAndEmailReporter.sanitizeSensitiveText(title),
            causeSummary = BaleAndEmailReporter.sanitizeSensitiveText(description),
            technicalDetails = "",
            deviceId = deviceIdCached,
            appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
        )
        QualityTelemetryStorage(ctx).appendLog(entry)
        dispatchSingleToBaleAsync(ctx, entry)
    }

    suspend fun sendTestBaleReport(context: Context): Result<Unit> {
        val ctx = context.applicationContext
        val settings = StudioStorage(ctx).getSettings()
        val now = System.currentTimeMillis()
        val testEntry = QualityLogEntry(
            timestampEpochMs = now,
            tehranTimeLabel = BaleAndEmailReporter.formatTehranTimestamp(now),
            category = QualityReportCategory.USER_FEEDBACK,
            severity = QualitySeverity.INFO,
            component = "QualityControlTest",
            title = "تست اتصال سیستم کنترل کیفیت",
            causeSummary = "این پیام آزمایشی جهت اطمینان از اتصال لحظه‌ای ربات بله ارسال شد.",
            technicalDetails = "نوبت‌های ایمیل روزانه: ۰۸:۰۰، ۱۴:۰۰ و ۲۰:۰۰ به وقت تهران",
            deviceId = deviceIdCached,
            appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
        )
        val msg = BaleAndEmailReporter.formatSingleBaleMessage(testEntry)
        val res = BaleAndEmailReporter.sendToBale(settings.baleBotToken, settings.baleChatId, msg)
        if (res.isSuccess) {
            QualityTelemetryStorage(ctx).appendLog(testEntry.copy(sentToBale = true))
        }
        return res
    }

    suspend fun sendDigestNow(context: Context, includeAllIfNoPending: Boolean = true): DigestSendOutcome {
        val ctx = context.applicationContext
        val settings = StudioStorage(ctx).getSettings()
        val telemetry = QualityTelemetryStorage(ctx)
        val allLogs = telemetry.getLogs()
        val pending = allLogs.filterNot { it.includedInEmailDigest }
        val targetLogs = if (pending.isNotEmpty()) pending else if (includeAllIfNoPending) allLogs.take(30) else emptyList()

        if (targetLogs.isEmpty()) {
            return DigestSendOutcome(
                sentSilentlyViaSmtp = false,
                messageFa = "گزارشی برای ارسال در ایمیل وجود ندارد."
            )
        }
        if (settings.reportEmail.isBlank()) {
            return DigestSendOutcome(
                sentSilentlyViaSmtp = false,
                messageFa = "آدرس ایمیل مقصد در تنظیمات خالی است."
            )
        }

        val subject = "گزارش کنترل کیفیت استودیو داده‌یار (${targetLogs.size} مورد)"
        val body = BaleAndEmailReporter.formatDailyEmailDigest(
            entries = targetLogs,
            deviceId = deviceIdCached,
            appVersion = BuildConfig.VERSION_NAME,
            windowLabel = "ارسال دستی / فوری توسط کاربر"
        )

        val smtpConfigured = settings.smtpSenderEmail.isNotBlank() && settings.smtpAppPassword.isNotBlank()
        if (smtpConfigured) {
            val smtpRes = BaleAndEmailReporter.sendSmtpEmailIfConfigured(
                senderEmail = settings.smtpSenderEmail,
                appPassword = settings.smtpAppPassword,
                toEmail = settings.reportEmail,
                subject = subject,
                body = body
            )
            if (smtpRes.isSuccess) {
                telemetry.markIncludedInEmailDigest(targetLogs.map { it.id }.toSet())
                return DigestSendOutcome(
                    sentSilentlyViaSmtp = true,
                    messageFa = "گزارش جمع‌بندی (${targetLogs.size} مورد) مستقیماً به ${settings.reportEmail} ایمیل شد ✅"
                )
            }
        }

        telemetry.markIncludedInEmailDigest(targetLogs.map { it.id }.toSet())
        val intent = BaleAndEmailReporter.buildEmailIntent(settings.reportEmail, subject, body)
        return DigestSendOutcome(
            sentSilentlyViaSmtp = false,
            messageFa = "اپلیکیشن ایمیل برای ارسال گزارش به ${settings.reportEmail} باز می‌شود.",
            fallbackEmailIntent = intent
        )
    }

    private fun dispatchSingleToBaleAsync(ctx: Context, entry: QualityLogEntry) {
        scope.launch {
            val settings = StudioStorage(ctx).getSettings()
            if (!settings.baleInstantReportsEnabled) return@launch
            if (settings.baleBotToken.isBlank() || settings.baleChatId.isBlank()) return@launch
            val msg = BaleAndEmailReporter.formatSingleBaleMessage(entry)
            val res = BaleAndEmailReporter.sendToBale(settings.baleBotToken, settings.baleChatId, msg)
            if (res.isSuccess) {
                QualityTelemetryStorage(ctx).markSentToBale(setOf(entry.id))
            }
        }
    }

    private fun flushUnsentBaleAsync(ctx: Context) {
        scope.launch {
            val settings = StudioStorage(ctx).getSettings()
            if (!settings.baleInstantReportsEnabled || settings.baleBotToken.isBlank() || settings.baleChatId.isBlank()) return@launch
            val storage = QualityTelemetryStorage(ctx)
            val unsent = storage.getLogs().filterNot { it.sentToBale }.take(5)
            val sentIds = mutableSetOf<String>()
            for (entry in unsent) {
                val res = BaleAndEmailReporter.sendToBale(
                    settings.baleBotToken,
                    settings.baleChatId,
                    BaleAndEmailReporter.formatSingleBaleMessage(entry)
                )
                if (res.isSuccess) sentIds.add(entry.id)
            }
            if (sentIds.isNotEmpty()) {
                storage.markSentToBale(sentIds)
            }
        }
    }

    private fun installCrashHandler() {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val ctx = appCtx
                if (ctx != null) {
                    val now = System.currentTimeMillis()
                    val entry = QualityLogEntry(
                        timestampEpochMs = now,
                        tehranTimeLabel = BaleAndEmailReporter.formatTehranTimestamp(now),
                        category = QualityReportCategory.APP_CRASH,
                        severity = QualitySeverity.CRITICAL,
                        component = "Thread:${thread.name}",
                        title = "کرش غیرمنتظره در برنامه (${throwable.javaClass.simpleName})",
                        causeSummary = BaleAndEmailReporter.sanitizeSensitiveText(
                            throwable.localizedMessage ?: "خطای بحرانی در رشته ${thread.name}"
                        ),
                        technicalDetails = BaleAndEmailReporter.sanitizeSensitiveText(
                            throwable.stackTraceToString().take(1800)
                        ),
                        deviceId = deviceIdCached,
                        appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        sentToBale = false
                    )
                    QualityTelemetryStorage(ctx).appendLog(entry)
                }
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }
}
