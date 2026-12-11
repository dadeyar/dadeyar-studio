package com.dadeyar.studio.motion.storage

import android.content.Context
import com.dadeyar.studio.engine.BuiltInMusicCatalog
import com.dadeyar.studio.engine.ParametricMusicEngine
import com.dadeyar.studio.motion.model.CustomMusicRecipe
import com.dadeyar.studio.motion.model.CustomThemeSpec
import com.dadeyar.studio.motion.model.LearnedVideoSkill
import com.dadeyar.studio.motion.model.SkillExchangeBundle
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/**
 * Persistent on-device library for:
 * 1) Learned Video Skills (with explicit Theme vs Template separation + Import/Export/Share bundles)
 * 2) Custom AI-created / Skill-extracted Themes ([CustomThemeSpec])
 * 3) Custom AI-composed / Parametric instrumental tracks ([CustomMusicRecipe] + rendered WAVs)
 */
class CreativeLibraryStorage(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true; prettyPrint = true; encodeDefaults = true }
    private val baseDir: File by lazy { File(context.filesDir, "dadeyar_studio/creative").apply { mkdirs() } }
    private val skillsFile: File by lazy { File(baseDir, "video_skills.json") }
    private val customThemesFile: File by lazy { File(baseDir, "custom_themes.json") }
    private val customMusicFile: File by lazy { File(baseDir, "custom_music.json") }
    val musicDir: File by lazy { File(baseDir, "music").apply { mkdirs() } }
    val shareExportDir: File by lazy { File(baseDir, "skill_exports").apply { mkdirs() } }

    @Synchronized
    fun loadSkills(): List<LearnedVideoSkill> {
        if (!skillsFile.exists()) return emptyList()
        return runCatching {
            json.decodeFromString<List<LearnedVideoSkill>>(skillsFile.readText(Charsets.UTF_8))
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveSkills(list: List<LearnedVideoSkill>) {
        baseDir.mkdirs()
        skillsFile.writeText(json.encodeToString(list), Charsets.UTF_8)
    }

    @Synchronized
    fun upsertSkill(skill: LearnedVideoSkill): List<LearnedVideoSkill> {
        val syncedMusic = skill.musicRecipe?.let { upsertCustomMusic(it, autoRenderWav = true) }
        val normalizedSkill = skill.copy(musicRecipe = syncedMusic)
        upsertCustomTheme(normalizedSkill.themeSpec)
        val next = listOf(normalizedSkill) + loadSkills().filterNot { it.id == normalizedSkill.id }
        baseDir.mkdirs()
        skillsFile.writeText(json.encodeToString(next), Charsets.UTF_8)
        return next
    }

    @Synchronized
    fun skillVideosDir(): File = File(baseDir, "skill_videos").apply { mkdirs() }

    fun createSkillVideoFile(ext: String = "mp4"): File =
        File(skillVideosDir(), "skill_src_${System.currentTimeMillis()}.${ext.ifBlank { "mp4" }}")

    @Synchronized
    fun skillVisualsDir(): File = File(baseDir, "skill_visuals").apply { mkdirs() }

    fun createSkillVisualFile(ext: String = "png"): File =
        File(skillVisualsDir(), "skill_emblem_${System.currentTimeMillis()}.${ext.ifBlank { "png" }}")

    fun createCustomMusicWavFile(recipeId: String = UUID.randomUUID().toString()): File {
        musicDir.mkdirs()
        return File(musicDir, "${recipeId}.wav")
    }

    fun loadSkillSampleVideos(): List<LearnedVideoSkill> =
        loadSkills().filter { sk ->
            val p = sk.sourceVideoLocalPath
            p.isNotBlank() && File(p).exists() && File(p).length() > 1024L
        }

    fun deleteSkill(id: String): List<LearnedVideoSkill> {
        val target = loadSkills().firstOrNull { it.id == id }
        target?.sourceVideoLocalPath?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { File(path).delete() }
        }
        target?.themeSpec?.motionProfile?.extractedEmblemPath?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { File(path).delete() }
        }
        val next = loadSkills().filterNot { it.id == id }
        saveSkills(next)
        return next
    }

    fun exportSkillToJsonString(skill: LearnedVideoSkill): String =
        json.encodeToString(SkillExchangeBundle(skill = skill))

    fun writeSkillShareFile(skill: LearnedVideoSkill): File {
        shareExportDir.mkdirs()
        val safeTitle = skill.nameFa.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_').ifBlank { "dadeyar_skill" }
        val outFile = File(shareExportDir, "${safeTitle}_${skill.id.take(6)}.dyvskill.json")
        outFile.writeText(exportSkillToJsonString(skill), Charsets.UTF_8)
        return outFile
    }

    fun parseImportedSkillJson(rawJson: String): Result<LearnedVideoSkill> = runCatching {
        val clean = rawJson.trim()
        require(clean.isNotBlank()) { "فایل مهارت خالی است." }
        val parsedSkill = runCatching {
            json.decodeFromString<SkillExchangeBundle>(clean).skill
        }.getOrElse {
            json.decodeFromString<LearnedVideoSkill>(clean)
        }
        val assignedId = UUID.randomUUID().toString()
        val copiedMusic = parsedSkill.musicRecipe?.let { r ->
            val newId = UUID.randomUUID().toString()
            r.copy(id = newId, wavFilePath = "")
        }
        parsedSkill.copy(
            id = assignedId,
            themeSpec = parsedSkill.themeSpec.copy(id = UUID.randomUUID().toString()),
            templateBlueprint = parsedSkill.templateBlueprint.copy(id = UUID.randomUUID().toString()),
            musicRecipe = copiedMusic,
            createdAtMillis = System.currentTimeMillis()
        )
    }

    @Synchronized
    fun loadCustomThemes(): List<CustomThemeSpec> {
        if (!customThemesFile.exists()) return emptyList()
        return runCatching {
            json.decodeFromString<List<CustomThemeSpec>>(customThemesFile.readText(Charsets.UTF_8))
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun upsertCustomTheme(theme: CustomThemeSpec): List<CustomThemeSpec> {
        val next = listOf(theme) + loadCustomThemes().filterNot { it.id == theme.id }
        baseDir.mkdirs()
        customThemesFile.writeText(json.encodeToString(next), Charsets.UTF_8)
        return next
    }

    @Synchronized
    fun deleteCustomTheme(id: String): List<CustomThemeSpec> {
        val next = loadCustomThemes().filterNot { it.id == id }
        baseDir.mkdirs()
        customThemesFile.writeText(json.encodeToString(next), Charsets.UTF_8)
        return next
    }

    @Synchronized
    fun loadCustomMusicLibrary(): List<CustomMusicRecipe> {
        val stored = if (customMusicFile.exists()) {
            runCatching {
                json.decodeFromString<List<CustomMusicRecipe>>(customMusicFile.readText(Charsets.UTF_8))
            }.getOrDefault(emptyList())
        } else emptyList()
        val storedIds = stored.map { it.id }.toSet()
        val missingCurated = BuiltInMusicCatalog.CURATED_TRACKS.filter { it.id !in storedIds }
        if (missingCurated.isEmpty()) return stored

        val merged = stored + missingCurated
        baseDir.mkdirs()
        customMusicFile.writeText(json.encodeToString(merged), Charsets.UTF_8)
        return merged
    }

    @Synchronized
    fun upsertCustomMusic(recipe: CustomMusicRecipe, autoRenderWav: Boolean = true): CustomMusicRecipe {
        musicDir.mkdirs()
        val wavFile = File(musicDir, "${recipe.id}.wav")
        val existingSource = recipe.wavFilePath.takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() && it.length() > 44L }
        if (existingSource != null) {
            if (runCatching { existingSource.canonicalPath != wavFile.canonicalPath }.getOrDefault(true)) {
                runCatching { existingSource.copyTo(wavFile, overwrite = true) }
            }
        } else if (autoRenderWav && (!wavFile.exists() || wavFile.length() < 44)) {
            ParametricMusicEngine.renderRecipeToWavFile(recipe, wavFile, durationSec = 24f, stereo = true)
        }
        val finalized = recipe.copy(wavFilePath = wavFile.absolutePath)
        val next = listOf(finalized) + loadCustomMusicLibrary().filterNot { it.id == finalized.id }
        baseDir.mkdirs()
        customMusicFile.writeText(json.encodeToString(next), Charsets.UTF_8)
        return finalized
    }

    @Synchronized
    fun deleteCustomMusic(id: String): List<CustomMusicRecipe> {
        val target = loadCustomMusicLibrary().firstOrNull { it.id == id }
        target?.wavFilePath?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { File(path).delete() }
        }
        val next = loadCustomMusicLibrary().filterNot { it.id == id }
        baseDir.mkdirs()
        customMusicFile.writeText(json.encodeToString(next), Charsets.UTF_8)
        return next
    }
}
