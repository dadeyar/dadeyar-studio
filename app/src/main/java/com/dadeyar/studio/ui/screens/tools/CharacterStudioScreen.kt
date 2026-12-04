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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.data.VoiceGender
import com.dadeyar.studio.engine.ProductImageEnhancer
import com.dadeyar.studio.engine.VideoAnalyzer
import com.dadeyar.studio.network.StudioAiWorkflows
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterStudioScreen(
    settings: AppSettings,
    storage: StudioStorage,
    characters: List<CharacterPreset>,
    workflows: StudioAiWorkflows,
    onCharactersChanged: (List<CharacterPreset>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Questionnaire/FreeText, 1=RefPhoto, 2=VideoSample
    var isBusy by remember { mutableStateOf(false) }

    // Tab 0 fields
    var gender by remember { mutableStateOf(VoiceGender.FEMALE) }
    var ageRange by remember { mutableStateOf("۲۸ ساله") }
    var styleDesc by remember { mutableStateOf("کت شلوار کرم‌بژ شیک، روسری حریر بژ مرتب، آرایش ملایم، خال کوچک روی گونه چپ") }
    var freeTextDesc by remember { mutableStateOf("") }
    var generatedName by remember { mutableStateOf("") }
    var generatedSummary by remember { mutableStateOf("") }
    var generatedPortraitPrompt by remember { mutableStateOf("") }
    var generatedBodyPrompt by remember { mutableStateOf("") }
    var generatedVoice by remember { mutableStateOf("Despina") }

    // Tab 1 fields
    var refPhotoPath by remember { mutableStateOf("") }
    var refCharName by remember { mutableStateOf("") }
    var refPromptEn by remember { mutableStateOf("") }

    // Tab 2 fields
    var videoHint by remember { mutableStateOf("") }

    val refImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val out = File(storage.mediaDir("characters"), "char_ref_${System.currentTimeMillis()}.jpg")
            val res = ProductImageEnhancer.copyUriToFile(context, uri, out)
            res.onSuccess { file ->
                refPhotoPath = file.absolutePath
                val label = refCharName.ifBlank { "کاراکتر مرجع" }
                refPromptEn = "Use the exact person shown in this uploaded reference portrait photo ($label). Maintain 100% identical facial structure, skin tone, hairstyle/headscarf, eyes, and outfit across all shots. Plain light-grey studio background, 85mm commercial portrait lens."
            }.onFailure {
                snackbar.showSnackbar(it.localizedMessage ?: "خطا در بارگذاری تصویر")
            }
        }
    }

    val sampleVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            val thumb = File(storage.mediaDir("characters"), "char_vid_${System.currentTimeMillis()}.jpg")
            val kfRes = VideoAnalyzer.extractKeyframesForAnalysis(context, uri, count = 4, thumbnailOutFile = thumb)
            if (kfRes.isFailure) {
                isBusy = false
                snackbar.showSnackbar(kfRes.exceptionOrNull()?.localizedMessage ?: "خطا در خواندن ویدئو")
                return@launch
            }
            val kf = kfRes.getOrThrow()
            val aiRes = workflows.extractCharacterFromKeyframes(
                settings = settings,
                keyframesBase64 = kf.base64Jpegs,
                userHintFa = videoHint,
                thumbnailPath = kf.thumbnailPath
            )
            isBusy = false
            aiRes.onSuccess { preset ->
                val updated = storage.upsertCharacter(preset)
                onCharactersChanged(updated)
                snackbar.showSnackbar("الگوی کاراکتر «${preset.name}» از ویدئو استخراج و ذخیره شد ✅")
            }.onFailure { err ->
                snackbar.showSnackbar(err.localizedMessage ?: "خطا در تحلیل کاراکتر ویدئو")
            }
        }
    }

    ToolStudioScaffold(
        title = "استودیوی کاراکتر و الگوبرداری چهره",
        subtitle = "ساخت کاراکتر ثابت از پرسشنامه، عکس مرجع، یا استخراج خودکار از ویدئوی نمونه",
        snackbarHostState = snackbar,
        onBack = onBack
    ) {
        ToolSectionCard {
            TabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("پرسشنامه / متن") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("از عکس مرجع") })
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("الگو از ویدئو") })
            }

            when (activeTab) {
                0 -> {
                    Text("جنسیت کاراکتر:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoiceGender.entries.forEach { g ->
                            FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g.titleFa) })
                        }
                    }
                    OutlinedTextField(
                        value = ageRange,
                        onValueChange = { ageRange = it },
                        label = { Text("بازه سنی (مثلاً ۲۸ ساله)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = styleDesc,
                        onValueChange = { styleDesc = it },
                        label = { Text("پوشش، مدل مو/روسری و ویژگی چهره") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = freeTextDesc,
                        onValueChange = { freeTextDesc = it },
                        label = { Text("یا توضیح دلخواه آزاد به فارسی (اختیاری)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = !isBusy,
                        onClick = {
                            scope.launch {
                                isBusy = true
                                val combined = "سن: $ageRange\nاستایل و چهره: $styleDesc\nتوضیح اضافه: $freeTextDesc"
                                val res = workflows.generateCharacterPrompts(settings, combined, gender)
                                isBusy = false
                                res.onSuccess { b ->
                                    generatedName = b.name
                                    generatedSummary = b.summaryFa
                                    generatedPortraitPrompt = b.portraitPromptEn
                                    generatedBodyPrompt = b.bodyPromptEn
                                    generatedVoice = b.suggestedFlowVoice
                                }.onFailure { err ->
                                    snackbar.showSnackbar(err.localizedMessage ?: "خطا در تولید پرامپت")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                        else Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black)
                        Spacer(Modifier.width(6.dp))
                        Text("ساخت پرامپت پرتره و بدن برای Google Flow", color = Color.Black)
                    }

                    if (generatedPortraitPrompt.isNotBlank()) {
                        OutlinedTextField(
                            value = generatedName,
                            onValueChange = { generatedName = it },
                            label = { Text("نام کاراکتر") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("پرامپت پرتره (Nano Banana 2.1):", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(
                            value = generatedPortraitPrompt,
                            onValueChange = { generatedPortraitPrompt = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("پرامپت تمام‌قد (Create body):", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(
                            value = generatedBodyPrompt,
                            onValueChange = { generatedBodyPrompt = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = {
                                clipboard.setText(AnnotatedString(generatedPortraitPrompt))
                                scope.launch { snackbar.showSnackbar("پرامپت پرتره کپی شد.") }
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("کپی پرتره")
                            }
                            Button(onClick = {
                                val preset = CharacterPreset(
                                    name = generatedName.ifBlank { "کاراکتر جدید" },
                                    gender = gender,
                                    appearanceSummaryFa = generatedSummary.ifBlank { styleDesc },
                                    flowPromptEn = "$generatedPortraitPrompt\n[BODY]: $generatedBodyPrompt",
                                    assignedFlowVoice = generatedVoice,
                                    sourceTag = "پرسشنامه"
                                )
                                onCharactersChanged(storage.upsertCharacter(preset))
                                scope.launch { snackbar.showSnackbar("کاراکتر در کتابخانه ذخیره شد ✅") }
                            }) {
                                Icon(Icons.Rounded.Save, contentDescription = null, tint = Color.Black)
                                Spacer(Modifier.width(6.dp))
                                Text("ذخیره در کتابخانه", color = Color.Black)
                            }
                        }
                    }
                }

                1 -> {
                    OutlinedTextField(
                        value = refCharName,
                        onValueChange = { refCharName = it },
                        label = { Text("نام کاراکتر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(onClick = { refImagePicker.launch("image/*") }) {
                        Icon(Icons.Rounded.Image, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("انتخاب تصویر مرجع چهره")
                    }
                    if (refPhotoPath.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LocalThumbnailImage(refPhotoPath, null, modifier = Modifier.size(84.dp))
                            Text("تصویر مرجع بارگذاری شد.", style = MaterialTheme.typography.bodyMedium)
                        }
                        OutlinedTextField(
                            value = refPromptEn,
                            onValueChange = { refPromptEn = it },
                            label = { Text("پرامپت کاراکتر در Google Flow") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = {
                            val preset = CharacterPreset(
                                name = refCharName.ifBlank { "کاراکتر تصویری" },
                                gender = gender,
                                appearanceSummaryFa = "ساخته‌شده از تصویر مرجع شخصی",
                                flowPromptEn = refPromptEn,
                                portraitImagePath = refPhotoPath,
                                sourceTag = "تصویر مرجع"
                            )
                            onCharactersChanged(storage.upsertCharacter(preset))
                            scope.launch { snackbar.showSnackbar("کاراکتر تصویری ذخیره شد ✅") }
                        }) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = Color.Black)
                            Spacer(Modifier.width(6.dp))
                            Text("ذخیره کاراکتر", color = Color.Black)
                        }
                    }
                }

                else -> {
                    Text(
                        "یک ویدئوی نمونه بدهید تا فریم‌های آن تحلیل شود و ویژگی‌های ظاهری و پوشش شخصیت به‌صورت خودکار به‌عنوان الگو به کتابخانه اضافه شود.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = videoHint,
                        onValueChange = { videoHint = it },
                        label = { Text("یادداشت اختیاری درباره کاراکتر داخل ویدئو") },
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
                        Text("انتخاب ویدئو و استخراج الگوی کاراکتر", color = Color.Black)
                    }
                }
            }
        }

        // Saved Characters Library
        ToolSectionCard {
            Text("کتابخانه کاراکترهای ذخیره‌شده (${characters.size})", style = MaterialTheme.typography.titleMedium)
            if (characters.isEmpty()) {
                Text("هنوز کاراکتری ذخیره نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                characters.forEach { ch ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (ch.portraitImagePath.isNotBlank()) {
                            LocalThumbnailImage(ch.portraitImagePath, ch.name, modifier = Modifier.size(64.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${ch.name} (${ch.gender.titleFa}) • ${ch.sourceTag}", style = MaterialTheme.typography.titleMedium)
                            if (ch.appearanceSummaryFa.isNotBlank()) {
                                Text(ch.appearanceSummaryFa, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("صدا: ${ch.assignedFlowVoice}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(ch.flowPromptEn))
                            scope.launch { snackbar.showSnackbar("پرامپت کاراکتر کپی شد.") }
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی پرامپت")
                        }
                        IconButton(onClick = { onCharactersChanged(storage.deleteCharacter(ch.id)) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}
