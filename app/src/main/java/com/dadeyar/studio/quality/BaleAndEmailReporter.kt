package com.dadeyar.studio.quality

import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Base64
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

object BaleAndEmailReporter {

    val TEHRAN_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Tehran")
    val DIGEST_TEHRAN_HOURS: List<Int> = listOf(8, 14, 20)

    private val jsonParser = Json { ignoreUnknownKeys = true }
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val botTokenRegex = Regex("""bot\d+:[A-Za-z0-9_-]{10,}""")
    private val googleKeyRegex = Regex("""AIza[0-9A-Za-z_-]{20,}""")
    private val bearerRegex = Regex("""Bearer\s+[A-Za-z0-9._-]+""", RegexOption.IGNORE_CASE)
    private val openAiKeyRegex = Regex("""sk-[A-Za-z0-9_-]{16,}""")
    private val hfTokenRegex = Regex("""hf_[A-Za-z0-9]{12,}""")
    private val passwordAssignRegex = Regex("""(password|appPassword|secret|token)\s*[:=]\s*\S+""", RegexOption.IGNORE_CASE)

    fun sanitizeSensitiveText(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(botTokenRegex, "bot[REDACTED]")
            .replace(googleKeyRegex, "[GOOGLE_API_KEY_REDACTED]")
            .replace(bearerRegex, "Bearer [REDACTED]")
            .replace(openAiKeyRegex, "[API_KEY_REDACTED]")
            .replace(hfTokenRegex, "[HF_TOKEN_REDACTED]")
            .replace(passwordAssignRegex) { m -> "${m.groupValues[1]}=[REDACTED]" }
    }

    fun formatTehranTimestamp(epochMs: Long): String {
        val cal = Calendar.getInstance(TEHRAN_TIME_ZONE).apply { timeInMillis = epochMs }
        val gy = cal.get(Calendar.YEAR)
        val gm = cal.get(Calendar.MONTH) + 1
        val gd = cal.get(Calendar.DAY_OF_MONTH)
        val (jy, jm, jd) = gregorianToJalali(gy, gm, gd)
        val hh = cal.get(Calendar.HOUR_OF_DAY)
        val mm = cal.get(Calendar.MINUTE)
        val ss = cal.get(Calendar.SECOND)
        return String.format(
            Locale.US,
            "%04d/%02d/%02d - %02d:%02d:%02d (تهران)",
            jy, jm, jd, hh, mm, ss
        )
    }

    fun computeNextDigestDelayMs(
        nowEpochMs: Long,
        tehranHours: List<Int> = DIGEST_TEHRAN_HOURS
    ): Long {
        val sortedHours = tehranHours.filter { it in 0..23 }.distinct().sorted()
        if (sortedHours.isEmpty()) return TimeUnit.HOURS.toMillis(6)

        val minFutureMs = nowEpochMs + 1_000L
        for (dayOffset in 0..1) {
            for (hour in sortedHours) {
                val cal = Calendar.getInstance(TEHRAN_TIME_ZONE).apply {
                    timeInMillis = nowEpochMs
                    add(Calendar.DAY_OF_YEAR, dayOffset)
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (cal.timeInMillis > minFutureMs) {
                    return cal.timeInMillis - nowEpochMs
                }
            }
        }
        return TimeUnit.HOURS.toMillis(8)
    }

    fun formatNextDigestTimeFa(nowEpochMs: Long): String {
        val nextEpochMs = nowEpochMs + computeNextDigestDelayMs(nowEpochMs)
        val nowCal = Calendar.getInstance(TEHRAN_TIME_ZONE).apply { timeInMillis = nowEpochMs }
        val nextCal = Calendar.getInstance(TEHRAN_TIME_ZONE).apply { timeInMillis = nextEpochMs }
        val sameDay = nowCal.get(Calendar.YEAR) == nextCal.get(Calendar.YEAR) &&
            nowCal.get(Calendar.DAY_OF_YEAR) == nextCal.get(Calendar.DAY_OF_YEAR)
        val dayWord = if (sameDay) "امروز" else "فردا"
        val hour = nextCal.get(Calendar.HOUR_OF_DAY)
        return "$dayWord ساعت ${String.format(Locale.US, "%02d:00", hour)} (به‌وقت تهران)"
    }

    fun formatSingleBaleMessage(entry: QualityLogEntry): String {
        val sanitizedTitle = sanitizeSensitiveText(entry.title)
        val sanitizedCause = sanitizeSensitiveText(entry.causeSummary)
        val sanitizedDetails = sanitizeSensitiveText(entry.technicalDetails).take(1400)
        val timeText = entry.tehranTimeLabel.ifBlank { formatTehranTimestamp(entry.timestampEpochMs) }

        return buildString {
            appendLine("${entry.category.badgeEmoji} گزارش کنترل کیفیت — استودیو داده‌یار")
            appendLine("━━━━━━━━━━━━━━━━━━")
            appendLine("📌 دسته: ${entry.category.labelFa}")
            appendLine("⚠️ شدت: ${entry.severity.labelFa}")
            appendLine("🕒 زمان: $timeText")
            if (entry.appVersion.isNotBlank()) appendLine("📦 نسخه: ${entry.appVersion}")
            if (entry.deviceId.isNotBlank()) appendLine("📱 شناسه دستگاه: ${entry.deviceId}")
            appendLine("🧩 بخش: ${entry.component}")
            appendLine("📝 عنوان: $sanitizedTitle")
            appendLine("🔍 علت: $sanitizedCause")
            if (sanitizedDetails.isNotBlank()) {
                appendLine()
                appendLine("📋 جزئیات فنی:")
                appendLine(sanitizedDetails)
            }
        }.trim().take(3600)
    }

    fun formatDailyEmailDigest(
        entries: List<QualityLogEntry>,
        deviceId: String,
        appVersion: String,
        windowLabel: String
    ): String {
        val grouped = entries.groupBy { it.category }
        return buildString {
            appendLine("گزارش تجمیعی کنترل کیفیت — اپلیکیشن استودیو داده‌یار")
            appendLine("====================================================")
            appendLine("بازه گزارش: $windowLabel")
            appendLine("زمان تولید ایمیل: ${formatTehranTimestamp(System.currentTimeMillis())}")
            if (appVersion.isNotBlank()) appendLine("نسخه اپلیکیشن: $appVersion")
            if (deviceId.isNotBlank()) appendLine("شناسه دستگاه: $deviceId")
            appendLine("تعداد کل رویدادهای ثبت‌شده: ${entries.size}")
            appendLine()
            appendLine("خلاصه بر اساس دسته‌بندی:")
            QualityReportCategory.entries.forEach { cat ->
                val count = grouped[cat]?.size ?: 0
                appendLine("  • ${cat.badgeEmoji} ${cat.labelFa}: $count مورد")
            }
            appendLine()
            appendLine("----------------------------------------------------")
            QualityReportCategory.entries.forEach { cat ->
                val catItems = grouped[cat].orEmpty()
                if (catItems.isNotEmpty()) {
                    appendLine()
                    appendLine("### ${cat.badgeEmoji} ${cat.labelFa} (${catItems.size})")
                    catItems.forEachIndexed { idx, item ->
                        val ts = item.tehranTimeLabel.ifBlank { formatTehranTimestamp(item.timestampEpochMs) }
                        appendLine("${idx + 1}. [${item.severity.labelFa}] $ts | ${item.component}")
                        appendLine("   عنوان: ${sanitizeSensitiveText(item.title)}")
                        appendLine("   علت: ${sanitizeSensitiveText(item.causeSummary)}")
                        val det = sanitizeSensitiveText(item.technicalDetails).take(600)
                        if (det.isNotBlank()) {
                            appendLine("   جزئیات: ${det.replace("\n", " | ")}")
                        }
                    }
                }
            }
        }.trim()
    }

    suspend fun sendToBale(
        botToken: String,
        chatId: String,
        text: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanToken = botToken.trim()
            val cleanChat = chatId.trim()
            require(cleanToken.isNotBlank()) { "توکن ربات بله خالی است." }
            require(cleanChat.isNotBlank()) { "چت‌آیدی مقصد بله خالی است." }

            val payload = JSONObject().apply {
                put("chat_id", cleanChat)
                put("text", text.take(3800))
            }
            val request = Request.Builder()
                .url("https://tapi.bale.ai/bot$cleanToken/sendMessage")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("خطای شبکه بله (${resp.code}): ${sanitizeSensitiveText(body.take(200))}")
                }
                val root = jsonParser.parseToJsonElement(body).jsonObject
                val ok = root["ok"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() ?: false
                if (!ok) {
                    val desc = root["description"]?.jsonPrimitive?.contentOrNull ?: body.take(200)
                    error("رد پیام توسط بله: ${sanitizeSensitiveText(desc)}")
                }
            }
        }
    }

    suspend fun discoverLatestBaleChatId(botToken: String): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanToken = botToken.trim()
            require(cleanToken.isNotBlank()) { "ابتدا توکن ربات بله را وارد کنید." }

            val request = Request.Builder()
                .url("https://tapi.bale.ai/bot$cleanToken/getUpdates")
                .get()
                .build()

            httpClient.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("خطا در خواندن getUpdates (${resp.code})")
                val root = jsonParser.parseToJsonElement(body).jsonObject
                val updates = root["result"]?.jsonArray.orEmpty()
                if (updates.isEmpty()) {
                    error("هیچ پیامی یافت نشد. ابتدا در پیام‌رسان بله به ربات /start بدهید.")
                }
                val lastChat: JsonObject = updates.reversed().firstNotNullOfOrNull { item ->
                    val obj = item.jsonObject
                    obj["message"]?.jsonObject?.get("chat")?.jsonObject
                        ?: obj["edited_message"]?.jsonObject?.get("chat")?.jsonObject
                        ?: obj["callback_query"]?.jsonObject?.get("message")?.jsonObject?.get("chat")?.jsonObject
                } ?: error("شناسه چت در پیام‌های ربات یافت نشد.")

                val id = lastChat["id"]?.jsonPrimitive?.contentOrNull
                    ?: error("مقدار chat.id در پاسخ بله خالی است.")
                val username = lastChat["username"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val firstName = lastChat["first_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val label = listOfNotNull(
                    firstName.takeIf { it.isNotBlank() },
                    username.takeIf { it.isNotBlank() }?.let { "@$it" }
                ).joinToString(" • ").ifBlank { "کاربر بله" }
                id to label
            }
        }
    }

    suspend fun sendSmtpEmailIfConfigured(
        senderEmail: String,
        appPassword: String,
        toEmail: String,
        subject: String,
        body: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val sender = senderEmail.trim()
            val pass = appPassword.replace(" ", "").trim()
            val recipient = toEmail.trim()
            require(sender.isNotBlank() && pass.isNotBlank()) { "تنظیمات SMTP کامل نیست." }
            require(recipient.isNotBlank()) { "ایمیل گیرنده خالی است." }

            val rawSocket = Socket()
            rawSocket.connect(InetSocketAddress("smtp.gmail.com", 587), 15_000)
            rawSocket.soTimeout = 15_000

            var sslSocket: SSLSocket? = null
            try {
                val plainReader = BufferedReader(InputStreamReader(rawSocket.getInputStream(), Charsets.UTF_8))
                val plainWriter = BufferedWriter(OutputStreamWriter(rawSocket.getOutputStream(), Charsets.UTF_8))

                expectSmtpCode(plainReader, "220")
                sendSmtpCommand(plainWriter, "EHLO dadeyar.studio")
                expectSmtpCode(plainReader, "250")
                sendSmtpCommand(plainWriter, "STARTTLS")
                expectSmtpCode(plainReader, "220")

                val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
                sslSocket = (factory.createSocket(rawSocket, "smtp.gmail.com", 587, true) as SSLSocket).apply {
                    soTimeout = 15_000
                    startHandshake()
                }
                val tlsReader = BufferedReader(InputStreamReader(sslSocket.getInputStream(), Charsets.UTF_8))
                val tlsWriter = BufferedWriter(OutputStreamWriter(sslSocket.getOutputStream(), Charsets.UTF_8))

                sendSmtpCommand(tlsWriter, "EHLO dadeyar.studio")
                expectSmtpCode(tlsReader, "250")
                sendSmtpCommand(tlsWriter, "AUTH LOGIN")
                expectSmtpCode(tlsReader, "334")
                sendSmtpCommand(tlsWriter, Base64.getEncoder().encodeToString(sender.toByteArray(Charsets.UTF_8)))
                expectSmtpCode(tlsReader, "334")
                sendSmtpCommand(tlsWriter, Base64.getEncoder().encodeToString(pass.toByteArray(Charsets.UTF_8)))
                expectSmtpCode(tlsReader, "235")

                sendSmtpCommand(tlsWriter, "MAIL FROM:<$sender>")
                expectSmtpCode(tlsReader, "250")
                sendSmtpCommand(tlsWriter, "RCPT TO:<$recipient>")
                expectSmtpCode(tlsReader, "250")
                sendSmtpCommand(tlsWriter, "DATA")
                expectSmtpCode(tlsReader, "354")

                val encodedSubject = "=?UTF-8?B?${Base64.getEncoder().encodeToString(subject.toByteArray(Charsets.UTF_8))}?="
                val msg = buildString {
                    append("From: Dadeyar Studio <$sender>\r\n")
                    append("To: <$recipient>\r\n")
                    append("Subject: $encodedSubject\r\n")
                    append("MIME-Version: 1.0\r\n")
                    append("Content-Type: text/plain; charset=UTF-8\r\n")
                    append("\r\n")
                    body.replace("\r\n", "\n").split('\n').forEach { line ->
                        if (line.startsWith(".")) append(".$line\r\n") else append("$line\r\n")
                    }
                    append(".\r\n")
                }
                tlsWriter.write(msg)
                tlsWriter.flush()
                expectSmtpCode(tlsReader, "250")

                sendSmtpCommand(tlsWriter, "QUIT")
            } finally {
                runCatching { sslSocket?.close() }
                runCatching { rawSocket.close() }
            }
        }
    }

    fun buildEmailIntent(toEmail: String, subject: String, body: String): Intent {
        val mailtoUri = Uri.parse(
            "mailto:${Uri.encode(toEmail.trim())}?subject=${Uri.encode(subject)}&body=${Uri.encode(body.take(4000))}"
        )
        return Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(toEmail.trim()))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
    }

    private fun sendSmtpCommand(writer: BufferedWriter, cmd: String) {
        writer.write(cmd)
        writer.write("\r\n")
        writer.flush()
    }

    private fun expectSmtpCode(reader: BufferedReader, expectedPrefix: String) {
        var lastLine = ""
        while (true) {
            val line = reader.readLine() ?: error("ارتباط با سرور SMTP قطع شد (انتظار کد $expectedPrefix).")
            lastLine = line
            if (line.length < 4 || line[3] != '-') break
        }
        if (!lastLine.startsWith(expectedPrefix)) {
            error("پاسخ غیرمنتظره SMTP: ${sanitizeSensitiveText(lastLine)}")
        }
    }

    private fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        var gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gDaysInMonth[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm = if (days < 186) 1 + (days / 31) else 7 + ((days - 186) / 30)
        val jd = 1 + if (days < 186) (days % 31) else ((days - 186) % 30)
        return Triple(jy, jm, jd)
    }
}
