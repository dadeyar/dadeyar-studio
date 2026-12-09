package com.dadeyar.studio.ui.screens.tools

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.core.content.ContextCompat
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.VideoAnalyzer
import com.dadeyar.studio.engine.VoiceRecorder
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.network.StudioAiWorkflows
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeechToTextScreen(
    settings: AppSettings,
    storage: StudioStorage,
    projects: List<StudioProject>,
    workflows: StudioAiWorkflows,
    onProjectsChanged: (List<StudioProject>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val recorder = remember { VoiceRecorder() }

    DisposableEffect(Unit) {
        onDispose { recorder.stopRecording() }
    }

    var isRecording by remember { mutableStateOf(false) }
    var micAmp by remember { mutableFloatStateOf(0f) }
    var sourceWavFile by remember { mutableStateOf<File?>(null) }
    var sourceLabel by remember { mutableStateOf("هنوز صوتی انتخاب یا ضبط نشده است.") }
    var addDiacritics by remember { mutableStateOf(true) }
    var isProcessing by remember { mutableStateOf(false) }
    var transcript by remember { mutableStateOf("") }
    var selectedProjectId by remember { mutableStateOf(projects.firstOrNull()?.id) }

    val startMicAction: () -> Unit = {
        val out = File(storage.mediaDir("stt"), "mic_${System.currentTimeMillis()}.wav")
        sourceWavFile = out
        isRecording = true
        recorder.startRecording(
            outFile = out,
            onAmplitude = { amp -> micAmp = amp },
            onError = { msg ->
                isRecording = false
                scope.launch { snackbar.showSnackbar(msg) }
            }
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startMicAction()
        else scope.launch { snackbar.showSnackbar("مجوز میکروفون داده نشد.") }
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessing = true
            val out = File(storage.mediaDir("stt"), "import_${System.currentTimeMillis()}.wav")
            val res = AudioDecoder.decodeUriToMono44100Wav(context, uri, out)
            isProcessing = false
            res.onSuccess { dur ->
                sourceWavFile = out
                sourceLabel = "فایل آماده تبدیل • مدت: ${"%.1f".format(dur)} ثانیه"
            }.onFailure { err ->
                snackbar.showSnackbar(err.localizedMessage ?: "خطا در خواندن فایل")
            }
        }
    }

    ToolStudioScaffold(
        title = "تبدیل صدا به متن (Speech-to-Text)",
        subtitle = "گیت‌وی /v1/audio/transcriptions (تکه‌تکه‌کردن خودکار ۴۵ ثانیه‌ای برای فایل‌های حجیم) + اعراب‌گذاری ایرانی",
        snackbarHostState = snackbar,
        onBack = onBack
    ) {
        ToolSectionCard {
            Text("۱. انتخاب یا ضبط صدا", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (isRecording) {
                            recorder.stopRecording()
                            isRecording = false
                            val dur = sourceWavFile?.let { WavUtils.getWavDurationSec(it) } ?: 0f
                            sourceLabel = "صدای ضبط‌شده • مدت: ${"%.1f".format(dur)} ثانیه"
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) startMicAction() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = Color.Black
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRecording) "توقف ضبط" else "ضبط با میکروفون", color = Color.Black)
                }

                OutlinedButton(
                    enabled = !isRecording && !isProcessing,
                    onClick = { mediaPicker.launch(arrayOf("audio/*", "video/*")) }
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("انتخاب فایل صوتی/ویدئویی")
                }
            }

            if (isRecording) {
                LinearProgressIndicator(progress = { micAmp }, modifier = Modifier.fillMaxWidth())
            }
            Text(sourceLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("اعراب‌گذاری خودکار فارسی (مناسب گوینده)", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = addDiacritics, onCheckedChange = { addDiacritics = it })
            }

            Button(
                enabled = sourceWavFile != null && !isRecording && !isProcessing,
                onClick = {
                    val wav = sourceWavFile ?: return@Button
                    scope.launch {
                        isProcessing = true
                        val compact = File(storage.mediaDir("stt"), "stt16k_${System.currentTimeMillis()}.wav")
                        val dsRes = withContext(Dispatchers.IO) { VideoAnalyzer.downsampleWavTo16k(wav, compact) }
                        if (dsRes.isFailure) {
                            isProcessing = false
                            snackbar.showSnackbar(dsRes.exceptionOrNull()?.localizedMessage ?: "خطا در آماده‌سازی صدا")
                            return@launch
                        }
                        val res = workflows.transcribeAudio(settings, compact, addDiacritics)
                        compact.delete()
                        isProcessing = false
                        res.onSuccess { text ->
                            transcript = text.trim()
                        }.onFailure { err ->
                            snackbar.showSnackbar(err.localizedMessage ?: "خطا در تبدیل صدا به متن")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black)
                    Spacer(Modifier.width(6.dp))
                }
                Text("تبدیل صدا به متن با هوش مصنوعی", color = Color.Black)
            }
        }

        if (transcript.isNotBlank()) {
            ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) {
                Text("۲. متن استخراج‌شده (قابل ویرایش)", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = transcript,
                    onValueChange = { transcript = it },
                    modifier = Modifier.fillMaxWidth().height(160.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = {
                        clipboard.setText(AnnotatedString(transcript))
                        scope.launch { snackbar.showSnackbar("متن کپی شد.") }
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("کپی متن")
                    }
                }

                if (projects.isNotEmpty()) {
                    Text("ارسال مستقیم به‌عنوان سکانس به پروژه:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        projects.forEach { proj ->
                            FilterChip(
                                selected = selectedProjectId == proj.id,
                                onClick = { selectedProjectId = proj.id },
                                label = { Text(proj.name) }
                            )
                        }
                    }
                    Button(
                        enabled = selectedProjectId != null,
                        onClick = {
                            val pid = selectedProjectId ?: return@Button
                            val updated = storage.appendSceneToProject(
                                projectId = pid,
                                title = "سکانس از گفتار",
                                dialogueFaDiacritized = transcript,
                                narrationAudioPath = sourceWavFile?.absolutePath.orEmpty()
                            )
                            onProjectsChanged(updated)
                            scope.launch { snackbar.showSnackbar("متن و صدا به پروژه اضافه شد ✅") }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = Color.Black)
                        Spacer(Modifier.width(6.dp))
                        Text("افزودن به پروژه انتخاب‌شده", color = Color.Black)
                    }
                }
            }
        }
    }
}
