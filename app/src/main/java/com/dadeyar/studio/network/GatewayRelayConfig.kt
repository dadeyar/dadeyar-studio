package com.dadeyar.studio.network

import com.dadeyar.studio.data.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Configuration and URL rewriting helpers for routing external APIs
 * (Meta Graph API v21.0, temporary media upload, ElevenLabs commercial API)
 * securely through the Dadeyar Gateway (`/v1/relay/...`) without needing a VPN in Iran.
 */
data class GatewayRelayConfig(
    val enabled: Boolean,
    val gatewayRoot: String,
    val apiKey: String
) {
    val isActive: Boolean
        get() = enabled && gatewayRoot.isNotBlank() && apiKey.isNotBlank()

    fun metaGraphUrl(pathAndQuery: String): String {
        val cleanPath = pathAndQuery.trim().trimStart('/')
        return if (isActive) {
            "$gatewayRoot/v1/relay/meta/v21.0/$cleanPath"
        } else {
            "https://graph.facebook.com/v21.0/$cleanPath"
        }
    }

    fun mediaUploadUrl(customUploadEndpoint: String): String {
        val custom = customUploadEndpoint.trim()
        if (custom.isNotBlank()) return custom
        return if (isActive) {
            "$gatewayRoot/v1/relay/media/upload"
        } else {
            "https://tmpfiles.org/api/v1/upload"
        }
    }

    fun elevenLabsUrl(directRoot: String, pathAndQuery: String): String {
        val cleanPath = pathAndQuery.trim().trimStart('/')
        return if (isActive) {
            "$gatewayRoot/v1/relay/elevenlabs/$cleanPath"
        } else {
            "${directRoot.trim().trimEnd('/')}/$cleanPath"
        }
    }

    fun geminiRestUrl(model: String): String {
        val cleanModel = model.trim().removePrefix("models/").ifBlank { "gemini-2.5-flash-preview-tts" }
        return if (isActive) {
            "$gatewayRoot/v1/relay/gemini/v1beta/models/$cleanModel:generateContent"
        } else {
            "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent"
        }
    }

    fun capabilitiesUrl(): String = "$gatewayRoot/v1/relay/capabilities"

    fun applyAuthIfNeeded(builder: Request.Builder, targetUrl: String): Request.Builder {
        if (isActive && targetUrl.startsWith(gatewayRoot, ignoreCase = true)) {
            builder.header("Authorization", "Bearer $apiKey")
        }
        return builder
    }

    fun applyUpstreamAuth(builder: Request.Builder, upstreamBearerToken: String): Request.Builder {
        val clean = upstreamBearerToken.trim()
        if (clean.isNotBlank()) {
            builder.header("X-Upstream-Authorization", "Bearer $clean")
        }
        return builder
    }

    companion object {
        private val TRAILING_SUFFIXES = listOf(
            "/v1/chat/completions",
            "/chat/completions",
            "/v1/audio/transcriptions",
            "/v1/audio/speech",
            "/v1/models",
            "/v1beta/models",
            "/v1/relay/capabilities",
            "/v1/relay",
            "/v1beta",
            "/v1",
            "/api/v1"
        )

        private val probeClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun extractGatewayRoot(rawUrl: String): String {
            var clean = rawUrl.trim().trimEnd('/')
            if (clean.isBlank()) return ""
            if (!clean.startsWith("http://", ignoreCase = true) && !clean.startsWith("https://", ignoreCase = true)) {
                clean = "https://$clean"
            }
            for (suffix in TRAILING_SUFFIXES) {
                if (clean.endsWith(suffix, ignoreCase = true)) {
                    clean = clean.dropLast(suffix.length).trimEnd('/')
                    break
                }
            }
            return clean
        }

        fun fromSettings(settings: AppSettings): GatewayRelayConfig {
            val rawBase = if (settings.syncMainAiToRelay) {
                settings.aiCustomBaseUrl.trim().ifBlank { settings.relayBaseUrl.trim() }
            } else {
                settings.relayBaseUrl.trim().ifBlank { settings.aiCustomBaseUrl.trim() }
            }
            val key = if (settings.syncMainAiToRelay) {
                settings.aiApiKey.trim().ifBlank { settings.relayApiKey.trim() }
            } else {
                settings.relayApiKey.trim().ifBlank { settings.aiApiKey.trim() }
            }
            return GatewayRelayConfig(
                enabled = settings.useGatewayRelay,
                gatewayRoot = extractGatewayRoot(rawBase),
                apiKey = key
            )
        }

        fun parseCapabilitiesSummary(body: String, gatewayRoot: String): String {
            val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            val limits = obj?.get("limits") as? JsonObject
            val relays = obj?.get("relays") as? JsonObject
            val hasGeminiRelay = (relays?.get("gemini_rest") as? JsonPrimitive)?.contentOrNull?.isNotBlank() == true
            val maxMb = limits?.get("max_upload_bytes")?.jsonPrimitive?.longOrNull
                ?.let { (it / (1024L * 1024L)).toString() }
                ?: obj?.get("max_upload_mb")?.jsonPrimitive?.content
                ?: obj?.get("maxUploadMb")?.jsonPrimitive?.content
            val ttl = limits?.get("media_ttl_seconds")?.jsonPrimitive?.longOrNull
                ?.let { (it / 3600L).toString() }
                ?: obj?.get("media_ttl_hours")?.jsonPrimitive?.content
                ?: obj?.get("ttlHours")?.jsonPrimitive?.content

            return buildString {
                append("رله امن گیت‌وی فعال است ✅ ($gatewayRoot)")
                if (hasGeminiRelay) append(" • رله Gemini REST: فعال")
                if (!maxMb.isNullOrBlank()) append(" • سقف آپلود: ${maxMb}MB")
                if (!ttl.isNullOrBlank()) append(" • نگهداری فایل: ${ttl}h")
            }
        }

        suspend fun checkCapabilities(config: GatewayRelayConfig): Result<String> = withContext(Dispatchers.IO) {
            runCatching {
                require(config.gatewayRoot.isNotBlank()) { "آدرس گیت‌وی (یا آدرس Endpoint در بخش ۱) وارد نشده است." }
                require(config.apiKey.isNotBlank()) { "کلید API گیت‌وی وارد نشده است." }
                val req = Request.Builder()
                    .url(config.capabilitiesUrl())
                    .header("Authorization", "Bearer ${config.apiKey}")
                    .get()
                    .build()
                probeClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        error("رله گیت‌وی در دسترس نیست یا کلید نامعتبر است (HTTP ${resp.code}): ${body.take(120)}")
                    }
                    parseCapabilitiesSummary(body, config.gatewayRoot)
                }
            }
        }
    }
}
