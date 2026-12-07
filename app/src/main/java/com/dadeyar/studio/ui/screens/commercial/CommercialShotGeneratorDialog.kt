package com.dadeyar.studio.ui.screens.commercial

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.KenBurnsStyle
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.SceneItem
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.data.VideoGenSource
import com.dadeyar.studio.engine.ColabNotebookHelper
import com.dadeyar.studio.engine.ProductImageEnhancer
import com.dadeyar.studio.motion.model.ColorTheme
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.network.ApiChannelResolver
import com.dadeyar.studio.network.MultiSourceVideoGenerator
import com.dadeyar.studio.ui.components.HelpInfoButton
import com.dadeyar.studio.ui.components.HelpTopic
import com.dadeyar.studio.ui.components.InlineVideoPreviewCard
import com.dadeyar.studio.ui.screens.motion.MotionTemplatePickerDialog
import kotlinx.coroutines.launch
import java.io.File

const val COLAB_NOTEBOOK_URL =
    "https://colab.research.google.com/#create=true"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommercialShotGeneratorDialog(
    settings: AppSettings,
    storage: StudioStorage,
    project: StudioProject,
    scene: SceneItem,
    character: CharacterPreset?,
    environment: EnvironmentPreset?,
    product: ProductAsset?,
    initialSource: VideoGenSource = settings.defaultVideoGenSource,
    onDismiss: () -> Unit,
    onVideoGenerated: (mp4File: File, methodLabelFa: String) -> Unit,
    onSettingsAutoUpdated: (AppSettings) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val videoGen = remember { MultiSourceVideoGenerator() }
    var generatedVideoResult by remember { mutableStateOf<Pair<File, String>?>(null) }

    var selectedSource by remember(initialSource) { mutableStateOf(initialSource) }
    var promptText by remember(scene.id) {
        val rawDefault = scene.visualActionEn.ifBlank { scene.flowShotPromptEn }
            .ifBlank {
                val safeSubject = (product?.name ?: project.name)
                    .replace(Regex("[^\\x20-\\x7E]"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .ifBlank { "the featured product" }
                "Photorealistic luxury commercial shot of $safeSubject, warm studio lighting, smooth camera push-in"
            }
        mutableStateOf(MultiSourceVideoGenerator.sanitizeVideoPromptEn(rawDefault))
    }
    var durationSec by remember(scene.id) { mutableFloatStateOf(scene.durationSec.toFloat().coerceIn(3f, 10f)) }

    // Available reference image candidates
    val availableRefImages = remember(product, environment, character) {
        buildList {
            product?.enhancedPhotoPath?.takeIf { it.isNotBlank() && File(it).exists() }?.let {
                add("عکس استودیویی محصول" to it)
            }
            product?.rawPhotoPaths?.firstOrNull()?.takeIf { it.isNotBlank() && File(it).exists() }?.let {
                add("عکس محصول" to it)
            }
            environment?.mediaPath?.takeIf { !environment.isVideoBackground && it.isNotBlank() && File(it).exists() }?.let {
                add("محیط انتخابی" to it)
            }
            character?.portraitImagePath?.takeIf { it.isNotBlank() && File(it).exists() }?.let {
                add("پرتره کاراکتر" to it)
            }
        }
    }
    var selectedRefImagePath by remember(availableRefImages) {
        mutableStateOf(availableRefImages.firstOrNull()?.second.orEmpty())
    }
    var kbStyle by remember { mutableStateOf(KenBurnsStyle.ZOOM_IN) }

    // Offline motion template options
    var motionTemplate by remember { mutableStateOf(SceneTemplate.PRODUCT_SHOWCASE_TAG) }
    var motionTheme by remember { mutableStateOf(ColorTheme.CYBER_NEON) }
    var motionHeadline by remember(scene.id) { mutableStateOf(scene.title.ifBlank { project.name }) }
    var motionSubheadline by remember(scene.id) { mutableStateOf(scene.dialogueFaDiacritized.take(45)) }
    var showMotionTplPicker by remember { mutableStateOf(false) }

    // Colab inline url + test
    var colabUrlInput by remember(settings.colabVideoServerUrl) { mutableStateOf(settings.colabVideoServerUrl) }
    var colabTestNote by remember { mutableStateOf<String?>(null) }

    // Quota guard for paid Video API
    var confirmPaidVideoApi by remember { mutableStateOf(false) }

    var isGenerating by remember { mutableStateOf(false) }
    var progressRatio by remember { mutableFloatStateOf(0f) }
    var progressMsg by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val customImgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val dest = File(storage.mediaDir("shot_refs"), "ref_${System.currentTimeMillis()}.jpg")
            ProductImageEnhancer.copyUriToFile(context, uri, dest).onSuccess {
                selectedRefImagePath = it.absolutePath
            }
        }
    }

    fun launchGeneration(sourceToRun: VideoGenSource) {
        scope.launch {
            isGenerating = true
            errorMsg = null
            progressRatio = 0.05f
            progressMsg = "آماده‌سازی..."

            val effSettings = if (sourceToRun == VideoGenSource.COLAB_KAGGLE_GPU && colabUrlInput.isNotBlank()) {
                val updatedHistory = (listOf(colabUrlInput.trim()) + settings.colabHistoryUrls).distinct().take(5)
                val next = settings.copy(colabVideoServerUrl = colabUrlInput.trim(), colabHistoryUrls = updatedHistory)
                if (next != settings) onSettingsAutoUpdated(next)
                next
            } else {
                settings
            }

            val outMp4 = File(storage.mediaDir("flow_clips"), "gen_${scene.id}_${System.currentTimeMillis()}.mp4")
            val refFile = selectedRefImagePath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
            val res = videoGen.generateCommercialShot(
                context = context,
                settings = effSettings,
                source = sourceToRun,
                promptEn = promptText.trim(),
                ratio = project.aspectRatio,
                durationSec = durationSec,
                referenceImageFile = refFile,
                kenBurnsStyle = kbStyle,
                motionTemplate = motionTemplate,
                motionHeadlineFa = motionHeadline,
                motionSubheadlineFa = motionSubheadline,
                motionTheme = motionTheme,
                workDir = storage.mediaDir("shot_gen_work"),
                outMp4File = outMp4,
                onProgress = { p, m ->
                    progressRatio = p
                    progressMsg = m
                }
            )
            isGenerating = false
            res.onSuccess { r ->
                r.discoveredHfUrl?.let { url ->
                    if (url.isNotBlank() && url != effSettings.hfVideoSpaceUrl) {
                        onSettingsAutoUpdated(effSettings.copy(hfVideoSpaceUrl = url))
                    }
                }
                generatedVideoResult = r.mp4File to r.methodBadgeFa
            }.onFailure { err ->
                errorMsg = err.localizedMessage ?: "ساخت ویدئو ناموفق بود."
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isGenerating) onDismiss() },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ساخت ویدئوی شات (مستقل از Flow)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                HelpInfoButton(HelpTopic.VIDEO_4_METHODS)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("روش ساخت ویدئو را انتخاب کنید:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    VideoGenSource.entries.forEach { src ->
                        FilterChip(
                            selected = selectedSource == src,
                            onClick = {
                                selectedSource = src
                                errorMsg = null
                                confirmPaidVideoApi = false
                            },
                            label = {
                                Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                    Text(src.titleFa, style = MaterialTheme.typography.labelMedium)
                                    Text(src.badgeFa, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        )
                    }
                }

                when (selectedSource) {
                    VideoGenSource.OFFLINE_KEN_BURNS -> {
                        Text(
                            "کاملاً آفلاین و بدون مصرف اینترنت! روی عکس محصول یا محیط شما حرکت دوربین سینمایی می‌اندازد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF6EE7B7)
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            availableRefImages.forEach { (label, path) ->
                                FilterChip(
                                    selected = selectedRefImagePath == path,
                                    onClick = { selectedRefImagePath = path },
                                    label = { Text(label) }
                                )
                            }
                            OutlinedButton(onClick = { customImgPicker.launch("image/*") }) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("انتخاب عکس دیگر")
                            }
                        }
                        Text("سبک حرکت دوربین:", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            KenBurnsStyle.entries.forEach { kb ->
                                FilterChip(
                                    selected = kbStyle == kb,
                                    onClick = { kbStyle = kb },
                                    label = { Text(kb.titleFa) }
                                )
                            }
                        }
                    }

                    VideoGenSource.OFFLINE_MOTION_TEMPLATE -> {
                        Text(
                            "یک سکانس موشن‌گرافیک کامل از ۵۶ قالب استودیو را به‌صورت آفلاین ساخته و وارد تایم‌لاین تبلیغ می‌کند:",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF6EE7B7)
                        )
                        OutlinedButton(onClick = { showMotionTplPicker = true }) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("انتخاب قالب از ۵۶ قالب (${motionTemplate.titleFa})")
                        }
                        OutlinedTextField(
                            value = motionHeadline,
                            onValueChange = { motionHeadline = it },
                            label = { Text("تیتر روی قالب") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = motionSubheadline,
                            onValueChange = { motionSubheadline = it },
                            label = { Text("زیرتیتر (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    VideoGenSource.HF_FREE_VIDEO_SPACE -> {
                        Text(
                            if (settings.useGatewayRelay) {
                                "رایگان بدون کلید (LTX-Video / Wan2.1) • عبور از رله بدون فیلترشکن داده‌یار فعال است ✅"
                            } else {
                                "رایگان بدون کلید (LTX-Video / Wan2.1) • اگر در ایران بدون VPN هستید، رله گیت‌وی را در تنظیمات روشن کنید."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedRefImagePath.isBlank(),
                                onClick = { selectedRefImagePath = "" },
                                label = { Text("فقط از روی متن") }
                            )
                            availableRefImages.forEach { (label, path) ->
                                FilterChip(
                                    selected = selectedRefImagePath == path,
                                    onClick = { selectedRefImagePath = path },
                                    label = { Text("با $label") }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            label = { Text("پرامپت انگلیسی صحنه") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    VideoGenSource.COLAB_KAGGLE_GPU -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("اتصال به GPU رایگان Colab / Kaggle", style = MaterialTheme.typography.labelLarge)
                            HelpInfoButton(HelpTopic.COLAB_KAGGLE_30SEC)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = {
                                ColabNotebookHelper.exportNotebookAndShare(context)
                                    .onSuccess {
                                        colabTestNote = "فایل نوت‌بوک (.ipynb) در Downloads/DadeyarStudio ذخیره و برای ارسال آماده شد ✅"
                                    }
                                    .onFailure {
                                        colabTestNote = it.localizedMessage ?: "خطا در آماده‌سازی فایل نوت‌بوک"
                                    }
                            }) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("فایل نوت‌بوک (.ipynb)")
                            }
                            OutlinedButton(onClick = {
                                clipboard.setText(AnnotatedString(ColabNotebookHelper.getOneCellColabScript()))
                                colabTestNote = "کد آماده کپی شد ✅ فقط در Colab جدید Paste و Run کنید (یا اگر باز نشد فیلترشکن روشن کنید)."
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(COLAB_NOTEBOOK_URL)))
                                }
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("کپی کد + Colab جدید")
                            }
                            AssistChip(
                                onClick = {
                                    scope.launch {
                                        colabTestNote = "در حال بررسی..."
                                        val r = videoGen.testColabServer(colabUrlInput)
                                        colabTestNote = r.getOrElse { it.localizedMessage ?: "خاموش است" }
                                    }
                                },
                                label = { Text("تست لینک") }
                            )
                        }
                        OutlinedTextField(
                            value = colabUrlInput,
                            onValueChange = { colabUrlInput = it },
                            label = { Text("لینک تونل (مثلاً https://xxxx.trycloudflare.com)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        colabTestNote?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            label = { Text("پرامپت انگلیسی صحنه") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    VideoGenSource.VIDEO_API -> {
                        val channel = ApiChannelResolver.resolveVideoChannel(settings)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF2B1D0E),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "محافظ مصرف اعتبار: موتور ${channel.model} (کانال ${if (channel.isSeparate) "مجزا" else "ارث‌بری از بخش ۱"})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFFCD34D)
                                )
                                Text(
                                    "مدت: ${durationSec.toInt()} ثانیه • فرمت: ${project.aspectRatio.labelFa}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedRefImagePath.isBlank(),
                                onClick = { selectedRefImagePath = "" },
                                label = { Text("Text-to-Video") }
                            )
                            availableRefImages.forEach { (label, path) ->
                                FilterChip(
                                    selected = selectedRefImagePath == path,
                                    onClick = { selectedRefImagePath = path },
                                    label = { Text("Image-to-Video ($label)") }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            label = { Text("پرامپت انگلیسی شات") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FilterChip(
                            selected = confirmPaidVideoApi,
                            onClick = { confirmPaidVideoApi = !confirmPaidVideoApi },
                            label = { Text("تایید می‌کنم اعتبار Video API مصرف شود") }
                        )
                    }
                }

                if (isGenerating) {
                    LinearProgressIndicator(progress = { progressRatio }, modifier = Modifier.fillMaxWidth())
                    Text(progressMsg ?: "در حال ساخت ویدئو...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }

                errorMsg?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            Text("راه‌حل جایگزین فوری (Smart Fallback):", style = MaterialTheme.typography.labelSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (availableRefImages.isNotEmpty()) {
                                    AssistChip(
                                        onClick = {
                                            selectedSource = VideoGenSource.OFFLINE_KEN_BURNS
                                            launchGeneration(VideoGenSource.OFFLINE_KEN_BURNS)
                                        },
                                        label = { Text("ساخت فوری آفلاین از عکس ⚡") }
                                    )
                                }
                                AssistChip(
                                    onClick = {
                                        selectedSource = VideoGenSource.OFFLINE_MOTION_TEMPLATE
                                        launchGeneration(VideoGenSource.OFFLINE_MOTION_TEMPLATE)
                                    },
                                    label = { Text("ساخت فوری با قالب موشن ✨") }
                                )
                                AssistChip(
                                    onClick = {
                                        selectedSource = VideoGenSource.COLAB_KAGGLE_GPU
                                        errorMsg = null
                                    },
                                    label = { Text("GPU رایگان Colab 🚀") }
                                )
                                if (selectedSource != VideoGenSource.HF_FREE_VIDEO_SPACE) {
                                    AssistChip(
                                        onClick = {
                                            selectedSource = VideoGenSource.HF_FREE_VIDEO_SPACE
                                            launchGeneration(VideoGenSource.HF_FREE_VIDEO_SPACE)
                                        },
                                        label = { Text("تلاش با HuggingFace رایگان 🆓") }
                                    )
                                }
                            }
                        }
                    }
                }
                generatedVideoResult?.let { (vidFile, badgeFa) ->
                    if (vidFile.exists()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF062C22),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.65f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "ویدئوی شات ساخته شد ($badgeFa) ✅ — پیش‌نمایش و زوم:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF6EE7B7)
                                )
                                InlineVideoPreviewCard(
                                    videoPath = vidFile.absolutePath,
                                    titleFa = "پیش‌نمایش ${scene.title} ($badgeFa)",
                                    onRegenerate = {
                                        generatedVideoResult = null
                                        launchGeneration(selectedSource)
                                    },
                                    onDelete = {
                                        generatedVideoResult = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val ready = generatedVideoResult
            if (ready != null && ready.first.exists() && !isGenerating) {
                Button(onClick = { onVideoGenerated(ready.first, ready.second) }) {
                    Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تایید و قرار دادن در شات ✅", color = Color.Black)
                }
            } else {
                Button(
                    enabled = !isGenerating && (selectedSource != VideoGenSource.VIDEO_API || confirmPaidVideoApi),
                    onClick = { launchGeneration(selectedSource) }
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.Black)
                        Spacer(Modifier.width(6.dp))
                        Text("در حال ساخت...", color = Color.Black)
                    } else {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ساخت ویدئوی این شات", color = Color.Black)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isGenerating, onClick = onDismiss) { Text("بستن") }
        }
    )

    if (showMotionTplPicker) {
        MotionTemplatePickerDialog(
            currentTemplate = motionTemplate,
            theme = motionTheme,
            onDismiss = { showMotionTplPicker = false },
            onSelect = { tpl, _ ->
                motionTemplate = tpl
                showMotionTplPicker = false
            }
        )
    }
}
