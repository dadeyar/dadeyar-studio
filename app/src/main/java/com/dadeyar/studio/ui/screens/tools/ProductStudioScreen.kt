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
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.engine.ProductImageEnhancer
import com.dadeyar.studio.network.AiImageGeneratorService
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductStudioScreen(
    storage: StudioStorage,
    products: List<ProductAsset>,
    environments: List<EnvironmentPreset>,
    defaultRatio: AspectRatio,
    settings: AppSettings = AppSettings(),
    onProductsChanged: (List<ProductAsset>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var productName by remember { mutableStateOf("") }
    var rawUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var rawSavedPaths by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedRatio by remember { mutableStateOf(defaultRatio) }
    var selectedEnvId by remember { mutableStateOf<String?>(null) }

    // Level 1 Offline Enhancer Controls
    var brightness by remember { mutableFloatStateOf(0.06f) }
    var contrast by remember { mutableFloatStateOf(1.14f) }
    var warmth by remember { mutableFloatStateOf(0.08f) }
    var saturation by remember { mutableFloatStateOf(1.12f) }
    var enhancedFile by remember { mutableStateOf<File?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    // Level 2 Flow Studio Result Upload or Direct AI Image Gen
    var flowStudioImagePath by remember { mutableStateOf("") }
    var generatingProductImg by remember { mutableStateOf(false) }

    val multiAnglePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val limited = uris.take(3)
        rawUris = limited
        scope.launch {
            val copied = mutableListOf<String>()
            limited.forEachIndexed { idx, uri ->
                val f = File(storage.mediaDir("products"), "raw_${idx}_${System.currentTimeMillis()}.jpg")
                if (ProductImageEnhancer.copyUriToFile(context, uri, f).isSuccess) {
                    copied.add(f.absolutePath)
                }
            }
            rawSavedPaths = copied
            snackbar.showSnackbar("${limited.size} عکس محصول بارگذاری شد.")
        }
    }

    val flowResultPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val out = File(storage.mediaDir("products"), "flow_studio_${System.currentTimeMillis()}.jpg")
            ProductImageEnhancer.copyUriToFile(context, uri, out).onSuccess {
                flowStudioImagePath = it.absolutePath
                snackbar.showSnackbar("تصویر استودیویی خروجی Flow دریافت شد ✅")
            }
        }
    }

    val envPrompt = environments.firstOrNull { it.id == selectedEnvId }?.flowPromptEn.orEmpty()
    val generatedFlowPrompt = ProductImageEnhancer.buildFlowProductStudioPrompt(
        productName = productName,
        angleCount = maxOf(1, rawUris.size),
        aspectRatio = selectedRatio,
        environmentPromptEn = envPrompt
    )

    ToolStudioScaffold(
        title = "استودیوی ارتقای سینمایی محصول",
        subtitle = "ورود ۱ تا ۳ زاویه عکس خانگی + ارتقای آفلاین تبلت و ساخت پرامپت استودیویی Google Flow",
        snackbarHostState = snackbar,
        onBack = onBack
    ) {
        ToolSectionCard {
            Text("۱. معرفی و انتخاب عکس‌های محصول (۱ تا ۳ زاویه)", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = productName,
                onValueChange = { productName = it },
                label = { Text("نام محصول (مثلاً عطر Blue Lady)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(onClick = { multiAnglePicker.launch("image/*") }) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    if (rawUris.isEmpty()) "انتخاب ۱ تا ۳ عکس خانگی محصول"
                    else "${rawUris.size} زاویه عکس انتخاب شد ✅"
                )
            }
            if (rawSavedPaths.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rawSavedPaths.forEach { p ->
                        LocalThumbnailImage(p, null, modifier = Modifier.size(74.dp))
                    }
                }
            }
        }

        // Level 1: Offline Instant Enhancement
        if (rawUris.isNotEmpty()) {
            ToolSectionCard {
                Text("۲. ارتقای فوری و آفلاین روی تبلت", style = MaterialTheme.typography.titleMedium)
                Text("نورپردازی (Brightness): ${"%+.2f".format(brightness)}")
                Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -0.25f..0.25f)
                Text("کنتراست سینمایی: ${"%.2f".format(contrast)}")
                Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.85f..1.50f)
                Text("گرمای نور: ${"%+.2f".format(warmth)}")
                Slider(value = warmth, onValueChange = { warmth = it }, valueRange = -0.20f..0.20f)
                Text("اشباع رنگ: ${"%.2f".format(saturation)}")
                Slider(value = saturation, onValueChange = { saturation = it }, valueRange = 0.70f..1.50f)

                Button(
                    enabled = !isBusy,
                    onClick = {
                        scope.launch {
                            isBusy = true
                            val out = File(storage.mediaDir("products"), "enh_${System.currentTimeMillis()}.jpg")
                            val res = ProductImageEnhancer.enhanceProductPhoto(
                                context = context,
                                sourceUri = rawUris.first(),
                                outFile = out,
                                brightness = brightness,
                                contrast = contrast,
                                warmth = warmth,
                                saturation = saturation
                            )
                            isBusy = false
                            res.onSuccess { enhancedFile = it }
                                .onFailure { snackbar.showSnackbar(it.localizedMessage ?: "خطا در ارتقا") }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                    else Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = Color.Black)
                    Spacer(Modifier.width(6.dp))
                    Text("اعمال ارتقای سینمایی روی عکس", color = Color.Black)
                }

                if (enhancedFile != null) {
                    LocalThumbnailImage(enhancedFile!!.absolutePath, null, modifier = Modifier.fillMaxWidth().height(220.dp))
                    OutlinedButton(onClick = {
                        scope.launch {
                            val uri = ProductImageEnhancer.saveImageToGallery(
                                context,
                                enhancedFile!!,
                                "DadeyarProduct_${System.currentTimeMillis()}"
                            )
                            snackbar.showSnackbar(if (uri != null) "در گالری ذخیره شد ✅" else "خطا در ذخیره")
                        }
                    }) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("ذخیره نسخه ارتقایافته در گالری")
                    }
                }
            }
        }

        // Level 2: Proven Multi-Angle Google Flow Studio Prompt
        ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) {
            Text("۳. پرامپت حرفه‌ای پاکسازی پس‌زمینه در Google Flow", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AspectRatio.entries.forEach { r ->
                    FilterChip(selected = selectedRatio == r, onClick = { selectedRatio = r }, label = { Text(r.labelFa) })
                }
            }
            if (environments.isNotEmpty()) {
                Text("محیط پس‌زمینه پیشنهادی (اختیاری):", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = selectedEnvId == null, onClick = { selectedEnvId = null }, label = { Text("میز گردوی لوکس پیش‌فرض") })
                    environments.forEach { e ->
                        FilterChip(selected = selectedEnvId == e.id, onClick = { selectedEnvId = e.id }, label = { Text(e.name) })
                    }
                }
            }

            OutlinedTextField(
                value = generatedFlowPrompt,
                onValueChange = {},
                readOnly = true,
                label = { Text("پرامپت آماده برای کپی در Google Flow") },
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = !generatingProductImg,
                    onClick = {
                        scope.launch {
                            generatingProductImg = true
                            val outFile = File(storage.mediaDir("products"), "ai_product_${System.currentTimeMillis()}.jpg")
                            val res = AiImageGeneratorService().generateImage(
                                settings = settings,
                                promptEn = generatedFlowPrompt,
                                aspectRatio = selectedRatio,
                                outImageFile = outFile
                            )
                            generatingProductImg = false
                            res.onSuccess { f ->
                                flowStudioImagePath = f.absolutePath
                                snackbar.showSnackbar("عکس تبلیغاتی محصول با AI ساخته شد ✅")
                            }.onFailure { err ->
                                snackbar.showSnackbar(err.localizedMessage ?: "خطا در تولید عکس محصول")
                            }
                        }
                    }
                ) {
                    if (generatingProductImg) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("تولید مستقیم تصویر محصول با AI")
                }
                OutlinedButton(onClick = {
                    clipboard.setText(AnnotatedString(generatedFlowPrompt))
                    scope.launch { snackbar.showSnackbar("پرامپت محصول کپی شد ✅") }
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("کپی پرامپت Flow")
                }
                OutlinedButton(onClick = { flowResultPicker.launch("image/*") }) {
                    Text(if (flowStudioImagePath.isBlank()) "بارگذاری خروجی Flow" else "خروجی آماده شد ✅")
                }
            }

            Button(
                enabled = rawSavedPaths.isNotEmpty() || flowStudioImagePath.isNotBlank() || enhancedFile != null,
                onClick = {
                    val finalEnhanced = flowStudioImagePath.ifBlank { enhancedFile?.absolutePath.orEmpty() }
                    val asset = ProductAsset(
                        name = productName.ifBlank { "محصول جدید" },
                        rawPhotoPaths = rawSavedPaths,
                        enhancedPhotoPath = finalEnhanced,
                        flowStudioPromptEn = generatedFlowPrompt
                    )
                    onProductsChanged(storage.upsertProduct(asset))
                    scope.launch { snackbar.showSnackbar("محصول در کتابخانه ذخیره شد ✅") }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, tint = Color.Black)
                Spacer(Modifier.width(6.dp))
                Text("ذخیره محصول در کتابخانه", color = Color.Black)
            }
        }

        // Saved Products Library
        ToolSectionCard {
            Text("کتابخانه محصولات (${products.size})", style = MaterialTheme.typography.titleMedium)
            if (products.isEmpty()) {
                Text("هنوز محصولی ذخیره نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                products.forEach { prod ->
                    val thumbPath = prod.enhancedPhotoPath.ifBlank { prod.rawPhotoPaths.firstOrNull().orEmpty() }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (thumbPath.isNotBlank()) {
                            LocalThumbnailImage(thumbPath, prod.name, modifier = Modifier.size(64.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(prod.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${prod.rawPhotoPaths.size} عکس مرجع • ${if (prod.enhancedPhotoPath.isNotBlank()) "نسخه استودیویی آماده ✅" else "فقط عکس خام"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(prod.flowStudioPromptEn))
                            scope.launch { snackbar.showSnackbar("پرامپت محصول کپی شد.") }
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی")
                        }
                        IconButton(onClick = { onProductsChanged(storage.deleteProduct(prod.id)) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
