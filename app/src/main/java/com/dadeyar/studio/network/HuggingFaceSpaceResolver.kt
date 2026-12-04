package com.dadeyar.studio.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class ResolvedSpace(
    val baseUrl: String,
    val apiName: String,
    val parameterCount: Int
)

/**
 * Automatically discovers and verifies live HuggingFace Gradio Spaces so the user never has
 * to manually hunt for or update Space URLs when a public Space sleeps or moves.
 */
class HuggingFaceSpaceResolver {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun resolveWorkingSpace(
        searchQuery: String,
        preferredUrl: String,
        fallbackUrls: List<String>,
        preferredEndpoints: List<String>
    ): Result<ResolvedSpace> = withContext(Dispatchers.IO) {
        val checked = LinkedHashSet<String>()
        val staticCandidates = (listOf(preferredUrl) + fallbackUrls)
            .mapNotNull { normalizeBaseUrl(it) }
            .distinct()

        for (candidate in staticCandidates) {
            if (!checked.add(candidate)) continue
            probeSpace(candidate, preferredEndpoints)?.let { return@withContext Result.success(it) }
        }

        // Dynamic auto-discovery via HuggingFace Spaces search API
        val discovered = runCatching { fetchRunningSpacesFromHub(searchQuery) }.getOrDefault(emptyList())
        for (candidate in discovered) {
            if (!checked.add(candidate)) continue
            probeSpace(candidate, preferredEndpoints)?.let { return@withContext Result.success(it) }
        }

        Result.failure(
            RuntimeException("در حال حاضر هیچ سرور آنلاین فعالی برای «$searchQuery» در HuggingFace در دسترس نیست. سیستم به طور خودکار به روش پشتیبان سوییچ می‌کند.")
        )
    }

    private fun fetchRunningSpacesFromHub(query: String): List<String> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val req = Request.Builder()
            .url("https://huggingface.co/api/spaces?search=$encoded&sort=likes&direction=-1&limit=12")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string().orEmpty()
            return parseRunningGradioSpaceUrls(body)
        }
    }

    private fun probeSpace(baseUrl: String, preferredEndpoints: List<String>): ResolvedSpace? {
        val infoUrls = listOf("$baseUrl/gradio_api/info", "$baseUrl/info")
        for (url in infoUrls) {
            val req = Request.Builder().url(url).get().build()
            val body = runCatching {
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                }
            }.getOrDefault("")
            if (body.isBlank()) continue

            val endpoints = parseGradioNamedEndpoints(body)
            if (endpoints.isEmpty()) continue
            val chosen = preferredEndpoints.firstOrNull { pref -> endpoints.any { it.equals(pref, ignoreCase = true) } }
                ?: endpoints.first()
            val paramCount = countEndpointParameters(body, chosen)
            return ResolvedSpace(baseUrl = baseUrl, apiName = chosen, parameterCount = paramCount)
        }
        return null
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun normalizeBaseUrl(raw: String): String? {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isBlank()) return null
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
        }

        fun parseRunningGradioSpaceUrls(apiJson: String): List<String> {
            val arr = runCatching { json.parseToJsonElement(apiJson).jsonArray }.getOrNull() ?: return emptyList()
            val out = mutableListOf<String>()
            for (elem in arr) {
                val obj = elem as? JsonObject ?: continue
                val sdk = obj["sdk"]?.jsonPrimitive?.content.orEmpty()
                if (!sdk.equals("gradio", ignoreCase = true)) continue
                val stage = obj["runtime"]?.jsonObject?.get("stage")?.jsonPrimitive?.content.orEmpty()
                if (!stage.equals("RUNNING", ignoreCase = true)) continue

                val host = obj["host"]?.jsonPrimitive?.content.orEmpty()
                if (host.startsWith("http://") || host.startsWith("https://")) {
                    out.add(host.trimEnd('/'))
                    continue
                }
                val id = obj["id"]?.jsonPrimitive?.content.orEmpty()
                val subdomain = spaceIdToHfSubdomain(id)
                if (subdomain.isNotBlank()) {
                    out.add("https://$subdomain.hf.space")
                }
            }
            return out.distinct()
        }

        fun spaceIdToHfSubdomain(spaceId: String): String {
            val parts = spaceId.trim().split("/")
            if (parts.size != 2) return ""
            val cleanOwner = parts[0].lowercase().replace(Regex("[^a-z0-9-]"), "-")
            val cleanName = parts[1].lowercase().replace(Regex("[^a-z0-9-]"), "-")
            return "$cleanOwner-$cleanName".replace(Regex("-+"), "-").trim('-')
        }

        fun parseGradioNamedEndpoints(infoJson: String): List<String> {
            val root = runCatching { json.parseToJsonElement(infoJson).jsonObject }.getOrNull() ?: return emptyList()
            val named = root["named_endpoints"] as? JsonObject ?: return emptyList()
            return named.keys.toList()
        }

        fun countEndpointParameters(infoJson: String, endpointName: String): Int {
            val root = runCatching { json.parseToJsonElement(infoJson).jsonObject }.getOrNull() ?: return 0
            val named = root["named_endpoints"] as? JsonObject ?: return 0
            val epObj = named[endpointName] as? JsonObject ?: return 0
            val params = epObj["parameters"] as? JsonArray ?: return 0
            return params.size
        }
    }
}
