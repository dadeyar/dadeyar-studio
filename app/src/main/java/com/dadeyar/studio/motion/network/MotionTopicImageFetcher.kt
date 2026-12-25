package com.dadeyar.studio.motion.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Lightweight, keyless contextual topic image fetcher (Wikimedia Commons API).
 * Downloads a real JPEG/PNG topic image or logo into scene overlay storage BEFORE export,
 * keeping MP4 rendering 100% offline and deterministic.
 */
object MotionTopicImageFetcher {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private const val USER_AGENT = "DadeyarStudio/2.4.0 (Android; motion-graphics-helper)"

    private val FA_TO_EN_HINTS = listOf(
        "آنتی‌گرویتی" to "Google Gemini AI",
        "آنتی گراویتی" to "Google Gemini AI",
        "جمینای" to "Google Gemini logo",
        "گوگل" to "Google logo",
        "اندروید" to "Android robot logo",
        "شیائومی" to "Xiaomi tablet",
        "گیت‌هاب" to "GitHub logo",
        "گیت هاب" to "GitHub logo",
        "اینستاگرام" to "Instagram logo",
        "تلگرام" to "Telegram logo",
        "یوتیوب" to "YouTube logo",
        "واتساپ" to "WhatsApp logo",
        "پایتون" to "Python programming logo",
        "کوتلین" to "Kotlin logo",
        "داکر" to "Docker logo",
        "اپل" to "Apple logo",
        "آیفون" to "iPhone smartphone",
        "چت‌جی‌پی‌تی" to "OpenAI logo",
        "هوش مصنوعی" to "artificial intelligence technology",
        "کدنویسی" to "software code laptop",
        "برنامه‌نویسی" to "programming code screen",
        "تبلت" to "tablet computer screen",
        "گوشی" to "smartphone mobile app",
        "امنیت" to "cybersecurity lock shield",
        "سرور" to "cloud server data center",
        "ابری" to "cloud computing technology",
        "ویدیو" to "video editing timeline",
        "موشن" to "motion graphics design",
        "صدا" to "studio microphone podcast",
        "آمار" to "analytics growth chart",
        "فروش" to "business growth graph",
        "درآمد" to "finance money chart"
    )

    fun buildSearchQuery(headline: String, narration: String, highlightWord: String = ""): String {
        val combined = "$highlightWord $headline $narration".lowercase()
        for ((faKey, enHint) in FA_TO_EN_HINTS) {
            if (combined.contains(faKey)) return enHint
        }
        val clean = (highlightWord.ifBlank { headline }).trim()
            .replace(Regex("[^\\p{L}\\p{N}\\s]+"), " ")
            .trim()
            .split(Regex("\\s+"))
            .take(4)
            .joinToString(" ")
        return clean.ifBlank { "technology minimal" }
    }

    private val BAD_TITLE_TOKENS = listOf(
        "map", "flag", "coat of arms", "seal", "signature", "stamp", "poster",
        "scan", "book", "page", "document", "letter", "newspaper", "plaque",
        "grave", "memorial", "statue", "diagram", "flowchart", "screenshot"
    )

    fun parseBestImageUrl(jsonBody: String): String? {
        val root = runCatching { json.parseToJsonElement(jsonBody).jsonObject }.getOrNull() ?: return null
        val pages = root["query"]?.jsonObject?.get("pages")?.jsonObject ?: return null
        val candidates = mutableListOf<Pair<Int, String>>()
        for ((_, pageElem) in pages) {
            val pageObj = runCatching { pageElem.jsonObject }.getOrNull() ?: continue
            val title = pageObj["title"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
            if (BAD_TITLE_TOKENS.any { title.contains(it) }) continue
            val infoArr = runCatching { pageObj["imageinfo"]?.jsonArray }.getOrNull() ?: continue
            if (infoArr.isEmpty()) continue
            val info = runCatching { infoArr[0].jsonObject }.getOrNull() ?: continue
            val mime = info["mime"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
            val thumb = info["thumburl"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val direct = info["url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val url = thumb.ifBlank { direct }
            if (url.isBlank() || (!url.startsWith("https://") && !url.startsWith("http://"))) continue
            val isRaster = mime == "image/jpeg" || mime == "image/png" || mime == "image/webp"
            if (!isRaster) continue
            val w = info["thumbwidth"]?.jsonPrimitive?.intOrNull
                ?: info["width"]?.jsonPrimitive?.intOrNull
                ?: 0
            val h = info["thumbheight"]?.jsonPrimitive?.intOrNull
                ?: info["height"]?.jsonPrimitive?.intOrNull
                ?: w
            if (w > 0 && w < 300) continue
            val ratio = if (h > 0) w.toFloat() / h.toFloat() else 1f
            if (ratio > 2.6f || ratio < 0.38f) continue
            val logoBonus = if (title.contains("logo") || title.contains("icon")) 120 else 0
            val score = logoBonus + when {
                mime == "image/png" -> 300 + minOf(w, 900) / 10
                mime == "image/jpeg" -> 220 + minOf(w, 900) / 10
                else -> 120
            }
            candidates.add(score to url)
        }
        return candidates.maxByOrNull { it.first }?.second
    }

    suspend fun fetchAndSaveTopicImage(
        query: String,
        destFile: File
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = query.trim().ifBlank { "technology minimal" }
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val apiUrl = "https://commons.wikimedia.org/w/api.php" +
                "?action=query&generator=search&gsrnamespace=6&gsrlimit=8" +
                "&prop=imageinfo&iiprop=url|mime|size&iiurlwidth=800&format=json&gsrsearch=$encoded"

            val searchReq = Request.Builder()
                .url(apiUrl)
                .header("User-Agent", USER_AGENT)
                .build()

            val bodyStr = client.newCall(searchReq).execute().use { resp ->
                if (!resp.isSuccessful) error("جستجوی تصویر ناموفق بود (کد ${resp.code})")
                resp.body?.string().orEmpty()
            }

            val imageUrl = parseBestImageUrl(bodyStr)
                ?: error("تصویر مناسب برای «$trimmed» پیدا نشد.")

            val imgReq = Request.Builder()
                .url(imageUrl)
                .header("User-Agent", USER_AGENT)
                .build()

            client.newCall(imgReq).execute().use { resp ->
                if (!resp.isSuccessful) error("دانلود تصویر ناموفق بود (کد ${resp.code})")
                val bytes = resp.body?.bytes() ?: error("فایل تصویر خالی بود.")
                if (bytes.size < 512) error("حجم تصویر دانلودشده نامعتبر است.")
                if (bytes.size > 6 * 1024 * 1024) error("حجم تصویر بیش از ۶ مگابایت است.")
                destFile.parentFile?.mkdirs()
                destFile.writeBytes(bytes)
            }
            trimmed
        }
    }
}
