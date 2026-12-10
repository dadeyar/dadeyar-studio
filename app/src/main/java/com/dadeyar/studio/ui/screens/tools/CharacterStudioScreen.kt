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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.CharacterOutfitPresets
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.data.VoiceGender
import com.dadeyar.studio.engine.ImageTargetPreset
import com.dadeyar.studio.engine.ProductImageEnhancer
import com.dadeyar.studio.engine.VideoAnalyzer
import com.dadeyar.studio.network.AiImageGeneratorService
import com.dadeyar.studio.network.StudioAiWorkflows
import com.dadeyar.studio.ui.components.HelpInfoButton
import com.dadeyar.studio.ui.components.HelpTopic
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterStudioScreen(
    settings: AppSettings,
    storage: StudioStorage,
    characters: List<CharacterPreset>,
    voiceProfiles: List<SavedVoiceProfile> = emptyList(),
    workflows: StudioAiWorkflows,
    onCharactersChanged: (List<CharacterPreset>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Identity/DNA, 1=Turnaround Photos, 2=Video Sample
    var isBusy by remember { mutableStateOf(false) }

    // Tab 0 fields (Locked Identity + Outfit + Voice Bind)
    var gender by remember { mutableStateOf(VoiceGender.FEMALE) }
    var ageRange by remember { mutableStateOf("۲۸ ساله") }
    var outfitFa by remember { mutableStateOf(CharacterOutfitPresets.ALL.first().titleFa) }
    var outfitEn by remember { mutableStateOf(CharacterOutfitPresets.ALL.first().promptEn) }
    var styleDesc by remember { mutableStateOf("چهره طبیعی ایرانی، ابروهای مرتب، لبخند گرم و حرفه‌ای، خال کوچک روی گونه چپ") }
    var freeTextDesc by remember { mutableStateOf("") }
    var linkedVoiceId by remember { mutableStateOf("") }

    var generatedName by remember { mutableStateOf("") }
    var generatedSummary by remember { mutableStateOf("") }
    var generatedPortraitPrompt by remember { mutableStateOf("") }
    var generatedBodyPrompt by remember { mutableStateOf("") }
    var generatedPortraitImagePath by remember { mutableStateOf("") }
    var generatedFullBodyImagePath by remember { mutableStateOf("") }
    var selectedAiFraming by remember { mutableStateOf("FULL_BODY") } // PORTRAIT | HALF_BODY | FULL_BODY
    var generatingPortraitImg by remember { mutableStateOf(false) }
    var generatingBodyImg by remember { mutableStateOf(false) }

    // Tab 1 fields (3-Angle Turnaround Sheet)
    var refPhotoPath by remember { mutableStateOf("") }
    var refThreeQuarterPath by remember { mutableStateOf("") }
    var refBodyPath by remember { mutableStateOf("") }
    var refCharName by remember { mutableStateOf("") }
    var refPromptEn by remember { mutableStateOf("") }
    var pickingPhotoSlot by remember { mutableStateOf("PORTRAIT") } // PORTRAIT | THREE_Q | BODY

    // Tab 2 fields
    var videoHint by remember { mutableStateOf("") }

    // Edit Dialog state
    var editingCharacter by remember { mutableStateOf<CharacterPreset?>(null) }
    var upscalePortraitFor by remember { mutableStateOf<CharacterPreset?>(null) }

    val refImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val out = File(storage.mediaDir("characters"), "char_${pickingPhotoSlot.lowercase()}_${System.currentTimeMillis()}.jpg")
            ProductImageEnhancer.copyUriToFile(context, uri, out).onSuccess { file ->
                when (pickingPhotoSlot) {
                    "PORTRAIT" -> {
                        refPhotoPath = file.absolutePath
                        val label = refCharName.ifBlank { "کاراکتر مرجع" }
                        if (refPromptEn.isBlank()) {
                            refPromptEn = "Use the exact person shown in this uploaded multi-angle reference pack ($label). Keep 100% identical facial structure, skin tone, eye shape, age, and distinctive marks across Google Flow, Image API, and all AI generators. Outfit can vary safely while face stays locked."
                        }
                    }
                    "THREE_Q" -> refThreeQuarterPath = file.absolutePath
                    else -> refBodyPath = file.absolutePath
                }
                snackbar.showSnackbar("تصویر زاویه انتخاب‌شده اضافه شد ✅")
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
                val enriched = preset.copy(
                    lockedVisualDnaEn = preset.flowPromptEn,
                    sourceTag = "الگو از ویدئو"
                )
                onCharactersChanged(storage.upsertCharacter(enriched))
                snackbar.showSnackbar("پکیج کاراکتر «${enriched.name}» از ویدئو استخراج و ذخیره شد ✅")
            }.onFailure { err ->
                snackbar.showSnackbar(err.localizedMessage ?: "خطا در تحلیل کاراکتر ویدئو")
            }
        }
    }

    ToolStudioScaffold(
        title = "استودیوی کاراکتر ثابت (Identity Pack) و تغییر پوشش",
        subtitle = "ساخت شناسنامه هویت ثابت برای Google Flow و سایر موتورها + تغییر آزادانه لباس و اتصال صدای کلون‌شده",
        snackbarHostState = snackbar,
        onBack = onBack
    ) {
        ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
            TabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("هویت ثابت + لباس") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("برگه ۳ زاویه عکس") })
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
                        label = { Text("بازه سنی و ویژگی ثابت چهره") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = styleDesc,
                        onValueChange = { styleDesc = it },
                        label = { Text("مشخصات چهره (DNA ثابت در همه ویدئوها)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("پوشش / لباس پیش‌فرض کاراکتر (قابل تغییر در هر پروژه):", style = MaterialTheme.typography.labelLarge)
                        HelpInfoButton(HelpTopic.CHARACTER_IDENTITY_OUTFIT)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CharacterOutfitPresets.ALL.forEach { op ->
                            FilterChip(
                                selected = outfitEn == op.promptEn,
                                onClick = {
                                    outfitFa = op.titleFa
                                    outfitEn = op.promptEn
                                },
                                label = { Text(op.titleFa) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = outfitFa,
                        onValueChange = { outfitFa = it },
                        label = { Text("توضیح فارسی پوشش پیش‌فرض") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (voiceProfiles.isNotEmpty()) {
                        Text("اتصال صدای ثابت از مخزن صدا (اختیاری):", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = linkedVoiceId.isBlank(),
                                onClick = { linkedVoiceId = "" },
                                label = { Text("بدون اتصال") }
                            )
                            voiceProfiles.forEach { vp ->
                                FilterChip(
                                    selected = linkedVoiceId == vp.id,
                                    onClick = { linkedVoiceId = vp.id },
                                    label = { Text(vp.name) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = freeTextDesc,
                        onValueChange = { freeTextDesc = it },
                        label = { Text("جزئیات تکمیلی دلخواه (اختیاری)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = !isBusy,
                        onClick = {
                            scope.launch {
                                isBusy = true
                                val combined = "سن: $ageRange\nچهره ثابت: $styleDesc\nپوشش فعلی: $outfitFa ($outfitEn)\nتوضیح اضافه: $freeTextDesc"
                                val res = workflows.generateCharacterPrompts(settings, combined, gender)
                                isBusy = false
                                res.onSuccess { b ->
                                    generatedName = b.name
                                    generatedSummary = b.summaryFa
                                    generatedPortraitPrompt = b.portraitPromptEn
                                    generatedBodyPrompt = b.bodyPromptEn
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
                        Text("ساخت پکیج هویت ثابت (Face DNA + Outfit)", color = Color.Black)
                    }

                    if (generatedPortraitPrompt.isNotBlank()) {
                        OutlinedTextField(
                            value = generatedName,
                            onValueChange = { generatedName = it },
                            label = { Text("نام کاراکتر") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = generatedPortraitPrompt,
                            onValueChange = { generatedPortraitPrompt = it },
                            label = { Text("DNA چهره ثابت (Locked Visual Identity)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = generatedBodyPrompt,
                            onValueChange = { generatedBodyPrompt = it },
                            label = { Text("پرامپت تمام‌قد (Create body)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("کادر تولید تصویر AI (چهره / نیم‌تنه / تمام‌قد کامل):", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("PORTRAIT" to "پرتره چهره", "HALF_BODY" to "نیم‌تنه (تا کمر)", "FULL_BODY" to "تمام‌قد کامل (سر تا پا)").forEach { (k, lbl) ->
                                FilterChip(
                                    selected = selectedAiFraming == k,
                                    onClick = { selectedAiFraming = k },
                                    label = { Text(lbl) }
                                )
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                enabled = !generatingPortraitImg && !generatingBodyImg,
                                onClick = {
                                    scope.launch {
                                        generatingPortraitImg = true
                                        val framingDirective = when (selectedAiFraming) {
                                            "PORTRAIT" -> "close-up head and shoulders studio portrait"
                                            "HALF_BODY" -> "medium half-body waist-up studio portrait"
                                            else -> "full-body head-to-toe standing studio shot showing entire outfit, shoes, natural posture"
                                        }
                                        val outFile = File(storage.mediaDir("characters"), "ai_char_${System.currentTimeMillis()}.jpg")
                                        val baseP = if (selectedAiFraming == "FULL_BODY" && generatedBodyPrompt.isNotBlank()) generatedBodyPrompt else generatedPortraitPrompt
                                        val res = AiImageGeneratorService().generateImage(
                                            settings = settings,
                                            promptEn = "$baseP, $framingDirective, 85mm photorealistic studio, clean plain light-grey background, 8k",
                                            aspectRatio = settings.defaultAspectRatio,
                                            outImageFile = outFile
                                        )
                                        generatingPortraitImg = false
                                        res.onSuccess { f ->
                                            if (selectedAiFraming == "FULL_BODY") {
                                                generatedFullBodyImagePath = f.absolutePath
                                                if (generatedPortraitImagePath.isBlank()) generatedPortraitImagePath = f.absolutePath
                                            } else {
                                                generatedPortraitImagePath = f.absolutePath
                                            }
                                            snackbar.showSnackbar("تصویر کاراکتر ساخته شد ✅ (روی عکس لمس کنید تا زوم شود)")
                                        }.onFailure { err ->
                                            snackbar.showSnackbar(err.localizedMessage ?: "خطا در تولید تصویر کاراکتر")
                                        }
                                    }
                                }
                            ) {
                                if (generatingPortraitImg) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    when (selectedAiFraming) {
                                        "PORTRAIT" -> "تولید پرتره با AI"
                                        "HALF_BODY" -> "تولید نیم‌تنه با AI"
                                        else -> "تولید تصویر تمام‌قد با AI"
                                    }
                                )
                            }
                            OutlinedButton(
                                enabled = !generatingPortraitImg && !generatingBodyImg && generatedBodyPrompt.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        generatingBodyImg = true
                                        val outFile = File(storage.mediaDir("characters"), "ai_body_${System.currentTimeMillis()}.jpg")
                                        val res = AiImageGeneratorService().generateImage(
                                            settings = settings,
                                            promptEn = "$generatedBodyPrompt, full-body head-to-toe standing studio photo showing complete outfit and shoes, clean plain studio backdrop, 8k",
                                            aspectRatio = AspectRatio.PORTRAIT_9_16,
                                            outImageFile = outFile
                                        )
                                        generatingBodyImg = false
                                        res.onSuccess { f ->
                                            generatedFullBodyImagePath = f.absolutePath
                                            if (generatedPortraitImagePath.isBlank()) generatedPortraitImagePath = f.absolutePath
                                            snackbar.showSnackbar("عکس تمام‌قد کامل ساخته شد ✅")
                                        }.onFailure { err ->
                                            snackbar.showSnackbar(err.localizedMessage ?: "خطا در ساخت عکس تمام‌قد")
                                        }
                                    }
                                }
                            ) {
                                if (generatingBodyImg) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("ساخت جداگانه تمام‌قد (Head-to-Toe)")
                            }
                            OutlinedButton(onClick = {
                                clipboard.setText(AnnotatedString(generatedPortraitPrompt))
                                scope.launch { snackbar.showSnackbar("پرامپت پرتره کپی شد.") }
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("کپی پرامپت")
                            }
                            Button(onClick = {
                                val preset = CharacterPreset(
                                    name = generatedName.ifBlank { "کاراکتر ثابت" },
                                    gender = gender,
                                    appearanceSummaryFa = generatedSummary.ifBlank { styleDesc },
                                    flowPromptEn = "$generatedPortraitPrompt\n[BODY]: $generatedBodyPrompt",
                                    lockedVisualDnaEn = generatedPortraitPrompt,
                                    portraitImagePath = generatedPortraitImagePath.ifBlank { generatedFullBodyImagePath },
                                    bodyImagePath = generatedFullBodyImagePath,
                                    defaultOutfitFa = outfitFa,
                                    defaultOutfitEn = outfitEn,
                                    linkedVoiceProfileId = linkedVoiceId,
                                    sourceTag = "پکیج هویت"
                                )
                                onCharactersChanged(storage.upsertCharacter(preset))
                                scope.launch { snackbar.showSnackbar("کاراکتر ثابت در کتابخانه ذخیره شد ✅") }
                            }) {
                                Icon(Icons.Rounded.Save, contentDescription = null, tint = Color.Black)
                                Spacer(Modifier.width(6.dp))
                                Text("ذخیره در کتابخانه", color = Color.Black)
                            }
                        }

                        if (generatedPortraitImagePath.isNotBlank() || generatedFullBodyImagePath.isNotBlank()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (generatedPortraitImagePath.isNotBlank() && File(generatedPortraitImagePath).exists()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("تصویر اول (لمس = زوم و جزئیات):", style = MaterialTheme.typography.labelSmall)
                                        LocalThumbnailImage(
                                            path = generatedPortraitImagePath,
                                            contentDescription = "پرتره ${generatedName.ifBlank { "کاراکتر" }}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(140.dp)
                                        )
                                        OutlinedButton(onClick = {
                                            scope.launch {
                                                val saved = ProductImageEnhancer.saveImageToGallery(
                                                    context,
                                                    File(generatedPortraitImagePath),
                                                    "DadeyarChar_${System.currentTimeMillis()}"
                                                )
                                                snackbar.showSnackbar(if (saved != null) "در گالری (Pictures/DadeyarStudio) ذخیره شد ✅" else "خطا در ذخیره")
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ذخیره در گالری")
                                        }
                                    }
                                }
                                if (generatedFullBodyImagePath.isNotBlank() && generatedFullBodyImagePath != generatedPortraitImagePath && File(generatedFullBodyImagePath).exists()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("تصویر تمام‌قد (لمس = زوم و جزئیات):", style = MaterialTheme.typography.labelSmall)
                                        LocalThumbnailImage(
                                            path = generatedFullBodyImagePath,
                                            contentDescription = "تمام‌قد ${generatedName.ifBlank { "کاراکتر" }}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(140.dp)
                                        )
                                        OutlinedButton(onClick = {
                                            scope.launch {
                                                val saved = ProductImageEnhancer.saveImageToGallery(
                                                    context,
                                                    File(generatedFullBodyImagePath),
                                                    "DadeyarCharBody_${System.currentTimeMillis()}"
                                                )
                                                snackbar.showSnackbar(if (saved != null) "تصویر تمام‌قد در گالری ذخیره شد ✅" else "خطا در ذخیره")
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ذخیره در گالری")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Text(
                        "برای قفل ۱۰۰٪ چهره در همه سرویس‌دهنده‌ها (Google Flow، تولید تصویر و سایر ابزارها) تا ۳ زاویه از شخصیت را ثبت کنید:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = refCharName,
                        onValueChange = { refCharName = it },
                        label = { Text("نام کاراکتر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { pickingPhotoSlot = "PORTRAIT"; refImagePicker.launch("image/*") }) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (refPhotoPath.isBlank()) "۱. عکس تمام‌رخ (الزامی)" else "تغییر تمام‌رخ ✓")
                        }
                        OutlinedButton(onClick = { pickingPhotoSlot = "THREE_Q"; refImagePicker.launch("image/*") }) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (refThreeQuarterPath.isBlank()) "۲. زاویه سه‌رخ (اختیاری)" else "تغییر سه‌رخ ✓")
                        }
                        OutlinedButton(onClick = { pickingPhotoSlot = "BODY"; refImagePicker.launch("image/*") }) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (refBodyPath.isBlank()) "۳. نمای تمام‌قد (اختیاری)" else "تغییر تمام‌قد ✓")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (refPhotoPath.isNotBlank()) LocalThumbnailImage(refPhotoPath, "تمام‌رخ", modifier = Modifier.size(72.dp))
                        if (refThreeQuarterPath.isNotBlank()) LocalThumbnailImage(refThreeQuarterPath, "سه‌رخ", modifier = Modifier.size(72.dp))
                        if (refBodyPath.isNotBlank()) LocalThumbnailImage(refBodyPath, "تمام‌قد", modifier = Modifier.size(72.dp))
                    }

                    Text("پوشش پیش‌فرض (قابل تغییر در هر پروژه):", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CharacterOutfitPresets.ALL.take(4).forEach { op ->
                            FilterChip(
                                selected = outfitEn == op.promptEn,
                                onClick = { outfitFa = op.titleFa; outfitEn = op.promptEn },
                                label = { Text(op.titleFa) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = outfitFa,
                        onValueChange = { outfitFa = it },
                        label = { Text("توضیح فارسی پوشش پیش‌فرض") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (refPhotoPath.isNotBlank()) {
                        var refAiSummaryFa by remember(refPhotoPath) { mutableStateOf("") }
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = {
                                scope.launch {
                                    isBusy = true
                                    val encoded = listOf(refPhotoPath, refThreeQuarterPath, refBodyPath)
                                        .filter { it.isNotBlank() }
                                        .mapNotNull { VideoAnalyzer.encodeImageFileForVision(File(it)).getOrNull() }
                                    if (encoded.isEmpty()) {
                                        isBusy = false
                                        snackbar.showSnackbar("تصویری برای تحلیل یافت نشد.")
                                        return@launch
                                    }
                                    val res = workflows.extractCharacterFromKeyframes(
                                        settings = settings,
                                        keyframesBase64 = encoded,
                                        userHintFa = refCharName,
                                        thumbnailPath = refPhotoPath
                                    )
                                    isBusy = false
                                    res.onSuccess { extracted ->
                                        if (refCharName.isBlank()) refCharName = extracted.name
                                        gender = extracted.gender
                                        refAiSummaryFa = extracted.appearanceSummaryFa
                                        refPromptEn = extracted.flowPromptEn
                                        snackbar.showSnackbar("چهره و پوشش کاراکتر با بینایی AI تحلیل شد ✅")
                                    }.onFailure { err ->
                                        snackbar.showSnackbar(err.localizedMessage ?: "خطا در تحلیل تصویر با AI")
                                    }
                                }
                            }
                        ) {
                            if (isBusy) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تحلیل خودکار عکس‌ها با بینایی AI ✨")
                        }
                        if (refAiSummaryFa.isNotBlank()) {
                            Text(
                                "تحلیل AI: $refAiSummaryFa",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF6EE7B7)
                            )
                        }
                        OutlinedTextField(
                            value = refPromptEn,
                            onValueChange = { refPromptEn = it },
                            label = { Text("DNA هویت ثابت (انگلیسی برای تمام سرویس‌ها)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = {
                            val preset = CharacterPreset(
                                name = refCharName.ifBlank { "کاراکتر تصویری" },
                                gender = gender,
                                appearanceSummaryFa = refAiSummaryFa.ifBlank { "پکیج تصویری چندزاویه • $outfitFa" },
                                flowPromptEn = refPromptEn,
                                lockedVisualDnaEn = refPromptEn,
                                defaultOutfitFa = outfitFa,
                                defaultOutfitEn = outfitEn,
                                portraitImagePath = refPhotoPath,
                                threeQuarterImagePath = refThreeQuarterPath,
                                bodyImagePath = refBodyPath,
                                linkedVoiceProfileId = linkedVoiceId,
                                sourceTag = "پکیج چندزاویه"
                            )
                            onCharactersChanged(storage.upsertCharacter(preset))
                            scope.launch { snackbar.showSnackbar("پکیج کاراکتر چندزاویه ذخیره شد ✅") }
                        }) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = Color.Black)
                            Spacer(Modifier.width(6.dp))
                            Text("ذخیره پکیج کاراکتر", color = Color.Black)
                        }
                    }
                }

                else -> {
                    Text(
                        "یک ویدئوی نمونه بدهید تا فریم‌های آن تحلیل شود و ویژگی‌های ظاهری شخصیت به‌صورت خودکار به‌عنوان کاراکتر ثابت به کتابخانه اضافه شود.",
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
            Text("مخزن کاراکترهای ثابت (${characters.size})", style = MaterialTheme.typography.titleMedium)
            if (characters.isEmpty()) {
                Text("هنوز کاراکتری ذخیره نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                characters.forEach { ch ->
                    ToolSectionCard(accent = Color(0xFF334155)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (ch.portraitImagePath.isNotBlank()) {
                                LocalThumbnailImage(ch.portraitImagePath, ch.name, modifier = Modifier.size(64.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${ch.name} (${ch.gender.titleFa}) • ${ch.sourceTag}", style = MaterialTheme.typography.titleMedium)
                                if (ch.appearanceSummaryFa.isNotBlank()) {
                                    Text(ch.appearanceSummaryFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (ch.defaultOutfitFa.isNotBlank()) {
                                    Text("پوشش: ${ch.defaultOutfitFa}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                val linkedVoice = voiceProfiles.firstOrNull { it.id == ch.linkedVoiceProfileId }
                                if (linkedVoice != null) {
                                    Text("صدای کلون متصل: ${linkedVoice.name}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399))
                                }
                            }
                            if (ch.portraitImagePath.isNotBlank()) {
                                IconButton(onClick = { upscalePortraitFor = ch }) {
                                    Icon(Icons.Rounded.AspectRatio, contentDescription = "ارتقای عکس کاراکتر")
                                }
                            }
                            IconButton(onClick = { editingCharacter = ch }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "ویرایش کاراکتر و پوشش")
                            }
                            IconButton(onClick = {
                                val full = CharacterOutfitPresets.resolveCharacterPromptWithOutfit(ch)
                                clipboard.setText(AnnotatedString(full))
                                scope.launch { snackbar.showSnackbar("پرامپت کاراکتر با پوشش فعلی کپی شد.") }
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی پرامپت")
                            }
                            IconButton(onClick = { onCharactersChanged(storage.deleteCharacter(ch.id)) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingCharacter != null) {
        val orig = editingCharacter!!
        var draftName by remember(orig.id) { mutableStateOf(orig.name) }
        var draftOutfitFa by remember(orig.id) { mutableStateOf(orig.defaultOutfitFa) }
        var draftOutfitEn by remember(orig.id) { mutableStateOf(orig.defaultOutfitEn) }
        var draftDnaEn by remember(orig.id) { mutableStateOf(orig.lockedVisualDnaEn.ifBlank { orig.flowPromptEn }) }
        var draftVoiceId by remember(orig.id) { mutableStateOf(orig.linkedVoiceProfileId) }

        AlertDialog(
            onDismissRequest = { editingCharacter = null },
            title = { Text("ویرایش کاراکتر ثابت و تغییر پوشش") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        label = { Text("نام کاراکتر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("تغییر سریع پوشش پیش‌فرض کاراکتر:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CharacterOutfitPresets.ALL.forEach { op ->
                            FilterChip(
                                selected = draftOutfitEn == op.promptEn,
                                onClick = {
                                    draftOutfitFa = op.titleFa
                                    draftOutfitEn = op.promptEn
                                },
                                label = { Text(op.titleFa) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = draftOutfitFa,
                        onValueChange = { draftOutfitFa = it },
                        label = { Text("پوشش فارسی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftOutfitEn,
                        onValueChange = { draftOutfitEn = it },
                        label = { Text("پرامپت انگلیسی پوشش") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftDnaEn,
                        onValueChange = { draftDnaEn = it },
                        label = { Text("DNA ثابت چهره (انگلیسی)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (voiceProfiles.isNotEmpty()) {
                        Text("صدای کلون متصل به کاراکتر:", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = draftVoiceId.isBlank(),
                                onClick = { draftVoiceId = "" },
                                label = { Text("بدون صدا") }
                            )
                            voiceProfiles.forEach { vp ->
                                FilterChip(
                                    selected = draftVoiceId == vp.id,
                                    onClick = { draftVoiceId = vp.id },
                                    label = { Text(vp.name) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val saved = orig.copy(
                        name = draftName.trim().ifBlank { orig.name },
                        defaultOutfitFa = draftOutfitFa.trim(),
                        defaultOutfitEn = draftOutfitEn.trim(),
                        lockedVisualDnaEn = draftDnaEn.trim(),
                        flowPromptEn = draftDnaEn.trim(),
                        linkedVoiceProfileId = draftVoiceId
                    )
                    editingCharacter = null
                    onCharactersChanged(storage.upsertCharacter(saved))
                    scope.launch { snackbar.showSnackbar("تغییرات کاراکتر «${saved.name}» ذخیره شد ✅") }
                }) {
                    Text("ذخیره تغییرات ✓", color = Color.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCharacter = null }) { Text("انصراف") }
            }
        )
    }

    if (upscalePortraitFor != null) {
        val ch = upscalePortraitFor!!
        val srcFile = ch.portraitImagePath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
        ImageUpscaleReframeDialog(
            titleFa = "ارتقای کیفیت پرتره «${ch.name}»",
            initialImageFile = srcFile,
            initialPreset = ImageTargetPreset.REELS_9_16,
            workDir = storage.mediaDir("characters"),
            onDismiss = { upscalePortraitFor = null },
            onApplied = { res ->
                upscalePortraitFor = null
                val updated = ch.copy(portraitImagePath = res.outFile.absolutePath)
                onCharactersChanged(storage.upsertCharacter(updated))
                scope.launch { snackbar.showSnackbar("عکس پرتره ارتقا یافت (${res.outWidth}×${res.outHeight}) ✅") }
            }
        )
    }
}
