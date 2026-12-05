package com.dadeyar.studio.motion.network

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.dadeyar.studio.network.GatewayRelayConfig
import com.dadeyar.studio.quality.QualityReportCategory
import com.dadeyar.studio.quality.StudioQualityMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

class InstagramPublisher {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun publishReelViaGraphApi(
        igUserId: String,
        accessToken: String,
        mp4File: File,
        caption: String,
        customUploadUrl: String = "",
        relayConfig: GatewayRelayConfig? = null,
        onStep: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanUser = igUserId.trim()
        val cleanToken = accessToken.trim()
        if (cleanUser.isBlank() || cleanToken.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("شناسه کاربری یا Access Token اینستاگرام در تنظیمات وارد نشده است.")
            )
        }
        if (!mp4File.exists()) {
            return@withContext Result.failure(IllegalArgumentException("فایل ویدئو برای ارسال یافت نشد."))
        }

        try {
            onStep("آپلود موقت ویدئو برای دریافت لینک عمومی...")
            val publicVideoUrl = uploadMp4ForPublicUrl(mp4File, customUploadUrl.trim(), relayConfig)

            onStep("ایجاد کانتینر ریلز در Instagram Graph API...")
            val createBody = FormBody.Builder()
                .add("media_type", "REELS")
                .add("video_url", publicVideoUrl)
                .add("caption", caption)
                .add("share_to_feed", "true")
                .add("access_token", cleanToken)
                .build()

            val createUrl = relayConfig?.metaGraphUrl("$cleanUser/media")
                ?: "https://graph.facebook.com/v21.0/$cleanUser/media"
            val createReqBuilder = Request.Builder()
                .url(createUrl)
                .post(createBody)
            relayConfig?.applyAuthIfNeeded(createReqBuilder, createUrl)

            val creationId = client.newCall(createReqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw RuntimeException("خطای Graph API در ایجاد پست (${resp.code}): ${body.take(180)}")
                }
                json.parseToJsonElement(body).jsonObject["id"]?.jsonPrimitive?.content
                    ?: throw IllegalStateException("شناسه کانتینر اینستاگرام دریافت نشد.")
            }

            onStep("پردازش ویدئو در سرورهای اینستاگرام...")
            var finished = false
            for (attempt in 1..24) {
                delay(5000L)
                val statusUrl = relayConfig?.metaGraphUrl("$creationId?fields=status_code,status&access_token=$cleanToken")
                    ?: "https://graph.facebook.com/v21.0/$creationId?fields=status_code,status&access_token=$cleanToken"
                val statusReqBuilder = Request.Builder().url(statusUrl).get()
                relayConfig?.applyAuthIfNeeded(statusReqBuilder, statusUrl)
                val statusCode = client.newCall(statusReqBuilder.build()).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw RuntimeException("خطای بررسی وضعیت آپلود (${resp.code})")
                    }
                    json.parseToJsonElement(body).jsonObject["status_code"]?.jsonPrimitive?.content ?: ""
                }
                if (statusCode.equals("FINISHED", ignoreCase = true)) {
                    finished = true
                    break
                } else if (statusCode.equals("ERROR", ignoreCase = true) || statusCode.equals("EXPIRED", ignoreCase = true)) {
                    throw RuntimeException("اینستاگرام ویدئو را رد کرد ($statusCode).")
                }
            }
            if (!finished) {
                throw RuntimeException("زمان پردازش ویدئو در سرور اینستاگرام طولانی شد.")
            }

            onStep("انتشار نهایی ریلز روی پیج...")
            val pubBody = FormBody.Builder()
                .add("creation_id", creationId)
                .add("access_token", cleanToken)
                .build()
            val pubUrl = relayConfig?.metaGraphUrl("$cleanUser/media_publish")
                ?: "https://graph.facebook.com/v21.0/$cleanUser/media_publish"
            val pubReqBuilder = Request.Builder()
                .url(pubUrl)
                .post(pubBody)
            relayConfig?.applyAuthIfNeeded(pubReqBuilder, pubUrl)

            val mediaId = client.newCall(pubReqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw RuntimeException("خطای انتشار نهایی (${resp.code}): ${body.take(180)}")
                }
                json.parseToJsonElement(body).jsonObject["id"]?.jsonPrimitive?.content ?: creationId
            }
            Result.success(mediaId)
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                StudioQualityMonitor.reportError(
                    category = QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "InstagramPublisher",
                    title = "خطای انتشار خودکار اینستاگرام",
                    throwable = e
                )
            }
            val vpnHint = if (relayConfig?.isActive != true) {
                " (در ایران بدون VPN، گزینه «رله بدون فیلترشکن» را در بخش تنظیمات فعال کنید)"
            } else {
                ""
            }
            Result.failure(RuntimeException("${e.localizedMessage ?: "خطا در ارسال خودکار به اینستاگرام"}$vpnHint", e))
        }
    }

    private fun uploadMp4ForPublicUrl(
        mp4File: File,
        customEndpoint: String,
        relayConfig: GatewayRelayConfig?
    ): String {
        val uploadUrl = relayConfig?.mediaUploadUrl(customEndpoint)
            ?: customEndpoint.ifBlank { "https://tmpfiles.org/api/v1/upload" }
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", mp4File.name, mp4File.asRequestBody("video/mp4".toMediaType()))
            .build()
        val reqBuilder = Request.Builder().url(uploadUrl).post(body)
        relayConfig?.applyAuthIfNeeded(reqBuilder, uploadUrl)
        client.newCall(reqBuilder.build()).execute().use { resp ->
            val respStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw RuntimeException("آپلود فایل روی سرور واسط ناموفق بود (${resp.code})")
            }
            val obj = json.parseToJsonElement(respStr).jsonObject
            val rawUrl = obj["url"]?.jsonPrimitive?.content
                ?: obj["data"]?.jsonObject?.get("url")?.jsonPrimitive?.content
                ?: throw IllegalStateException("لینک مستقیم فایل ویدئو در پاسخ آپلود پیدا نشد.")

            return if (rawUrl.contains("tmpfiles.org/") && !rawUrl.contains("tmpfiles.org/dl/")) {
                rawUrl.replace("tmpfiles.org/", "tmpfiles.org/dl/").replace("http://", "https://")
            } else {
                rawUrl
            }
        }
    }

    companion object {
        fun buildDirectInstagramShareIntent(context: Context, mp4File: File, caption: String): Intent {
            if (caption.isNotBlank()) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Instagram Caption", caption))
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", mp4File)
            val igIntent = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                setPackage("com.instagram.android")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val pm = context.packageManager
            return if (igIntent.resolveActivity(pm) != null) {
                igIntent
            } else {
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "video/mp4"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, caption)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                    "ارسال ویدئو به اینستاگرام"
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            }
        }
    }
}
