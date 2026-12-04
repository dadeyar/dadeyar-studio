package com.dadeyar.studio.quality

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class QualityTelemetryStorage(context: Context) {

    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }
    private val rootDir: File by lazy { File(appContext.filesDir, "dadeyar_studio").apply { mkdirs() } }
    private val logFile: File by lazy { File(rootDir, "quality_logs.json") }

    @Synchronized
    fun getLogs(): List<QualityLogEntry> {
        if (!logFile.exists()) return emptyList()
        return runCatching {
            json.decodeFromString<List<QualityLogEntry>>(logFile.readText(Charsets.UTF_8))
        }.getOrDefault(emptyList())
    }

    @Synchronized
    private fun saveLogs(logs: List<QualityLogEntry>) {
        rootDir.mkdirs()
        logFile.writeText(json.encodeToString(logs.take(MAX_LOG_ITEMS)), Charsets.UTF_8)
    }

    @Synchronized
    fun appendLog(entry: QualityLogEntry): List<QualityLogEntry> {
        val current = getLogs().filterNot { it.id == entry.id }
        val updated = (listOf(entry) + current).take(MAX_LOG_ITEMS)
        saveLogs(updated)
        return updated
    }

    @Synchronized
    fun markSentToBale(ids: Set<String>): List<QualityLogEntry> {
        if (ids.isEmpty()) return getLogs()
        val updated = getLogs().map { entry ->
            if (entry.id in ids) entry.copy(sentToBale = true) else entry
        }
        saveLogs(updated)
        return updated
    }

    @Synchronized
    fun markIncludedInEmailDigest(ids: Set<String>): List<QualityLogEntry> {
        if (ids.isEmpty()) return getLogs()
        val updated = getLogs().map { entry ->
            if (entry.id in ids) entry.copy(includedInEmailDigest = true) else entry
        }
        saveLogs(updated)
        return updated
    }

    @Synchronized
    fun clearLogs() {
        saveLogs(emptyList())
    }

    companion object {
        const val MAX_LOG_ITEMS = 200
    }
}
