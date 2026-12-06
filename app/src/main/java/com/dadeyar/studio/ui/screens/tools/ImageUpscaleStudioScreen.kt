package com.dadeyar.studio.ui.screens.tools

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.engine.ImageEnhanceConfig
import com.dadeyar.studio.engine.ImageFitMode
import com.dadeyar.studio.engine.ImageProcessResult
import com.dadeyar.studio.engine.ImageTargetPreset
import com.dadeyar.studio.engine.ImageUpscaleAndReframeEngine
import com.dadeyar.studio.engine.ImageUpscaleMath
import com.dadeyar.studio.engine.ProductImageEnhancer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageUpscaleStudioScreen(
    storage: StudioStorage,
    defaultPreset: ImageTargetPreset,
    onProductsChanged: (List<ProductAsset>) -> Unit,
    onEnvironmentsChanged: (List<EnvironmentPreset>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var sourceFile by remember { mutableStateOf<File?>(null) }
    var preset by remember { mutableStateOf(defaultPreset) }
    var fitMode by remember { mutableStateOf(ImageFitMode.BLUR_BACKDROP) }
    var sharpness by remember { mutableFloatStateOf(0.55f) }
    var contrast by remember { mutableFloatStateOf(1.08f) }
    var brightness by remember { mutableFloatStateOf(0.02f) }
    var saturation by remember { mutableFloatStateOf(1.08f) }
    var denoise by remember { mutableStateOf(true) }
    var focusX by remember { mutableFloatStateOf(0.5f) }
    var focusY by remember { mutableFloatStateOf(0.5f) }

    var assetLabel by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var processed by remember { mutableStateOf<ImageProcessResult?>(null) }
    var showOriginalCompare by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val out = File(storage.mediaDir("upscaled_src"), "src_${System.currentTimeMillis()}.jpg")
            ProductImageEnhancer.copyUriToFile(context, uri, out).onSuccess { f ->
                sourceFile = f
                processed = null
                showOriginalCompare = false
                snackbar.showSnackbar("تصویر بارگذاری شد ✅")
            }.onFailure { snackbar.showSnackbar("خطا در خواندن تصویر") }
        }
    }

    val srcDims by produceState<Pair<Int, Int>?>(initialValue = null, key1 = sourceFile) {
        value = withContext(Dispatchers.IO) {
            val f = sourceFile ?: return@withContext null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, opts)
            if (opts.outWidth > 0 && opts.outHeight > 0) opts.outWidth to opts.outHeight else null
        }
    }

    ToolStudioScaffold(
        title = "ارتقای کیفیت، آپ‌اسکیل و تنظیم ابعاد استاندارد",
        subtitle = "افزایش وضوح و شارپنس + تبدیل دقیق به ابعاد ۹:۱۶، ۱۶:۹، ۱:۱ و ۴:۵ بدون کشیدگی برای ویدئو و موشن‌گرافیک",
        snackbarHostState = snackbar,
        onBack = onBack
    ) {
        ToolSectionCard(accent = Color(0xFF38BDF8)) {
            Text("۱. انتخاب تصویر ورودی", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { imagePicker.launch("image/*") }) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.Black)
                    Spacer(Modifier.width(6.dp))
                    Text(if (sourceFile == null) "انتخاب عکس از گالری" else "تغییر عکس ورودی", color = Color.Black)
                }
                if (srcDims != null) {
                    val (sw, sh) = srcDims!!
                    val (tw, th) = ImageUpscaleMath.computeTargetDimensions(sw, sh, preset)
                    Text(
                        "ورودی: ${sw}×${sh}  ←  خروجی: ${tw}×${th}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (sourceFile != null) {
                val activePreviewPath = if (!showOriginalCompare && processed != null && processed!!.outFile.exists()) {
                    processed!!.outFile.absolutePath
                } else {
                    sourceFile!!.absolutePath
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (processed != null && !showOriginalCompare) {
                            "نمایش: نسخه ارتقایافته (${processed!!.outWidth}×${processed!!.outHeight})"
                        } else {
                            "نمایش: تصویر اصلی"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                    if (processed != null) {
                        OutlinedButton(onClick = { showOriginalCompare = !showOriginalCompare }) {
                            Icon(Icons.Rounded.Compare, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (showOriginalCompare) "نمایش خروجی" else "مقایسه با اصلی")
                        }
                    }
                }
                LocalThumbnailImage(
                    path = activePreviewPath,
                    contentDescription = "پیش‌نمایش تصویر",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(260.dp)
                )
            }
        }

        ToolSectionCard {
            Text("۲. انتخاب ابعاد استاندارد هدف یا مقیاس آپ‌اسکیل", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ImageTargetPreset.entries.forEach { p ->
                    FilterChip(
                        selected = preset == p,
                        onClick = { preset = p },
                        label = { Text("${p.titleFa} (${p.badgeFa})") }
                    )
                }
            }

            if (preset.fixedWidth != null) {
                Spacer(Modifier.height(4.dp))
                Text("روش تطبیق تصویر در کادر استاندارد (بدون تغییر شکل یا کشیدگی):", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ImageFitMode.entries.forEach { fm ->
                        FilterChip(
                            selected = fitMode == fm,
                            onClick = { fitMode = fm },
                            label = { Text(fm.titleFa) }
                        )
                    }
                }
                Text(fitMode.descFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (fitMode == ImageFitMode.SMART_CROP) {
                    Text("موقعیت کانونی برش افقی (${(focusX * 100).toInt()}٪) / عمودی (${(focusY * 100).toInt()}٪):")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Slider(value = focusX, onValueChange = { focusX = it }, modifier = Modifier.weight(1f))
                        Slider(value = focusY, onValueChange = { focusY = it }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        ToolSectionCard {
            Text("۳. تنظیمات افزایش کیفیت، شارپنس و رنگ", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("کاهش نویز ملایم قبل از شارپ‌سازی (مناسب عکس‌های کم‌کیفیت)")
                Switch(checked = denoise, onCheckedChange = { denoise = it })
            }
            Text("قدرت شارپنس و شفافیت لبه‌ها (${(sharpness * 100).toInt()}٪):")
            Slider(value = sharpness, onValueChange = { sharpness = it }, valueRange = 0f..1.4f)
            Text("کنتراست (${"%.2f".format(contrast)}):")
            Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.8f..1.4f)
            Text("روشنایی (${(brightness * 100).toInt()}٪):")
            Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -0.25f..0.25f)
            Text("اشباع رنگ (${"%.2f".format(saturation)}):")
            Slider(value = saturation, onValueChange = { saturation = it }, valueRange = 0.6f..1.45f)

            Button(
                enabled = sourceFile != null && !isProcessing,
                onClick = {
                    val src = sourceFile ?: return@Button
                    scope.launch {
                        isProcessing = true
                        val out = File(storage.mediaDir("upscaled_out"), "upscaled_${System.currentTimeMillis()}.jpg")
                        val cfg = ImageEnhanceConfig(
                            preset = preset,
                            fitMode = fitMode,
                            sharpness = sharpness,
                            denoiseBeforeSharpen = denoise,
                            contrast = contrast,
                            brightness = brightness,
                            saturation = saturation,
                            focusX = focusX,
                            focusY = focusY
                        )
                        val res = ImageUpscaleAndReframeEngine.processImage(
                            context = context,
                            sourceFile = src,
                            config = cfg,
                            outFile = out
                        )
                        isProcessing = false
                        res.onSuccess {
                            processed = it
                            showOriginalCompare = false
                            snackbar.showSnackbar("تصویر با کیفیت ${it.outWidth}×${it.outHeight} آماده شد ✅")
                        }.onFailure { err ->
                            snackbar.showSnackbar(err.localizedMessage ?: "خطا در پردازش تصویر")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                    Spacer(Modifier.width(8.dp))
                    Text("در حال آپ‌اسکیل و بهینه‌سازی...", color = Color.Black)
                } else {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = Color.Black)
                    Spacer(Modifier.width(6.dp))
                    Text("اجرای ارتقای کیفیت و تبدیل ابعاد", color = Color.Black)
                }
            }
        }

        if (processed != null && processed!!.outFile.exists()) {
            val outResult = processed!!
            ToolSectionCard(accent = Color(0xFF10B981)) {
                Text("۴. ذخیره و ارسال مستقیم به خط تولید ویدئو", style = MaterialTheme.typography.titleMedium, color = Color(0xFF34D399))
                OutlinedTextField(
                    value = assetLabel,
                    onValueChange = { assetLabel = it },
                    label = { Text("نام دلخواه جهت ثبت در کتابخانه محصول یا محیط") },
                    placeholder = { Text("مثلاً: بک‌گراند فروشگاه / عکس محصول ۹:۱۶") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        scope.launch {
                            val uri = ProductImageEnhancer.saveImageToGallery(
                                context,
                                outResult.outFile,
                                "DadeyarUpscale_${System.currentTimeMillis()}"
                            )
                            snackbar.showSnackbar(if (uri != null) "در گالری (Pictures/DadeyarStudio) ذخیره شد ✅" else "خطا در ذخیره گالری")
                        }
                    }) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ذخیره در گالری", color = Color.Black)
                    }

                    OutlinedButton(onClick = {
                        val name = assetLabel.trim().ifBlank { "محصول استاندارد (${outResult.outWidth}×${outResult.outHeight})" }
                        val prod = ProductAsset(
                            name = name,
                            rawPhotoPaths = listOf(sourceFile?.absolutePath ?: outResult.outFile.absolutePath),
                            enhancedPhotoPath = outResult.outFile.absolutePath
                        )
                        onProductsChanged(storage.upsertProduct(prod))
                        scope.launch { snackbar.showSnackbar("به کتابخانه محصولات تبلیغاتی اضافه شد ✅") }
                    }) {
                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ارسال به محصولات تبلیغات")
                    }

                    OutlinedButton(onClick = {
                        val name = assetLabel.trim().ifBlank { "محیط استاندارد (${outResult.outWidth}×${outResult.outHeight})" }
                        val env = EnvironmentPreset(
                            name = name,
                            descriptionFa = "ابعاد استاندارد ${outResult.outWidth}×${outResult.outHeight}",
                            mediaPath = outResult.outFile.absolutePath,
                            isVideoBackground = false,
                            sourceTag = "استانداردسازی‌شده"
                        )
                        onEnvironmentsChanged(storage.upsertEnvironment(env))
                        scope.launch { snackbar.showSnackbar("به کتابخانه محیط‌های تبلیغاتی اضافه شد ✅") }
                    }) {
                        Icon(Icons.Rounded.Landscape, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ارسال به محیط تبلیغات")
                    }

                    OutlinedButton(onClick = {
                        runCatching {
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outResult.outFile)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/jpeg"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری تصویر"))
                        }
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("اشتراک‌گذاری")
                    }
                }
            }
        }
    }
}

/**
 * Reusable dialog callable from Motion Graphics Scene Overlays & Commercial Wizard Steps 3/4.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageUpscaleReframeDialog(
    titleFa: String = "ارتقای کیفیت و تنظیم ابعاد استاندارد",
    initialImageFile: File?,
    initialPreset: ImageTargetPreset,
    workDir: File,
    onDismiss: () -> Unit,
    onApplied: (ImageProcessResult) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentSource by remember(initialImageFile) { mutableStateOf(initialImageFile) }
    var preset by remember(initialPreset) { mutableStateOf(initialPreset) }
    var fitMode by remember { mutableStateOf(ImageFitMode.BLUR_BACKDROP) }
    var sharpness by remember { mutableFloatStateOf(0.55f) }
    var contrast by remember { mutableFloatStateOf(1.08f) }
    var denoise by remember { mutableStateOf(true) }
    var processing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val dest = File(workDir, "dlg_src_${System.currentTimeMillis()}.jpg")
            ProductImageEnhancer.copyUriToFile(context, uri, dest).onSuccess {
                currentSource = it
                errorMsg = null
            }.onFailure { errorMsg = "خطا در خواندن عکس" }
        }
    }

    LaunchedEffect(initialImageFile) {
        if (initialImageFile != null) currentSource = initialImageFile
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleFa) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { picker.launch("image/*") }) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (currentSource == null) "انتخاب تصویر" else "تغییر تصویر")
                    }
                    if (currentSource != null) {
                        Text(currentSource!!.name, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    }
                }

                if (currentSource != null && currentSource!!.exists()) {
                    LocalThumbnailImage(
                        path = currentSource!!.absolutePath,
                        contentDescription = titleFa,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(210.dp)
                    )
                }

                Text("ابعاد / مقیاس هدف:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ImageTargetPreset.entries.forEach { p ->
                        FilterChip(
                            selected = preset == p,
                            onClick = { preset = p },
                            label = { Text(p.badgeFa) }
                        )
                    }
                }

                if (preset.fixedWidth != null) {
                    Text("نحوه جایگذاری در کادر:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ImageFitMode.entries.forEach { fm ->
                            FilterChip(
                                selected = fitMode == fm,
                                onClick = { fitMode = fm },
                                label = { Text(fm.titleFa) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("کاهش نویز + شارپ‌سازی", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = denoise, onCheckedChange = { denoise = it })
                }

                Text("شارپنس (${(sharpness * 100).toInt()}٪):")
                Slider(value = sharpness, onValueChange = { sharpness = it }, valueRange = 0f..1.4f)

                Text("کنتراست (${"%.2f".format(contrast)}):")
                Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.8f..1.4f)

                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = currentSource != null && !processing,
                onClick = {
                    val src = currentSource ?: return@Button
                    scope.launch {
                        processing = true
                        errorMsg = null
                        val out = File(workDir, "reframed_${System.currentTimeMillis()}.jpg")
                        val res = ImageUpscaleAndReframeEngine.processImage(
                            context = context,
                            sourceFile = src,
                            config = ImageEnhanceConfig(
                                preset = preset,
                                fitMode = fitMode,
                                sharpness = sharpness,
                                contrast = contrast,
                                denoiseBeforeSharpen = denoise
                            ),
                            outFile = out
                        )
                        processing = false
                        res.onSuccess(onApplied).onFailure {
                            errorMsg = it.localizedMessage ?: "خطا در پردازش تصویر"
                        }
                    }
                }
            ) {
                if (processing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.Black)
                    Spacer(Modifier.width(6.dp))
                }
                Text("اعمال و جایگذاری ✓", color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}
