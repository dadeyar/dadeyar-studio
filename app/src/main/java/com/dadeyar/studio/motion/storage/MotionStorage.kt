package com.dadeyar.studio.motion.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.dadeyar.studio.R
import com.dadeyar.studio.motion.model.BrandOutroConfig
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.SampleMotionProjects
import com.dadeyar.studio.motion.model.ScheduledPost
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class MotionStorage(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }
    private val baseDir: File by lazy { File(context.filesDir, "dadeyar_studio/motion").apply { mkdirs() } }
    private val projectsFile: File by lazy { File(baseDir, "motion_projects.json") }
    private val schedulesFile: File by lazy { File(baseDir, "motion_schedules.json") }
    private val audioDir: File by lazy { File(baseDir, "audio").apply { mkdirs() } }
    private val videoDir: File by lazy { File(baseDir, "raw_videos").apply { mkdirs() } }
    private val overlayDir: File by lazy { File(baseDir, "overlays").apply { mkdirs() } }
    private val exportsDir: File by lazy { File(baseDir, "exports").apply { mkdirs() } }

    @Synchronized
    fun loadProjects(): List<MotionProject> {
        if (!projectsFile.exists()) {
            val sample = SampleMotionProjects.createOpenMausBotSample()
            saveProjects(listOf(sample))
            return listOf(sample)
        }
        return runCatching {
            val list = json.decodeFromString<List<MotionProject>>(projectsFile.readText(Charsets.UTF_8))
            list.ifEmpty { listOf(SampleMotionProjects.createOpenMausBotSample()) }
        }.getOrElse { listOf(SampleMotionProjects.createOpenMausBotSample()) }
    }

    @Synchronized
    fun saveProjects(list: List<MotionProject>) {
        baseDir.mkdirs()
        projectsFile.writeText(json.encodeToString(list), Charsets.UTF_8)
    }

    @Synchronized
    fun upsertProject(project: MotionProject): List<MotionProject> {
        val current = loadProjects()
        val updated = project.copy(updatedAtMillis = System.currentTimeMillis())
        val next = listOf(updated) + current.filterNot { it.id == updated.id }
        saveProjects(next)
        return next
    }

    @Synchronized
    fun deleteProject(id: String): List<MotionProject> {
        val next = loadProjects().filterNot { it.id == id }
        val final = next.ifEmpty { listOf(SampleMotionProjects.createBlankMotionProject()) }
        saveProjects(final)
        return final
    }

    @Synchronized
    fun loadScheduledPosts(): List<ScheduledPost> {
        if (!schedulesFile.exists()) return emptyList()
        return runCatching {
            json.decodeFromString<List<ScheduledPost>>(schedulesFile.readText(Charsets.UTF_8))
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveScheduledPosts(posts: List<ScheduledPost>) {
        baseDir.mkdirs()
        schedulesFile.writeText(json.encodeToString(posts), Charsets.UTF_8)
    }

    fun sceneAudioFile(projectId: String, sceneId: String): File {
        val dir = File(audioDir, projectId).apply { mkdirs() }
        return File(dir, "$sceneId.wav")
    }

    fun brandOutroAudioFile(): File = File(audioDir, "brand_outro_voice.wav")

    fun brandOutroAudioFile(projectId: String): File =
        if (projectId.isBlank()) brandOutroAudioFile() else File(audioDir, "${projectId}_brand_outro.wav")

    fun collectAudioDurationMap(project: MotionProject): Map<String, Float> {
        val map = mutableMapOf<String, Float>()
        project.scenes.forEach { sc ->
            val dur = com.dadeyar.studio.engine.WavUtils.readDurationSec(sceneAudioFile(project.id, sc.id))
            if (dur > 0.25f) map[sc.id] = dur
        }
        val ctaDur = com.dadeyar.studio.engine.WavUtils.readDurationSec(
            sceneAudioFile(project.id, com.dadeyar.studio.motion.engine.ProjectSceneAssembler.CTA_SCENE_ID)
        )
        if (ctaDur > 0.25f) map[com.dadeyar.studio.motion.engine.ProjectSceneAssembler.CTA_SCENE_ID] = ctaDur
        val outroDur = com.dadeyar.studio.engine.WavUtils.readDurationSec(brandOutroAudioFile(project.id))
        if (outroDur > 0.25f) map[com.dadeyar.studio.motion.engine.ProjectSceneAssembler.BRAND_OUTRO_SCENE_ID] = outroDur
        return map
    }

    fun rawVideoFile(name: String): File = File(videoDir, name)

    fun overlayFile(name: String): File = File(overlayDir, name)

    fun scheduledExportFile(scheduleId: String): File = File(exportsDir, "sched_$scheduleId.mp4")

    fun collectRawVideoFiles(project: MotionProject): Map<String, File> {
        val map = mutableMapOf<String, File>()
        project.rawVideoFileName?.let { name ->
            val f = rawVideoFile(name)
            if (f.exists()) map[name] = f
        }
        project.scenes.forEach { sc ->
            sc.rawVideoFileName?.let { name ->
                val f = rawVideoFile(name)
                if (f.exists()) map[name] = f
            }
            sc.mediaOverlay?.let { ov ->
                if (ov.isVideo && !ov.fileName.isNullOrBlank()) {
                    val f = overlayFile(ov.fileName)
                    if (f.exists()) map[ov.fileName] = f
                }
            }
        }
        return map
    }

    fun collectSceneOverlayImageFiles(project: MotionProject): Map<String, File> {
        val map = mutableMapOf<String, File>()
        project.scenes.forEach { sc ->
            val ov = sc.mediaOverlay
            if (ov != null && !ov.isVideo && !ov.fileName.isNullOrBlank()) {
                val f = overlayFile(ov.fileName)
                if (f.exists()) map[ov.fileName] = f
            }
        }
        return map
    }

    fun loadBrandLogoBitmap(brandOutro: BrandOutroConfig): Bitmap? {
        if (brandOutro.customImagePath.isNotBlank()) {
            val f = File(brandOutro.customImagePath)
            if (f.exists()) {
                runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()?.let { return it }
            }
        }
        return runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.splash_brand_logo) }.getOrNull()
    }
}
