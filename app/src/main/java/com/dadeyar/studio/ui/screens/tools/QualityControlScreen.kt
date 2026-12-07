package com.dadeyar.studio.ui.screens.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.quality.BaleAndEmailReporter
import com.dadeyar.studio.quality.QualityReportCategory
import com.dadeyar.studio.quality.QualitySeverity
import com.dadeyar.studio.quality.QualityTelemetryStorage
import com.dadeyar.studio.quality.StudioQualityMonitor
import com.dadeyar.studio.ui.components.HelpInfoButton
import com.dadeyar.studio.ui.components.HelpTopic
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QualityControlScreen(
    settings: AppSettings,
    deviceId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val telemetry = remember(context) { QualityTelemetryStorage(context) }

    var logs by remember { mutableStateOf(telemetry.getLogs()) }
    var filterCategory by remember { mutableStateOf<QualityReportCategory?>(null) }

    var feedbackComponent by remember { mutableStateOf("استودیو / تایم‌لاین") }
    var feedbackTitle by remember { mutableStateOf("") }
    var feedbackBody by remember { mutableStateOf("") }
    var feedbackSeverity by remember { mutableStateOf(QualitySeverity.ERROR) }
    var isSending by remember { mutableStateOf(false) }

    val nextDigestText = remember(logs) {
        BaleAndEmailReporter.formatNextDigestTimeFa(System.currentTimeMillis())
    }

    val filteredLogs = remember(logs, filterCategory) {
        if (filterCategory == null) logs else logs.filter { it.category == filterCategory }
    }

    ToolStudioScaffold(
        title = "کنترل کیفیت و گزارش خطاها (QC)",
        subtitle = "ارسال آنی به ربات بله + جمع‌بندی ایمیل ۸ صبح، ۱۴ و ۲۰ به ${settings.reportEmail}",
        snackbarHostState = snackbar,
        onBack = onBack
    ) {
        // 1. Summary & Instant Channel Status
        ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("۱. وضعیت ارسال خودکار و جمع‌بندی", style = MaterialTheme.typography.titleMedium)
                HelpInfoButton(HelpTopic.QUALITY_CONTROL)
            }
            Text(
                "• ربات بله (ارسال لحظه‌ای): " +
                    if (settings.baleInstantReportsEnabled && settings.baleChatId.isNotBlank())
                        "فعال ✅ (Chat ID: ${settings.baleChatId})"
                    else "غیرفعال یا Chat ID تنظیم نشده ⚠️",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "• ایمیل جمع‌بندی روزانه: " +
                    if (settings.emailDigestEnabled && settings.reportEmail.isNotBlank())
                        "فعال ✅ (${settings.reportEmail}) • نوبت بعدی: $nextDigestText"
                    else "غیرفعال ⚠️",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "• شناسه دستگاه: $deviceId • کل رویدادهای ثبت‌شده: ${logs.size}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QualityReportCategory.entries.forEach { cat ->
                    val count = logs.count { it.category == cat }
                    FilterChip(
                        selected = filterCategory == cat,
                        onClick = { filterCategory = if (filterCategory == cat) null else cat },
                        label = { Text("${cat.badgeEmoji} ${cat.labelFa} ($count)") }
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    enabled = !isSending,
                    onClick = {
                        scope.launch {
                            isSending = true
                            val res = StudioQualityMonitor.sendTestBaleReport(context)
                            logs = telemetry.getLogs()
                            isSending = false
                            snackbar.showSnackbar(
                                if (res.isSuccess) "پیام تست به ربات بله ارسال شد ✅"
                                else "خطا در ارسال به بله: ${res.exceptionOrNull()?.localizedMessage}"
                            )
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("تست ارسال فوری به بله")
                }

                OutlinedButton(
                    enabled = !isSending,
                    onClick = {
                        scope.launch {
                            isSending = true
                            val outcome = StudioQualityMonitor.sendDigestNow(context, includeAllIfNoPending = true)
                            logs = telemetry.getLogs()
                            isSending = false
                            if (outcome.fallbackEmailIntent != null) {
                                runCatching { context.startActivity(outcome.fallbackEmailIntent) }
                                    .onFailure {
                                        snackbar.showSnackbar("اپ ایمیل یافت نشد؛ از بخش تنظیمات می‌توانید SMTP جیمیل را فعال کنید.")
                                    }
                            } else {
                                snackbar.showSnackbar(outcome.messageFa)
                            }
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("ارسال فوری جمع‌بندی ایمیل")
                }
            }
        }

        // 2. Manual User Feedback / Bug Report Form
        ToolSectionCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("۲. ثبت و ارسال گزارش کاربر", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "هر خطا، کندی یا پیشنهاد کاربری را اینجا بنویسید تا فوراً به ربات بله ارسال و در جمع‌بندی ایمیل بعدی قرار گیرد:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = feedbackComponent,
                onValueChange = { feedbackComponent = it },
                label = { Text("بخش مربوطه (مثلاً: تبلیغات / کلون صدا / کاراکتر)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = feedbackTitle,
                onValueChange = { feedbackTitle = it },
                label = { Text("عنوان کوتاه مشکل یا پیشنهاد") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = feedbackBody,
                onValueChange = { feedbackBody = it },
                label = { Text("شرح کامل مشکل، پیام خطا یا نظر کاربر") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(QualitySeverity.INFO, QualitySeverity.WARNING, QualitySeverity.ERROR, QualitySeverity.CRITICAL).forEach { sev ->
                    FilterChip(
                        selected = feedbackSeverity == sev,
                        onClick = { feedbackSeverity = sev },
                        label = { Text(sev.labelFa) }
                    )
                }
            }

            Button(
                enabled = feedbackTitle.isNotBlank() && feedbackBody.isNotBlank(),
                onClick = {
                    StudioQualityMonitor.submitUserFeedback(
                        context = context,
                        component = feedbackComponent,
                        title = feedbackTitle.trim(),
                        description = feedbackBody.trim(),
                        severity = feedbackSeverity
                    )
                    feedbackTitle = ""
                    feedbackBody = ""
                    logs = telemetry.getLogs()
                    scope.launch {
                        snackbar.showSnackbar("گزارش شما ثبت شد و هم‌اکنون به ربات بله ارسال می‌شود ✅")
                    }
                }
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("ثبت و ارسال فوری به بله")
            }
        }

        // 3. Structured Logs List
        ToolSectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "۳. تاریخچه ساختاریافته خطاها (${filteredLogs.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                if (logs.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            telemetry.clearLogs()
                            logs = emptyList()
                            scope.launch { snackbar.showSnackbar("تاریخچه پاک شد.") }
                        }
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("پاک‌سازی")
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                Text(
                    "هیچ رویدادی در این دسته‌بندی ثبت نشده است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredLogs.take(40).forEach { item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${item.category.badgeEmoji} ${item.category.labelFa}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        item.tehranTimeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "بخش: ${item.component} • علت: ${item.causeSummary}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AssistChip(
                                        onClick = {},
                                        label = { Text(if (item.sentToBale) "بله: ارسال شد ✅" else "بله: در صف") }
                                    )
                                    AssistChip(
                                        onClick = {},
                                        label = { Text(if (item.includedInEmailDigest) "ایمیل: ارسال شد ✅" else "ایمیل: نوبت بعدی") }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
