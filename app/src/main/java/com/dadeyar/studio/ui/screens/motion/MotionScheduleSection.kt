package com.dadeyar.studio.ui.screens.motion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.motion.model.InstagramPublishMode
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.ScheduleStatus
import com.dadeyar.studio.motion.model.ScheduledPost
import com.dadeyar.studio.motion.network.InstagramPublisher
import com.dadeyar.studio.motion.storage.MotionStorage
import com.dadeyar.studio.motion.util.JalaliCalendar
import com.dadeyar.studio.motion.worker.InstagramScheduleWorker
import com.dadeyar.studio.ui.screens.tools.ToolSectionCard
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MotionCtaAndScheduleTab(
    project: MotionProject,
    settings: AppSettings,
    motionStorage: MotionStorage,
    scheduledPosts: List<ScheduledPost>,
    onUpdateProject: (MotionProject) -> Unit,
    onSchedulesChanged: (List<ScheduledPost>) -> Unit,
    isExporting: Boolean = false,
    exportProgress: Float = 0f,
    exportMsg: String? = null,
    lastExportedFile: File? = null,
    onStartExport: () -> Unit = {},
    onCancelExport: () -> Unit = {},
    onShareExported: (File) -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showJalaliPicker by remember { mutableStateOf(false) }
    var selectedPublishMode by remember {
        mutableStateOf(
            if (settings.instagramUserId.isNotBlank() && settings.instagramAccessToken.isNotBlank()) {
                InstagramPublishMode.AUTO_GRAPH_API
            } else {
                InstagramPublishMode.SMART_NOTIFY_REELS
            }
        )
    }

    ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) {
        Text("ساخت خروجی نهایی و ذخیره در گالری دستگاه (MP4)", style = MaterialTheme.typography.titleMedium)
        if (isExporting) {
            androidx.compose.material3.LinearProgressIndicator(progress = { exportProgress }, modifier = Modifier.fillMaxWidth())
            Text(exportMsg ?: "در حال رندر ویدئو...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            OutlinedButton(onClick = onCancelExport, modifier = Modifier.fillMaxWidth()) {
                Text("لغو فوری رندر")
            }
        } else {
            Button(onClick = onStartExport, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = Color.Black)
                Spacer(Modifier.width(6.dp))
                Text("خروجی نهایی MP4 و ذخیره در گالری (${project.aspectRatio.width}×${project.aspectRatio.height})", color = Color.Black)
            }
        }
        if (lastExportedFile != null && lastExportedFile.exists()) {
            com.dadeyar.studio.ui.components.InlineVideoPreviewCard(
                videoPath = lastExportedFile.absolutePath,
                titleFa = "پیش‌نمایش خروجی نهایی موشن‌گرافیک",
                onRegenerate = onStartExport
            )
            OutlinedButton(onClick = { onShareExported(lastExportedFile) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("اشتراک‌گذاری ویدئو")
            }
        }
    }

    ToolSectionCard {
        Text("سکانس پایانی کلمه کلیدی کامنت (Comment CTA)", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("فعال بودن سکانس خودکار دعوت به کامنت", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = project.commentCta.enabled,
                onCheckedChange = {
                    onUpdateProject(project.copy(commentCta = project.commentCta.copy(enabled = it)))
                }
            )
        }
        if (project.commentCta.enabled) {
            OutlinedTextField(
                value = project.commentCta.keyword,
                onValueChange = {
                    onUpdateProject(project.copy(commentCta = project.commentCta.copy(keyword = it)))
                },
                label = { Text("کلمه کلیدی (مثلاً: ربات)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = project.commentCta.headline,
                onValueChange = {
                    onUpdateProject(project.copy(commentCta = project.commentCta.copy(headline = it)))
                },
                label = { Text("تیتر کارت دعوت") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = project.commentCta.messageTemplate,
                onValueChange = {
                    onUpdateProject(project.copy(commentCta = project.commentCta.copy(messageTemplate = it)))
                },
                label = { Text("متن زیرنویس و نریشن ({keyword})") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    ToolSectionCard {
        val currentOutro = project.resolveBrandOutro(
            com.dadeyar.studio.motion.model.BrandOutroConfig(
                enabled = false,
                brandTitle = settings.defaultBrandName,
                pageHandle = settings.defaultBrandHandle,
                customImagePath = settings.defaultBrandLogoPath
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("معرفی پایانی برند (Brand Outro)", style = MaterialTheme.typography.titleMedium)
            Switch(
                checked = currentOutro.enabled,
                onCheckedChange = { enabled ->
                    onUpdateProject(
                        project.copy(
                            brandOutro = currentOutro.copy(
                                enabled = enabled,
                                brandTitle = if (enabled && currentOutro.brandTitle.isBlank()) settings.defaultBrandName else currentOutro.brandTitle,
                                pageHandle = if (enabled && currentOutro.pageHandle.isBlank()) settings.defaultBrandHandle else currentOutro.pageHandle
                            )
                        )
                    )
                }
            )
        }
        if (currentOutro.enabled) {
            OutlinedTextField(
                value = currentOutro.brandTitle,
                onValueChange = { onUpdateProject(project.copy(brandOutro = currentOutro.copy(brandTitle = it))) },
                label = { Text("نام برند پایانی") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = currentOutro.pageHandle,
                onValueChange = { onUpdateProject(project.copy(brandOutro = currentOutro.copy(pageHandle = it))) },
                label = { Text("آدرس پیج / وب‌سایت برند") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = project.instagramCaption,
            onValueChange = { onUpdateProject(project.copy(instagramCaption = it)) },
            label = { Text("کپشن اینستاگرام و هشتگ‌ها") },
            modifier = Modifier.fillMaxWidth()
        )
    }

    ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
        Text("زمان‌بندی انتشار خودکار با تقویم شمسی 🗓️", style = MaterialTheme.typography.titleMedium)
        Text(
            "می‌توانید پروژه را برای تاریخ و ساعت دقیق تهران زمان‌بندی کنید تا سر وقت رندر شده و به اینستاگرام ارسال شود (یا با اعلان هوشمند باز شود).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InstagramPublishMode.entries.forEach { mode ->
                FilterChip(
                    selected = selectedPublishMode == mode,
                    onClick = { selectedPublishMode = mode },
                    label = { Text(mode.titleFa) }
                )
            }
        }

        Button(
            onClick = { showJalaliPicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Color.Black)
            Spacer(Modifier.width(6.dp))
            Text("انتخاب تاریخ شمسی و زمان‌بندی انتشار", color = Color.Black)
        }
    }

    if (scheduledPosts.isNotEmpty()) {
        ToolSectionCard {
            Text("صف زمان‌بندی انتشار (${scheduledPosts.size})", style = MaterialTheme.typography.titleMedium)
            scheduledPosts.forEach { post ->
                ToolSectionCard(accent = Color(0xFF334155)) {
                    Text(post.projectTitle, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${post.jalaliDateText} — ساعت ${post.tehranTimeText} • ${post.status.titleFa}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(post.statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (post.status == ScheduleStatus.SCHEDULED && post.workRequestId.isNotBlank()) {
                            OutlinedButton(onClick = {
                                runCatching {
                                    WorkManager.getInstance(context).cancelWorkById(UUID.fromString(post.workRequestId))
                                }
                                val next = scheduledPosts.map {
                                    if (it.id == post.id) it.copy(status = ScheduleStatus.CANCELLED, statusMessage = "توسط کاربر لغو شد") else it
                                }
                                motionStorage.saveScheduledPosts(next)
                                onSchedulesChanged(next)
                            }) {
                                Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("لغو")
                            }
                        }
                        val exported = post.exportedFilePath.takeIf { it.isNotBlank() }?.let(::File)
                        if (exported != null && exported.exists()) {
                            OutlinedButton(onClick = {
                                val intent = InstagramPublisher.buildDirectInstagramShareIntent(context, exported, post.caption)
                                context.startActivity(intent)
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ارسال به اینستاگرام")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showJalaliPicker) {
        JalaliDateTimePickerDialog(
            initial = JalaliCalendar.fromTehranEpochMillis(System.currentTimeMillis() + 3_600_000L),
            onDismiss = { showJalaliPicker = false },
            onConfirm = { jdt ->
                showJalaliPicker = false
                val targetMs = JalaliCalendar.toTehranEpochMillis(jdt)
                val delayMs = (targetMs - System.currentTimeMillis()).coerceAtLeast(15_000L)
                val schedId = UUID.randomUUID().toString()
                val req = OneTimeWorkRequestBuilder<InstagramScheduleWorker>()
                    .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                    .setInputData(Data.Builder().putString(InstagramScheduleWorker.KEY_SCHEDULE_ID, schedId).build())
                    .build()

                WorkManager.getInstance(context).enqueue(req)

                val item = ScheduledPost(
                    id = schedId,
                    projectId = project.id,
                    projectTitle = project.title,
                    caption = project.instagramCaption,
                    jalaliDateText = jdt.date.formatFullPersian(),
                    tehranTimeText = jdt.formatTimePersian(),
                    scheduledEpochMillis = targetMs,
                    publishMode = selectedPublishMode,
                    workRequestId = req.id.toString()
                )
                val next = listOf(item) + scheduledPosts
                motionStorage.saveScheduledPosts(next)
                onSchedulesChanged(next)
                onShowMessage("زمان‌بندی برای ${jdt.formatFullTehran()} ثبت شد ✅")
            }
        )
    }
}
