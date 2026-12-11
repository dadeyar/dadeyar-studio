package com.dadeyar.studio.ui.screens.tools

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.engine.PreviewAudioPlayer
import com.dadeyar.studio.engine.VideoSkillLearner
import com.dadeyar.studio.motion.model.LearnedVideoSkill
import com.dadeyar.studio.motion.storage.CreativeLibraryStorage
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.StudioAiWorkflows
import com.dadeyar.studio.ui.components.InlineVideoPreviewCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoSkillWorkshopScreen(
    settings: AppSettings,
    storage: StudioStorage,
    aiService: AiProviderService,
    onCreateMotionProjectFromSkill: (skill: LearnedVideoSkill, applyTheme: Boolean, applyTemplate: Boolean) -> Unit,
    onSendSkillToAgent: (skill: LearnedVideoSkill) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val library = remember(context) { CreativeLibraryStorage(context) }
    val learner = remember(aiService) { VideoSkillLearner(aiService, StudioAiWorkflows(aiService)) }

    var skills by remember { mutableStateOf(library.loadSkills()) }
    var pickedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var pickedVideoName by remember { mutableStateOf("") }
    var customSkillName by remember { mutableStateOf("") }
    var isLearning by remember { mutableStateOf(false) }
    var learnProgress by remember { mutableFloatStateOf(0f) }
    var learnMsg by remember { mutableStateOf<String?>(null) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    val musicPlayer = remember { PreviewAudioPlayer() }
    var playingMusicSkillId by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) {
        onDispose { musicPlayer.stop() }
    }
    var pendingExportSkill by remember { mutableStateOf<LearnedVideoSkill?>(null) }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            pickedVideoUri = uri
            pickedVideoName = VideoSkillUiHelper.resolveDisplayName(context, uri)
            if (customSkillName.isBlank()) {
                customSkillName = pickedVideoName.substringBeforeLast('.')
            }
            statusNotice = "ویدئوی «$pickedVideoName» انتخاب شد ✅"
        }
    }

    val importSkillPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        }.onSuccess { rawText ->
            library.parseImportedSkillJson(rawText).onSuccess { imported ->
                skills = library.upsertSkill(imported)
                statusNotice = "مهارت «${imported.nameFa}» با موفقیت ایمپورت و به کتابخانه اضافه شد ✅"
            }.onFailure { err ->
                statusNotice = "فایل مهارت معتبر نیست: ${err.localizedMessage ?: "خطای JSON"}"
            }
        }.onFailure {
            statusNotice = "خواندن فایل انتخاب‌شده ناموفق بود."
        }
    }

    val exportSkillLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { destUri: Uri? ->
        val target = pendingExportSkill ?: return@rememberLauncherForActivityResult
        pendingExportSkill = null
        if (destUri == null) return@rememberLauncherForActivityResult
        runCatching {
            val payload = library.exportSkillToJsonString(target)
            context.contentResolver.openOutputStream(destUri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(payload) }
        }.onSuccess {
            statusNotice = "فایل مهارت «${target.nameFa}» روی دستگاه ذخیره شد ✅"
        }.onFailure {
            statusNotice = "خطا در ذخیره فایل مهارت."
        }
    }

    ToolStudioScaffold(
        title = "کارگاه مهارت‌آموزی از ویدئو (Skill Workshop)",
        subtitle = "آموزش سبک ساخت ویدئو از روی نمونه (تفکیک تم و قالب) + ذخیره، اشتراک‌گذاری و Import/Export",
        snackbarHostState = snackbar,
        onBack = onBack
    ) {
        statusNotice?.let { msg ->
            ToolSectionCard(accent = Color(0xFF34D399).copy(alpha = 0.4f)) {
                Text(msg, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF6EE7B7))
            }
        }

        ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
            Text("۱) ورودی ویدئو یا موشن‌گرافیک نمونه", style = MaterialTheme.typography.titleMedium)
            Text(
                "اپ به‌صورت خودکار تصاویر و فریم‌ها، رنگ‌بندی، تایپوگرافی، ترنزیشن، سرعت سکانس‌ها و ریتم صوت/آهنگ ویدئوی نمونه را یاد گرفته و یک Skill جدید شامل دو بخش مجزای «تم (Theme)» و «قالب (Template)» می‌سازد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = customSkillName,
                onValueChange = { customSkillName = it },
                label = { Text("نام دلخواه مهارت (Skill)") },
                placeholder = { Text("مثلاً: سبک ریلز مینیمال آموزشی") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = !isLearning,
                    onClick = { videoPicker.launch(arrayOf("video/*")) }
                ) {
                    Icon(Icons.Rounded.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedVideoName.isBlank()) "انتخاب ویدئوی نمونه از دستگاه" else pickedVideoName)
                }

                OutlinedButton(
                    enabled = !isLearning,
                    onClick = { importSkillPicker.launch(arrayOf("application/json", "text/plain", "*/*")) }
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("وارد کردن مهارت (Import)")
                }
            }

            if (isLearning) {
                LinearProgressIndicator(progress = { learnProgress }, modifier = Modifier.fillMaxWidth())
                Text(learnMsg ?: "در حال تحلیل فریم‌ها و ساختار ویدئو...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }

            Button(
                enabled = pickedVideoUri != null && !isLearning,
                onClick = {
                    val uri = pickedVideoUri ?: return@Button
                    scope.launch {
                        isLearning = true
                        learnProgress = 0.05f
                        learnMsg = "آغاز یادگیری مهارت از ویدئو..."
                        val persistVideoFile = library.createSkillVideoFile()
                        val persistAudioFile = library.createCustomMusicWavFile(UUID.randomUUID().toString())
                        val persistBadgeFile = library.createSkillVisualFile("png")
                        val res = learner.learnSkillFromVideo(
                            context = context,
                            videoUri = uri,
                            videoDisplayName = pickedVideoName.ifBlank { "sample_video.mp4" },
                            customSkillName = customSkillName,
                            settings = settings,
                            workDir = storage.mediaDir("skill_workshop"),
                            persistSourceVideoTo = persistVideoFile,
                            persistAudioMusicTo = persistAudioFile,
                            persistVisualBadgeTo = persistBadgeFile,
                            onProgress = { p, m ->
                                learnProgress = p
                                learnMsg = m
                            }
                        )
                        isLearning = false
                        res.onSuccess { learned ->
                            skills = library.upsertSkill(learned)
                            val musicNote = if (learned.musicRecipe?.isCopiedFromVideo == true) " + موسیقی واقعی کپی‌شده در مخزن" else ""
                            statusNotice = "مهارت جدید «${learned.nameFa}» همراه با پروفایل انیمیشن، پیش‌نمایش ویدئو$musicNote ثبت شد ✅"
                        }.onFailure { err ->
                            statusNotice = err.localizedMessage ?: "خطا در تحلیل ویدئوی نمونه"
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLearning) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                    Spacer(Modifier.width(8.dp))
                    Text("در حال یادگیری از ویدئو...", color = Color.Black)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("آموزش مهارت جدید (استخراج تم + قالب)", color = Color.Black)
                }
            }
        }

        val savedSampleCount = remember(skills) {
            skills.count { it.sourceVideoLocalPath.isNotBlank() && File(it.sourceVideoLocalPath).exists() }
        }
        Text(
            "۲) کتابخانه مهارت‌های آموخته‌شده (${skills.size} مهارت • $savedSampleCount کلیپ در بانک ویدئو)",
            style = MaterialTheme.typography.titleLarge
        )
        if (skills.isEmpty()) {
            ToolSectionCard {
                Text(
                    "هنوز مهارتی ساخته یا وارد نشده است. یک ویدئوی نمونه انتخاب کنید یا فایل مهارت (.dyvskill.json) را Import نمایید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            skills.forEach { sk ->
                val isPlayingAudio = playingMusicSkillId == sk.id
                LearnedSkillCard(
                    skill = sk,
                    isPlayingAudio = isPlayingAudio,
                    onTogglePlayMusic = {
                        val recipe = sk.musicRecipe ?: return@LearnedSkillCard
                        if (isPlayingAudio) {
                            musicPlayer.stop()
                            playingMusicSkillId = null
                        } else {
                            playingMusicSkillId = sk.id
                            scope.launch {
                                val wavFile = recipe.wavFilePath.takeIf { it.isNotBlank() }?.let(::File)
                                    ?.takeIf { it.exists() && it.length() > 44L }
                                if (wavFile != null) {
                                    musicPlayer.play(wavFile) { playingMusicSkillId = null }
                                } else {
                                    val rendered = withContext(Dispatchers.IO) {
                                        val tmp = File(context.cacheDir, "skill_mus_${sk.id}.wav")
                                        com.dadeyar.studio.engine.ParametricMusicEngine.renderRecipeToWavFile(recipe, tmp, 6f, stereo = true)
                                    }
                                    musicPlayer.play(rendered) { playingMusicSkillId = null }
                                }
                            }
                        }
                    },
                    onApplyThemeOnly = { onCreateMotionProjectFromSkill(sk, true, false) },
                    onApplyTemplateOnly = { onCreateMotionProjectFromSkill(sk, false, true) },
                    onApplyFullSkill = { onCreateMotionProjectFromSkill(sk, true, true) },
                    onOpenInAgent = { onSendSkillToAgent(sk) },
                    onExportToDevice = {
                        pendingExportSkill = sk
                        val safeName = sk.nameFa.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_').ifBlank { "skill" }
                        exportSkillLauncher.launch("${safeName}.dyvskill.json")
                    },
                    onShareSkill = {
                        runCatching {
                            val file = library.writeSkillShareFile(sk)
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_SUBJECT, "مهارت ویدئویی داده‌یار: ${sk.nameFa}")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری مهارت"))
                        }.onFailure { statusNotice = "خطا در اشتراک‌گذاری مهارت" }
                    },
                    onDelete = {
                        skills = library.deleteSkill(sk.id)
                        statusNotice = "مهارت «${sk.nameFa}» حذف شد."
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LearnedSkillCard(
    skill: LearnedVideoSkill,
    isPlayingAudio: Boolean = false,
    onTogglePlayMusic: () -> Unit = {},
    onApplyThemeOnly: () -> Unit,
    onApplyTemplateOnly: () -> Unit,
    onApplyFullSkill: () -> Unit,
    onOpenInAgent: () -> Unit,
    onExportToDevice: () -> Unit,
    onShareSkill: () -> Unit,
    onDelete: () -> Unit
) {
    val t = skill.themeSpec
    val b = skill.templateBlueprint

    ToolSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(skill.nameFa, style = MaterialTheme.typography.titleMedium)
                Text(
                    "منبع: ${skill.sourceVideoName.ifBlank { "واردشده" }} • ${b.aspectRatio.labelFa}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف مهارت", tint = MaterialTheme.colorScheme.error)
            }
        }

        if (skill.sourceSummaryFa.isNotBlank()) {
            Text(skill.sourceSummaryFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        val srcVidFile = skill.sourceVideoLocalPath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() && it.length() > 0L }
        if (srcVidFile != null) {
            var showSourcePreview by remember(skill.id) { mutableStateOf(false) }
            OutlinedButton(onClick = { showSourcePreview = !showSourcePreview }) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (showSourcePreview) "بستن پیش‌نمایش ویدئوی الگو" else "پیش‌نمایش ویدئوی اصلی الگو قبل از انتخاب")
            }
            if (showSourcePreview) {
                InlineVideoPreviewCard(
                    videoPath = srcVidFile.absolutePath,
                    titleFa = "پیش‌نمایش ویدئوی نمونه: ${skill.sourceVideoName.ifBlank { skill.nameFa }}"
                )
            }
        }

        // Part 1: THEME SECTION
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(t.accentPrimary).copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(Color(t.bgTop), Color(t.bgMid), Color(t.bgBottom))))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = Color(t.accentPrimary), modifier = Modifier.size(18.dp))
                    Text("قسمت ۱ — تم مهارت: ${t.titleFa}", style = MaterialTheme.typography.titleSmall, color = Color(t.textPrimary))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(16.dp).clip(CircleShape).background(Color(t.bgMid)).border(1.dp, Color(t.textPrimary).copy(alpha = 0.4f), CircleShape))
                    Box(Modifier.size(16.dp).clip(CircleShape).background(Color(t.accentPrimary)))
                    Box(Modifier.size(16.dp).clip(CircleShape).background(Color(t.accentSecondary)))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${t.styleBadgeFa} • ${t.pattern.titleFa} • ${t.subtitleStyleTagFa}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(t.textSecondary)
                    )
                }
                if (t.typographyNoteFa.isNotBlank() || skill.audioMusicAnalysisFa.isNotBlank()) {
                    Text(
                        listOfNotNull(t.typographyNoteFa.takeIf { it.isNotBlank() }, skill.audioMusicAnalysisFa.takeIf { it.isNotBlank() }).joinToString(" | "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(t.textSecondary)
                    )
                }
            }
        }

        // Part 2: TEMPLATE BLUEPRINT SECTION
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.ViewCarousel, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text("قسمت ۲ — قالب مهارت: ${b.nameFa} (${b.slots.size} بخش)", style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    "ترنزیشن: ${b.transitionStyle.titleFa} • میانگین هر سکانس: ${"%.1f".format(b.avgShotDurationSec)}ثانیه • موسیقی: ${b.preferredBgmStyle.titleFa}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    b.slots.forEach { slot ->
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(
                                    "${slot.orderIndex + 1}. ${slot.roleNameFa} (${slot.template.titleFa} • ${"%.1f".format(slot.recommendedDurationSec)}s)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }
        }

        val motionProfile = skill.themeSpec.motionProfile ?: skill.templateBlueprint.motionProfile
        val skillMusic = skill.musicRecipe
        if (motionProfile != null || skillMusic != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("قسمت ۳ — منطق انیمیشن، هویت بصری و موسیقی ویدئو", style = MaterialTheme.typography.titleSmall)
                    motionProfile?.let { mp ->
                        Text(
                            "انیمیشن: ${mp.easingStyle.titleFa} • ورود: ${mp.entranceDirection.titleFa} • المان‌ها: ${mp.shapeMotif.titleFa}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (mp.identityDescriptionFa.isNotBlank()) {
                            Text("هویت و سوژه: ${mp.identityDescriptionFa}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (mp.presentationLogicFa.isNotBlank()) {
                            Text("منطق ارائه و حرکت: ${mp.presentationLogicFa}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (mp.animationNotesFa.isNotBlank()) {
                            Text("جزئیات حس حرکت: ${mp.animationNotesFa}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    skillMusic?.let { mr ->
                        OutlinedButton(onClick = onTogglePlayMusic) {
                            Icon(
                                if (isPlayingAudio) Icons.Rounded.Stop else Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when {
                                    isPlayingAudio -> "توقف پخش موسیقی مهارت"
                                    mr.isCopiedFromVideo -> "پخش موسیقی واقعی استخراج‌شده (${mr.titleFa}) 🎵"
                                    else -> "پخش موسیقی الهام‌گرفته (${mr.bpm.toInt()} BPM)"
                                }
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = onOpenInAgent) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("ساخت با ایجنت از روی این مهارت", color = Color.Black)
            }
            OutlinedButton(onClick = onApplyFullSkill) {
                Text("استودیو (تم + قالب)")
            }
            OutlinedButton(onClick = onApplyThemeOnly) {
                Text("فقط تم مهارت")
            }
            OutlinedButton(onClick = onApplyTemplateOnly) {
                Text("فقط قالب مهارت")
            }
            OutlinedButton(onClick = onExportToDevice) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("ذخیره/Export")
            }
            OutlinedButton(onClick = onShareSkill) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("اشتراک‌گذاری")
            }
        }
    }
}

private object VideoSkillUiHelper {
    fun resolveDisplayName(context: android.content.Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) return c.getString(0).orEmpty()
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "sample_video.mp4"
    }
}
