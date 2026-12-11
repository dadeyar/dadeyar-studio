package com.dadeyar.studio.ui.screens.commercial

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.CharacterOutfitPresets
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.CommercialAdTemplates
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.engine.ImageTargetPreset
import com.dadeyar.studio.ui.components.StudioTooltip
import com.dadeyar.studio.ui.components.StudioTooltipIconButton
import com.dadeyar.studio.ui.screens.tools.ImageUpscaleReframeDialog
import com.dadeyar.studio.ui.screens.tools.LocalThumbnailImage
import com.dadeyar.studio.ui.screens.tools.ToolSectionCard
import java.io.File

@Composable
private fun StudioSetupDialog(
    titleFa: String,
    subtitleFa: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(titleFa, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(subtitleFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StudioTooltipIconButton(tooltipFa = "بستن پنجره", onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    content = content
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(onClick = onDismiss) {
                        Text("تایید و بازگشت به تایم‌لاین", color = Color.Black)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BriefAndTemplatesDialog(
    project: StudioProject,
    onUpdate: (StudioProject) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val durations = listOf(16, 24, 32, 48, 56)
    val categories = remember { listOf("همه") + CommercialAdTemplates.ALL.map { it.categoryFa }.distinct() }
    var selectedCategory by remember { mutableStateOf("همه") }
    var searchQuery by remember { mutableStateOf("") }
    val filteredTemplates = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        CommercialAdTemplates.ALL.filter { tpl ->
            val catOk = selectedCategory == "همه" || tpl.categoryFa == selectedCategory
            val qOk = q.isBlank() ||
                tpl.titleFa.lowercase().contains(q) ||
                tpl.categoryFa.lowercase().contains(q) ||
                tpl.summaryFa.lowercase().contains(q)
            catOk && qOk
        }
    }

    StudioSetupDialog(
        titleFa = "بریف پروژه و ۳۲ قالب آماده تبلیغاتی",
        subtitleFa = "مشخصات سفارش را پر کنید یا با یک لمس یکی از قالب‌های آماده صنفی را روی تایم‌لاین اعمال کنید.",
        onDismiss = onDismiss
    ) {
        ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
            Text("قالب‌های آماده ویدئوی تبلیغاتی (${CommercialAdTemplates.ALL.size} قالب صنفی)", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("جستجوی زنده در ۳۲ قالب تبلیغاتی (نام، صنف یا کاربرد)...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "با انتخاب هر قالب، مدت‌زمان، شات‌های ۸ ثانیه‌ای اعراب‌گذاری‌شده، افکت تغییر سکانس و CTA به‌صورت آماده روی تایم‌لاین چیده می‌شود.",
                style = MaterialTheme.typography.bodySmall,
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
                                onShowMessage("قالب «${tpl.titleFa}» (${tpl.starterScenes.size} شات) روی تایم‌لاین اعمال شد ✅")
                                onDismiss()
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
            Text("مشخصات سفارش، ابعاد و استراتژی صدا", style = MaterialTheme.typography.titleMedium)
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

            Text("تعداد شات و مدت هدف ویدئو (هر شات ۸ ثانیه):", style = MaterialTheme.typography.labelLarge)
            val curShots = project.resolvedShotCount()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    enabled = curShots > 2,
                    onClick = {
                        val next = (curShots - 1).coerceIn(2, 12)
                        onUpdate(project.copy(targetShotCount = next, targetDurationSec = next * 8))
                    }
                ) { Text("−") }
                Text(
                    "$curShots شات (${curShots * 8} ثانیه)",
                    style = MaterialTheme.typography.titleSmall
                )
                OutlinedButton(
                    enabled = curShots < 12,
                    onClick = {
                        val next = (curShots + 1).coerceIn(2, 12)
                        onUpdate(project.copy(targetShotCount = next, targetDurationSec = next * 8))
                    }
                ) { Text("+") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(2, 3, 4, 5, 6, 8, 10, 12).forEach { count ->
                    FilterChip(
                        selected = curShots == count,
                        onClick = {
                            onUpdate(project.copy(targetShotCount = count, targetDurationSec = count * 8))
                        },
                        label = { Text("$count شات (${count * 8}s)") }
                    )
                }
            }
            Text("انتخاب سریع بر اساس مدت زمان استاندارد:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                durations.forEach { sec ->
                    FilterChip(
                        selected = project.targetDurationSec == sec && project.targetShotCount == 0,
                        onClick = { onUpdate(project.copy(targetDurationSec = sec, targetShotCount = sec / 8)) },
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
                    Text("صحبت کاراکتر رو به دوربین (با حفظ لب‌خوانی)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (project.voiceModeIsFlowLipSync) {
                            "کاراکتر صحبت می‌کند؛ در تب صدا می‌توانید صدایش را با حفظ لب‌خوانی به صدای کلون‌شده تبدیل کنید."
                        } else {
                            "کاراکتر بی‌صدا بازی می‌کند و صدای گوینده جداگانه روی ویدئو قرار می‌گیرد."
                        },
                        style = MaterialTheme.typography.bodySmall,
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterAndOutfitDialog(
    project: StudioProject,
    characters: List<CharacterPreset>,
    onUpdate: (StudioProject) -> Unit,
    onOpenCharacterStudio: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val selectedChar = characters.firstOrNull { it.id == project.characterId }

    StudioSetupDialog(
        titleFa = "کاراکتر ثابت و پوشش این تبلیغ",
        subtitleFa = "چهره کاراکتر ۱۰۰٪ ثابت می‌ماند و می‌توانید برای این ویدئو پوشش اختصاصی انتخاب کنید.",
        onDismiss = onDismiss
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioTooltip("باز کردن استودیوی ساخت کاراکتر جدید با AI یا پرسشنامه") {
                OutlinedButton(onClick = {
                    onDismiss()
                    onOpenCharacterStudio()
                }) {
                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ساخت / مدیریت کاراکترها")
                }
            }
        }

        if (characters.isEmpty()) {
            Text(
                "هنوز کاراکتری در کتابخانه ندارید. از دکمه‌ی بالا یک کاراکتر بسازید یا بدون کاراکتر ادامه دهید.",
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
                            Text(ch.appearanceSummaryFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (ch.defaultOutfitFa.isNotBlank()) {
                                Text("پوشش پیش‌فرض: ${ch.defaultOutfitFa}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (ch.linkedVoiceProfileId.isNotBlank()) {
                                Text("دارای صدای کلون‌شده متصل 🎙️", style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399))
                            }
                        }
                        StudioTooltipIconButton(
                            tooltipFa = "کپی پرامپت ثابت کاراکتر همراه با پوشش انتخابی",
                            onClick = {
                                val resolvedPrompt = CharacterOutfitPresets.resolveCharacterPromptWithOutfit(
                                    character = ch,
                                    overrideOutfitEn = if (selected) project.characterOutfitOverrideEn else "",
                                    overrideOutfitFa = if (selected) project.characterOutfitOverrideFa else ""
                                )
                                clipboard.setText(AnnotatedString(resolvedPrompt))
                                onShowMessage("پرامپت ثابت کاراکتر با پوشش انتخابی کپی شد.")
                            }
                        ) {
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

        if (selectedChar != null) {
            ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
                Text("تغییر پوشش و لباس کاراکتر (${selectedChar.name}) برای این ویدئو", style = MaterialTheme.typography.titleMedium)
                Text(
                    "چهره و ویژگی‌های اصلی کاراکتر ۱۰۰٪ ثابت می‌ماند و فقط لباس متناسب با این کمپین تغییر می‌کند.",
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductSetupDialog(
    project: StudioProject,
    products: List<ProductAsset>,
    storage: StudioStorage,
    onProductsChanged: (List<ProductAsset>) -> Unit,
    onUpdate: (StudioProject) -> Unit,
    onOpenProductStudio: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var editingProd by remember { mutableStateOf<ProductAsset?>(null) }

    StudioSetupDialog(
        titleFa = "انتخاب و استانداردسازی محصول",
        subtitleFa = "تصویر استودیویی محصول هم به‌عنوان مرجع ساخت شات و هم در کارت پک‌شات پایانی نمایش داده می‌شود.",
        onDismiss = onDismiss
    ) {
        StudioTooltip("باز کردن استودیوی افزودن و ارتقای تصاویر محصول") {
            OutlinedButton(onClick = {
                onDismiss()
                onOpenProductStudio()
            }) {
                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("ساخت / ارتقای محصول جدید")
            }
        }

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
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (prod.flowStudioPromptEn.isNotBlank()) {
                            StudioTooltipIconButton(
                                tooltipFa = "کپی پرامپت استودیویی محصول",
                                onClick = {
                                    clipboard.setText(AnnotatedString(prod.flowStudioPromptEn))
                                    onShowMessage("پرامپت استودیویی محصول کپی شد.")
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی پرامپت")
                            }
                        }
                        StudioTooltipIconButton(
                            tooltipFa = "آپ‌اسکیل و تنظیم ابعاد استاندارد عکس محصول",
                            onClick = { editingProd = prod }
                        ) {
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

@Composable
fun EnvironmentSetupDialog(
    project: StudioProject,
    environments: List<EnvironmentPreset>,
    storage: StudioStorage,
    onEnvironmentsChanged: (List<EnvironmentPreset>) -> Unit,
    onUpdate: (StudioProject) -> Unit,
    onOpenEnvironmentStudio: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var editingEnv by remember { mutableStateOf<EnvironmentPreset?>(null) }

    StudioSetupDialog(
        titleFa = "محیط و پس‌زمینه تبلیغ",
        subtitleFa = "اگر محیطی انتخاب نکنید، به‌صورت پیش‌فرض از فضای لوکس مدرن با نورپردازی استودیویی استفاده می‌شود.",
        onDismiss = onDismiss
    ) {
        StudioTooltip("باز کردن استودیوی محیط برای آپلود عکس فروشگاه یا الگوبرداری از ویدئو") {
            OutlinedButton(onClick = {
                onDismiss()
                onOpenEnvironmentStudio()
            }) {
                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("ساخت / الگو از ویدئوی جدید")
            }
        }

        if (environments.isEmpty()) {
            Text(
                "هنوز محیطی ذخیره نشده است؛ از دکمه بالا بسازید یا با محیط لوکس پیش‌فرض ادامه دهید.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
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
                            Text(env.descriptionFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StudioTooltipIconButton(
                            tooltipFa = "کپی پرامپت انگلیسی محیط",
                            onClick = {
                                clipboard.setText(AnnotatedString(env.flowPromptEn))
                                onShowMessage("پرامپت محیط کپی شد.")
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی")
                        }
                        if (!env.isVideoBackground) {
                            StudioTooltipIconButton(
                                tooltipFa = "آپ‌اسکیل و تنظیم ابعاد استاندارد عکس محیط",
                                onClick = { editingEnv = env }
                            ) {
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
