package com.dadeyar.studio.motion.storage

import android.content.Context
import com.dadeyar.studio.motion.model.AgentSession
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class AgentStorage(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true; prettyPrint = true; encodeDefaults = true }
    private val baseDir: File by lazy { File(context.filesDir, "dadeyar_studio/agent").apply { mkdirs() } }
    private val sessionsFile: File by lazy { File(baseDir, "agent_sessions.json") }
    private val audioRootDir: File by lazy { File(baseDir, "audio").apply { mkdirs() } }
    private val exportsDir: File by lazy { File(baseDir, "exports").apply { mkdirs() } }

    @Synchronized
    fun loadSessions(): List<AgentSession> {
        if (!sessionsFile.exists()) return emptyList()
        return runCatching {
            json.decodeFromString<List<AgentSession>>(sessionsFile.readText(Charsets.UTF_8))
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveSessions(sessions: List<AgentSession>) {
        baseDir.mkdirs()
        sessionsFile.writeText(json.encodeToString(sessions), Charsets.UTF_8)
    }

    @Synchronized
    fun upsertSession(session: AgentSession): List<AgentSession> {
        val updated = session.copy(updatedAtMillis = System.currentTimeMillis())
        val next = listOf(updated) + loadSessions().filterNot { it.id == updated.id }
        saveSessions(next)
        return next
    }

    @Synchronized
    fun deleteSession(id: String): List<AgentSession> {
        val next = loadSessions().filterNot { it.id == id }
        saveSessions(next)
        return next
    }

    fun sessionAudioFile(sessionId: String, sceneId: String): File {
        val dir = File(audioRootDir, sessionId).apply { mkdirs() }
        return File(dir, "$sceneId.wav")
    }

    fun sessionExportFile(sessionId: String): File {
        exportsDir.mkdirs()
        return File(exportsDir, "agent_${sessionId.take(8)}_${System.currentTimeMillis()}.mp4")
    }
}
