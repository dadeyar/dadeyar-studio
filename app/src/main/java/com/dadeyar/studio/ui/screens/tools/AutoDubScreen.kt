package com.dadeyar.studio.ui.screens.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.DubSegment
import com.dadeyar.studio.data.DubTargetLanguage
import com.dadeyar.studio.data.EdgePersianVoice
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.data.VoiceMood
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.DubTrackAssembler
import com.dadeyar.studio.engine.VideoAnalyzer
import com.dadeyar.studio.engine.VideoAudioMuxer
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.network.StudioAiWorkflows
import com.dadeyar.studio.ui.components.TtsEngineAndVoiceSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class DubVoiceMode(val titleFa: String) {
    EDGE_TTS("مایکروسافت Edge-TTS (دلارا / فرید • سریع و رایگان)"),
    GEMINI_AUDIO("گوگل Gemini Audio (۶ گوینده با لحن قابل تنظیم)"),
    CLONE_ORIGINAL("کلون صدای گوینده اصلی (ElevenLabs)"),
    CLONE_CUSTOM("کلون با فایل صدای دلخواه (ElevenLabs)")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoDubScreen(
    settings: AppSettings,
    storage: StudioStorage,
    workflows: StudioAiWorkflows,
    elevenLabsService: ElevenLabsService,
    geminiTtsService: GeminiTtsService,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var sourceVideoUri by remember { mutableStateOf<Uri?>(null) }
    var originalAudioWav by remember { mutableStateOf<File?>(null) }
    var videoDurationSec by remember { mutableFloatStateOf(0f) }

    var targetLang by remember { mutableStateOf(DubTargetLanguage.PERSIAN) }
    var voiceMode by remember {
        mutableStateOf(
            when {
                ElevenLabsService.isConfigured(settings) -> DubVoiceMode.CLONE_ORIGINAL
                settings.aiTtsMode == AiTtsMode.GEMINI_AUDIO -> DubVoiceMode.GEMINI_AUDIO
                else -> DubVoiceMode.EDGE_TTS
            }
        )
    }
    var selectedEdgeVoice by remember(settings.defaultEdgeVoice) { mutableStateOf(settings.defaultEdgeVoice) }
    var selectedGeminiVoice by remember(settings.defaultGeminiVoice) { mutableStateOf(settings.defaultGeminiVoice) }
    var selectedGeminiMood by remember(settings.defaultGeminiMood) { mutableStateOf(settings.defaultGeminiMood) }
    var customRefWav by remember { mutableStateOf<File?>(null) }
    var keepAmbientBed by remember { mutableStateOf(true) }

    val sourceAudioDir = remember { storage.mediaDir("autodub") }
    var customSegmentWavs by remember(sourceVideoUri) { mutableStateOf<Map<Int, File>>(emptyMap()) }
    var pickingSegmentIdx by remember { mutableIntStateOf(-1) }
    val segmentAudioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val idx = pickingSegmentIdx
        pickingSegmentIdx = -1
        if (uri == null || idx < 0) return@rememberLauncherForActivityResult
        scope.launch {
            val out = File(sourceAudioDir, "dub_custom_seg_${idx}_${System.currentTimeMillis()}.wav")
            val res = AudioDecoder.decodeUriToMono44100Wav(context, uri, out)
            res.onSuccess { dur ->
                customSegmentWavs = customSegmentWavs + (idx to out)
                snackbar.showSnackbar("صدای بخش ${idx + 1} از دستگاه جایگزین شد ✅ (${"%.1f".format(dur)}s)")
            }.onFailure { err ->
                snackbar.showSnackbar(err.localizedMessage ?: "خطا در خواندن فایل صوتی بخش")
            }
        }
    }
    var segments by remember { mutableStateOf<List<DubSegment>>(emptyList()) }
    var isBusy by remember { mutableStateOf(false) }
    var progressRatio by remember { mutableFloatStateOf(0f) }
    var progressMessage by remember { mutableStateOf<String?>(null) }
    var outputMp4File by remember { mutableStateOf<File?>(null) }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            progressMessage = "در حال استخراج صوت ویدئو..."
            sourceVideoUri = uri
            originalAudioWav?.delete()
            originalAudioWav = null
            outputMp4File = null
            segments = emptyList()
            val dur = VideoAnalyzer.getVideoDurationSec(context, uri)
            videoDurationSec = dur
            val outWav = File(storage.mediaDir("autodub"), "orig_${System.currentTimeMillis()}.wav")
            val decRes = AudioDecoder.decodeUriToMono44100Wav(context, uri, outWav)
            isBusy = false
            progressMessage = null
            decRes.onSuccess { audioDur ->
                originalAudioWav = outWav
                if (videoDurationSec <= 0f) videoDurationSec = audioDur
            }.onFailure { err ->
                snackbar.showSnackbar(err.localizedMessage ?: "خطا در استخراج صوت ویدئو")
            }
        }
    }

    val refAudioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val out = File(storage.mediaDir("autodub"), "custom_ref_${System.currentTimeMillis()}.wav")
            val res = AudioDecoder.decodeUriToMono44100Wav(context, uri, out)
            res.onSuccess {
                customRefWav = out
                snackbar.showSnackbar("نمونه صدای گوینده آماده شد.")
            }.onFailure {
                snackbar.showSnackbar(it.localizedMessage ?: "خطا در خواندن فایل صدا")
            }
        }
    }

    ToolStudioScaffold(
        title = "استودیوی دوبله‌ی ویدئو (Auto-Dub)",
        subtitle = "دوبله هوشمند ویدئو از هر زبان به زبان دلخواه با حفظ صدای محیط (مشابه AutoDub)",
        snackbarHostState = snackbar,
        onBack = onBack
    ) {
        // Step 1: Video & Settings
        ToolSectionCard {
            Text("۱. انتخاب ویدئو و تنظیمات دوبله", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(enabled = !isBusy, onClick = { videoPicker.launch(arrayOf("video/*")) }) {
                    Icon(Icons.Rounded.Movie, contentDescription = null, tint = Color.Black)
                    Spacer(Modifier.width(6.dp))
                    Text("انتخاب ویدئو برای دوبله", color = Color.Black)
                }
                if (sourceVideoUri != null) {
                    Text("مدت ویدئو: ${"%.1f".format(videoDurationSec)} ثانیه ✅", color = MaterialTheme.colorScheme.primary)
                }
            }

            Text("زبان مقصد دوبله:", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DubTargetLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = targetLang == lang,
                        onClick = { targetLang = lang },
                        label = { Text(lang.titleFa) }
                    )
                }
            }

            Text("موتور صدای دوبله:", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DubVoiceMode.entries.forEach { m ->
                    FilterChip(
                        selected = voiceMode == m,
                        onClick = { voiceMode = m },
                        label = { Text(m.titleFa) }
                    )
                }
            }

            if (voiceMode == DubVoiceMode.CLONE_CUSTOM) {
                OutlinedButton(onClick = { refAudioPicker.launch(arrayOf("audio/*")) }) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (customRefWav == null) "انتخاب فایل نمونه صدای دلخواه" else "فایل نمونه انتخاب شد ✅")
                }
            } else if (voiceMode == DubVoiceMode.EDGE_TTS || voiceMode == DubVoiceMode.GEMINI_AUDIO) {
                TtsEngineAndVoiceSelector(
                    showEngineToggle = false,
                    selectedEngine = if (voiceMode == DubVoiceMode.GEMINI_AUDIO) AiTtsMode.GEMINI_AUDIO else AiTtsMode.EDGE_TTS,
                    onEngineSelected = {},
                    selectedEdgeVoice = selectedEdgeVoice,
                    onEdgeVoiceSelected = { selectedEdgeVoice = it },
                    selectedGeminiVoice = selectedGeminiVoice,
                    onGeminiVoiceSelected = { selectedGeminiVoice = it },
                    selectedMood = selectedGeminiMood,
                    onMoodSelected = { selectedGeminiMood = it },
                    geminiFallbackToEdgeEnabled = settings.geminiTtsFallbackToEdge
                )
            }
            if ((voiceMode == DubVoiceMode.CLONE_ORIGINAL || voiceMode == DubVoiceMode.CLONE_CUSTOM) &&
                !ElevenLabsService.isConfigured(settings)
            ) {
                Text(
                    "کلید ElevenLabs در تنظیمات ثبت نشده؛ دوبله به‌صورت خودکار با گوینده ایرانی (edge-tts) تولید می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("حفظ صدای محیط اصلی (Auto-Ducking ۱۵٪)", style = MaterialTheme.typography.bodyLarge)
                    Text("هنگام صحبت گوینده دوبله، صدای موسیقی/محیط اصلی به ۱۵٪ کاهش می‌یابد.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = keepAmbientBed, onCheckedChange = { keepAmbientBed = it })
            }

            Button(
                enabled = originalAudioWav != null && !isBusy,
                onClick = {
                    val orig = originalAudioWav ?: return@Button
                    scope.launch {
                        isBusy = true
                        progressRatio = 0.2f
                        progressMessage = "در حال استخراج گفتار و ترجمه زمان‌بندی‌شده..."
                        val compact = File(storage.mediaDir("autodub"), "dub16k_${System.currentTimeMillis()}.wav")
                        withContext(Dispatchers.IO) { VideoAnalyzer.downsampleWavTo16k(orig, compact) }
                        val res = workflows.transcribeAndTranslateForDubbing(settings, compact, targetLang)
                        compact.delete()
                        isBusy = false
                        progressMessage = null
                        progressRatio = 0f
                        res.onSuccess { list ->
                            segments = list
                            snackbar.showSnackbar("${list.size} بخش گفتار شناسایی و ترجمه شد ✅")
                        }.onFailure { err ->
                            snackbar.showSnackbar(err.localizedMessage ?: "خطا در استخراج دیالوگ")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Translate, contentDescription = null, tint = Color.Black)
                Spacer(Modifier.width(6.dp))
                Text("مرحله ۱: استخراج گفتار و ترجمه زمان‌بندی‌شده", color = Color.Black)
            }
        }

        if (isBusy && progressMessage != null) {
            ToolSectionCard(accent = MaterialTheme.colorScheme.primary) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(progressMessage!!, style = MaterialTheme.typography.bodyLarge)
                }
                if (progressRatio > 0f) {
                    LinearProgressIndicator(progress = { progressRatio }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Step 2: Editable Timed Segments + Render
        if (segments.isNotEmpty()) {
            ToolSectionCard {
                Text("۲. ویرایش ترجمه بخش‌ها و تولید ویدئوی دوبله‌شده", style = MaterialTheme.typography.titleMedium)
                segments.forEachIndexed { idx, seg ->
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "بخش ${idx + 1} • ${"%.1f".format(seg.startSec)}s تا ${"%.1f".format(seg.endSec)}s",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (seg.originalText.isNotBlank()) {
                            Text("اصلی: ${seg.originalText}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedTextField(
                            value = seg.translatedText,
                            onValueChange = { updated ->
                                segments = segments.toMutableList().also { it[idx] = seg.copy(translatedText = updated) }
                            },
                            label = { Text("متن دوبله (${targetLang.titleFa})") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        val customWav = customSegmentWavs[idx]?.takeIf { it.exists() && it.length() > 44L }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                enabled = !isBusy,
                                onClick = {
                                    pickingSegmentIdx = idx
                                    segmentAudioPicker.launch(arrayOf("audio/*"))
                                }
                            ) {
                                Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (customWav != null) "تغییر فایل صوتی بخش" else "جایگزینی صدا با فایل ضبط‌شده")
                            }
                            if (customWav != null) {
                                TextButton(onClick = { customSegmentWavs = customSegmentWavs - idx }) {
                                    Text("بازگشت به تولید هوشمند")
                                }
                            }
                        }
                    }
                }

                Button(
                    enabled = !isBusy && sourceVideoUri != null && originalAudioWav != null,
                    onClick = {
                        val videoUri = sourceVideoUri ?: return@Button
                        val origWav = originalAudioWav ?: return@Button
                        scope.launch {
                            isBusy = true
                            val workDir = storage.mediaDir("autodub")
                            val synthesizedFiles = mutableListOf<Pair<Float, File>>()
                            var autoRefTemp: File? = null
                            val mixedWav = File(workDir, "dub_mixed_${System.currentTimeMillis()}.wav")
                            try {
                                val refFile: File? = when (voiceMode) {
                                    DubVoiceMode.CLONE_ORIGINAL -> {
                                        progressMessage = "در حال استخراج نمونه صدای گوینده اصلی ویدئو..."
                                        val firstStart = segments.firstOrNull()?.startSec ?: 0f
                                        val sample = File(workDir, "auto_ref_${System.currentTimeMillis()}.wav")
                                        autoRefTemp = sample
                                        val trimRes = withContext(Dispatchers.IO) {
                                            VideoAnalyzer.trimWavFile(origWav, sample, startSec = firstStart, durationSec = 6.5f)
                                        }
                                        if (trimRes.isFailure) throw (trimRes.exceptionOrNull() ?: IllegalStateException("خطا در برش نمونه صدای گوینده"))
                                        sample
                                    }
                                    DubVoiceMode.CLONE_CUSTOM -> customRefWav
                                    DubVoiceMode.EDGE_TTS, DubVoiceMode.GEMINI_AUDIO -> null
                                }

                                if ((voiceMode == DubVoiceMode.CLONE_ORIGINAL || voiceMode == DubVoiceMode.CLONE_CUSTOM) &&
                                    (refFile == null || !refFile.exists())
                                ) {
                                    snackbar.showSnackbar("نمونه صدای مرجع آماده نیست.")
                                    return@launch
                                }

                                var usedEdgeFallbackFromElevenLabs = false
                                var clonedElevenLabsVoiceId: String? = null
                                val chosenEngineMode = if (voiceMode == DubVoiceMode.GEMINI_AUDIO) {
                                    AiTtsMode.GEMINI_AUDIO
                                } else {
                                    AiTtsMode.EDGE_TTS
                                }

                                for ((i, seg) in segments.withIndex()) {
                                    progressRatio = (i + 1).toFloat() / (segments.size + 1).toFloat()
                                    progressMessage = "تولید صدای دوبله بخش ${i + 1} از ${segments.size}..."
                                    val segWav = File(workDir, "dub_seg_${i}_${System.currentTimeMillis()}.wav")
                                    val userCustomWav = customSegmentWavs[i]?.takeIf { it.exists() && it.length() > 44L }
                                    if (userCustomWav != null) {
                                        withContext(Dispatchers.IO) { userCustomWav.copyTo(segWav, overwrite = true) }
                                        synthesizedFiles.add(seg.startSec to segWav)
                                        continue
                                    }
                                    val nextStartBound = segments.getOrNull(i + 1)?.startSec
                                        ?: (videoDurationSec - 0.14f)
                                    val baseSlotSec = (seg.endSec - seg.startSec).coerceAtLeast(0.8f)
                                    val maxWindowSec = (nextStartBound - seg.startSec - 0.05f).coerceAtLeast(baseSlotSec)
                                    val dynamicSpeed = DubTrackAssembler.computeCalibratedSpeechSpeed(
                                        text = seg.translatedText,
                                        targetSlotSec = maxWindowSec,
                                        isEdgeTts = chosenEngineMode == AiTtsMode.EDGE_TTS
                                    )
                                    val segVoiceConfig = VoiceConfig(
                                        edgeVoice = selectedEdgeVoice,
                                        geminiVoice = selectedGeminiVoice,
                                        mood = selectedGeminiMood,
                                        speedMultiplierOverride = dynamicSpeed
                                    )

                                    val synthRes: Result<Float> = if (
                                        voiceMode == DubVoiceMode.EDGE_TTS ||
                                        voiceMode == DubVoiceMode.GEMINI_AUDIO ||
                                        usedEdgeFallbackFromElevenLabs ||
                                        !ElevenLabsService.isConfigured(settings)
                                    ) {
                                        if ((voiceMode == DubVoiceMode.CLONE_ORIGINAL || voiceMode == DubVoiceMode.CLONE_CUSTOM) &&
                                            !ElevenLabsService.isConfigured(settings)
                                        ) {
                                            usedEdgeFallbackFromElevenLabs = true
                                        }
                                        if (i > 0) delay(250L)
                                        geminiTtsService.synthesizeSpeechDetailed(
                                            settings = settings,
                                            text = seg.translatedText,
                                            voiceConfig = segVoiceConfig,
                                            outWavFile = segWav,
                                            preferredModeOverride = if (usedEdgeFallbackFromElevenLabs) AiTtsMode.EDGE_TTS else chosenEngineMode
                                        ).map { outcome ->
                                            outcome.durationSec
                                        }
                                    } else {
                                        if (clonedElevenLabsVoiceId == null) {
                                            progressMessage = "ایجاد کلون صوتی روی ElevenLabs برای بخش‌های دوبله..."
                                            val cloneRes = elevenLabsService.createInstantVoiceClone(
                                                settings = settings,
                                                voiceName = "DadeyarDub_${System.currentTimeMillis()}",
                                                sampleFiles = listOf(refFile!!)
                                            )
                                            if (cloneRes.isSuccess) {
                                                clonedElevenLabsVoiceId = cloneRes.getOrThrow()
                                            } else {
                                                val cloneErr = cloneRes.exceptionOrNull()
                                                if (GeminiTtsService.canUseOnlineTts(settings)) {
                                                    progressMessage = "کلون ElevenLabs در دسترس نبود؛ ادامه دوبله بخش ${i + 1} با گوینده ایرانی..."
                                                    usedEdgeFallbackFromElevenLabs = true
                                                } else {
                                                    snackbar.showSnackbar(cloneErr?.localizedMessage ?: "خطا در کلون صدای ElevenLabs")
                                                    return@launch
                                                }
                                            }
                                        }

                                        if (usedEdgeFallbackFromElevenLabs) {
                                            geminiTtsService.synthesizeSpeechDetailed(
                                                settings = settings,
                                                text = seg.translatedText,
                                                voiceConfig = segVoiceConfig,
                                                outWavFile = segWav,
                                                preferredModeOverride = AiTtsMode.EDGE_TTS
                                            ).map { it.durationSec }
                                        } else {
                                            val elRes = elevenLabsService.synthesizeTextToSpeech(
                                                settings = settings,
                                                voiceId = clonedElevenLabsVoiceId!!,
                                                text = seg.translatedText,
                                                speed = dynamicSpeed,
                                                outWavFile = segWav
                                            )
                                            if (elRes.isFailure && GeminiTtsService.canUseOnlineTts(settings)) {
                                                progressMessage = "ادامه بخش ${i + 1} با گوینده ایرانی آنلاین..."
                                                val fallbackRes = geminiTtsService.synthesizeSpeechDetailed(
                                                    settings = settings,
                                                    text = seg.translatedText,
                                                    voiceConfig = segVoiceConfig,
                                                    outWavFile = segWav,
                                                    preferredModeOverride = AiTtsMode.EDGE_TTS
                                                ).map { it.durationSec }
                                                if (fallbackRes.isSuccess) {
                                                    usedEdgeFallbackFromElevenLabs = true
                                                    fallbackRes
                                                } else {
                                                    elRes
                                                }
                                            } else {
                                                elRes
                                            }
                                        }
                                    }
                                    if (synthRes.isFailure) {
                                        snackbar.showSnackbar(synthRes.exceptionOrNull()?.localizedMessage ?: "خطا در تولید صدای بخش ${i + 1}")
                                        return@launch
                                    }
                                    // Closed-loop timing check for Edge-TTS: if generated audio noticeably overflows
                                    // the video slot, re-synthesize natively at exact calibrated rate (no chipmunk WSOLA).
                                    val measuredSec = synthRes.getOrThrow()
                                    if ((chosenEngineMode == AiTtsMode.EDGE_TTS || usedEdgeFallbackFromElevenLabs) &&
                                        measuredSec > maxWindowSec * 1.18f
                                    ) {
                                        val correctedSpeed = DubTrackAssembler.computeClosedLoopCorrectionSpeed(
                                            currentSpeed = dynamicSpeed,
                                            measuredAudioSec = measuredSec,
                                            targetSlotSec = maxWindowSec
                                        )
                                        if (correctedSpeed > dynamicSpeed + 0.03f) {
                                            progressMessage = "تنظیم دقیق سرعت بخش ${i + 1} برای همگامی کامل با تصویر..."
                                            geminiTtsService.synthesizeSpeechDetailed(
                                                settings = settings,
                                                text = seg.translatedText,
                                                voiceConfig = segVoiceConfig.copy(speedMultiplierOverride = correctedSpeed),
                                                outWavFile = segWav,
                                                preferredModeOverride = AiTtsMode.EDGE_TTS
                                            )
                                        }
                                    }
                                    synthesizedFiles.add(seg.startSec to segWav)
                                }

                                progressMessage = "در حال همگام‌سازی زمانی، میکس صدای دوبله و ترکیب نهایی با تصویر..."
                                withContext(Dispatchers.IO) {
                                    DubTrackAssembler.assembleDubTrackFromFile(
                                        totalDurationSec = videoDurationSec,
                                        segments = synthesizedFiles,
                                        originalWavFile = if (keepAmbientBed) origWav else null,
                                        keepAmbientBed = keepAmbientBed,
                                        outWavFile = mixedWav,
                                        strictFitToTotalDuration = true
                                    )
                                }

                                val outMp4 = File(workDir, "DadeyarDub_${System.currentTimeMillis()}.mp4")
                                val muxRes = VideoAudioMuxer.muxVideoWithDubbedWav(context, videoUri, mixedWav, outMp4)
                                muxRes.onSuccess { file ->
                                    outputMp4File = file
                                    val fbMsg = if (usedEdgeFallbackFromElevenLabs) {
                                        "ویدئوی دوبله‌شده ساخته شد ✅ (کلون ElevenLabs در دسترس نبود؛ با Edge-TTS تولید شد)"
                                    } else {
                                        "ویدئوی دوبله‌شده همگام با زمان تصویر ساخته شد ✅"
                                    }
                                    snackbar.showSnackbar(fbMsg)
                                }.onFailure { err ->
                                    snackbar.showSnackbar(err.localizedMessage ?: "خطا در خروجی گرفتن ویدئو")
                                }
                            } catch (t: Throwable) {
                                if (t is kotlinx.coroutines.CancellationException) throw t
                                snackbar.showSnackbar("خطا در فرآیند دوبله: ${t.localizedMessage ?: t.javaClass.simpleName}")
                            } finally {
                                isBusy = false
                                progressMessage = null
                                progressRatio = 0f
                                autoRefTemp?.delete()
                                mixedWav.delete()
                                synthesizedFiles.forEach { it.second.delete() }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black)
                    Spacer(Modifier.width(6.dp))
                    Text("مرحله ۲: تولید صدای دوبله و ساخت ویدئوی نهایی", color = Color.Black)
                }
            }
        }

        if (outputMp4File != null) {
            ToolSectionCard(accent = Color(0xFF10B981)) {
                Text("ویدئوی دوبله‌شده آماده است ✅", style = MaterialTheme.typography.titleMedium, color = Color(0xFF34D399))
                Button(onClick = {
                    scope.launch {
                        val uri = VideoAudioMuxer.saveVideoToGallery(
                            context,
                            outputMp4File!!,
                            "DadeyarAutoDub_${System.currentTimeMillis()}"
                        )
                        snackbar.showSnackbar(
                            if (uri != null) "در گالری (Movies/DadeyarStudio) ذخیره شد ✅" else "خطا در ذخیره در گالری"
                        )
                    }
                }) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.Black)
                    Spacer(Modifier.width(6.dp))
                    Text("ذخیره ویدئوی دوبله در گالری", color = Color.Black)
                }
            }
        }
    }
}
