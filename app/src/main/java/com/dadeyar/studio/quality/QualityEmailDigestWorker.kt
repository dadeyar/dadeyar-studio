package com.dadeyar.studio.quality

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dadeyar.studio.BuildConfig
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.security.LicenseManager

class QualityEmailDigestWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val storage = StudioStorage(applicationContext)
        val settings = storage.getSettings()
        val telemetry = QualityTelemetryStorage(applicationContext)
        val deviceId = runCatching { LicenseManager(applicationContext).getDeviceId() }.getOrDefault("")

        if (settings.emailDigestEnabled && settings.reportEmail.isNotBlank()) {
            val pending = telemetry.getLogs().filterNot { it.includedInEmailDigest }
            if (pending.isNotEmpty()) {
                val windowLabel = "نوبت جمع‌بندی ${BaleAndEmailReporter.formatTehranTimestamp(System.currentTimeMillis())}"
                val subject = "گزارش تجمیعی کنترل کیفیت استودیو داده‌یار (${pending.size} مورد)"
                val body = BaleAndEmailReporter.formatDailyEmailDigest(
                    entries = pending,
                    deviceId = deviceId,
                    appVersion = BuildConfig.VERSION_NAME,
                    windowLabel = windowLabel
                )
                val smtpReady = settings.smtpSenderEmail.isNotBlank() && settings.smtpAppPassword.isNotBlank()
                val smtpResult = if (smtpReady) {
                    BaleAndEmailReporter.sendSmtpEmailIfConfigured(
                        senderEmail = settings.smtpSenderEmail,
                        appPassword = settings.smtpAppPassword,
                        toEmail = settings.reportEmail,
                        subject = subject,
                        body = body
                    )
                } else {
                    kotlin.Result.failure(IllegalStateException("SMTP تنظیم نشده"))
                }

                if (smtpResult.isSuccess) {
                    telemetry.markIncludedInEmailDigest(pending.map { it.id }.toSet())
                } else {
                    showEmailDigestNotification(
                        email = settings.reportEmail,
                        subject = subject,
                        body = body,
                        count = pending.size
                    )
                }
            }
        }

        StudioQualityMonitor.scheduleNextEmailDigest(applicationContext)
        return Result.success()
    }

    private fun showEmailDigestNotification(
        email: String,
        subject: String,
        body: String,
        count: Int
    ) {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channelId = "dadeyar_quality_digest"
        val channel = NotificationChannel(
            channelId,
            "جمع‌بندی ایمیل کنترل کیفیت",
            NotificationManager.IMPORTANCE_HIGH
        )
        nm.createNotificationChannel(channel)

        val emailIntent = BaleAndEmailReporter.buildEmailIntent(email, subject, body).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pi = PendingIntent.getActivity(
            applicationContext,
            9402,
            emailIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle("گزارش کنترل کیفیت آماده ارسال است ($count مورد)")
            .setContentText("برای ارسال ایمیل جمع‌بندی به $email لمس کنید (نوبت ۸ / ۱۴ / ۲۰)")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        nm.notify(9402, notif)
    }
}
