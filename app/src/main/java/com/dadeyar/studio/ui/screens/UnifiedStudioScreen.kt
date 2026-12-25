package com.dadeyar.studio.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.ProjectType
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.storage.MotionStorage
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.ui.components.StudioTooltip
import com.dadeyar.studio.ui.screens.motion.MotionStudioScreen

enum class StudioMode(val titleFa: String) {
    MOTION("موشن‌گرافیک")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedStudioScreen(
    motionStorage: MotionStorage,
    settings: AppSettings,
    motionProjects: List<MotionProject>,
    activeMotionProject: MotionProject,
    voiceProfiles: List<SavedVoiceProfile>,
    aiService: AiProviderService,
    elevenLabsService: ElevenLabsService,
    geminiTtsService: GeminiTtsService,
    onSelectMotionProject: (MotionProject) -> Unit,
    onDeleteMotionProject: (String) -> Unit,
    onMotionProjectsChanged: (List<MotionProject>) -> Unit,
    onCreateProject: (String, String, ProjectType, AspectRatio) -> Unit,
    onReturnToAgent: ((String) -> Unit)? = null
) {
    var showProjectPicker by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val activeRatioLabel = activeMotionProject.aspectRatio.labelFa
    val activeTitle = activeMotionProject.title
    val linkedAgentId = activeMotionProject.linkedAgentSessionId

    Column(modifier = Modifier.fillMaxSize()) {
        // Motion Graphics Studio Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        "استودیوی موشن‌گرافیک",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioTooltip("جابه‌جایی بین پروژه‌های ذخیره‌شده موشن‌گرافیک") {
                        AssistChip(
                            onClick = { showProjectPicker = true },
                            leadingIcon = {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("$activeTitle • $activeRatioLabel") }
                        )
                    }
                    StudioTooltip("ساخت یک پروژه موشن‌گرافیک کاملاً جدید") {
                        OutlinedButton(onClick = { showCreateDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("پروژه جدید")
                        }
                    }
                    if (!linkedAgentId.isNullOrBlank() && onReturnToAgent != null) {
                        StudioTooltip("بازگشت مستقیم به محیط طراحی ایجنت و همگام‌سازی تغییرات این پروژه") {
                            AssistChip(
                                onClick = { onReturnToAgent(linkedAgentId) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("بازگشت به ایجنت") }
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            key(activeMotionProject.id) {
                MotionStudioScreen(
                    settings = settings,
                    motionStorage = motionStorage,
                    projects = motionProjects,
                    activeProject = activeMotionProject,
                    onSelectProject = onSelectMotionProject,
                    onProjectsChanged = onMotionProjectsChanged,
                    aiService = aiService,
                    elevenLabsService = elevenLabsService,
                    geminiTtsService = geminiTtsService,
                    voiceProfiles = voiceProfiles
                )
            }
        }
    }

    if (showProjectPicker) {
        AlertDialog(
            onDismissRequest = { showProjectPicker = false },
            title = { Text("پروژه‌های موشن‌گرافیک (${motionProjects.size})") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    motionProjects.forEach { mp ->
                        val isSel = mp.id == activeMotionProject.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    onSelectMotionProject(mp)
                                    showProjectPicker = false
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isSel) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mp.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${mp.scenes.size} سکانس • ${mp.aspectRatio.labelFa}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (motionProjects.size > 1) {
                                IconButton(onClick = { onDeleteMotionProject(mp.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProjectPicker = false }) { Text("بستن") }
            }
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
