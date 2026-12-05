package com.dadeyar.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.CommercialAdTemplate
import com.dadeyar.studio.data.CommercialAdTemplates
import com.dadeyar.studio.data.ProjectType
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.security.LicenseDuration
import com.dadeyar.studio.security.LicenseStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    settings: AppSettings,
    licenseStatus: LicenseStatus,
    projects: List<StudioProject>,
    onCreateProject: (name: String, clientName: String, type: ProjectType, ratio: AspectRatio) -> Unit,
    onCreateFromTemplate: (CommercialAdTemplate) -> Unit = {},
    onOpenProject: (StudioProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onGoSettings: () -> Unit,
    onGoTools: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf<ProjectType?>(null) }
    var showQuickHelp by remember { mutableStateOf(false) }

    val licenseBadgeText = when (licenseStatus) {
        is LicenseStatus.Active -> if (licenseStatus.duration == LicenseDuration.LIFETIME) {
            "لایسنس فعال • دائمی"
        } else {
            "لایسنس فعال • ${licenseStatus.duration.titleFa} (${licenseStatus.daysRemaining} روز مانده)"
        }
        else -> "وضعیت لایسنس"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("خوش آمدید به داده‌یار استادیو", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "نسخه ${com.dadeyar.studio.BuildConfig.VERSION_NAME} • استودیوی جامع تبلیغات و موشن‌گرافیک (راهکار های داده یار)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { showQuickHelp = true }) {
                        Text("راهنمای سریع ❓")
                    }
                    AssistChip(
                        onClick = onGoSettings,
                        label = { Text(licenseBadgeText) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(18.dp))
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = Color(0xFF064E3B).copy(alpha = 0.4f),
                            labelColor = Color(0xFF6EE7B7)
                        )
                    )
                }
            }
        }

        if (settings.aiApiKey.isBlank()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF311B18)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(18.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("کلید API هوش مصنوعی هنوز ثبت نشده", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFCD34D))
                            Text(
                                "برای فعال‌سازی سناریونویسی، تحلیل ویدئو و دوبله با مدل ${settings.aiModelName} وارد تنظیمات شوید.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFDE68A)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(onClick = onGoSettings) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ورود کلید API")
                        }
                    }
                }
            }
        }

        item {
            Text("شروع پروژه جدید", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                QuickStartCard(
                    title = "پروژه ویدئوی تبلیغاتی",
                    subtitle = "ویزارد ۸ مرحله‌ای + Google Flow + صداگذاری فارسی (۹:۱۶ و ۱۶:۹)",
                    icon = Icons.Rounded.MovieCreation,
                    accent = Color(0xFF22D3EE),
                    onClick = { showCreateDialog = ProjectType.COMMERCIAL_AD },
                    modifier = Modifier.weight(1f, fill = false).width(340.dp)
                )
                QuickStartCard(
                    title = "پروژه موشن‌گرافیک",
                    subtitle = "۵۶ قالب انیمیشن فارسی + مدیای هر سکانس + خروجی ۶۰ فریم",
                    icon = Icons.Rounded.AutoAwesome,
                    accent = Color(0xFF818CF8),
                    onClick = { showCreateDialog = ProjectType.MOTION_GRAPHICS },
                    modifier = Modifier.weight(1f, fill = false).width(340.dp)
                )
                QuickStartCard(
                    title = "استودیوهای مستقل و کتابخانه",
                    subtitle = "دوبله Auto-Dub • کلون صدا • صدا به متن • کاراکتر و محیط",
                    icon = Icons.Rounded.VideoLibrary,
                    accent = Color(0xFF34D399),
                    onClick = onGoTools,
                    modifier = Modifier.weight(1f, fill = false).width(340.dp)
                )
            }
        }

        item {
            Text("شروع سریع با قالب‌های آماده تبلیغاتی", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(CommercialAdTemplates.ALL, key = { it.id }) { tpl ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .width(260.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            .clickable { onCreateFromTemplate(tpl) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${tpl.emoji}  ${tpl.titleFa}", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(tpl.categoryFa, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(tpl.summaryFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("پروژه‌های اخیر (${projects.size})", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = { showCreateDialog = ProjectType.COMMERCIAL_AD }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("سفارش جدید")
                }
            }
        }

        if (projects.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                ) {
                    Box(modifier = Modifier.padding(28.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "هنوز پروژه‌ای نساخته‌اید. از کارت‌های بالا اولین سفارش تبلیغاتی یا موشن‌گرافیک را بسازید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(projects, key = { it.id }) { proj ->
                ProjectRowCard(
                    project = proj,
                    onClick = { onOpenProject(proj) },
                    onDelete = { onDeleteProject(proj.id) }
                )
            }
        }
    }

    if (showQuickHelp) {
        com.dadeyar.studio.ui.components.QuickStartHelpDialog(
            onDismiss = { showQuickHelp = false },
            onGoSettings = onGoSettings,
            onGoTools = onGoTools
        )
    }

    if (showCreateDialog != null) {
        CreateProjectDialog(
            initialType = showCreateDialog!!,
            defaultRatio = settings.defaultAspectRatio,
            onDismiss = { showCreateDialog = null },
            onConfirm = { name, client, type, ratio ->
                onCreateProject(name, client, type, ratio)
                showCreateDialog = null
            }
        )
    }
}

@Composable
private fun QuickStartCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProjectRowCard(
    project: StudioProject,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val fmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(project.name, style = MaterialTheme.typography.titleMedium)
                val clientTxt = if (project.clientName.isNotBlank()) "مشتری: ${project.clientName}  •  " else ""
                Text(
                    "$clientTxt${project.projectType.titleFa}  •  ${project.aspectRatio.labelFa}  •  ${project.stage.titleFa}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "بروزرسانی: ${fmt.format(Date(project.updatedAtEpochSec * 1000L))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateProjectDialog(
    initialType: ProjectType,
    defaultRatio: AspectRatio,
    onDismiss: () -> Unit,
    onConfirm: (String, String, ProjectType, AspectRatio) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var clientName by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(initialType) }
    var selectedRatio by remember { mutableStateOf(defaultRatio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ایجاد پروژه جدید") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام پروژه یا محصول (مثلاً تبلیغ عطر بلو لیدی)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("نام مشتری / برند (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("نوع خط تولید:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProjectType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.titleFa) }
                        )
                    }
                }
                Text("ابعاد خروجی:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AspectRatio.entries.forEach { r ->
                        FilterChip(
                            selected = selectedRatio == r,
                            onClick = { selectedRatio = r },
                            label = { Text(r.labelFa) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalName = name.trim().ifBlank { "پروژه تبلیغاتی جدید" }
                    onConfirm(finalName, clientName.trim(), selectedType, selectedRatio)
                }
            ) {
                Text("ساخت پروژه")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
