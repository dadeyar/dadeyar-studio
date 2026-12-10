package com.dadeyar.studio.ui.screens.tools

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.engine.ProductImageEnhancer
import com.dadeyar.studio.engine.SubjectCompositor
import com.dadeyar.studio.engine.VideoAnalyzer
import com.dadeyar.studio.network.AiImageGeneratorService
import com.dadeyar.studio.network.StudioAiWorkflows
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnvironmentStudioScreen(
    settings: AppSettings,
    storage: StudioStorage,
    environments: List<EnvironmentPreset>,
    workflows: StudioAiWorkflows,
    onEnvironmentsChanged: (List<EnvironmentPreset>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Business Upload, 1=Extract From Video, 2=ML Kit Cutout
    var isBusy by remember { mutableStateOf(false) }

    // Tab 0: Business Environment Upload
    var bizName by remember { mutableStateOf("") }
    var bizDesc by remember { mutableStateOf("") }
    var bizPromptEn by remember { mutableStateOf("") }
    var bizMediaPath by remember { mutableStateOf("") }
    var bizIsVideo by remember { mutableStateOf(false) }
    var generatingEnvImg by remember { mutableStateOf(false) }

    // Tab 1: Extract from Sample Video
    var videoHint by remember { mutableStateOf("") }

    // Tab 2: Offline ML Kit Human Segmentation & Perspective Compositor
    var subjectUri by remember { mutableStateOf<Uri?>(null) }
    var bgUri by remember { mutableStateOf<Uri?>(null) }
    var offsetX by remember { mutableFloatStateOf(0.50f) }
    var offsetY by remember { mutableFloatStateOf(0.58f) }
    var scale by remember { mutableFloatStateOf(0.78f) }
    var tiltDeg by remember { mutableFloatStateOf(0f) }
    var compositedFile by remember { mutableStateOf<File?>(null) }

    val bizMediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val isVid = mime.startsWith("video/")
            val ext = if (isVid) "mp4" else "jpg"
            val out = File(storage.mediaDir("environments"), "env_${System.currentTimeMillis()}.$ext")
            val res = ProductImageEnhancer.copyUriToFile(context, uri, out)
            res.onSuccess {
                bizMediaPath = it.absolutePath
                bizIsVideo = isVid
            }.onFailure {
                snackbar.showSnackbar(it.localizedMessage ?: "خطا در خواندن فایل محیط")
            }
        }
    }

    val sampleVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            val thumb = File(storage.mediaDir("environments"), "env_vid_${System.currentTimeMillis()}.jpg")
            val kfRes = VideoAnalyzer.extractKeyframesForAnalysis(context, uri, count = 4, thumbnailOutFile = thumb)
            if (kfRes.isFailure) {
                isBusy = false
                snackbar.showSnackbar(kfRes.exceptionOrNull()?.localizedMessage ?: "خطا در استخراج فریم")
                return@launch
            }
            val kf = kfRes.getOrThrow()
            val aiRes = workflows.extractEnvironmentFromKeyframes(
                settings = settings,
                keyframesBase64 = kf.base64Jpegs,
                userHintFa = videoHint,
                thumbnailPath = kf.thumbnailPath
            )
            isBusy = false
            aiRes.onSuccess { preset ->
                onEnvironmentsChanged(storage.upsertEnvironment(preset))
                snackbar.showSnackbar("الگوی محیطی «${preset.name}» از ویدئو استخراج و ذخیره شد ✅")
            }.onFailure { err ->
                snackbar.showSnackbar(err.localizedMessage ?: "خطا در تحلیل محیط ویدئو")
            }
        }
    }

    val subjectPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) subjectUri = uri
    }
    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) bgUri = uri
    }

    ToolStudioScaffold(
        title = "استودیوی پس‌زمینه و محیط کسب‌وکار",
        subtitle = "بارگذاری محیط فروشگاه، الگوبرداری محیط از ویدئو و جداسازی سوژه با پرسپکتیو (ML Kit)",
        snackbarHostState = snackbar,
        onBack = onBack
    ) {
        ToolSectionCard {
            TabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("محیط کسب‌وکار") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("الگو از ویدئو") })
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("جداسازی سوژه (آفلاین)") })
            }

            when (activeTab) {
                0 -> {
                    OutlinedTextField(
                        value = bizName,
                        onValueChange = { bizName = it },
                        label = { Text("نام محیط (مثلاً دکوراسیون فروشگاه ما)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bizDesc,
                        onValueChange = { bizDesc = it },
                        label = { Text("توضیح محیط و نورپردازی") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = !generatingEnvImg,
                            onClick = {
                                scope.launch {
                                    generatingEnvImg = true
                                    val promptEn = "Photorealistic interior studio / commercial background: ${bizName.ifBlank { "luxury modern showroom" }}, ${bizDesc.ifBlank { "warm architectural lighting, depth of field, zero people" }}"
                                    val outFile = File(storage.mediaDir("environments"), "ai_env_${System.currentTimeMillis()}.jpg")
                                    val res = AiImageGeneratorService().generateImage(
                                        settings = settings,
                                        promptEn = promptEn,
                                        aspectRatio = settings.defaultAspectRatio,
                                        outImageFile = outFile
                                    )
                                    generatingEnvImg = false
                                    res.onSuccess { f ->
                                        bizMediaPath = f.absolutePath
                                        bizIsVideo = false
                                        snackbar.showSnackbar("تصویر محیط با AI ساخته شد ✅")
                                    }.onFailure { err ->
                                        snackbar.showSnackbar(err.localizedMessage ?: "خطا در تولید تصویر محیط")
                                    }
                                }
                            }
                        ) {
                            if (generatingEnvImg) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("تولید مستقیم تصویر محیط با AI")
                        }
                        OutlinedButton(onClick = { bizMediaPicker.launch(arrayOf("image/*", "video/*")) }) {
                            Icon(Icons.Rounded.Image, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (bizMediaPath.isBlank()) "انتخاب عکس یا ویدئوی محیط" else "فایل محیط بارگذاری شد ✅")
                        }
                        if (bizMediaPath.isNotBlank() && !bizIsVideo) {
                            OutlinedButton(
                                enabled = !isBusy,
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        val b64 = VideoAnalyzer.encodeImageFileForVision(File(bizMediaPath)).getOrNull()
                                        if (b64 == null) {
                                            isBusy = false
                                            snackbar.showSnackbar("امکان خواندن عکس محیط وجود ندارد.")
                                            return@launch
                                        }
                                        val res = workflows.extractEnvironmentFromKeyframes(
                                            settings = settings,
                                            keyframesBase64 = listOf(b64),
                                            userHintFa = bizName,
                                            thumbnailPath = bizMediaPath
                                        )
                                        isBusy = false
                                        res.onSuccess { env ->
                                            if (bizName.isBlank()) bizName = env.name
                                            bizDesc = env.descriptionFa
                                            bizPromptEn = env.flowPromptEn
                                            snackbar.showSnackbar("نورپردازی و دکور محیط با بینایی AI تحلیل شد ✅")
                                        }.onFailure { err ->
                                            snackbar.showSnackbar(err.localizedMessage ?: "خطا در تحلیل عکس محیط")
                                        }
                                    }
                                }
                            ) {
                                if (isBusy) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تحلیل عکس محیط با بینایی AI ✨")
                            }
                        }
                    }
                    Button(
                        enabled = bizMediaPath.isNotBlank(),
                        onClick = {
                            val prompt = bizPromptEn.ifBlank {
                                "Real client business environment (${bizName.ifBlank { "store interior" }}): $bizDesc. Match natural lighting, shadows, and perspective cleanly."
                            }
                            val preset = EnvironmentPreset(
                                name = bizName.ifBlank { "محیط فروشگاه مشتری" },
                                descriptionFa = bizDesc.ifBlank { "پس‌زمینه واقعی کسب‌وکار" },
                                flowPromptEn = prompt,
                                mediaPath = bizMediaPath,
                                isVideoBackground = bizIsVideo,
                                sourceTag = "کسب‌وکار"
                            )
                            onEnvironmentsChanged(storage.upsertEnvironment(preset))
                            bizPromptEn = ""
                            scope.launch { snackbar.showSnackbar("محیط به کتابخانه اضافه شد ✅") }
                        }
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, tint = Color.Black)
                        Spacer(Modifier.width(6.dp))
                        Text("ذخیره در کتابخانه محیط‌ها", color = Color.Black)
                    }
                }

                1 -> {
                    Text(
                        "یک ویدئوی نمونه بدهید تا دکور، نورپردازی و چیدمان آن تحلیل شده و به‌عنوان الگوی محیطی دائمی به اپ اضافه شود.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = videoHint,
                        onValueChange = { videoHint = it },
                        label = { Text("توضیح اختیاری (مثلاً فضای کافه مینیمال)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = !isBusy,
                        onClick = { sampleVideoPicker.launch(arrayOf("video/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                        else Icon(Icons.Rounded.Movie, contentDescription = null, tint = Color.Black)
                        Spacer(Modifier.width(6.dp))
                        Text("انتخاب ویدئو و استخراج الگوی محیط", color = Color.Black)
                    }
                }

                else -> {
                    Text(
                        "با موتور آفلاین Google ML Kit سوژه انسانی از عکس جدا شده و با تنظیم مقیاس و زاویه پرسپکتیو روی پس‌زمینه فروشگاه/دفتر شما قرار می‌گیرد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { subjectPicker.launch("image/*") }) {
                            Text(if (subjectUri == null) "۱. عکس سوژه انسانی" else "سوژه انتخاب شد ✅")
                        }
                        OutlinedButton(onClick = { bgPicker.launch("image/*") }) {
                            Text(if (bgUri == null) "۲. عکس محیط پس‌زمینه" else "پس‌زمینه انتخاب شد ✅")
                        }
                    }

                    Text("موقعیت افقی (X): ${(offsetX * 100).toInt()}%")
                    Slider(value = offsetX, onValueChange = { offsetX = it }, valueRange = 0.15f..0.85f)
                    Text("موقعیت عمودی (Y): ${(offsetY * 100).toInt()}%")
                    Slider(value = offsetY, onValueChange = { offsetY = it }, valueRange = 0.2f..0.88f)
                    Text("مقیاس سوژه: ${"%.2f".format(scale)}x")
                    Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.35f..1.35f)
                    Text("چرخش پرسپکتیو: ${tiltDeg.toInt()}°")
                    Slider(value = tiltDeg, onValueChange = { tiltDeg = it }, valueRange = -20f..20f)

                    Button(
                        enabled = subjectUri != null && bgUri != null && !isBusy,
                        onClick = {
                            scope.launch {
                                isBusy = true
                                val out = File(storage.mediaDir("environments"), "comp_${System.currentTimeMillis()}.jpg")
                                val res = SubjectCompositor.segmentAndComposite(
                                    context = context,
                                    subjectUri = subjectUri!!,
                                    backgroundUri = bgUri!!,
                                    outFile = out,
                                    offsetXFrac = offsetX,
                                    offsetYFrac = offsetY,
                                    scale = scale,
                                    tiltDegrees = tiltDeg
                                )
                                isBusy = false
                                res.onSuccess {
                                    compositedFile = it
                                    snackbar.showSnackbar("جداسازی و ترکیب انجام شد ✅")
                                }.onFailure { err ->
                                    snackbar.showSnackbar(err.localizedMessage ?: "خطا در ترکیب تصویر")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                        else Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = Color.Black)
                        Spacer(Modifier.width(6.dp))
                        Text("جداسازی سوژه و ترکیب با پس‌زمینه", color = Color.Black)
                    }

                    if (compositedFile != null) {
                        LocalThumbnailImage(compositedFile!!.absolutePath, null, modifier = Modifier.fillMaxWidth().height(260.dp))
                        Button(onClick = {
                            scope.launch {
                                val saved = ProductImageEnhancer.saveImageToGallery(
                                    context,
                                    compositedFile!!,
                                    "DadeyarComposite_${System.currentTimeMillis()}"
                                )
                                snackbar.showSnackbar(if (saved != null) "در گالری (Pictures/DadeyarStudio) ذخیره شد ✅" else "خطا در ذخیره")
                            }
                        }) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.Black)
                            Spacer(Modifier.width(6.dp))
                            Text("ذخیره تصویر ترکیبی در گالری", color = Color.Black)
                        }
                    }
                }
            }
        }

        // Saved Environments Library
        ToolSectionCard {
            Text("کتابخانه محیط‌های ذخیره‌شده (${environments.size})", style = MaterialTheme.typography.titleMedium)
            if (environments.isEmpty()) {
                Text("هنوز محیطی ذخیره نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                environments.forEach { env ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (env.mediaPath.isNotBlank() && !env.isVideoBackground) {
                            LocalThumbnailImage(env.mediaPath, env.name, modifier = Modifier.size(64.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${env.name} • ${env.sourceTag}", style = MaterialTheme.typography.titleMedium)
                            if (env.descriptionFa.isNotBlank()) {
                                Text(env.descriptionFa, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(env.flowPromptEn))
                            scope.launch { snackbar.showSnackbar("پرامپت محیط کپی شد.") }
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی")
                        }
                        IconButton(onClick = { onEnvironmentsChanged(storage.deleteEnvironment(env.id)) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
