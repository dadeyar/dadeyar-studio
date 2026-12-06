package com.dadeyar.studio.ui.screens.commercial

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.CharacterOutfitPresets
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.CommercialAdTemplates
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.engine.ImageTargetPreset
import com.dadeyar.studio.ui.screens.tools.ImageUpscaleReframeDialog
import com.dadeyar.studio.ui.screens.tools.LocalThumbnailImage
import com.dadeyar.studio.ui.screens.tools.ToolSectionCard
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WizardStep1Brief(
    project: StudioProject,
    onUpdate: (StudioProject) -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val durations = listOf(16, 24, 32, 48, 56)
    val categories = remember { listOf("همه") + CommercialAdTemplates.ALL.map { it.categoryFa }.distinct() }
    var selectedCategory by remember { mutableStateOf("همه") }
    val filteredTemplates = remember(selectedCategory) {
        if (selectedCategory == "همه") CommercialAdTemplates.ALL
        else CommercialAdTemplates.ALL.filter { it.categoryFa == selectedCategory }
    }

    ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
        Text("قالب‌های آماده ویدئوی تبلیغاتی (${CommercialAdTemplates.ALL.size} قالب صنفی — شروع با یک لمس)", style = MaterialTheme.typography.titleMedium)
        Text(
            "با انتخاب هر قالب، مدت‌زمان، شات‌های ۸ ثانیه‌ای اعراب‌گذاری‌شده، افکت تغییر سکانس و CTA به‌صورت آماده پر می‌شود.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(categories) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) }
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filteredTemplates, key = { it.id }) { tpl ->
                val isSelected = project.templateId == tpl.id
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.background
                    ),
                    modifier = Modifier
                        .width(240.dp)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            onUpdate(tpl.applyToProject(project))
                            onShowMessage("قالب «${tpl.titleFa}» (${tpl.starterScenes.size} شات) روی پروژه اعمال شد ✅")
                        }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${tpl.emoji}  ${tpl.titleFa}", style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text(tpl.categoryFa, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(tpl.summaryFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
            }
        }
    }

    ToolSectionCard {
        Text("گام ۱: مشخصات سفارش، ابعاد و استراتژی صدا", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = project.name,
            onValueChange = { onUpdate(project.copy(name = it)) },
            label = { Text("نام پروژه / محصول") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = project.clientName,
            onValueChange = { onUpdate(project.copy(clientName = it)) },
            label = { Text("نام مشتری / فروشگاه") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = project.briefGoalFa,
            onValueChange = { onUpdate(project.copy(briefGoalFa = it)) },
            label = { Text("توضیح کوتاه، مزیت محصول و پیام تبلیغ") },
            modifier = Modifier.fillMaxWidth()
        )

        Text("نسبت تصویر خروجی:", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AspectRatio.entries.forEach { ratio ->
                FilterChip(
                    selected = project.aspectRatio == ratio,
                    onClick = { onUpdate(project.copy(aspectRatio = ratio)) },
                    label = { Text(ratio.labelFa) }
                )
            }
        }

        Text("مدت هدف ویدئو (تقسیم به شات‌های ۸ ثانیه‌ای):", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            durations.forEach { sec ->
                FilterChip(
                    selected = project.targetDurationSec == sec,
                    onClick = { onUpdate(project.copy(targetDurationSec = sec)) },
                    label = { Text("$sec ثانیه (${sec / 8} شات)") }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("صحبت کاراکتر رو به دوربین (با حفظ لب‌خوانی)", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (project.voiceModeIsFlowLipSync) {
                        "کاراکتر در Google Flow صحبت می‌کند؛ در گام ۷ می‌توانید صدایش را با حفظ لب‌خوانی به صدای کلون‌شده تبدیل کنید."
                    } else {
                        "کاراکتر بی‌صدا بازی می‌کند و صدای گوینده جداگانه روی ویدئو قرار می‌گیرد."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = project.voiceModeIsFlowLipSync,
                onCheckedChange = { onUpdate(project.copy(voiceModeIsFlowLipSync = it)) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WizardStep2Character(
    project: StudioProject,
    characters: List<CharacterPreset>,
    onUpdate: (StudioProject) -> Unit,
    onOpenTools: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val selectedChar = characters.firstOrNull { it.id == project.characterId }
    var showLibraryPicker by remember { mutableStateOf(false) }

    ToolSectionCard {
        Text("گام ۲: انتخاب یا ساخت کاراکتر ثابت تبلیغ", style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenTools) {
                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("ساخت کاراکتر جدید")
            }
            OutlinedButton(
                enabled = characters.isNotEmpty(),
                onClick = { showLibraryPicker = true }
            ) {
                Text("انتخاب / استخراج از کتابخانه (${characters.size})")
            }
        }
        Text(
            "برای ثبات ۱۰۰٪ چهره در همه شات‌ها، کاراکتر را بسازید یا از کتابخانه انتخاب کنید (روی تصویر لمس کنید تا زوم شود).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (characters.isEmpty()) {
            Text(
                "هنوز کاراکتری در کتابخانه ندارید. از دکمه‌ی بالا یک کاراکتر بسازید یا با کاراکتر پیش‌فرض ادامه دهید.",
                color = Color(0xFFFBBF24)
            )
        } else {
            characters.forEach { ch ->
                val selected = project.characterId == ch.id
                ToolSectionCard(
                    accent = if (selected) MaterialTheme.colorScheme.primary else Color(0xFF334155)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (ch.portraitImagePath.isNotBlank()) {
                            LocalThumbnailImage(ch.portraitImagePath, ch.name, modifier = Modifier.size(60.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ch.name} (${ch.gender.titleFa})", style = MaterialTheme.typography.titleMedium)
                            Text(ch.appearanceSummaryFa, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (ch.defaultOutfitFa.isNotBlank()) {
                                Text("پوشش پیش‌فرض: ${ch.defaultOutfitFa}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (ch.linkedVoiceProfileId.isNotBlank()) {
                                Text("دارای صدای کلون‌شده متصل 🎙️", style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399))
                            }
                        }
                        IconButton(onClick = {
                            val resolvedPrompt = CharacterOutfitPresets.resolveCharacterPromptWithOutfit(
                                character = ch,
                                overrideOutfitEn = if (selected) project.characterOutfitOverrideEn else "",
                                overrideOutfitFa = if (selected) project.characterOutfitOverrideFa else ""
                            )
                            clipboard.setText(AnnotatedString(resolvedPrompt))
                            onShowMessage("پرامپت ثابت کاراکتر با پوشش انتخابی کپی شد.")
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی پرامپت")
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdate(project.copy(characterId = if (selected) null else ch.id)) },
                            label = { Text(if (selected) "انتخاب‌شده" else "انتخاب") },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                }
            }
        }
    }

    if (showLibraryPicker) {
        AlertDialog(
            onDismissRequest = { showLibraryPicker = false },
            title = { Text("انتخاب کاراکتر از کتابخانه") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    characters.forEach { ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdate(project.copy(characterId = ch.id))
                                    showLibraryPicker = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (ch.portraitImagePath.isNotBlank()) {
                                LocalThumbnailImage(ch.portraitImagePath, ch.name, modifier = Modifier.size(48.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ch.name, style = MaterialTheme.typography.titleSmall)
                                Text(ch.appearanceSummaryFa, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                            if (project.characterId == ch.id) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF34D399))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLibraryPicker = false }) { Text("بستن") } }
        )
    }

    if (selectedChar != null) {
        ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
            Text("تغییر پوشش و لباس کاراکتر (${selectedChar.name}) برای این ویدئو", style = MaterialTheme.typography.titleMedium)
            Text(
                "چهره و ویژگی‌های اصلی کاراکتر ۱۰۰٪ ثابت می‌ماند و فقط لباس/پوشش متناسب با این کمپین تغییر می‌کند (در کلود، Flow و ابزارهای تصویر).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = project.characterOutfitOverrideFa.isBlank() && project.characterOutfitOverrideEn.isBlank(),
                    onClick = {
                        onUpdate(project.copy(characterOutfitOverrideFa = "", characterOutfitOverrideEn = ""))
                    },
                    label = { Text("لباس پیش‌فرض کاراکتر") }
                )
                CharacterOutfitPresets.ALL.forEach { preset ->
                    val active = project.characterOutfitOverrideEn == preset.promptEn
                    FilterChip(
                        selected = active,
                        onClick = {
                            onUpdate(
                                project.copy(
                                    characterOutfitOverrideFa = preset.titleFa,
                                    characterOutfitOverrideEn = preset.promptEn
                                )
                            )
                        },
                        label = { Text(preset.titleFa) }
                    )
                }
            }

            OutlinedTextField(
                value = project.characterOutfitOverrideFa,
                onValueChange = { onUpdate(project.copy(characterOutfitOverrideFa = it)) },
                label = { Text("توضیح فارسی پوشش برای این ویدئو (دلخواه)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = project.characterOutfitOverrideEn,
                onValueChange = { onUpdate(project.copy(characterOutfitOverrideEn = it)) },
                label = { Text("پرامپت انگلیسی پوشش (تزریق خودکار در تمام شات‌ها)") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WizardStep3Product(
    project: StudioProject,
    products: List<ProductAsset>,
    storage: StudioStorage,
    onProductsChanged: (List<ProductAsset>) -> Unit,
    onUpdate: (StudioProject) -> Unit,
    onOpenTools: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var editingProd by remember { mutableStateOf<ProductAsset?>(null) }
    var showProdLibraryPicker by remember { mutableStateOf(false) }

    ToolSectionCard {
        Text("گام ۳: انتخاب یا ساخت تصویر محصول", style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenTools) {
                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("ساخت / ارتقای محصول جدید")
            }
            OutlinedButton(
                enabled = products.isNotEmpty(),
                onClick = { showProdLibraryPicker = true }
            ) {
                Text("انتخاب از کتابخانه محصولات (${products.size})")
            }
        }
        Text(
            "تصویر استودیویی محصول هم به‌عنوان مرجع ساخت ویدئو استفاده می‌شود و هم در شات پایانی نمایش داده می‌شود تا لیبل محصول ۱۰۰٪ دقیق بماند.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (products.isEmpty()) {
            Text("هنوز محصولی در کتابخانه ذخیره نشده است. از دکمه‌ی بالا ۱ تا ۳ عکس محصول وارد کنید.", color = Color(0xFFFBBF24))
        } else {
            products.forEach { prod ->
                val selected = project.productId == prod.id
                val thumb = prod.enhancedPhotoPath.ifBlank { prod.rawPhotoPaths.firstOrNull().orEmpty() }
                ToolSectionCard(
                    accent = if (selected) MaterialTheme.colorScheme.primary else Color(0xFF334155)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (thumb.isNotBlank()) {
                            LocalThumbnailImage(thumb, prod.name, modifier = Modifier.size(60.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prod.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${prod.rawPhotoPaths.size} زاویه عکس",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (prod.flowStudioPromptEn.isNotBlank()) {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(prod.flowStudioPromptEn))
                                onShowMessage("پرامپت استودیویی محصول کپی شد.")
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی پرامپت")
                            }
                        }
                        IconButton(onClick = { editingProd = prod }) {
                            Icon(Icons.Rounded.AspectRatio, contentDescription = "آپ‌اسکیل و تنظیم ابعاد")
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdate(project.copy(productId = if (selected) null else prod.id)) },
                            label = { Text(if (selected) "انتخاب‌شده" else "انتخاب") }
                        )
                    }
                }
            }
        }
    }

    if (showProdLibraryPicker) {
        AlertDialog(
            onDismissRequest = { showProdLibraryPicker = false },
            title = { Text("انتخاب محصول از کتابخانه") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    products.forEach { prod ->
                        val pThumb = prod.enhancedPhotoPath.ifBlank { prod.rawPhotoPaths.firstOrNull().orEmpty() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdate(project.copy(productId = prod.id))
                                    showProdLibraryPicker = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (pThumb.isNotBlank()) {
                                LocalThumbnailImage(pThumb, prod.name, modifier = Modifier.size(48.dp))
                            }
                            Text(prod.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                            if (project.productId == prod.id) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF34D399))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showProdLibraryPicker = false }) { Text("بستن") } }
        )
    }

    if (editingProd != null) {
        val targetProd = editingProd!!
        val srcPath = targetProd.enhancedPhotoPath.ifBlank { targetProd.rawPhotoPaths.firstOrNull().orEmpty() }
        val srcFile = srcPath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
        ImageUpscaleReframeDialog(
            titleFa = "آپ‌اسکیل و ابعاد استاندارد عکس محصول",
            initialImageFile = srcFile,
            initialPreset = ImageTargetPreset.fromAspectRatio(project.aspectRatio),
            workDir = storage.mediaDir("products"),
            onDismiss = { editingProd = null },
            onApplied = { res ->
                editingProd = null
                val updated = targetProd.copy(enhancedPhotoPath = res.outFile.absolutePath)
                onProductsChanged(storage.upsertProduct(updated))
                onUpdate(project.copy(productId = updated.id))
                onShowMessage("تصویر محصول (${res.outWidth}×${res.outHeight}) بروزرسانی شد ✅")
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WizardStep4Environment(
    project: StudioProject,
    environments: List<EnvironmentPreset>,
    storage: StudioStorage,
    onEnvironmentsChanged: (List<EnvironmentPreset>) -> Unit,
    onUpdate: (StudioProject) -> Unit,
    onOpenTools: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var editingEnv by remember { mutableStateOf<EnvironmentPreset?>(null) }
    var showEnvLibraryPicker by remember { mutableStateOf(false) }

    ToolSectionCard {
        Text("گام ۴: محیط و پس‌زمینه تبلیغ", style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenTools) {
                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("ساخت / الگو از ویدئوی جدید")
            }
            OutlinedButton(
                enabled = environments.isNotEmpty(),
                onClick = { showEnvLibraryPicker = true }
            ) {
                Text("انتخاب از کتابخانه محیط‌ها (${environments.size})")
            }
        }
        Text(
            "اگر محیطی انتخاب نکنید، به‌صورت پیش‌فرض از فضای لوکس مدرن با میز گردو و نور ملایم صبحگاهی استفاده می‌شود.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        environments.forEach { env ->
            val selected = project.environmentId == env.id
            ToolSectionCard(
                accent = if (selected) MaterialTheme.colorScheme.primary else Color(0xFF334155)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (env.mediaPath.isNotBlank() && !env.isVideoBackground) {
                        LocalThumbnailImage(env.mediaPath, env.name, modifier = Modifier.size(60.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${env.name} • ${env.sourceTag}", style = MaterialTheme.typography.titleMedium)
                        Text(env.descriptionFa, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(env.flowPromptEn))
                        onShowMessage("پرامپت محیط کپی شد.")
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی")
                    }
                    if (!env.isVideoBackground) {
                        IconButton(onClick = { editingEnv = env }) {
                            Icon(Icons.Rounded.AspectRatio, contentDescription = "آپ‌اسکیل و تنظیم ابعاد")
                        }
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdate(project.copy(environmentId = if (selected) null else env.id)) },
                        label = { Text(if (selected) "انتخاب‌شده" else "انتخاب") }
                    )
                }
            }
        }
    }

    if (showEnvLibraryPicker) {
        AlertDialog(
            onDismissRequest = { showEnvLibraryPicker = false },
            title = { Text("انتخاب محیط از کتابخانه") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    environments.forEach { env ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdate(project.copy(environmentId = env.id))
                                    showEnvLibraryPicker = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (env.mediaPath.isNotBlank() && !env.isVideoBackground) {
                                LocalThumbnailImage(env.mediaPath, env.name, modifier = Modifier.size(48.dp))
                            }
                            Text(env.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                            if (project.environmentId == env.id) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF34D399))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showEnvLibraryPicker = false }) { Text("بستن") } }
        )
    }

    if (editingEnv != null) {
        val targetEnv = editingEnv!!
        val srcFile = targetEnv.mediaPath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
        ImageUpscaleReframeDialog(
            titleFa = "آپ‌اسکیل و ابعاد استاندارد عکس محیط",
            initialImageFile = srcFile,
            initialPreset = ImageTargetPreset.fromAspectRatio(project.aspectRatio),
            workDir = storage.mediaDir("environments"),
            onDismiss = { editingEnv = null },
            onApplied = { res ->
                editingEnv = null
                val updated = targetEnv.copy(
                    mediaPath = res.outFile.absolutePath,
                    descriptionFa = "${targetEnv.descriptionFa.ifBlank { targetEnv.name }} (${res.outWidth}×${res.outHeight})"
                )
                onEnvironmentsChanged(storage.upsertEnvironment(updated))
                onUpdate(project.copy(environmentId = updated.id))
                onShowMessage("تصویر محیط (${res.outWidth}×${res.outHeight}) استانداردسازی شد ✅")
            }
        )
    }
}
