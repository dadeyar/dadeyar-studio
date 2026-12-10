package com.dadeyar.studio.motion.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dadeyar.studio.MainActivity
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.motion.engine.MotionVideoExporter
import com.dadeyar.studio.motion.engine.ProjectSceneAssembler
import com.dadeyar.studio.motion.model.BrandOutroConfig
import com.dadeyar.studio.motion.model.InstagramPublishMode
import com.dadeyar.studio.motion.model.ScheduleStatus
import com.dadeyar.studio.motion.network.InstagramPublisher
import com.dadeyar.studio.motion.storage.MotionStorage

class InstagramScheduleWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val scheduleId = inputData.getString(KEY_SCHEDULE_ID) ?: return Result.failure()
        val motionStorage = MotionStorage(applicationContext)
        val studioStorage = StudioStorage(applicationContext)
        val posts = motionStorage.loadScheduledPosts().toMutableList()
        val idx = posts.indexOfFirst { it.id == scheduleId }
        if (idx < 0) return Result.failure()

        val post = posts[idx]
        if (post.status == ScheduleStatus.CANCELLED) return Result.success()

        val project = motionStorage.loadProjects().firstOrNull { it.id == post.projectId }
        if (project == null) {
            posts[idx] = post.copy(status = ScheduleStatus.FAILED, statusMessage = "پروژه پیدا نشد.")
            motionStorage.saveScheduledPosts(posts)
            return Result.failure()
        }

        posts[idx] = post.copy(status = ScheduleStatus.RUNNING, statusMessage = "در حال رندر ویدئو برای انتشار...")
        motionStorage.saveScheduledPosts(posts)

        val settings = studioStorage.getSettings()
        val fallbackOutro = BrandOutroConfig(
            enabled = false,
            brandTitle = settings.defaultBrandName.ifBlank { "راهکار های داده یار" },
            pageHandle = settings.defaultBrandHandle.ifBlank { "www.dadeyarsolutions.ir" },
            customImagePath = settings.defaultBrandLogoPath
        )
        val brandOutro = project.resolveBrandOutro(fallbackOutro)

        val exporter = MotionVideoExporter(applicationContext)
        val audioMap = project.scenes.associate { it.id to motionStorage.sceneAudioFile(project.id, it.id) }.toMutableMap()
        audioMap[ProjectSceneAssembler.CTA_SCENE_ID] =
            motionStorage.sceneAudioFile(project.id, ProjectSceneAssembler.CTA_SCENE_ID)
        audioMap[ProjectSceneAssembler.BRAND_OUTRO_SCENE_ID] =
            motionStorage.brandOutroAudioFile(project.id)

        val rawMap = motionStorage.collectRawVideoFiles(project)
        val overlayImgMap = motionStorage.collectSceneOverlayImageFiles(project)
        val brandLogo = motionStorage.loadBrandLogoBitmap(brandOutro)
        val localOutFile = motionStorage.scheduledExportFile(post.id)

        val exportRes = exporter.exportToGallery(
            project = project,
            sceneAudioFiles = audioMap,
            rawVideoFiles = rawMap,
            sceneOverlayImageFiles = overlayImgMap,
            brandOutro = brandOutro,
            brandLogoBitmap = brandLogo,
            alsoSaveLocalCopy = localOutFile,
            onProgress = { _, _ -> }
        )

        if (exportRes.isFailure) {
            val msg = exportRes.exceptionOrNull()?.message ?: "خطا در رندر ویدئو"
            updateSchedule(motionStorage, scheduleId, ScheduleStatus.FAILED, msg, "")
            showNotification("خطا در زمان‌بندی انتشار", msg, null)
            return Result.failure()
        }

        if (post.publishMode == InstagramPublishMode.AUTO_GRAPH_API &&
            settings.instagramUserId.isNotBlank() &&
            settings.instagramAccessToken.isNotBlank()
        ) {
            val publisher = InstagramPublisher()
            val pubRes = publisher.publishReelViaGraphApi(
                igUserId = settings.instagramUserId,
                accessToken = settings.instagramAccessToken,
                mp4File = localOutFile,
                caption = post.caption,
                customUploadUrl = settings.videoUploadEndpoint,
                relayConfig = com.dadeyar.studio.network.GatewayRelayConfig.fromSettings(settings),
                onStep = {}
            )
            return if (pubRes.isSuccess) {
                val mediaId = pubRes.getOrThrow()
                val msg = "با موفقیت در پیج منتشر شد (شناسه: $mediaId)"
                updateSchedule(motionStorage, scheduleId, ScheduleStatus.PUBLISHED, msg, localOutFile.absolutePath)
                showNotification("ریلز منتشر شد ✅", "${post.projectTitle} روی پیج اینستاگرام منتشر شد.", null)
                Result.success()
            } else {
                val msg = pubRes.exceptionOrNull()?.message ?: "خطا در Graph API"
                updateSchedule(motionStorage, scheduleId, ScheduleStatus.FAILED, msg, localOutFile.absolutePath)
                val shareIntent = InstagramPublisher.buildDirectInstagramShareIntent(applicationContext, localOutFile, post.caption)
                showNotification("ارسال خودکار ناموفق — بزنید تا دستی بفرستید", msg, shareIntent)
                Result.failure()
            }
        } else {
            val msg = "ویدئو رندر شد؛ بزنید تا مستقیم وارد ریلز اینستاگرام شود (کپشن کپی می‌شود)."
            updateSchedule(motionStorage, scheduleId, ScheduleStatus.READY_FOR_TAP, msg, localOutFile.absolutePath)
            val shareIntent = InstagramPublisher.buildDirectInstagramShareIntent(applicationContext, localOutFile, post.caption)
            showNotification("زمان انتشار ریلز رسید! 🎬", "${post.projectTitle} آماده ارسال به اینستاگرام است.", shareIntent)
            return Result.success()
        }
    }

    private fun updateSchedule(
        storage: MotionStorage,
        id: String,
        status: ScheduleStatus,
        msg: String,
        filePath: String
    ) {
        val list = storage.loadScheduledPosts().map {
            if (it.id == id) it.copy(status = status, statusMessage = msg, exportedFilePath = filePath) else it
        }
        storage.saveScheduledPosts(list)
    }

    private fun showNotification(title: String, body: String, directIntent: Intent?) {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "dadeyar_motion_schedule"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(channelId, "زمان‌بندی انتشار اینستاگرام", NotificationManager.IMPORTANCE_HIGH)
            nm.createNotificationChannel(ch)
        }
        val targetIntent = directIntent ?: Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            applicationContext,
            title.hashCode(),
            targetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        nm.notify((System.currentTimeMillis() % 100000).toInt(), notif)
    }

    companion object {
        const val KEY_SCHEDULE_ID = "schedule_id"
    }
}
