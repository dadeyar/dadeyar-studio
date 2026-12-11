package com.dadeyar.studio.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class StudioLibrarySnapshot(
    val settings: AppSettings = AppSettings(),
    val projects: List<StudioProject> = emptyList(),
    val characters: List<CharacterPreset> = emptyList(),
    val environments: List<EnvironmentPreset> = emptyList(),
    val products: List<ProductAsset> = emptyList(),
    val voiceProfiles: List<SavedVoiceProfile> = emptyList()
)

class StudioStorage(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }
    private val rootDir: File by lazy { File(context.filesDir, "dadeyar_studio").apply { mkdirs() } }
    private val snapshotFile: File by lazy { File(rootDir, "studio_data.json") }

    @Synchronized
    fun loadSnapshot(): StudioLibrarySnapshot {
        if (!snapshotFile.exists()) return StudioLibrarySnapshot()
        return runCatching {
            json.decodeFromString<StudioLibrarySnapshot>(snapshotFile.readText(Charsets.UTF_8))
        }.getOrDefault(StudioLibrarySnapshot())
    }

    @Synchronized
    private fun saveSnapshot(snapshot: StudioLibrarySnapshot) {
        rootDir.mkdirs()
        snapshotFile.writeText(json.encodeToString(snapshot), Charsets.UTF_8)
    }

    fun getSettings(): AppSettings {
        val snap = loadSnapshot()
        var loaded = snap.settings
        val before = loaded
        if (loaded.reportEmail.equals("ehsanalvandi@gmail.com", ignoreCase = true)) {
            loaded = loaded.copy(
                reportEmail = com.dadeyar.studio.BuildConfig.DEFAULT_REPORT_EMAIL.ifBlank {
                    "ehanalvandi1984@gmail.com"
                }
            )
        }
        if (loaded.defaultBrandName.equals("dadeyar solutions co", ignoreCase = true)) {
            loaded = loaded.copy(defaultBrandName = "راهکار های داده یار")
        }
        if (loaded.defaultBrandHandle.equals("@dadeyar.solutions", ignoreCase = true)) {
            loaded = loaded.copy(defaultBrandHandle = "www.dadeyarsolutions.ir")
        }
        if (loaded.geminiTtsModelName == "gemini-2.5-flash-preview-tts") {
            loaded = loaded.copy(geminiTtsModelName = "gemini-3.8-flash-tts")
        }
        if (loaded.geminiTtsFallbackToEdge) {
            loaded = loaded.copy(geminiTtsFallbackToEdge = false)
        }
        if (loaded != before) {
            runCatching { saveSnapshot(snap.copy(settings = loaded)) }
        }
        return loaded
    }

    fun saveSettings(settings: AppSettings) {
        val snap = loadSnapshot()
        saveSnapshot(snap.copy(settings = settings))
    }

    fun getProjects(): List<StudioProject> = loadSnapshot().projects

    fun upsertProject(project: StudioProject): List<StudioProject> {
        val snap = loadSnapshot()
        val updated = project.copy(updatedAtEpochSec = System.currentTimeMillis() / 1000L)
        val filtered = snap.projects.filterNot { it.id == updated.id }
        val next = listOf(updated) + filtered
        saveSnapshot(snap.copy(projects = next))
        return next
    }

    fun deleteProject(projectId: String): List<StudioProject> {
        val snap = loadSnapshot()
        val next = snap.projects.filterNot { it.id == projectId }
        saveSnapshot(snap.copy(projects = next))
        return next
    }

    fun getCharacters(): List<CharacterPreset> = loadSnapshot().characters

    fun upsertCharacter(character: CharacterPreset): List<CharacterPreset> {
        val snap = loadSnapshot()
        val next = listOf(character) + snap.characters.filterNot { it.id == character.id }
        saveSnapshot(snap.copy(characters = next))
        return next
    }

    fun deleteCharacter(characterId: String): List<CharacterPreset> {
        val snap = loadSnapshot()
        val next = snap.characters.filterNot { it.id == characterId }
        saveSnapshot(snap.copy(characters = next))
        return next
    }

    fun getEnvironments(): List<EnvironmentPreset> = loadSnapshot().environments

    fun upsertEnvironment(env: EnvironmentPreset): List<EnvironmentPreset> {
        val snap = loadSnapshot()
        val next = listOf(env) + snap.environments.filterNot { it.id == env.id }
        saveSnapshot(snap.copy(environments = next))
        return next
    }

    fun deleteEnvironment(envId: String): List<EnvironmentPreset> {
        val snap = loadSnapshot()
        val next = snap.environments.filterNot { it.id == envId }
        saveSnapshot(snap.copy(environments = next))
        return next
    }

    fun getProducts(): List<ProductAsset> = loadSnapshot().products

    fun upsertProduct(product: ProductAsset): List<ProductAsset> {
        val snap = loadSnapshot()
        val next = listOf(product) + snap.products.filterNot { it.id == product.id }
        saveSnapshot(snap.copy(products = next))
        return next
    }

    fun deleteProduct(productId: String): List<ProductAsset> {
        val snap = loadSnapshot()
        val next = snap.products.filterNot { it.id == productId }
        saveSnapshot(snap.copy(products = next))
        return next
    }

    fun getVoiceProfiles(): List<SavedVoiceProfile> = loadSnapshot().voiceProfiles

    fun upsertVoiceProfile(profile: SavedVoiceProfile): List<SavedVoiceProfile> {
        val snap = loadSnapshot()
        val next = listOf(profile) + snap.voiceProfiles.filterNot { it.id == profile.id }
        saveSnapshot(snap.copy(voiceProfiles = next))
        return next
    }

    fun deleteVoiceProfile(profileId: String): List<SavedVoiceProfile> {
        val snap = loadSnapshot()
        val next = snap.voiceProfiles.filterNot { it.id == profileId }
        saveSnapshot(snap.copy(voiceProfiles = next))
        return next
    }

    fun appendSceneToProject(
        projectId: String,
        title: String,
        dialogueFaDiacritized: String,
        narrationAudioPath: String = ""
    ): List<StudioProject> {
        val snap = loadSnapshot()
        val target = snap.projects.firstOrNull { it.id == projectId } ?: return snap.projects
        val newScene = SceneItem(
            orderIndex = target.scenes.size,
            title = title.ifBlank { "سکانس ${target.scenes.size + 1}" },
            dialogueFaDiacritized = dialogueFaDiacritized,
            narrationAudioPath = narrationAudioPath
        )
        val updated = target.copy(
            scenes = target.scenes + newScene,
            updatedAtEpochSec = System.currentTimeMillis() / 1000L
        )
        val next = listOf(updated) + snap.projects.filterNot { it.id == projectId }
        saveSnapshot(snap.copy(projects = next))
        return next
    }

    fun mediaDir(subFolder: String): File = File(rootDir, subFolder).apply { mkdirs() }
}
