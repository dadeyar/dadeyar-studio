package com.dadeyar.studio.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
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
import com.dadeyar.studio.data.ProjectType
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.security.LicenseDuration
import com.dadeyar.studio.security.LicenseStatus
import com.dadeyar.studio.ui.components.StudioTooltip
import com.dadeyar.studio.ui.components.StudioTooltipIconButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    settings: AppSettings,
    licenseStatus: LicenseStatus,
    motionProjects: List<MotionProject>,
    onCreateProject: (name: String, clientName: String, type: ProjectType, ratio: AspectRatio) -> Unit,
    onOpenMotionProject: (MotionProject) -> Unit,
    onDeleteMotionProject: (String) -> Unit,
    onGoSettings: () -> Unit,
    onGoTools: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showQuickHelp by remember { mutableStateOf(false) }

    val unifiedRecent = remember(motionProjects) {
        motionProjects.map { m ->
            UnifiedRecentItem(
                key = "mot_${m.id}",
                title = m.title,
                subtitle = "${m.renderEngine.titleFa}  •  ${m.aspectRatio.labelFa}  •  ${m.scenes.size} سکانس",
                updatedEpochMillis = m.updatedAtMillis,
                canDelete = motionProjects.size > 1,
                onOpen = { onOpenMotionProject(m) },
                onDelete = { onDeleteMotionProject(m.id) }
            )
        }.sortedByDescending { it.updatedEpochMillis }
    }
    var projectSearchQuery by remember { mutableStateOf("") }
    val filteredRecent = remember(unifiedRecent, projectSearchQuery) {
        val q = projectSearchQuery.trim().lowercase()
        if (q.isBlank()) unifiedRecent
        else unifiedRecent.filter {
            it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
        }
    }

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
                    Text("خوش آمدید به استدیو داده یار", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "نسخه ${com.dadeyar.studio.BuildConfig.VERSION_NAME} • استودیوی تخصصی موشن‌گرافیک فارسی (راهکار های داده یار)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StudioTooltip("باز کردن راهنمای گام‌به‌گام شروع سریع استودیو") {
                        OutlinedButton(onClick = { showQuickHelp = true }) {
                            Text("راهنمای سریع")
                        }
                    }
                    StudioTooltip("مشاهده وضعیت لایسنس و ورود به تنظیمات") {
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
                                "برای فعال‌سازی سناریونویسی موشن‌گرافیک و صوت فارسی با مدل ${settings.aiModelName} وارد تنظیمات شوید.",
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
            Text("شروع سریع", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StudioTooltip("ساخت پروژه موشن‌گرافیک فارسی جدید با موتور مدرن ۸ سبک یا کلاسیک") {
                    QuickStartCard(
                        title = "پروژه موشن‌گرافیک جدید",
                        subtitle = "موتور مدرن ۸ سبک + زیرنویس کلمه‌به‌کلمه + افکت صوتی آفلاین + صوت جمینای TTS",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = Color(0xFF818CF8),
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.weight(1f, fill = false).width(360.dp)
                    )
                }
                StudioTooltip("ورود به ابزارهای تخصصی دوبله، کلون صدا، تبدیل گفتار به متن و کارگاه مهارت ویدئو") {
                    QuickStartCard(
                        title = "ابزارها و کتابخانه",
                        subtitle = "کارگاه مهارت ویدئو • دوبله Auto-Dub • کلون صدا • صدا به متن",
                        icon = Icons.Rounded.VideoLibrary,
                        accent = Color(0xFF34D399),
                        onClick = onGoTools,
                        modifier = Modifier.weight(1f, fill = false).width(360.dp)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("پروژه‌های موشن‌گرافیک (${motionProjects.size})", style = MaterialTheme.typography.titleLarge)
                StudioTooltip("ایجاد پروژه موشن‌گرافیک جدید") {
                    OutlinedButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("پروژه جدید")
                    }
                }
            }
            if (unifiedRecent.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = projectSearchQuery,
                    onValueChange = { projectSearchQuery = it },
                    placeholder = { Text("جستجو در پروژه‌های موشن‌گرافیک...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (filteredRecent.isEmpty()) {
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
                            if (unifiedRecent.isEmpty()) "هنوز پروژه‌ای نساخته‌اید. از کارت بالا اولین موشن‌گرافیک را بسازید."
                            else "پروژه‌ای با عبارت «$projectSearchQuery» پیدا نشد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredRecent, key = { it.key }) { item ->
                UnifiedProjectRowCard(item = item)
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

    if (showCreateDialog) {
        CreateProjectDialog(
            initialType = ProjectType.MOTION_GRAPHICS,
            defaultRatio = settings.defaultAspectRatio,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, client, type, ratio ->
                onCreateProject(name, client, type, ratio)
                showCreateDialog = false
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

private data class UnifiedRecentItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val updatedEpochMillis: Long,
    val canDelete: Boolean,
    val onOpen: () -> Unit,
    val onDelete: () -> Unit
)

@Composable
private fun UnifiedProjectRowCard(item: UnifiedRecentItem) {
    val fmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .clickable(onClick = item.onOpen)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    item.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "بروزرسانی: ${fmt.format(Date(item.updatedEpochMillis))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B)
                )
            }
            if (item.canDelete) {
                StudioTooltipIconButton(tooltipFa = "حذف این پروژه", onClick = item.onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateProjectDialog(
    @Suppress("UNUSED_PARAMETER") initialType: ProjectType = ProjectType.MOTION_GRAPHICS,
    defaultRatio: AspectRatio,
    onDismiss: () -> Unit,
    onConfirm: (String, String, ProjectType, AspectRatio) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var clientName by remember { mutableStateOf("") }
    var selectedRatio by remember { mutableStateOf(defaultRatio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ایجاد پروژه موشن‌گرافیک جدید") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام پروژه یا موضوع (مثلاً معرفی محصول جدید)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("نام برند / پیج (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                    val finalName = name.trim().ifBlank { "پروژه موشن جدید" }
                    onConfirm(finalName, clientName.trim(), ProjectType.MOTION_GRAPHICS, selectedRatio)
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
