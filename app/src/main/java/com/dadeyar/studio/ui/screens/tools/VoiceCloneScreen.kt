package com.dadeyar.studio.ui.screens.tools

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.rounded.DeleteOutline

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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.EdgePersianVoice
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.data.VoiceEffectPreset
import com.dadeyar.studio.data.VoiceMood
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.PreviewAudioPlayer
import com.dadeyar.studio.engine.VideoAnalyzer
import com.dadeyar.studio.engine.VideoAudioMuxer
import com.dadeyar.studio.engine.VoiceEffectsProcessor
import com.dadeyar.studio.engine.VoiceRecorder
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.network.StudioAiWorkflows
import com.dadeyar.studio.ui.components.HelpInfoButton
import com.dadeyar.studio.ui.components.HelpTopic
import com.dadeyar.studio.ui.components.TtsEngineAndVoiceSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceCloneScreen(
    settings: AppSettings,
    storage: StudioStorage,
    projects: List<StudioProject>,
    voiceProfiles: List<SavedVoiceProfile> = emptyList(),
    workflows: StudioAiWorkflows,
    elevenLabsService: ElevenLabsService,
    geminiTtsService: GeminiTtsService,
    onProjectsChanged: (List<StudioProject>) -> Unit,
    onVoiceProfilesChanged: (List<SavedVoiceProfile>) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val recorder = remember { VoiceRecorder() }
    val player = remember { PreviewAudioPlayer() }

    DisposableEffect(Unit) {
        onDispose {
            recorder.stopRecording()
            player.stop()
        }
    }

    var recordingTarget by remember { mutableStateOf<String?>(null) } // "REF" or "V2V"
    var micAmp by remember { mutableFloatStateOf(0f) }

    var refWavFile by remember { mutableStateOf<File?>(null) }
    var refLabel by remember { mutableStateOf("نمونه صدای مرجع (۳ تا ۱۰ ثانیه) ضبط یا انتخاب کنید.") }
    var refTranscript by remember { mutableStateOf("") }
    var profileSaveName by remember { mutableStateOf("") }

    var inputTab by remember { mutableIntStateOf(0) } // 0 = Text-to-Clone, 1 = Voice-to-Voice
    var targetText by remember { mutableStateOf("") }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var fallbackTtsEngine by remember(settings.aiTtsMode) { mutableStateOf(settings.aiTtsMode) }
    var selectedEdgeVoice by remember(settings.defaultEdgeVoice) { mutableStateOf(settings.defaultEdgeVoice) }
    var selectedGeminiVoice by remember(settings.defaultGeminiVoice) { mutableStateOf(settings.defaultGeminiVoice) }
    var selectedGeminiMood by remember(settings.defaultGeminiMood) { mutableStateOf(settings.defaultGeminiMood) }

    var v2vSourceWav by remember { mutableStateOf<File?>(null) }
    var v2vDurationSec by remember { mutableFloatStateOf(0f) }
    var v2vLabel by remember { mutableStateOf("فایل صدای جدید را ضبط یا انتخاب کنید تا با ElevenLabs تبدیل یا به متن ایرانی تبدیل شود.") }
    var v2vSubMode by remember { mutableIntStateOf(0) } // 0 = Direct ElevenLabs STS, 1 = STT -> TTS/Clone
    var vcUseSubRange by remember { mutableStateOf(true) }
    var vcStartSec by remember { mutableFloatStateOf(0f) }
    var vcEndSec by remember { mutableFloatStateOf(25f) }

    var isBusy by remember { mutableStateOf(false) }
    var busyProgress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var clonedWavFile by remember { mutableStateOf<File?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var selectedProjectId by remember { mutableStateOf(projects.firstOrNull()?.id) }

    val startRecordingFor: (String) -> Unit = { tag ->
        val out = File(storage.mediaDir("voice_clone"), "${tag.lowercase()}_${System.currentTimeMillis()}.wav")
        if (tag == "REF") refWavFile = out else v2vSourceWav = out
        recordingTarget = tag
        recorder.startRecording(
            outFile = out,
            onAmplitude = { micAmp = it },
            onError = { err ->
                recordingTarget = null
                scope.launch { snackbar.showSnackbar(err) }
            }
        )
    }

    var pendingMicTag by remember { mutableStateOf("REF") }
    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startRecordingFor(pendingMicTag)
        else scope.launch { snackbar.showSnackbar("مجوز میکروفون لازم است.") }
    }

    val refAudioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            val out = File(storage.mediaDir("voice_clone"), "ref_${System.currentTimeMillis()}.wav")
            val res = AudioDecoder.decodeUriToMono44100Wav(context, uri, out)
            isBusy = false
            res.onSuccess { dur ->
                refWavFile = out
                refLabel = "نمونه مرجع آماده • ${"%.1f".format(dur)} ثانیه"
            }.onFailure { err ->
                snackbar.showSnackbar(err.localizedMessage ?: "خطا در خواندن فایل مرجع")
            }
        }
    }

    val v2vAudioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            statusText = "در حال آماده‌سازی فایل صوتی ورودی..."
            val prevTemp = v2vSourceWav
            val out = File(storage.mediaDir("voice_clone"), "v2v_${System.currentTimeMillis()}.wav")
            val res = AudioDecoder.decodeUriToMono44100Wav(context, uri, out)
            isBusy = false
            statusText = null
            res.onSuccess { dur ->
                if (prevTemp != null && prevTemp.name.startsWith("v2v_") && prevTemp.absolutePath != out.absolutePath) {
                    runCatching { prevTemp.delete() }
                }
                v2vSourceWav = out
                v2vDurationSec = dur
                vcUseSubRange = dur > 30f
                vcStartSec = 0f
                vcEndSec = dur.coerceAtMost(25f)
                v2vLabel = "صدای ورودی آماده • ${"%.1f".format(dur)} ثانیه"
            }.onFailure { err ->
                snackbar.showSnackbar(err.localizedMessage ?: "خطا در خواندن فایل ورودی")
            }
        }
    }

    fun requestMic(tag: String) {
        if (recordingTarget == tag) {
            recorder.stopRecording()
            recordingTarget = null
            if (tag == "REF") {
                val dur = refWavFile?.let { WavUtils.getWavDurationSec(it) } ?: 0f
                refLabel = "نمونه مرجع ضبط شد • ${"%.1f".format(dur)} ثانیه"
            } else {
                val dur = v2vSourceWav?.let { WavUtils.getWavDurationSec(it) } ?: 0f
                v2vDurationSec = dur
                vcUseSubRange = dur > 30f
                vcStartSec = 0f
                vcEndSec = dur.coerceAtMost(25f)
                v2vLabel = "صدای ورودی ضبط شد • ${"%.1f".format(dur)} ثانیه"
            }
            return
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) startRecordingFor(tag)
        else {
            pendingMicTag = tag
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    var selectedVaultProfileId by remember { mutableStateOf("") }
    var playingVaultProfileId by remember { mutableStateOf<String?>(null) }
    val vaultMediaPlayer = remember { android.media.MediaPlayer() }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            runCatching { vaultMediaPlayer.stop() }
            runCatching { vaultMediaPlayer.release() }
        }
    }

    val hasElevenLabsKey = ElevenLabsService.isConfigured(settings)

    ToolStudioScaffold(
        title = "استودیوی کلون صدا و خزانه گویندگان",
        subtitle = if (hasElevenLabsKey) {
            "ElevenLabs تجاری فعال ✅ + پشتیبان گوینده ایرانی (edge-tts)"
        } else {
            "خزانه صدا آماده است • کلید ElevenLabs در تنظیمات (بخش ۲) یا گوینده ایرانی edge-tts"
        },
        snackbarHostState = snackbar,
        onBack = onBack
    ) {
        // Section 0: Saved Voice Vault
        ToolSectionCard(accent = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "مخزن صداهای کلون‌شده (${voiceProfiles.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    HelpInfoButton(HelpTopic.VOICE_CLONE_VAULT)
                }
                if (selectedVaultProfileId.isNotBlank()) {
                    androidx.compose.material3.TextButton(
                        onClick = { selectedVaultProfileId = "" }
                    ) { Text("لغو انتخاب") }
                }
            }
            if (voiceProfiles.isEmpty()) {
                Text(
                    "هنوز صدایی در مخزن ذخیره نشده است. نمونه مرجع را در بخش ۱ ضبط یا از حافظه تبلت انتخاب کرده و ذخیره کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    "با لمس هر صدای ذخیره‌شده، نمونه مرجع و متن آن فوراً برای تولید یا تبدیل صدای جدید بارگذاری می‌شود:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    voiceProfiles.forEach { profile ->
                        val isSelected = selectedVaultProfileId == profile.id
                        val isPlaying = playingVaultProfileId == profile.id
                        val audioFile = File(profile.refAudioPath)
                        val durSec = if (audioFile.exists()) WavUtils.getWavDurationSec(audioFile) else 0f
                        androidx.compose.material3.Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(
                                1.5.dp,
                                MaterialTheme.colorScheme.primary
                            ) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (isSelected) "✓ ${profile.name}" else profile.name,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = buildString {
                                            if (audioFile.exists()) append("${"%.1f".format(durSec)} ثانیه")
                                            else append("فایل صوتی یافت نشد")
                                            if (profile.refText.isNotBlank()) {
                                                append(" • ")
                                                append(profile.refText.take(45))
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    androidx.compose.material3.IconButton(
                                        onClick = {
                                            if (isPlaying) {
                                                runCatching { vaultMediaPlayer.stop() }
                                                playingVaultProfileId = null
                                            } else if (audioFile.exists()) {
                                                runCatching {
                                                    vaultMediaPlayer.reset()
                                                    vaultMediaPlayer.setDataSource(audioFile.absolutePath)
                                                    vaultMediaPlayer.setOnCompletionListener {
                                                        playingVaultProfileId = null
                                                    }
                                                    vaultMediaPlayer.prepare()
                                                    vaultMediaPlayer.start()
                                                    playingVaultProfileId = profile.id
                                                }.onFailure {
                                                    playingVaultProfileId = null
                                                    scope.launch { snackbar.showSnackbar("خطا در پخش فایل صوتی") }
                                                }
                                            } else {
                                                scope.launch { snackbar.showSnackbar("فایل صوتی روی حافظه موجود نیست.") }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isPlaying) "توقف" else "پخش"
                                        )
                                    }
                                    androidx.compose.material3.FilledTonalButton(
                                        onClick = {
                                            if (audioFile.exists()) {
                                                selectedVaultProfileId = profile.id
                                                refWavFile = audioFile
                                                refTranscript = profile.refText
                                                refLabel = "از مخزن: ${profile.name} (${"%.1f".format(durSec)} ثانیه)"
                                                scope.launch { snackbar.showSnackbar("صدای «${profile.name}» به عنوان مرجع بارگذاری شد") }
                                            } else {
                                                scope.launch { snackbar.showSnackbar("فایل صوتی این پروفایل یافت نشد.") }
                                            }
                                        }
                                    ) {
                                        Text(if (isSelected) "بارگذاری‌شده" else "انتخاب")
                                    }
                                    androidx.compose.material3.IconButton(
                                        onClick = {
                                            if (isPlaying) {
                                                runCatching { vaultMediaPlayer.stop() }
                                                playingVaultProfileId = null
                                            }
                                            if (selectedVaultProfileId == profile.id) selectedVaultProfileId = ""
                                            val updated = storage.deleteVoiceProfile(profile.id)
                                            onVoiceProfilesChanged(updated)
                                            scope.launch { snackbar.showSnackbar("«${profile.name}» از مخزن حذف شد") }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "حذف صدا",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 1: Reference Voice Sample
        ToolSectionCard {
            Text("۱. نمونه صدای مرجع برای کلون (۳ تا ۱۰ ثانیه)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    enabled = recordingTarget == null || recordingTarget == "REF",
                    onClick = { requestMic("REF") },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (recordingTarget == "REF") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(if (recordingTarget == "REF") Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null, tint = Color.Black)
                    Spacer(Modifier.width(6.dp))
                    Text(if (recordingTarget == "REF") "توقف ضبط" else "ضبط نمونه صدا", color = Color.Black)
                }
                OutlinedButton(
                    enabled = recordingTarget == null && !isBusy,
                    onClick = { refAudioPicker.launch(arrayOf("audio/*", "video/*")) }
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("انتخاب فایل نمونه")
                }
            }
            if (recordingTarget == "REF") {
                LinearProgressIndicator(progress = { micAmp }, modifier = Modifier.fillMaxWidth())
            }
            Text(refLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(
                value = refTranscript,
                onValueChange = { refTranscript = it },
                label = { Text("متن گفته‌شده در نمونه مرجع (اختیاری - برای دقت بالاتر)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (refWavFile != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = profileSaveName,
                        onValueChange = { profileSaveName = it },
                        label = { Text("نام صدا برای ذخیره در مخزن") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = {
                        val name = profileSaveName.trim().ifBlank { "صدای کلون ${System.currentTimeMillis() % 1000}" }
                        val savedProfile = SavedVoiceProfile(
                            name = name,
                            refAudioPath = refWavFile!!.absolutePath,
                            refText = refTranscript.trim()
                        )
                        val updated = storage.upsertVoiceProfile(savedProfile)
                        onVoiceProfilesChanged(updated)
                        selectedVaultProfileId = savedProfile.id
                        profileSaveName = ""
                        scope.launch { snackbar.showSnackbar("صدا در مخزن ذخیره شد ✅") }
                    }) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ذخیره در مخزن")
                    }
                }
            }
        }

        // Section 2: Target Content (Text or Voice-to-Voice)
        ToolSectionCard {
            TabRow(selectedTabIndex = inputTab) {
                Tab(selected = inputTab == 0, onClick = { inputTab = 0 }, text = { Text("متن به صدای کلون") })
                Tab(selected = inputTab == 1, onClick = { inputTab = 1 }, text = { Text("صدا به صدای کلون (Voice-to-Voice)") })
            }

            if (inputTab == 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        enabled = recordingTarget == null || recordingTarget == "V2V",
                        onClick = { requestMic("V2V") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (recordingTarget == "V2V") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Icon(if (recordingTarget == "V2V") Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (recordingTarget == "V2V") "توقف ضبط" else "ضبط صدای جدید")
                    }
                    OutlinedButton(
                        enabled = recordingTarget == null && !isBusy,
                        onClick = { v2vAudioPicker.launch(arrayOf("audio/*", "video/*")) }
                    ) {
                        Text("انتخاب فایل صوتی")
                    }
                }
                if (recordingTarget == "V2V") {
                    LinearProgressIndicator(progress = { micAmp }, modifier = Modifier.fillMaxWidth())
                }
                Text(v2vLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = v2vSubMode == 0,
                        onClick = { v2vSubMode = 0 },
                        label = { Text("تبدیل مستقیم صدا به صدا (ElevenLabs STS)") }
                    )
                    FilterChip(
                        selected = v2vSubMode == 1,
                        onClick = { v2vSubMode = 1 },
                        label = { Text("استخراج متن + بازخوانی ایرانی (STT → TTS/Clone)") }
                    )
                }

                if (v2vSubMode == 0) {
                    Text(
                        "تبدیل مستقیم لحن و گفتار ورودی به صدای مرجع با API تجاری ElevenLabs (مدل چندزبانه STS).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!hasElevenLabsKey) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                "برای تبدیل مستقیم صدا به صدای کلون‌شده، کلید ElevenLabs را در بخش ۲ تنظیمات وارد کنید (یا از تب «استخراج متن + بازخوانی ایرانی» با edge-tts رایگان استفاده کنید).",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (v2vDurationSec > 25f) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("تبدیل فقط بازه انتخابی (${"%.0f".format(vcStartSec)}s تا ${"%.0f".format(vcEndSec)}s)", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = vcUseSubRange, onCheckedChange = { vcUseSubRange = it })
                        }
                        if (vcUseSubRange) {
                            Text(
                                "برای فایل‌های طولانی، برش ۱۰ تا ۳۰ ثانیه‌ای مصرف اعتبار را کمتر و خروجی را سریع‌تر می‌کند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("شروع بازه: ${"%.0f".format(vcStartSec)} ثانیه", style = MaterialTheme.typography.bodySmall)
                            Slider(
                                value = vcStartSec,
                                onValueChange = { v ->
                                    vcStartSec = v.coerceIn(0f, (v2vDurationSec - 2f).coerceAtLeast(0f))
                                    if (vcEndSec <= vcStartSec + 1f) {
                                        vcEndSec = (vcStartSec + 25f).coerceAtMost(v2vDurationSec)
                                    }
                                },
                                valueRange = 0f..(v2vDurationSec - 2f).coerceAtLeast(1f)
                            )
                            Text("پایان بازه: ${"%.0f".format(vcEndSec)} ثانیه", style = MaterialTheme.typography.bodySmall)
                            Slider(
                                value = vcEndSec,
                                onValueChange = { v ->
                                    vcEndSec = v.coerceIn((vcStartSec + 2f).coerceAtMost(v2vDurationSec), v2vDurationSec)
                                },
                                valueRange = 1f..v2vDurationSec.coerceAtLeast(2f)
                            )
                        }
                    }

                    Button(
                        enabled = refWavFile != null && v2vSourceWav != null && hasElevenLabsKey && !isBusy && recordingTarget == null,
                        onClick = {
                            val ref = refWavFile ?: return@Button
                            val src = v2vSourceWav ?: return@Button
                            scope.launch {
                                isBusy = true
                                busyProgress = 0.1f
                                statusText = "آماده‌سازی نمونه مرجع در ElevenLabs..."
                                val workDir = storage.mediaDir("voice_clone")
                                var tempSlice: File? = null
                                try {
                                    val srcToSend = if (vcUseSubRange && v2vDurationSec > 25f && (vcEndSec - vcStartSec) >= 1f) {
                                        val cut = File(workDir, "sts_slice_${System.currentTimeMillis()}.wav")
                                        val trimRes = withContext(Dispatchers.IO) {
                                            VideoAnalyzer.trimWavFile(src, cut, startSec = vcStartSec, durationSec = vcEndSec - vcStartSec)
                                        }
                                        if (trimRes.isSuccess) {
                                            tempSlice = cut
                                            cut
                                        } else src
                                    } else src

                                    val loadedProfile = voiceProfiles.firstOrNull { it.id == selectedVaultProfileId }
                                    var elVoiceId = loadedProfile?.elevenLabsVoiceId.orEmpty().trim()
                                    if (elVoiceId.isBlank()) {
                                        val createRes = elevenLabsService.createInstantVoiceClone(
                                            settings = settings,
                                            voiceName = loadedProfile?.name ?: "DadeyarClone_${System.currentTimeMillis() % 1000}",
                                            sampleFiles = listOf(ref)
                                        )
                                        elVoiceId = createRes.getOrElse { err ->
                                            throw err
                                        }
                                        if (loadedProfile != null) {
                                            val updated = storage.upsertVoiceProfile(loadedProfile.copy(elevenLabsVoiceId = elVoiceId))
                                            onVoiceProfilesChanged(updated)
                                        }
                                    }
                                    busyProgress = 0.55f
                                    statusText = "تبدیل مستقیم صدا به صدا روی ElevenLabs..."
                                    val out = File(workDir, "cloned_sts_${System.currentTimeMillis()}.wav")
                                    val stsRes = elevenLabsService.convertSpeechToSpeech(
                                        settings = settings,
                                        voiceId = elVoiceId,
                                        sourceWavFile = srcToSend,
                                        outWavFile = out
                                    )
                                    stsRes.onSuccess { dur ->
                                        clonedWavFile = out
                                        snackbar.showSnackbar("تبدیل مستقیم صدا با ElevenLabs آماده شد ✅ (${"%.1f".format(dur)} ثانیه)")
                                    }.onFailure { err ->
                                        snackbar.showSnackbar(err.localizedMessage ?: "خطا در تبدیل مستقیم صدا")
                                    }
                                } catch (e: Throwable) {
                                    snackbar.showSnackbar(e.localizedMessage ?: "خطا در ارتباط با ElevenLabs")
                                } finally {
                                    tempSlice?.delete()
                                    isBusy = false
                                    busyProgress = 0f
                                    statusText = null
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.Black)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text("تبدیل مستقیم صدا به صدا (ElevenLabs)", color = Color.Black)
                    }

                    if (statusText != null) {
                        LinearProgressIndicator(progress = { busyProgress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        Text(statusText!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    OutlinedButton(
                        enabled = v2vSourceWav != null && !isBusy,
                        onClick = {
                            val v2v = v2vSourceWav ?: return@OutlinedButton
                            scope.launch {
                                isBusy = true
                                statusText = "در حال استخراج متن از صدای ورودی..."
                                val compact = File(storage.mediaDir("voice_clone"), "v2v16_${System.currentTimeMillis()}.wav")
                                withContext(Dispatchers.IO) { VideoAnalyzer.downsampleWavTo16k(v2v, compact) }
                                val res = workflows.transcribeAudio(settings, compact, addPersianDiacritics = true)
                                compact.delete()
                                isBusy = false
                                statusText = null
                                res.onSuccess { targetText = it.trim() }
                                    .onFailure { snackbar.showSnackbar(it.localizedMessage ?: "خطا در تبدیل صدا به متن") }
                            }
                        }
                    ) {
                        Text("استخراج متن از صدای ورودی (اعراب‌گذاری خودکار)")
                    }
                }
            }

            if (inputTab == 0 || v2vSubMode == 1) {
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("متنی که با صدای کلون‌شده خوانده شود") },
                    modifier = Modifier.fillMaxWidth().height(120.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        enabled = targetText.isNotBlank() && !isBusy,
                        onClick = {
                            scope.launch {
                                isBusy = true
                                statusText = "در حال اعراب‌گذاری هوشمند..."
                                val res = workflows.diacritizePersianForSpeech(settings, targetText)
                                isBusy = false
                                statusText = null
                                res.onSuccess { targetText = it.trim() }
                                    .onFailure { snackbar.showSnackbar(it.localizedMessage ?: "خطا در اعراب‌گذاری") }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("اعراب‌گذاری هوشمند فارسی")
                    }
                }

                Text("سرعت گفتار: ${"%.2f".format(speed)}x", style = MaterialTheme.typography.bodyMedium)
                Slider(value = speed, onValueChange = { speed = it }, valueRange = 0.80f..1.25f)

                if (!hasElevenLabsKey) {
                    Text(
                        "کلید ElevenLabs در تنظیمات (بخش ۲) خالی است — می‌توانید متن بالا را همین الان با یکی از ۲ موتور گوینده ایرانی بسازید:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    TtsEngineAndVoiceSelector(
                        showEngineToggle = true,
                        selectedEngine = fallbackTtsEngine,
                        onEngineSelected = { fallbackTtsEngine = it },
                        selectedEdgeVoice = selectedEdgeVoice,
                        onEdgeVoiceSelected = { selectedEdgeVoice = it },
                        selectedGeminiVoice = selectedGeminiVoice,
                        onGeminiVoiceSelected = { selectedGeminiVoice = it },
                        selectedMood = selectedGeminiMood,
                        onMoodSelected = { selectedGeminiMood = it },
                        geminiFallbackToEdgeEnabled = settings.geminiTtsFallbackToEdge
                    )
                }

                Button(
                    enabled = (if (hasElevenLabsKey) refWavFile != null else true) && targetText.isNotBlank() && !isBusy && recordingTarget == null,
                    onClick = {
                        scope.launch {
                            isBusy = true
                            val out = File(storage.mediaDir("voice_clone"), "cloned_${System.currentTimeMillis()}.wav")
                            var customDoneMsg: String? = null
                            val res = if (hasElevenLabsKey && refWavFile != null) {
                                statusText = "ارسال به کلون تجاری ElevenLabs..."
                                val loadedProfile = voiceProfiles.firstOrNull { it.id == selectedVaultProfileId }
                                var elVoiceId = loadedProfile?.elevenLabsVoiceId.orEmpty().trim()
                                val voiceReadyRes = if (elVoiceId.isBlank()) {
                                    elevenLabsService.createInstantVoiceClone(
                                        settings = settings,
                                        voiceName = loadedProfile?.name ?: "DadeyarClone_${System.currentTimeMillis() % 1000}",
                                        sampleFiles = listOf(refWavFile!!)
                                    ).onSuccess { newId ->
                                        elVoiceId = newId
                                        if (loadedProfile != null) {
                                            val updated = storage.upsertVoiceProfile(loadedProfile.copy(elevenLabsVoiceId = newId))
                                            onVoiceProfilesChanged(updated)
                                        }
                                    }
                                } else {
                                    Result.success(elVoiceId)
                                }
                                if (voiceReadyRes.isSuccess) {
                                    elevenLabsService.synthesizeTextToSpeech(
                                        settings = settings,
                                        voiceId = elVoiceId,
                                        text = targetText,
                                        speed = speed,
                                        outWavFile = out
                                    )
                                } else if (GeminiTtsService.canUseOnlineTts(settings)) {
                                    statusText = "کلون ElevenLabs در دسترس نبود؛ تولید با گوینده ایرانی..."
                                    geminiTtsService.synthesizeSpeechDetailed(
                                        settings = settings,
                                        text = targetText,
                                        voiceConfig = VoiceConfig(
                                            edgeVoice = selectedEdgeVoice,
                                            geminiVoice = selectedGeminiVoice,
                                            mood = selectedGeminiMood,
                                            speedMultiplierOverride = speed
                                        ),
                                        outWavFile = out,
                                        preferredModeOverride = fallbackTtsEngine
                                    ).map { outcome ->
                                        if (outcome.fellBackToEdge) {
                                            customDoneMsg = "ElevenLabs و Gemini Audio در دسترس نبودند؛ با Edge-TTS ساخته شد ✅ (${"%.1f".format(outcome.durationSec)} ثانیه)"
                                        }
                                        outcome.durationSec
                                    }
                                } else {
                                    Result.failure(voiceReadyRes.exceptionOrNull() ?: IllegalStateException("خطا در کلون ElevenLabs"))
                                }
                            } else {
                                statusText = if (fallbackTtsEngine == AiTtsMode.GEMINI_AUDIO) {
                                    "تولید صوت با گوگل Gemini Audio (${selectedGeminiVoice.titleFa})..."
                                } else {
                                    "تولید صوت با مایکروسافت Edge-TTS (${selectedEdgeVoice.titleFa})..."
                                }
                                geminiTtsService.synthesizeSpeechDetailed(
                                    settings = settings,
                                    text = targetText,
                                    voiceConfig = VoiceConfig(
                                        edgeVoice = selectedEdgeVoice,
                                        geminiVoice = selectedGeminiVoice,
                                        mood = selectedGeminiMood,
                                        speedMultiplierOverride = speed
                                    ),
                                    outWavFile = out,
                                    preferredModeOverride = fallbackTtsEngine
                                ).map { outcome ->
                                    customDoneMsg = when {
                                        outcome.fellBackToEdge -> "Gemini Audio در دسترس نبود؛ با مایکروسافت Edge-TTS ساخته شد ✅ (${"%.1f".format(outcome.durationSec)} ثانیه)"
                                        outcome.activeEngine == AiTtsMode.GEMINI_AUDIO -> "صدای Gemini Audio (${selectedGeminiVoice.titleFa}) آماده شد ✅ (${"%.1f".format(outcome.durationSec)} ثانیه)"
                                        else -> "صدای Edge-TTS (${selectedEdgeVoice.titleFa}) آماده شد ✅ (${"%.1f".format(outcome.durationSec)} ثانیه)"
                                    }
                                    outcome.durationSec
                                }
                            }
                            isBusy = false
                            statusText = null
                            res.onSuccess { dur ->
                                clonedWavFile = out
                                snackbar.showSnackbar(customDoneMsg ?: "صدای کلون‌شده آماده شد ✅ (${"%.1f".format(dur)} ثانیه)")
                            }.onFailure { err ->
                                snackbar.showSnackbar(err.localizedMessage ?: "خطا در کلون صدا")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.Black)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text("تولید صدای کلون‌شده", color = Color.Black)
                }

                if (statusText != null) {
                    Text(statusText!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (clonedWavFile != null) {
            var postSpeed by remember(clonedWavFile) { mutableFloatStateOf(1.0f) }
            var postEffect by remember(clonedWavFile) { mutableStateOf(VoiceEffectPreset.NATURAL) }
            ToolSectionCard(accent = Color(0xFF10B981)) {
                Text("۳. خروجی صدای کلون‌شده آماده است", style = MaterialTheme.typography.titleMedium, color = Color(0xFF34D399))
                Text("تنظیم سرعت پخش و افکت صوتی (استودیویی / رادیویی / اکوی ملایم / تیزری):", style = MaterialTheme.typography.labelLarge)
                Text("سرعت فعلی: ${"%.2f".format(postSpeed)}x", style = MaterialTheme.typography.bodySmall)
                Slider(value = postSpeed, onValueChange = { postSpeed = it }, valueRange = 0.75f..1.50f)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VoiceEffectPreset.entries.forEach { eff ->
                        FilterChip(
                            selected = postEffect == eff,
                            onClick = { postEffect = eff },
                            label = { Text(eff.titleFa) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val src = clonedWavFile ?: return@OutlinedButton
                        scope.launch {
                            val outProcessed = File(storage.mediaDir("voice_clone"), "fx_${System.currentTimeMillis()}.wav")
                            VoiceEffectsProcessor.applySpeedAndEffect(src, outProcessed, postSpeed, postEffect)
                                .onSuccess { dur ->
                                    clonedWavFile = outProcessed
                                    snackbar.showSnackbar("سرعت و افکت «${postEffect.titleFa}» اعمال شد (${"%.1f".format(dur)}s) ✅")
                                }
                                .onFailure { err ->
                                    snackbar.showSnackbar(err.localizedMessage ?: "خطا در اعمال افکت")
                                }
                        }
                    }) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("اعمال سرعت و افکت")
                    }
                    Button(onClick = {
                        if (isPlaying) {
                            player.stop()
                            isPlaying = false
                        } else {
                            isPlaying = true
                            player.play(clonedWavFile!!) { isPlaying = false }
                        }
                    }) {
                        Icon(if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.Black)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPlaying) "توقف پخش" else "پخش پیش‌نمایش", color = Color.Black)
                    }

                    OutlinedButton(onClick = {
                        scope.launch {
                            val uri = VideoAudioMuxer.saveAudioToGallery(
                                context,
                                clonedWavFile!!,
                                "DadeyarClone_${System.currentTimeMillis()}"
                            )
                            snackbar.showSnackbar(
                                if (uri != null) "فایل صوتی در پوشه Music/DadeyarStudio ذخیره شد ✅" else "ذخیره فایل ناموفق بود."
                            )
                        }
                    }) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("ذخیره در حافظه")
                    }
                }

                if (projects.isNotEmpty()) {
                    Text("افزودن به سکانس پروژه:", style = MaterialTheme.typography.labelLarge)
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
                                title = "سکانس صدای کلون‌شده",
                                dialogueFaDiacritized = targetText,
                                narrationAudioPath = clonedWavFile!!.absolutePath
                            )
                            onProjectsChanged(updated)
                            scope.launch { snackbar.showSnackbar("صدای کلون‌شده به پروژه اضافه شد ✅") }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = Color.Black)
                        Spacer(Modifier.width(6.dp))
                        Text("افزودن به پروژه", color = Color.Black)
                    }
                }
            }
        }
    }
}
