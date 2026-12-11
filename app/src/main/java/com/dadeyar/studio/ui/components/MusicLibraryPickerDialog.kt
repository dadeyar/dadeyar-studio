package com.dadeyar.studio.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.engine.ParametricMusicEngine
import com.dadeyar.studio.engine.PreviewAudioPlayer
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.motion.model.CustomMusicRecipe
import com.dadeyar.studio.motion.storage.CreativeLibraryStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Shared searchable Music Library picker presenting quick built-in presets alongside the full
 * 18+ track repository stored in [CreativeLibraryStorage] with instant audio preview playback.
 */
@Composable
fun <T> MusicLibraryPickerDialog(
    titleFa: String = "کتابخانه جامع موسیقی و آهنگ‌های پس‌زمینه",
    quickOptions: List<T>,
    selectedQuickOption: T,
    selectedCustomRecipeId: String?,
    optionLabel: (T) -> String,
    isMuteOption: (T) -> Boolean,
    synthesizeQuickPreview: suspend (T) -> File?,
    onSelectQuickOption: (T) -> Unit,
    onSelectCustomRecipe: (CustomMusicRecipe) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val previewPlayer = remember { PreviewAudioPlayer() }
    val library = remember(context) { CreativeLibraryStorage(context) }
    val repositoryTracks = remember(context) { library.loadCustomMusicLibrary() }

    var searchQuery by remember { mutableStateOf("") }
    var previewingKey by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { previewPlayer.stop() }
    }

    val trimmedQuery = searchQuery.trim().lowercase()
    val filteredQuick = remember(quickOptions, trimmedQuery) {
        if (trimmedQuery.isBlank()) quickOptions
        else quickOptions.filter { optionLabel(it).lowercase().contains(trimmedQuery) }
    }
    val filteredRepo = remember(repositoryTracks, trimmedQuery) {
        if (trimmedQuery.isBlank()) repositoryTracks
        else repositoryTracks.filter { tr ->
            tr.titleFa.lowercase().contains(trimmedQuery) ||
                tr.moodTagFa.lowercase().contains(trimmedQuery) ||
                tr.scaleName.lowercase().contains(trimmedQuery) ||
                "${tr.bpm.toInt()}".contains(trimmedQuery)
        }
    }

    AlertDialog(
        onDismissRequest = {
            previewPlayer.stop()
            onDismiss()
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(titleFa)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("جستجوی زنده سبک، ساز، نام آهنگ یا BPM...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "پاک‌کردن جستجو")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    if (filteredQuick.isNotEmpty()) {
                        item {
                            Text(
                                "سبک‌های سریع و بدون موسیقی:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(filteredQuick, key = { "q_${optionLabel(it)}" }) { opt ->
                            val isSelected = selectedCustomRecipeId == null && selectedQuickOption == opt
                            val pKey = "q_${optionLabel(opt)}"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        previewPlayer.stop()
                                        onSelectQuickOption(opt)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        previewPlayer.stop()
                                        onSelectQuickOption(opt)
                                        onDismiss()
                                    }
                                )
                                Text(optionLabel(opt), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                if (!isMuteOption(opt)) {
                                    IconButton(
                                        onClick = {
                                            if (previewingKey == pKey) {
                                                previewPlayer.stop()
                                                previewingKey = null
                                            } else {
                                                previewingKey = pKey
                                                scope.launch {
                                                    val wav = withContext(Dispatchers.IO) { synthesizeQuickPreview(opt) }
                                                    if (wav != null && wav.exists()) {
                                                        previewPlayer.play(wav) { previewingKey = null }
                                                    } else {
                                                        previewingKey = null
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            if (previewingKey == pKey) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                            contentDescription = "پخش نمونه"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "آهنگ‌های مخزن استودیو (${filteredRepo.size} اثر متنوع):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    items(filteredRepo, key = { "repo_${it.id}" }) { track ->
                        val isSelected = selectedCustomRecipeId == track.id
                        val pKey = "repo_${track.id}"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    previewPlayer.stop()
                                    onSelectCustomRecipe(track)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        previewPlayer.stop()
                                        onSelectCustomRecipe(track)
                                        onDismiss()
                                    }
                                )
                                Icon(
                                    Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        track.titleFa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        "${track.bpm.toInt()} BPM • ${track.moodTagFa.ifBlank { track.scaleName }}" +
                                            if (track.isCopiedFromVideo) " • کپی‌شده از ویدئو 🎵" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (track.isCopiedFromVideo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (previewingKey == pKey) {
                                            previewPlayer.stop()
                                            previewingKey = null
                                        } else {
                                            previewingKey = pKey
                                            scope.launch {
                                                val directFile = track.wavFilePath.takeIf { it.isNotBlank() }?.let(::File)
                                                    ?.takeIf { it.exists() && it.length() > 1024L }
                                                val playFile = directFile ?: File(context.cacheDir, "repo_bgm_prev_${track.id}.wav").also { sampleWav ->
                                                    withContext(Dispatchers.IO) {
                                                        if (!sampleWav.exists() || sampleWav.length() < 1024L) {
                                                            val pcm = ParametricMusicEngine.generateMono44100(track, 5.0f)
                                                            WavUtils.writeWav(sampleWav, WavUtils.normalizeAndSoftLimit(pcm), 44100, 1)
                                                        }
                                                    }
                                                }
                                                previewPlayer.play(playFile) { previewingKey = null }
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        if (previewingKey == pKey) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = "پخش نمونه"
                                    )
                                }
                            }
                        }
                    }

                    if (filteredQuick.isEmpty() && filteredRepo.isEmpty()) {
                        item {
                            Text(
                                "هیچ موسیقی‌ای با «$searchQuery» یافت نشد.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                previewPlayer.stop()
                onDismiss()
            }) { Text("بستن") }
        }
    )
}
