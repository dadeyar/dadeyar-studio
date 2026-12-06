package com.dadeyar.studio.ui.screens.commercial

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.media3.common.util.UnstableApi
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.BgmStyle
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.ProjectStage
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.data.SceneAudioChoice
import com.dadeyar.studio.data.SceneItem
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.data.VoiceEffectPreset
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.CommercialVideoMerger
import com.dadeyar.studio.engine.FlowDownloadsHelper
import com.dadeyar.studio.engine.LipSyncVoiceReplacer
import com.dadeyar.studio.engine.PreviewAudioPlayer
import com.dadeyar.studio.engine.ProductImageEnhancer
import com.dadeyar.studio.engine.RecentDeviceVideo
import com.dadeyar.studio.engine.VideoAudioMuxer
import com.dadeyar.studio.engine.VoiceEffectsProcessor
import com.dadeyar.studio.network.CommercialScenarioEngine
import com.dadeyar.studio.network.StudioAiWorkflows
import com.dadeyar.studio.ui.components.HelpInfoButton
import com.dadeyar.studio.ui.components.HelpTopic
import com.dadeyar.studio.ui.components.InlineVideoPreviewCard
import com.dadeyar.studio.ui.screens.tools.ToolSectionCard
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun WizardStep5Scenario(
    settings: AppSettings,
    project: StudioProject,
    character: CharacterPreset?,
    environment: EnvironmentPreset?,
    product: ProductAsset?,
    scenarioEngine: CommercialScenarioEngine,
    workflows: StudioAiWorkflows,
    onUpdate: (StudioProject) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isBusy by remember { mutableStateOf(false) }

    ToolSectionCard {
        Text("گام ۵: سناریو، دیالوگ اعراب‌گذاری‌شده و مدیریت سکانس‌ها", style = MaterialTheme.typography.titleLarge)
        Text(
            "قانون طلایی تست: در شات‌های ۸ ثانیه‌ای با حرکت حداکثر ۶ تا ۸ کلمه، و در شات‌های تمام‌صحبت ۱۲ تا ۱۵ کلمه بنویسید.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                enabled = !isBusy,
                onClick = {
                    scope.launch {
                        isBusy = true
                        val res = scenarioEngine.generateCommercialScenario(
                            settings = settings,
                            productName = product?.name ?: project.name,
                            clientName = project.clientName,
                            briefGoalFa = project.briefGoalFa,
                            aspectRatio = project.aspectRatio,
                            targetDurationSec = project.targetDurationSec,
                            voiceModeIsFlowLipSync = project.voiceModeIsFlowLipSync,
                            character = character,
                            environment = environment,
                            product = product,
                            outfitOverrideEn = project.characterOutfitOverrideEn,
                            outfitOverrideFa = project.characterOutfitOverrideFa
                        )
                        isBusy = false
                        res.onSuccess { scenes ->
                            onUpdate(project.copy(scenes = scenes, stage = ProjectStage.SCENARIO_READY))
                            onShowMessage("${scenes.size} شات استاندارد تولید شد ✅")
                        }.onFailure { err ->
                            onShowMessage(err.localizedMessage ?: "خطا در تولید سناریو")
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                else Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black)
                Spacer(Modifier.width(6.dp))
                Text("تولید سناریوی هوشمند", color = Color.Black)
            }

            OutlinedButton(
                enabled = project.scenes.isNotEmpty(),
                onClick = {
                    val shareTxt = buildString {
                        appendLine("سناریوی پیشنهادی تبلیغ: ${project.name}")
                        if (project.clientName.isNotBlank()) appendLine("مشتری: ${project.clientName}")
                        appendLine()
                        project.scenes.forEachIndexed { i, sc ->
                            appendLine("شات ${i + 1} (${sc.title}):")
                            appendLine("دیالوگ: ${sc.dialogueFaDiacritized}")
                            appendLine()
                        }
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareTxt)
                    }
                    context.startActivity(Intent.createChooser(intent, "ارسال سناریو برای تایید مشتری"))
                }
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("ارسال به مشتری")
            }
        }

        OutlinedButton(onClick = {
            val nextIdx = project.scenes.size + 1
            val newScene = SceneItem(orderIndex = project.scenes.size, title = "شات $nextIdx")
            onUpdate(project.copy(scenes = project.scenes + newScene))
        }) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("افزودن سکانس جدید")
        }
    }

    project.scenes.forEachIndexed { idx, scene ->
        val words = CommercialScenarioEngine.countPersianWords(scene.dialogueFaDiacritized)
        val limit = CommercialScenarioEngine.wordCountLimitForShot(scene.hasAction)
        val wordStatusColor = if (words == 0 || words in limit) Color(0xFF34D399) else Color(0xFFFBBF24)

        ToolSectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("شات ${idx + 1}: ${scene.title}", style = MaterialTheme.typography.titleMedium)
                Row {
                    IconButton(enabled = idx > 0, onClick = {
                        val mutable = project.scenes.toMutableList()
                        val item = mutable.removeAt(idx)
                        mutable.add(idx - 1, item)
                        onUpdate(project.copy(scenes = mutable))
                    }) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "بالا") }

                    IconButton(enabled = idx < project.scenes.lastIndex, onClick = {
                        val mutable = project.scenes.toMutableList()
                        val item = mutable.removeAt(idx)
                        mutable.add(idx + 1, item)
                        onUpdate(project.copy(scenes = mutable))
                    }) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "پایین") }

                    IconButton(onClick = {
                        onUpdate(project.copy(scenes = project.scenes.filterNot { it.id == scene.id }))
                    }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error) }
                }
            }

            OutlinedTextField(
                value = scene.title,
                onValueChange = { v ->
                    val list = project.scenes.toMutableList().also { it[idx] = scene.copy(title = v) }
                    onUpdate(project.copy(scenes = list))
                },
                label = { Text("عنوان سکانس") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("همراه با اکشن/حرکت محصول در شات (محدودیت ۶–۸ کلمه)", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = scene.hasAction,
                    onCheckedChange = { act ->
                        val updatedPrompt = CommercialScenarioEngine.buildFlowShotPrompt(
                            shotIndex = idx + 1,
                            aspectRatio = project.aspectRatio,
                            characterDesc = character?.flowPromptEn.orEmpty(),
                            environmentDesc = environment?.flowPromptEn.orEmpty(),
                            productName = product?.name ?: project.name,
                            visualActionEn = scene.visualActionEn,
                            dialogueFaDiacritized = scene.dialogueFaDiacritized,
                            voiceModeIsFlowLipSync = project.voiceModeIsFlowLipSync
                        )
                        val list = project.scenes.toMutableList().also {
                            it[idx] = scene.copy(hasAction = act, flowShotPromptEn = updatedPrompt)
                        }
                        onUpdate(project.copy(scenes = list))
                    }
                )
            }

            OutlinedTextField(
                value = scene.dialogueFaDiacritized,
                onValueChange = { d ->
                    val updatedPrompt = CommercialScenarioEngine.buildFlowShotPrompt(
                        shotIndex = idx + 1,
                        aspectRatio = project.aspectRatio,
                        characterDesc = character?.flowPromptEn.orEmpty(),
                        environmentDesc = environment?.flowPromptEn.orEmpty(),
                        productName = product?.name ?: project.name,
                        visualActionEn = scene.visualActionEn,
                        dialogueFaDiacritized = d,
                        voiceModeIsFlowLipSync = project.voiceModeIsFlowLipSync
                    )
                    val list = project.scenes.toMutableList().also {
                        it[idx] = scene.copy(dialogueFaDiacritized = d, flowShotPromptEn = updatedPrompt)
                    }
                    onUpdate(project.copy(scenes = list))
                },
                label = { Text("دیالوگ یا متن گوینده فارسی (با اعراب)") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "تعداد کلمه: $words (بازه پیشنهادی: ${limit.first} تا ${limit.last})",
                    style = MaterialTheme.typography.labelSmall,
                    color = wordStatusColor
                )
                OutlinedButton(
                    enabled = scene.dialogueFaDiacritized.isNotBlank() && !isBusy,
                    onClick = {
                        scope.launch {
                            isBusy = true
                            val res = workflows.diacritizePersianForSpeech(settings, scene.dialogueFaDiacritized)
                            isBusy = false
                            res.onSuccess { diacritized ->
                                val d = diacritized.trim()
                                val updatedPrompt = CommercialScenarioEngine.buildFlowShotPrompt(
                                    shotIndex = idx + 1,
                                    aspectRatio = project.aspectRatio,
                                    characterDesc = character?.flowPromptEn.orEmpty(),
                                    environmentDesc = environment?.flowPromptEn.orEmpty(),
                                    productName = product?.name ?: project.name,
                                    visualActionEn = scene.visualActionEn,
                                    dialogueFaDiacritized = d,
                                    voiceModeIsFlowLipSync = project.voiceModeIsFlowLipSync
                                )
                                val list = project.scenes.toMutableList().also {
                                    it[idx] = scene.copy(dialogueFaDiacritized = d, flowShotPromptEn = updatedPrompt)
                                }
                                onUpdate(project.copy(scenes = list))
                            }.onFailure { onShowMessage(it.localizedMessage ?: "خطا در اعراب‌گذاری") }
                        }
                    }
                ) {
                    Text("اعراب‌گذاری هوشمند")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WizardStep6FlowShots(
    settings: AppSettings,
    storage: StudioStorage,
    project: StudioProject,
    character: CharacterPreset?,
    environment: EnvironmentPreset?,
    product: ProductAsset?,
    scenarioEngine: CommercialScenarioEngine,
    onSettingsAutoUpdated: (AppSettings) -> Unit = {},
    onUpdate: (StudioProject) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var pickingSceneIdx by remember { mutableStateOf<Int?>(null) }
    var recentDownloadsDialogForIdx by remember { mutableStateOf<Int?>(null) }
    var shotGenTargetIdx by remember { mutableStateOf<Int?>(null) }
    var recentVideos by remember { mutableStateOf<List<RecentDeviceVideo>>(emptyList()) }
    var checkingQualityIdx by remember { mutableStateOf<Int?>(null) }

    val clipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val idx = pickingSceneIdx ?: return@rememberLauncherForActivityResult
        pickingSceneIdx = null
        if (uri == null || idx !in project.scenes.indices) return@rememberLauncherForActivityResult
        scope.launch {
            val out = File(storage.mediaDir("flow_clips"), "shot_${idx + 1}_${System.currentTimeMillis()}.mp4")
            ProductImageEnhancer.copyUriToFile(context, uri, out).onSuccess { file ->
                val list = project.scenes.toMutableList().also {
                    it[idx] = it[idx].copy(renderedClipPath = file.absolutePath, isCompletedInFlow = true)
                }
                onUpdate(project.copy(scenes = list, stage = ProjectStage.FLOW_IN_PROGRESS))
                onShowMessage("کلیپ شات ${idx + 1} اضافه شد ✅")
            }.onFailure { onShowMessage(it.localizedMessage ?: "خطا در کپی کلیپ") }
        }
    }

    ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("گام ۶: ساخت کلیپ‌های شات (آفلاین / AI رایگان یا Flow)", style = MaterialTheme.typography.titleLarge)
            HelpInfoButton(HelpTopic.VIDEO_4_METHODS)
        }
        Text(
            "می‌توانید مستقیم با دکمه «ساخت ویدئو بدون Flow» هر شات را با ۴ روش بسازید و پیش‌نمایش و زوم آن را همین‌جا ببینید، یا از Google Flow کلیپ وارد کنید.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(onClick = {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://flow.google.com")))
            }.onFailure { onShowMessage("مرورگر باز نشد.") }
        }) {
            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("باز کردن سایت Google Flow (اختیاری)")
        }
    }

    project.scenes.forEachIndexed { idx, scene ->
        val prompt = scene.flowShotPromptEn.ifBlank {
            CommercialScenarioEngine.buildFlowShotPrompt(
                shotIndex = idx + 1,
                aspectRatio = project.aspectRatio,
                characterDesc = character?.flowPromptEn.orEmpty(),
                environmentDesc = environment?.flowPromptEn.orEmpty(),
                productName = product?.name ?: project.name,
                visualActionEn = scene.visualActionEn.ifBlank { "Medium shot presenting the product warmly" },
                dialogueFaDiacritized = scene.dialogueFaDiacritized,
                voiceModeIsFlowLipSync = project.voiceModeIsFlowLipSync
            )
        }
        val hasClip = scene.renderedClipPath.isNotBlank() && File(scene.renderedClipPath).exists()

        ToolSectionCard(accent = if (hasClip) Color(0xFF10B981) else Color(0xFF334155)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("شات ${idx + 1}: ${scene.title}", style = MaterialTheme.typography.titleMedium)
                if (hasClip) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF34D399))
                }
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = { p ->
                    val list = project.scenes.toMutableList().also { it[idx] = scene.copy(flowShotPromptEn = p) }
                    onUpdate(project.copy(scenes = list))
                },
                label = { Text("پرامپت آماده برای کپی در Google Flow") },
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { shotGenTargetIdx = idx }) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ساخت ویدئو بدون Flow (آفلاین / AI رایگان)", color = Color.Black)
                }

                OutlinedButton(onClick = {
                    clipboard.setText(AnnotatedString(prompt))
                    onShowMessage("پرامپت شات ${idx + 1} کپی شد ✅")
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("کپی پرامپت Flow")
                }

                OutlinedButton(onClick = {
                    scope.launch {
                        recentVideos = FlowDownloadsHelper.getRecentVideos(context, limit = 10)
                        recentDownloadsDialogForIdx = idx
                    }
                }) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("انتخاب از دانلودها")
                }

                OutlinedButton(onClick = {
                    pickingSceneIdx = idx
                    clipPicker.launch(arrayOf("video/*"))
                }) {
                    Text("فایل دیگر")
                }
            }

            if (hasClip) {
                InlineVideoPreviewCard(
                    videoPath = scene.renderedClipPath,
                    titleFa = "پیش‌نمایش شات ${idx + 1}: ${scene.title}",
                    onRegenerate = { shotGenTargetIdx = idx },
                    onDelete = {
                        val list = project.scenes.toMutableList().also {
                            it[idx] = it[idx].copy(
                                renderedClipPath = "",
                                isCompletedInFlow = false,
                                qualityPassed = null,
                                qualityCheckNote = ""
                            )
                        }
                        onUpdate(project.copy(scenes = list))
                        onShowMessage("کلیپ شات ${idx + 1} حذف شد.")
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "کلیپ متصل شد: ${File(scene.renderedClipPath).name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF34D399),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        enabled = checkingQualityIdx == null,
                        onClick = {
                            scope.launch {
                                checkingQualityIdx = idx
                                val res = scenarioEngine.inspectFlowClipQuality(
                                    context = context,
                                    settings = settings,
                                    clipFile = File(scene.renderedClipPath),
                                    characterSummary = character?.appearanceSummaryFa.orEmpty(),
                                    productName = product?.name ?: project.name
                                )
                                checkingQualityIdx = null
                                res.onSuccess { qc ->
                                    val list = project.scenes.toMutableList().also {
                                        it[idx] = scene.copy(qualityPassed = qc.passed, qualityCheckNote = qc.noteFa)
                                    }
                                    onUpdate(project.copy(scenes = list))
                                }.onFailure { onShowMessage(it.localizedMessage ?: "خطا در کنترل کیفیت") }
                            }
                        }
                    ) {
                        if (checkingQualityIdx == idx) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("کنترل کیفیت با AI")
                    }
                }
                if (scene.qualityCheckNote.isNotBlank()) {
                    Text(
                        scene.qualityCheckNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (scene.qualityPassed == true) Color(0xFF6EE7B7) else Color(0xFFFBBF24)
                    )
                }
            }
        }
    }

    if (recentDownloadsDialogForIdx != null) {
        val targetIdx = recentDownloadsDialogForIdx!!
        AlertDialog(
            onDismissRequest = { recentDownloadsDialogForIdx = null },
            title = { Text("انتخاب از ویدئوهای اخیر دستگاه (Downloads)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (recentVideos.isEmpty()) {
                        Text("ویدئوی اخیری در گالری یافت نشد. از دکمه «فایل دیگر» استفاده کنید.")
                    } else {
                        recentVideos.forEach { vid ->
                            OutlinedButton(
                                onClick = {
                                    recentDownloadsDialogForIdx = null
                                    scope.launch {
                                        val out = File(storage.mediaDir("flow_clips"), "shot_${targetIdx + 1}_${System.currentTimeMillis()}.mp4")
                                        ProductImageEnhancer.copyUriToFile(context, vid.uri, out).onSuccess { file ->
                                            val list = project.scenes.toMutableList().also {
                                                it[targetIdx] = it[targetIdx].copy(renderedClipPath = file.absolutePath, isCompletedInFlow = true)
                                            }
                                            onUpdate(project.copy(scenes = list, stage = ProjectStage.FLOW_IN_PROGRESS))
                                            onShowMessage("کلیپ «${vid.displayName}» به شات ${targetIdx + 1} متصل شد ✅")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${vid.displayName} (${"%.1f".format(vid.durationSec)}s)")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { recentDownloadsDialogForIdx = null }) { Text("بستن") }
            }
        )
    }

    shotGenTargetIdx?.let { targetIdx ->
        project.scenes.getOrNull(targetIdx)?.let { targetScene ->
            CommercialShotGeneratorDialog(
                settings = settings,
                storage = storage,
                project = project,
                scene = targetScene,
                character = character,
                environment = environment,
                product = product,
                onDismiss = { shotGenTargetIdx = null },
                onVideoGenerated = { mp4File, methodLabelFa ->
                    val list = project.scenes.toMutableList().also {
                        it[targetIdx] = it[targetIdx].copy(
                            renderedClipPath = mp4File.absolutePath,
                            isCompletedInFlow = true
                        )
                    }
                    onUpdate(project.copy(scenes = list, stage = ProjectStage.FLOW_IN_PROGRESS))
                    shotGenTargetIdx = null
                    onShowMessage("کلیپ شات ${targetIdx + 1} با «$methodLabelFa» ساخته و ذخیره شد ✅")
                },
                onSettingsAutoUpdated = onSettingsAutoUpdated
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WizardStep7AudioAndLipSync(
    settings: AppSettings,
    storage: StudioStorage,
    project: StudioProject,
    selectedCharacter: CharacterPreset? = null,
    voiceProfiles: List<SavedVoiceProfile>,
    lipSyncReplacer: LipSyncVoiceReplacer,
    onVoiceProfilesChanged: (List<SavedVoiceProfile>) -> Unit,
    onSettingsAutoUpdated: (AppSettings) -> Unit,
    onUpdate: (StudioProject) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val player = remember { PreviewAudioPlayer() }
    DisposableEffect(Unit) { onDispose { player.stop() } }

    val linkedVoice = selectedCharacter?.linkedVoiceProfileId?.takeIf { id -> voiceProfiles.any { it.id == id } }
    var selectedProfileId by remember(selectedCharacter?.id, voiceProfiles.size) {
        mutableStateOf(linkedVoice ?: voiceProfiles.firstOrNull()?.id)
    }
    var convertingSceneIdx by remember { mutableStateOf<Int?>(null) }
    var playingTag by remember { mutableStateOf<String?>(null) }

    val quickVoicePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val out = File(storage.mediaDir("voice_profiles"), "profile_${System.currentTimeMillis()}.wav")
            AudioDecoder.decodeUriToMono44100Wav(context, uri, out).onSuccess { dur ->
                val prof = SavedVoiceProfile(
                    name = "صدای کلون (${"%.0f".format(dur)}s)",
                    refAudioPath = out.absolutePath
                )
                onVoiceProfilesChanged(storage.upsertVoiceProfile(prof))
                selectedProfileId = prof.id
                onShowMessage("صدا به مخزن اضافه شد ✅")
            }.onFailure { onShowMessage(it.localizedMessage ?: "خطا در افزودن صدا") }
        }
    }

    ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
        Text("گام ۷: جایگزینی صدا با حفظ لب‌خوانی، موزیک و زیرنویس", style = MaterialTheme.typography.titleLarge)
        Text(
            "می‌توانید صدای اصلی کاراکتر Flow را نگه دارید، یا بدون هیچ تنظیم پیچیده‌ای صدایش را با یکی از صداهای کلون‌شده با حفظ لب‌خوانی جایگزین کنید (پشتیبانی خودکار Seed-VC + OmniVoice).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("انتخاب صدای کلون‌شده از مخزن:", style = MaterialTheme.typography.labelLarge)
            OutlinedButton(onClick = { quickVoicePicker.launch(arrayOf("audio/*")) }) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("افزودن فایل صدا به مخزن")
            }
        }

        if (voiceProfiles.isEmpty()) {
            Text(
                "هنوز صدایی در مخزن ذخیره نکرده‌اید (از دکمه‌ی بالا یا استودیوی کلون صدا یک نمونه صدا اضافه کنید).",
                color = Color(0xFFFBBF24)
            )
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                voiceProfiles.forEach { vp ->
                    FilterChip(
                        selected = selectedProfileId == vp.id,
                        onClick = { selectedProfileId = vp.id },
                        label = { Text(vp.name) }
                    )
                }
            }
        }
    }

    project.scenes.forEachIndexed { idx, scene ->
        val clipExists = scene.renderedClipPath.isNotBlank() && File(scene.renderedClipPath).exists()
        val hasConverted = scene.convertedVoiceWavPath.isNotBlank() && File(scene.convertedVoiceWavPath).exists()

        ToolSectionCard {
            Text("صداگذاری شات ${idx + 1}: ${scene.title}", style = MaterialTheme.typography.titleMedium)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SceneAudioChoice.entries.forEach { ch ->
                    FilterChip(
                        selected = scene.audioChoice == ch,
                        onClick = {
                            val list = project.scenes.toMutableList().also { it[idx] = scene.copy(audioChoice = ch) }
                            onUpdate(project.copy(scenes = list))
                        },
                        label = { Text(ch.titleFa) }
                    )
                }
            }

            if (clipExists) {
                val activeProfile = voiceProfiles.firstOrNull { it.id == selectedProfileId }
                Button(
                    enabled = activeProfile != null && convertingSceneIdx == null,
                    onClick = {
                        val prof = activeProfile ?: return@Button
                        scope.launch {
                            convertingSceneIdx = idx
                            val outWav = File(storage.mediaDir("lip_sync_voice"), "conv_${idx}_${System.currentTimeMillis()}.wav")
                            val res = lipSyncReplacer.replaceClipVoice(
                                settings = settings,
                                flowClipFile = File(scene.renderedClipPath),
                                dialogueTextDiacritized = scene.dialogueFaDiacritized,
                                targetVoiceSampleWav = File(prof.refAudioPath),
                                targetVoiceRefText = prof.refText,
                                workDir = storage.mediaDir("lip_sync_work"),
                                outWavFile = outWav,
                                useSeparateVoiceover = (scene.audioChoice == SceneAudioChoice.CUSTOM_VOICEOVER)
                            )
                            convertingSceneIdx = null
                            res.onSuccess { r ->
                                val list = project.scenes.toMutableList().also {
                                    it[idx] = scene.copy(
                                        convertedVoiceWavPath = r.outputWavFile.absolutePath,
                                        convertedVoiceMethodFa = r.methodLabelFa,
                                        selectedVoiceProfileId = prof.id,
                                        audioChoice = SceneAudioChoice.CLONED_SYNCED
                                    )
                                }
                                onUpdate(project.copy(scenes = list))

                                var updatedSettings = settings
                                if (!r.discoveredSeedVcUrl.isNullOrBlank() && r.discoveredSeedVcUrl != settings.seedVcSpaceUrl) {
                                    updatedSettings = updatedSettings.copy(seedVcSpaceUrl = r.discoveredSeedVcUrl)
                                }
                                if (!r.discoveredOmniVoiceUrl.isNullOrBlank() && r.discoveredOmniVoiceUrl != settings.omniVoiceSpaceUrl) {
                                    updatedSettings = updatedSettings.copy(omniVoiceSpaceUrl = r.discoveredOmniVoiceUrl)
                                }
                                if (updatedSettings != settings) {
                                    storage.saveSettings(updatedSettings)
                                    onSettingsAutoUpdated(updatedSettings)
                                }
                                onShowMessage("صدای شات ${idx + 1} با حفظ لب‌خوانی ساخته شد ✅")
                            }.onFailure { err ->
                                onShowMessage(err.localizedMessage ?: "خطا در تبدیل صدا")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (convertingSceneIdx == idx) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                        Spacer(Modifier.width(8.dp))
                        Text("در حال کشف سرور و تبدیل صدا...", color = Color.Black)
                    } else {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.Black)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (scene.audioChoice == SceneAudioChoice.CUSTOM_VOICEOVER) {
                                "ساخت صدای گوینده جداگانه با صدای کلون‌شده"
                            } else {
                                "تبدیل صدای این شات به صدای کلون‌شده (حفظ لب‌خوانی)"
                            },
                            color = Color.Black
                        )
                    }
                }
            }

            if (hasConverted) {
                var editSpeed by remember(scene.id, scene.voiceSpeed) { mutableFloatStateOf(scene.voiceSpeed) }
                var editEffect by remember(scene.id, scene.voiceEffect) { mutableStateOf(scene.voiceEffect) }

                Text("روش انجام‌شده: ${scene.convertedVoiceMethodFa}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399))
                Text("سرعت پخش صدا: ${"%.2f".format(editSpeed)}x", style = MaterialTheme.typography.bodySmall)
                Slider(value = editSpeed, onValueChange = { editSpeed = it }, valueRange = 0.75f..1.50f)

                Text("افکت صوتی شات:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VoiceEffectPreset.entries.forEach { fx ->
                        FilterChip(
                            selected = editEffect == fx,
                            onClick = { editEffect = fx },
                            label = { Text(fx.titleFa) }
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val tagConv = "conv_$idx"
                    OutlinedButton(onClick = {
                        if (playingTag == tagConv) {
                            player.stop()
                            playingTag = null
                        } else {
                            playingTag = tagConv
                            player.play(File(scene.convertedVoiceWavPath)) { playingTag = null }
                        }
                    }) {
                        Icon(if (playingTag == tagConv) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (playingTag == tagConv) "توقف پخش" else "پخش صدای کلون‌شده")
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            val fxOut = File(storage.mediaDir("lip_sync_voice"), "fx_${idx}_${System.currentTimeMillis()}.wav")
                            VoiceEffectsProcessor.applySpeedAndEffect(
                                inputWav = File(scene.convertedVoiceWavPath),
                                outWav = fxOut,
                                speed = editSpeed,
                                effect = editEffect
                            ).onSuccess {
                                val list = project.scenes.toMutableList().also {
                                    it[idx] = scene.copy(
                                        convertedVoiceWavPath = fxOut.absolutePath,
                                        voiceSpeed = editSpeed,
                                        voiceEffect = editEffect
                                    )
                                }
                                onUpdate(project.copy(scenes = list))
                                onShowMessage("سرعت و افکت «${editEffect.titleFa}» اعمال شد ✅")
                            }.onFailure { err ->
                                onShowMessage(err.localizedMessage ?: "خطا در پردازش افکت")
                            }
                        }
                    }) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("اعمال سرعت و افکت")
                    }
                }
            }
        }
    }

    ToolSectionCard {
        Text("موسیقی پس‌زمینه و زیرنویس مینیمال", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BgmStyle.entries.forEach { bgm ->
                FilterChip(
                    selected = project.bgmStyle == bgm,
                    onClick = { onUpdate(project.copy(bgmStyle = bgm)) },
                    label = { Text(bgm.titleFa) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("نمایش زیرنویس مینیمال فارسی روی ویدئو", style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = project.subtitlesEnabled,
                onCheckedChange = { onUpdate(project.copy(subtitlesEnabled = it)) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun WizardStep8OutroAndMerge(
    storage: StudioStorage,
    project: StudioProject,
    product: ProductAsset?,
    onUpdate: (StudioProject) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isMerging by remember { mutableStateOf(false) }
    var progressRatio by remember { mutableFloatStateOf(0f) }
    var progressMsg by remember { mutableStateOf<String?>(null) }

    ToolSectionCard {
        Text("گام ۸: سکانس پایانی برند (CTA/Outro) و ادغام نهایی", style = MaterialTheme.typography.titleLarge)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("افزودن کارت عنوان آغازین (Intro)", style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = project.introEnabled,
                onCheckedChange = { onUpdate(project.copy(introEnabled = it)) }
            )
        }
        if (project.introEnabled) {
            OutlinedTextField(
                value = project.introTextFa,
                onValueChange = { onUpdate(project.copy(introTextFa = it)) },
                label = { Text("متن کارت شروع") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        OutlinedTextField(
            value = project.ctaMessageFa,
            onValueChange = { onUpdate(project.copy(ctaMessageFa = it)) },
            label = { Text("متن فراخوان به اقدام روی عکس محصول (Packshot CTA)") },
            placeholder = { Text("برای سفارش همین الان پیام بدهید یا تماس بگیرید") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = project.ctaKeywordOrPhone,
            onValueChange = { onUpdate(project.copy(ctaKeywordOrPhone = it)) },
            label = { Text("شماره تماس / کلمه کلیدی کامنت / آیدی") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = project.outroBrandName,
            onValueChange = { onUpdate(project.copy(outroBrandName = it)) },
            label = { Text("نام برند در سکانس معرفی پایانی (Outro)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = project.outroBrandHandle,
            onValueChange = { onUpdate(project.copy(outroBrandHandle = it)) },
            label = { Text("آدرس پیج / وبسایت برند") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text("افکت سینمایی تغییر سکانس (Transition):", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SceneTransitionStyle.entries.forEach { st ->
                FilterChip(
                    selected = project.transitionStyle == st,
                    onClick = { onUpdate(project.copy(transitionStyle = st)) },
                    label = { Text(st.titleFa) }
                )
            }
        }
        Text(
            project.transitionStyle.descFa,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val readyClips = project.scenes.count { it.renderedClipPath.isNotBlank() && File(it.renderedClipPath).exists() }
        Text(
            "تعداد شات‌های آماده ادغام: $readyClips از ${project.scenes.size} (${project.aspectRatio.labelFa})",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Button(
            enabled = readyClips > 0 && !isMerging,
            onClick = {
                scope.launch {
                    isMerging = true
                    progressRatio = 0.05f
                    progressMsg = "شروع ادغام سکانس‌ها..."
                    val res = CommercialVideoMerger.mergeCommercialProject(
                        context = context,
                        project = project,
                        product = product,
                        workDir = storage.mediaDir("commercial_merge"),
                        onProgress = { p, msg ->
                            progressRatio = p
                            progressMsg = msg
                        }
                    )
                    isMerging = false
                    res.onSuccess { mp4 ->
                        onUpdate(project.copy(finalOutputPath = mp4.absolutePath, stage = ProjectStage.ASSEMBLED))
                        onShowMessage("ویدئوی تبلیغاتی نهایی آماده شد ✅")
                    }.onFailure { err ->
                        onShowMessage(err.localizedMessage ?: "خطا در ادغام ویدئو")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            if (isMerging) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                Spacer(Modifier.width(8.dp))
                Text(progressMsg ?: "در حال پردازش...", color = Color.Black)
            } else {
                Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = Color.Black)
                Spacer(Modifier.width(8.dp))
                Text("ادغام سکانس‌ها و ساخت ویدئوی نهایی MP4", color = Color.Black)
            }
        }

        if (isMerging) {
            LinearProgressIndicator(progress = { progressRatio }, modifier = Modifier.fillMaxWidth())
        }
    }

    val outFile = project.finalOutputPath.takeIf { it.isNotBlank() }?.let(::File)
    if (outFile != null && outFile.exists()) {
        ToolSectionCard(accent = Color(0xFF10B981)) {
            Text("خروجی نهایی آماده تحویل است ✅", style = MaterialTheme.typography.titleMedium, color = Color(0xFF34D399))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    scope.launch {
                        val uri = VideoAudioMuxer.saveVideoToGallery(context, outFile, "DadeyarAd_${System.currentTimeMillis()}")
                        onShowMessage(if (uri != null) "در گالری (Movies/DadeyarStudio) ذخیره شد ✅" else "خطا در ذخیره")
                    }
                }) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.Black)
                    Spacer(Modifier.width(6.dp))
                    Text("ذخیره در گالری", color = Color.Black)
                }
                OutlinedButton(onClick = {
                    runCatching {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "video/mp4"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری ویدئوی تبلیغاتی"))
                    }.onFailure { onShowMessage("خطا در اشتراک‌گذاری فایل") }
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("ارسال به مشتری")
                }
            }
        }
    }
}
