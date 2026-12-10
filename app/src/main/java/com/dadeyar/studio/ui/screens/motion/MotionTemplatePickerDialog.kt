package com.dadeyar.studio.ui.screens.motion

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.motion.engine.MotionCanvasRenderer
import com.dadeyar.studio.motion.engine.templates.TemplatePreviewCatalog
import com.dadeyar.studio.motion.model.ColorTheme
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionTimeline
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.motion.model.TemplateCategory

@Composable
fun MotionTemplatePickerDialog(
    currentTemplate: SceneTemplate,
    theme: ColorTheme,
    onDismiss: () -> Unit,
    onSelect: (SceneTemplate, replaceWithSampleTitles: Boolean) -> Unit
) {
    val context = LocalContext.current
    val renderer = remember(context) { MotionCanvasRenderer(context) }

    var selectedCategory by remember { mutableStateOf(currentTemplate.category) }
    var replaceTitles by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }

    val templatesInCat = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isNotBlank()) {
            SceneTemplate.entries.filter {
                it.titleFa.lowercase().contains(q) ||
                    it.descFa.lowercase().contains(q) ||
                    it.category.titleFa.lowercase().contains(q) ||
                    it.name.lowercase().contains(q)
            }
        } else {
            SceneTemplate.entries.filter { it.category == selectedCategory }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("انتخاب از ${SceneTemplate.entries.size} قالب موشن‌گرافیک (${TemplateCategory.entries.size} دسته)")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("جستجوی زنده نام قالب، صنعت یا موضوع...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TemplateCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text("${cat.icon} ${cat.titleFa}") }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = replaceTitles, onCheckedChange = { replaceTitles = it })
                    Text("جایگزینی تیترها و کارت‌های نمونه قالب در سکانس", style = MaterialTheme.typography.bodySmall)
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(140.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 380.dp)
                ) {
                    items(templatesInCat, key = { it.name }) { tpl ->
                        val previewBmp = remember(tpl, theme) {
                            val bmp = Bitmap.createBitmap(216, 384, Bitmap.Config.ARGB_8888)
                            val c = Canvas(bmp)
                            val sample = TemplatePreviewCatalog.sampleSceneFor(tpl).copy(durationSec = 4f)
                            val fakeProj = MotionProject(
                                theme = theme,
                                showCaptions = false,
                                showHeaderPill = false,
                                scenes = listOf(sample)
                            )
                            val tl = MotionTimeline.build(fakeProj.scenes)
                            renderer.renderFrame(c, 216, 384, fakeProj, tl, 2.2f)
                            bmp
                        }

                        val isSel = tpl == currentTemplate
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                            modifier = Modifier
                                .border(
                                    width = if (isSel) 2.5.dp else 1.dp,
                                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelect(tpl, replaceTitles) }
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Image(
                                    bitmap = previewBmp.asImageBitmap(),
                                    contentDescription = tpl.titleFa,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(9f / 16f)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Text(tpl.titleFa, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                Text(tpl.descFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}
