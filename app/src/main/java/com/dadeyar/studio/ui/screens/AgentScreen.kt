package com.dadeyar.studio.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.BgmSynthesizer
import com.dadeyar.studio.engine.ParametricMusicEngine
import com.dadeyar.studio.engine.PreviewAudioPlayer
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.motion.engine.MotionBgmSynthesizer
import com.dadeyar.studio.motion.model.AgentMusicMode
import com.dadeyar.studio.motion.model.AgentOutputKind
import com.dadeyar.studio.motion.model.AgentSceneDraft
import com.dadeyar.studio.motion.model.AgentSession
import com.dadeyar.studio.motion.model.ColorTheme
import com.dadeyar.studio.motion.model.LearnedVideoSkill
import com.dadeyar.studio.motion.model.MotionBgmStyle
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.motion.storage.AgentStorage
import com.dadeyar.studio.motion.storage.CreativeLibraryStorage
import com.dadeyar.studio.motion.storage.MotionStorage
import com.dadeyar.studio.network.AgentOrchestrator
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.ui.components.AgentLivePreBuildPreviewCard
import com.dadeyar.studio.ui.components.InlineVideoPreviewCard
import com.dadeyar.studio.ui.components.MusicLibraryPickerDialog
import com.dadeyar.studio.ui.components.TtsEngineAndVoiceSelector
import com.dadeyar.studio.ui.screens.motion.MotionTemplatePickerDialog
import com.dadeyar.studio.ui.screens.tools.ToolSectionCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgentScreen(
    settings: AppSettings,
    agentStorage: AgentStorage,
    creativeLibrary: CreativeLibraryStorage,
    motionStorage: MotionStorage,
    aiService: AiProviderService,
    geminiTtsService: GeminiTtsService,
    sessions: List<AgentSession>,
    activeSession: AgentSession,
    onSelectSession: (AgentSession) -> Unit,
    onSessionsChanged: (List<AgentSession>) -> Unit,
    onCreateBlankSession: () -> Unit,
    onDeleteSession: (String) -> Unit,
    onSendSessionToStudio: (AgentSession) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val orchestrator = remember(aiService, geminiTtsService) { AgentOrchestrator(aiService, geminiTtsService) }
    val musicPreviewPlayer = remember { PreviewAudioPlayer() }

    DisposableEffect(Unit) {
        onDispose { musicPreviewPlayer.stop() }
    }

    var skills by remember { mutableStateOf(creativeLibrary.loadSkills()) }
    var customThemes by remember { mutableStateOf(creativeLibrary.loadCustomThemes()) }
    var customMusicLib by remember { mutableStateOf(creativeLibrary.loadCustomMusicLibrary()) }

    var promptDraft by remember(activeSession.id) { mutableStateOf(activeSession.userPrompt) }
    var standardPromptDraft by remember(activeSession.id) { mutableStateOf(activeSession.standardizedPrompt) }
    var shotCountDraft by remember(activeSession.id) { mutableIntStateOf(activeSession.requestedShotCount.coerceIn(2, 12)) }
    var refiningPrompt by remember { mutableStateOf(false) }
    var showStandardEditorDirectly by remember(activeSession.id) { mutableStateOf(activeSession.standardizedPrompt.isNotBlank()) }
    var refineInput by remember(activeSession.id) { mutableStateOf("") }
    var themeComposePrompt by remember(activeSession.id) { mutableStateOf("") }
    var musicComposePrompt by remember(activeSession.id) { mutableStateOf("") }
    var selectedSkillId by remember(activeSession.id) { mutableStateOf(activeSession.appliedSkillId) }

    var designing by remember { mutableStateOf(false) }
    var composingTheme by remember { mutableStateOf(false) }
    var composingMusic by remember { mutableStateOf(false) }
    var syncingVoices by remember { mutableStateOf(false) }
    var renderingVideo by remember { mutableStateOf(false) }
    var renderProgress by remember { mutableFloatStateOf(0f) }
    var renderMessage by remember { mutableStateOf<String?>(null) }
    var playingMusicPreview by remember { mutableStateOf(false) }
    var pickingTemplateForIdx by remember { mutableIntStateOf(-1) }
    var pickingAudioForIdx by remember { mutableIntStateOf(-1) }
    var showAgentMusicDialog by remember { mutableStateOf(false) }

    val showMsg: (String) -> Unit = { msg ->
        scope.launch { snackbar.showSnackbar(msg) }
    }

    val persistSession: (AgentSession) -> Unit = { updated ->
        onSessionsChanged(agentStorage.upsertSession(updated))
    }

    val sceneAudioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val idx = pickingAudioForIdx
        pickingAudioForIdx = -1
        val targetScene = activeSession.scenes.getOrNull(idx)
        if (uri == null || targetScene == null) return@rememberLauncherForActivityResult
        scope.launch {
            val outWav = agentStorage.sessionAudioFile(activeSession.id, targetScene.id)
            AudioDecoder.decodeUriToMono44100Wav(context, uri, outWav).onSuccess { dur ->
                com.dadeyar.studio.engine.WavUtils.clearAudioCacheTag(outWav)
                val list = activeSession.scenes.toMutableList()
                list[idx] = targetScene.copy(
                    audioFileName = outWav.name,
                    useCustomAudio = true,
                    durationSec = (dur + settings.scenePostAudioPadSec).coerceIn(2.5f, 180f)
                )
                persistSession(activeSession.copy(scenes = list))
                showMsg("فایل صوتی سکانس ${idx + 1} از دستگاه جایگزین شد ✅ (${"%.1f".format(dur)}s)")
            }.onFailure { err ->
                showMsg(err.localizedMessage ?: "خطا در خواندن فایل صوتی")
            }
        }
    }

    val selectedSkill: LearnedVideoSkill? = skills.firstOrNull { it.id == selectedSkillId }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header & Session Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("ایجنت هوشمند ساخت ویدئو و موشن‌گرافیک", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "پرامپت کامل خود را بنویسید، با ایجنت به پرامپت استاندارد ویدئو ویراستاری و اصلاح کنید، و پس از تایید نهایی سناریو و عناصر ویدئو را بسازید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = onCreateBlankSession) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("پرامپت جدید")
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sessions, key = { it.id }) { s ->
                    FilterChip(
                        selected = s.id == activeSession.id,
                        onClick = { onSelectSession(s) },
                        label = { Text(s.title.ifBlank { "پروژه جدید" }) },
                        trailingIcon = if (sessions.size > 1) {
                            {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onDeleteSession(s.id) }
                                )
                            }
                        } else null
                    )
                }
            }

            // 1. Complete Prompt Input -> Standard Prompt Refiner -> Editable Confirmation Flow
            ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
                Text("۱) پرامپت کامل کاربر برای ساخت ویدئو", style = MaterialTheme.typography.titleMedium)
                Text(
                    "تمام جزئیات مدنظر خود را (موضوع، محصول، جو ویدئو، موسیقی، زیرنویس، شخصیت و لحن راوی، سکانس‌ها، قالب و تم) تا جای ممکن کامل بنویسید:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = promptDraft,
                    onValueChange = {
                        promptDraft = it
                        persistSession(activeSession.copy(userPrompt = it))
                    },
                    label = { Text("پرامپت کامل شما") },
                    placeholder = { Text("مثلاً: یک ویدئوی معرفی ۵ شاته با تم مدرن تاریک و نور آبی، موسیقی پرانرژی، گوینده خانم با لحن صمیمی تهرانی، زیرنویس دوخطی ریتمیک برای معرفی...") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("نوع خروجی و ابعاد:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AgentOutputKind.entries.forEach { kind ->
                        FilterChip(
                            selected = activeSession.outputKind == kind,
                            onClick = { persistSession(activeSession.copy(outputKind = kind)) },
                            label = { Text(kind.titleFa) }
                        )
                    }
                    AspectRatio.entries.forEach { ratio ->
                        FilterChip(
                            selected = activeSession.aspectRatio == ratio,
                            onClick = { persistSession(activeSession.copy(aspectRatio = ratio)) },
                            label = { Text(ratio.labelFa) }
                        )
                    }
                }

                Text("تعداد سکانس‌ها / شات‌های ویدئو ($shotCountDraft شات):", style = MaterialTheme.typography.labelLarge)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = shotCountDraft > 2,
                        onClick = {
                            val next = (shotCountDraft - 1).coerceIn(2, 12)
                            shotCountDraft = next
                            persistSession(activeSession.copy(requestedShotCount = next))
                        }
                    ) { Text("−") }
                    Text("$shotCountDraft سکانس", style = MaterialTheme.typography.titleSmall)
                    OutlinedButton(
                        enabled = shotCountDraft < 12,
                        onClick = {
                            val next = (shotCountDraft + 1).coerceIn(2, 12)
                            shotCountDraft = next
                            persistSession(activeSession.copy(requestedShotCount = next))
                        }
                    ) { Text("+") }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 4, 5, 6, 8, 10).forEach { cnt ->
                        FilterChip(
                            selected = shotCountDraft == cnt,
                            onClick = {
                                shotCountDraft = cnt
                                persistSession(activeSession.copy(requestedShotCount = cnt))
                            },
                            label = { Text("$cnt شات") }
                        )
                    }
                }

                if (skills.isNotEmpty()) {
                    Text("الهام از مهارت (Skill) کارگاه ویدئو (اختیاری):", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedSkillId == null,
                                onClick = { selectedSkillId = null },
                                label = { Text("طراحی آزاد ایجنت") }
                            )
                        }
                        items(skills, key = { it.id }) { sk ->
                            FilterChip(
                                selected = selectedSkillId == sk.id,
                                onClick = {
                                    selectedSkillId = sk.id
                                    persistSession(
                                        activeSession.copy(
                                            appliedSkillId = sk.id,
                                            useCustomTheme = true,
                                            customTheme = sk.themeSpec,
                                            aspectRatio = sk.templateBlueprint.aspectRatio,
                                            transitionStyle = sk.templateBlueprint.transitionStyle,
                                            templateBlueprintNameFa = sk.templateBlueprint.nameFa,
                                            customMusicRecipe = sk.musicRecipe ?: activeSession.customMusicRecipe
                                        )
                                    )
                                },
                                label = { Text("مهارت: ${sk.nameFa}") }
                            )
                        }
                    }
                    val previewSkillVid = selectedSkill?.sourceVideoLocalPath
                        ?.takeIf { it.isNotBlank() }
                        ?.let(::File)
                        ?.takeIf { it.exists() && it.length() > 0L }
                    if (selectedSkill != null && previewSkillVid != null) {
                        var showSkillVideoPreview by remember(selectedSkill.id) { mutableStateOf(false) }
                        OutlinedButton(onClick = { showSkillVideoPreview = !showSkillVideoPreview }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (showSkillVideoPreview) "بستن پیش‌نمایش ویدئوی مهارت" else "پیش‌نمایش ویدئوی مهارت «${selectedSkill.nameFa}»")
                        }
                        if (showSkillVideoPreview) {
                            InlineVideoPreviewCard(
                                videoPath = previewSkillVid.absolutePath,
                                titleFa = "ویدئوی اصلی مهارت: ${selectedSkill.sourceVideoName.ifBlank { selectedSkill.nameFa }}"
                            )
                        }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        enabled = !refiningPrompt && !designing && promptDraft.isNotBlank(),
                        onClick = {
                            scope.launch {
                                refiningPrompt = true
                                val res = orchestrator.enhanceToStandardVideoPrompt(
                                    rawPrompt = promptDraft,
                                    outputKind = activeSession.outputKind,
                                    aspectRatio = activeSession.aspectRatio,
                                    requestedShotCount = shotCountDraft,
                                    settings = settings,
                                    appliedSkill = selectedSkill
                                )
                                refiningPrompt = false
                                res.onSuccess { refined ->
                                    standardPromptDraft = refined
                                    showStandardEditorDirectly = true
                                    persistSession(
                                        activeSession.copy(
                                            userPrompt = promptDraft,
                                            standardizedPrompt = refined,
                                            requestedShotCount = shotCountDraft
                                        )
                                    )
                                    showMsg("پرامپت به فرمت استاندارد ویدئو ویراستاری شد؛ می‌توانید قبل از تایید نهایی آن را ویرایش کنید ✅")
                                }.onFailure { err ->
                                    showMsg(err.localizedMessage ?: "خطا در ویراستاری پرامپت")
                                }
                            }
                        }
                    ) {
                        if (refiningPrompt) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                            Spacer(Modifier.width(8.dp))
                            Text("در حال ویراستاری و استانداردسازی پرامپت...", color = Color.Black)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black)
                            Spacer(Modifier.width(6.dp))
                            Text("ویراستاری و بهبود به پرامپت استاندارد ویدئو ✨", color = Color.Black)
                        }
                    }

                    if (!showStandardEditorDirectly) {
                        OutlinedButton(onClick = { showStandardEditorDirectly = true }) {
                            Text("نمایش کادر ویرایش پرامپت استاندارد")
                        }
                    }
                }

                if (showStandardEditorDirectly || standardPromptDraft.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Text(
                        "۲) پرامپت استاندارد تولیدشده (قابل ویرایش پیش از تایید نهایی)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "موضوع، موسیقی، زیرنویس، شخصیت و لحن راوی، سکانس‌ها، جو ویدئو، قالب و تم را در کادر زیر بررسی و دلخواه‌تان اصلاح کنید و سپس تایید نهایی را بزنید:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = standardPromptDraft,
                        onValueChange = {
                            standardPromptDraft = it
                            persistSession(activeSession.copy(standardizedPrompt = it))
                        },
                        label = { Text("پرامپت استاندارد و ساختاریافته ویدئو") },
                        minLines = 8,
                        maxLines = 18,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = !designing && !refiningPrompt && (standardPromptDraft.isNotBlank() || promptDraft.isNotBlank()),
                        onClick = {
                            scope.launch {
                                designing = true
                                val res = orchestrator.designSessionFromPrompt(
                                    userPrompt = promptDraft,
                                    outputKind = activeSession.outputKind,
                                    aspectRatio = activeSession.aspectRatio,
                                    settings = settings,
                                    library = creativeLibrary,
                                    appliedSkill = selectedSkill,
                                    existingSession = activeSession,
                                    standardizedPrompt = standardPromptDraft,
                                    requestedShotCount = shotCountDraft
                                )
                                designing = false
                                res.onSuccess { designed ->
                                    customThemes = creativeLibrary.loadCustomThemes()
                                    customMusicLib = creativeLibrary.loadCustomMusicLibrary()
                                    persistSession(designed)
                                    showMsg("پرامپت تایید شد ✅ سناریوی ${designed.scenes.size} سکانسه، تم، قالب و موسیقی ساخته شد.")
                                }.onFailure { err ->
                                    showMsg(err.localizedMessage ?: "خطا در ساخت سناریو توسط ایجنت")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (designing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                            Spacer(Modifier.width(8.dp))
                            Text("ایجنت در حال تولید سناریو، تم، قالب و موسیقی از پرامپت تاییدشده...", color = Color.Black)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (activeSession.scenes.isEmpty()) "تایید نهایی پرامپت و ساخت سناریو و عناصر ویدئو ✅"
                                else "تایید نهایی پرامپت و بازسازی کامل سناریو ✅",
                                color = Color.Black
                            )
                        }
                    }
                }
            }

            if (activeSession.scenes.isNotEmpty()) {
                // 2. Scenario & Per-Scene Live Editor (including Duration + Template)
                ToolSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("۲) سناریوی پیشنهادی و ویرایش سکانس‌ها (${activeSession.scenes.size})", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = {
                                val nextScene = AgentSceneDraft(
                                    orderIndex = activeSession.scenes.size,
                                    headline = "سکانس جدید",
                                    narrationText = "",
                                    template = SceneTemplate.FEATURE_GRID,
                                    durationSec = 5.0f
                                )
                                persistSession(activeSession.copy(scenes = activeSession.scenes + nextScene))
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("سکانس")
                            }
                            OutlinedButton(onClick = {
                                val saved = orchestrator.saveSessionBlueprintAsSkill(activeSession, creativeLibrary)
                                skills = creativeLibrary.loadSkills()
                                selectedSkillId = saved.id
                                showMsg("چیدمان و تم فعلی به‌عنوان مهارت «${saved.nameFa}» ذخیره شد ✅")
                            }) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ذخیره قالب")
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = refineInput,
                            onValueChange = { refineInput = it },
                            label = { Text("اصلاح سناریو با دستور به ایجنت (اختیاری)") },
                            placeholder = { Text("مثلاً: لحن رو صمیمی‌تر کن و سکانس آخر رو کوتاه‌تر بنویس") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            enabled = !designing && refineInput.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    designing = true
                                    val res = orchestrator.designSessionFromPrompt(
                                        userPrompt = promptDraft.ifBlank { activeSession.userPrompt },
                                        outputKind = activeSession.outputKind,
                                        aspectRatio = activeSession.aspectRatio,
                                        settings = settings,
                                        library = creativeLibrary,
                                        appliedSkill = selectedSkill,
                                        existingSession = activeSession,
                                        refinementFeedback = refineInput
                                    )
                                    designing = false
                                    res.onSuccess { updated ->
                                        persistSession(updated)
                                        showMsg("سناریو با دستور جدید بازنویسی شد ✅")
                                    }
                                }
                            }
                        ) { Text("اعمال") }
                    }

                    OutlinedTextField(
                        value = activeSession.title,
                        onValueChange = { persistSession(activeSession.copy(title = it)) },
                        label = { Text("عنوان پروژه") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    activeSession.scenes.forEachIndexed { idx, sc ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "سکانس ${idx + 1} • ${sc.template.titleFa} (${"%.1f".format(sc.durationSec)}s)",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OutlinedButton(onClick = { pickingTemplateForIdx = idx }) {
                                            Icon(Icons.Rounded.ViewCarousel, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("قالب")
                                        }
                                        if (activeSession.scenes.size > 1) {
                                            IconButton(onClick = {
                                                val next = activeSession.scenes.toMutableList().apply { removeAt(idx) }
                                                    .mapIndexed { i, item -> item.copy(orderIndex = i) }
                                                persistSession(activeSession.copy(scenes = next))
                                            }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = sc.headline,
                                    onValueChange = { v ->
                                        val list = activeSession.scenes.toMutableList().apply { this[idx] = sc.copy(headline = v) }
                                        persistSession(activeSession.copy(scenes = list))
                                    },
                                    label = { Text("تیتر روی تصویر") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = sc.narrationText,
                                    onValueChange = { v ->
                                        val list = activeSession.scenes.toMutableList().apply { this[idx] = sc.copy(narrationText = v) }
                                        persistSession(activeSession.copy(scenes = list))
                                    },
                                    label = { Text("متن گفتار (نریشن فارسی)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("مدت سکانس: ${"%.1f".format(sc.durationSec)} ثانیه")
                                Slider(
                                    value = sc.durationSec.coerceIn(2.5f, 30f),
                                    onValueChange = { d ->
                                        val list = activeSession.scenes.toMutableList().apply { this[idx] = sc.copy(durationSec = d) }
                                        persistSession(activeSession.copy(scenes = list))
                                    },
                                    valueRange = 2.5f..30f
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        enabled = !renderingVideo && !designing,
                                        onClick = {
                                            pickingAudioForIdx = idx
                                            sceneAudioPicker.launch(arrayOf("audio/*"))
                                        }
                                    ) {
                                        Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (sc.useCustomAudio) "تغییر فایل صوتی سکانس ✅" else "جایگزینی صدا با فایل ضبط‌شده از دستگاه")
                                    }
                                    if (sc.useCustomAudio) {
                                        TextButton(onClick = {
                                            val list = activeSession.scenes.toMutableList().apply {
                                                this[idx] = sc.copy(useCustomAudio = false)
                                            }
                                            persistSession(activeSession.copy(scenes = list))
                                        }) {
                                            Text("بازگشت به TTS")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Creative Controls (Theme create/select, Music compose/select, Voice Gender/Mood, Subtitles, Dimensions, Brand/CTA)
                ToolSectionCard {
                    Text("۳) تنظیمات کامل تولید (قابل تغییر حتی بعد از ساخت ویدئو)", style = MaterialTheme.typography.titleMedium)

                    // A) Theme Create & Library Selection
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("تم و رنگ‌بندی (ساخت تم جدید یا انتخاب از کتابخانه):", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = themeComposePrompt,
                            onValueChange = { themeComposePrompt = it },
                            label = { Text("ساخت تم جدید با پرامپت (مثلاً: مینیمال سفید طلایی)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            enabled = !composingTheme,
                            onClick = {
                                scope.launch {
                                    composingTheme = true
                                    val newTheme = orchestrator.composeCustomThemeWithAi(themeComposePrompt, settings, creativeLibrary)
                                    composingTheme = false
                                    customThemes = creativeLibrary.loadCustomThemes()
                                    persistSession(activeSession.copy(useCustomTheme = true, customTheme = newTheme))
                                    showMsg("تم جدید «${newTheme.titleFa}» ساخته و اعمال شد ✅")
                                }
                            }
                        ) { Text(if (composingTheme) "..." else "ساخت تم") }
                    }
                    var agentThemeSearch by remember { mutableStateOf("") }
                    val themeQuery = agentThemeSearch.trim().lowercase()
                    val filteredCustomThemes = remember(customThemes, themeQuery) {
                        if (themeQuery.isBlank()) customThemes
                        else customThemes.filter { it.titleFa.lowercase().contains(themeQuery) || it.styleBadgeFa.lowercase().contains(themeQuery) }
                    }
                    val filteredBuiltInThemes = remember(themeQuery) {
                        if (themeQuery.isBlank()) ColorTheme.entries
                        else ColorTheme.entries.filter {
                            it.titleFa.lowercase().contains(themeQuery) ||
                                it.styleBadgeFa.lowercase().contains(themeQuery) ||
                                it.name.lowercase().contains(themeQuery)
                        }
                    }
                    OutlinedTextField(
                        value = agentThemeSearch,
                        onValueChange = { agentThemeSearch = it },
                        placeholder = { Text("جستجوی زنده بین ${ColorTheme.entries.size} تم رنگی و تم‌های سفارشی...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredCustomThemes, key = { it.id }) { ct ->
                            val sel = activeSession.useCustomTheme && activeSession.customTheme?.id == ct.id
                            FilterChip(
                                selected = sel,
                                onClick = { persistSession(activeSession.copy(useCustomTheme = true, customTheme = ct)) },
                                leadingIcon = {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color(ct.accentPrimary)))
                                },
                                label = { Text("✨ ${ct.titleFa}") }
                            )
                        }
                        items(filteredBuiltInThemes, key = { it.name }) { preset ->
                            val sel = !activeSession.useCustomTheme && activeSession.builtInTheme == preset
                            FilterChip(
                                selected = sel,
                                onClick = { persistSession(activeSession.copy(useCustomTheme = false, builtInTheme = preset)) },
                                leadingIcon = {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color(preset.accentPrimary)))
                                },
                                label = { Text(preset.titleFa) }
                            )
                        }
                    }

                    // Transition Style
                    Text("ترنزیشن بین سکانس‌ها:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SceneTransitionStyle.entries, key = { it.name }) { tr ->
                            FilterChip(
                                selected = activeSession.transitionStyle == tr,
                                onClick = { persistSession(activeSession.copy(transitionStyle = tr)) },
                                label = { Text(tr.titleFa) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    // B) Music Compose & Library Selection
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFFF472B6), modifier = Modifier.size(18.dp))
                        Text("آهنگ‌سازی اختصاصی و کتابخانه موسیقی:", style = MaterialTheme.typography.labelLarge)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AgentMusicMode.entries.forEach { m ->
                            FilterChip(
                                selected = activeSession.musicMode == m,
                                onClick = { persistSession(activeSession.copy(musicMode = m)) },
                                label = { Text(m.titleFa) }
                            )
                        }
                    }
                    if (activeSession.musicMode == AgentMusicMode.CUSTOM_COMPOSED) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = musicComposePrompt,
                                onValueChange = { musicComposePrompt = it },
                                label = { Text("ساخت آهنگ جدید (مثلاً: پرانرژی تکنو / سنتی گرم)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                enabled = !composingMusic,
                                onClick = {
                                    scope.launch {
                                        composingMusic = true
                                        val track = orchestrator.composeNewMusicTrack(musicComposePrompt, settings, creativeLibrary)
                                        composingMusic = false
                                        customMusicLib = creativeLibrary.loadCustomMusicLibrary()
                                        persistSession(activeSession.copy(musicMode = AgentMusicMode.CUSTOM_COMPOSED, customMusicRecipe = track))
                                        showMsg("آهنگ جدید «${track.titleFa}» ساخته و به کتابخانه اضافه شد ✅")
                                    }
                                }
                            ) { Text(if (composingMusic) "..." else "ساخت آهنگ") }
                        }
                        if (customMusicLib.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(customMusicLib, key = { it.id }) { track ->
                                    FilterChip(
                                        selected = activeSession.customMusicRecipe?.id == track.id,
                                        onClick = { persistSession(activeSession.copy(musicMode = AgentMusicMode.CUSTOM_COMPOSED, customMusicRecipe = track)) },
                                        label = { Text("🎵 ${track.titleFa} (${track.bpm.toInt()} BPM)") }
                                    )
                                }
                            }
                        }
                    } else if (activeSession.musicMode == AgentMusicMode.LIBRARY_PRESET) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MotionBgmStyle.entries.filter { it != MotionBgmStyle.NONE }.forEach { preset ->
                                FilterChip(
                                    selected = activeSession.customMusicRecipe == null && activeSession.builtInBgmStyle == preset,
                                    onClick = { persistSession(activeSession.copy(builtInBgmStyle = preset, customMusicRecipe = null)) },
                                    label = { Text(preset.titleFa) }
                                )
                            }
                        }
                        if (customMusicLib.isNotEmpty()) {
                            Text("کتابخانه جامع (${customMusicLib.size} آهنگ متنوع):", style = MaterialTheme.typography.labelMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(customMusicLib, key = { "lib_${it.id}" }) { track ->
                                    FilterChip(
                                        selected = activeSession.customMusicRecipe?.id == track.id,
                                        onClick = {
                                            persistSession(activeSession.copy(musicMode = AgentMusicMode.CUSTOM_COMPOSED, customMusicRecipe = track))
                                        },
                                        label = { Text("🎵 ${track.titleFa} (${track.bpm.toInt()} BPM)") }
                                    )
                                }
                            }
                        }
                    }
                    OutlinedButton(onClick = { showAgentMusicDialog = true }) {
                        Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("جستجو و انتخاب از کتابخانه ${customMusicLib.size}+ موسیقی")
                    }
                    if (activeSession.musicMode != AgentMusicMode.NONE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = {
                                if (playingMusicPreview) {
                                    musicPreviewPlayer.stop()
                                    playingMusicPreview = false
                                } else {
                                    playingMusicPreview = true
                                    scope.launch {
                                        val prevWav = File(context.cacheDir, "agent_bgm_preview.wav")
                                        withContext(Dispatchers.IO) {
                                            val recipe = activeSession.customMusicRecipe
                                            if (activeSession.musicMode == AgentMusicMode.CUSTOM_COMPOSED && recipe != null) {
                                                ParametricMusicEngine.renderRecipeToWavFile(recipe, prevWav, 6f, stereo = true)
                                            } else {
                                                val pcm = MotionBgmSynthesizer.generateStereo44100(activeSession.builtInBgmStyle, 6f)
                                                com.dadeyar.studio.engine.WavUtils.writeWav(prevWav, pcm, 44100, 2)
                                            }
                                        }
                                        musicPreviewPlayer.play(prevWav) { playingMusicPreview = false }
                                    }
                                }
                            }) {
                                Icon(if (playingMusicPreview) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (playingMusicPreview) "توقف آهنگ" else "پیش‌شنوایی آهنگ")
                            }
                            Text("صدا: ${(activeSession.bgmVolume * 100).toInt()}٪", style = MaterialTheme.typography.bodySmall)
                            Slider(
                                value = activeSession.bgmVolume,
                                onValueChange = { persistSession(activeSession.copy(bgmVolume = it)) },
                                valueRange = 0.05f..0.5f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    // C) Voice Engine, Gender Filter & Mood
                    TtsEngineAndVoiceSelector(
                        showEngineToggle = true,
                        selectedEngine = activeSession.ttsEngine,
                        onEngineSelected = { persistSession(activeSession.copy(ttsEngine = it)) },
                        selectedEdgeVoice = activeSession.edgeVoice,
                        onEdgeVoiceSelected = { persistSession(activeSession.copy(edgeVoice = it)) },
                        selectedGeminiVoice = activeSession.geminiVoice,
                        onGeminiVoiceSelected = { persistSession(activeSession.copy(geminiVoice = it)) },
                        selectedMood = activeSession.voiceMood,
                        onMoodSelected = { persistSession(activeSession.copy(voiceMood = it)) },
                        geminiFallbackToEdgeEnabled = settings.geminiTtsFallbackToEdge
                    )

                    OutlinedButton(
                        enabled = !syncingVoices && !renderingVideo,
                        onClick = {
                            scope.launch {
                                syncingVoices = true
                                val res = orchestrator.synthesizeAllScenesAndSyncDurations(activeSession, settings, agentStorage) { m ->
                                    renderMessage = m
                                }
                                syncingVoices = false
                                renderMessage = null
                                res.onSuccess { synced ->
                                    persistSession(synced)
                                    showMsg("صدای سکانس‌ها تولید و زمان‌بندی‌ها دقیقاً همسان شد ✅")
                                }.onFailure { err ->
                                    showMsg(err.localizedMessage ?: "خطا در تولید صدا")
                                }
                            }
                        }
                    ) {
                        if (syncingVoices) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        } else {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text("تولید صوت سکانس‌ها و تطبیق خودکار زمان")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    // D) Subtitles, Optional Brand Outro & Comment CTA
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("نمایش زیرنویس فارسی روی ویدئو")
                        Switch(
                            checked = activeSession.subtitlesEnabled,
                            onCheckedChange = { persistSession(activeSession.copy(subtitlesEnabled = it)) }
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("درج سکانس فراخوان کامنت (اختیاری)")
                        Switch(
                            checked = activeSession.commentCta.enabled,
                            onCheckedChange = {
                                persistSession(activeSession.copy(commentCta = activeSession.commentCta.copy(enabled = it)))
                            }
                        )
                    }
                    if (activeSession.commentCta.enabled) {
                        OutlinedTextField(
                            value = activeSession.commentCta.keyword,
                            onValueChange = { kw -> persistSession(activeSession.copy(commentCta = activeSession.commentCta.copy(keyword = kw))) },
                            label = { Text("کلمه کلیدی کامنت") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("درج امضای پایانی برند (اختیاری)")
                        Switch(
                            checked = activeSession.brandOutro.enabled,
                            onCheckedChange = { on ->
                                val b = activeSession.brandOutro
                                persistSession(
                                    activeSession.copy(
                                        brandOutro = b.copy(
                                            enabled = on,
                                            brandTitle = if (on && b.brandTitle.isBlank()) settings.defaultBrandName else b.brandTitle,
                                            pageHandle = if (on && b.pageHandle.isBlank()) settings.defaultBrandHandle else b.pageHandle
                                        )
                                    )
                                )
                            }
                        )
                    }
                }

                // 4. Final Build, Re-Render After Edits, & Bidirectional Studio Handoff
                ToolSectionCard(accent = Color(0xFF10B981).copy(alpha = 0.35f)) {
                    Text("۴) پیش‌نمایش زنده، ساخت ویدئو در ایجنت یا ادامه در استودیوی پروژه", style = MaterialTheme.typography.titleMedium)
                    AgentLivePreBuildPreviewCard(
                        session = activeSession,
                        settings = settings,
                        orchestrator = orchestrator,
                        agentStorage = agentStorage,
                        motionStorage = motionStorage,
                        onSessionUpdated = persistSession,
                        onShowMessage = showMsg
                    )
                    if (renderingVideo) {
                        LinearProgressIndicator(progress = { renderProgress }, modifier = Modifier.fillMaxWidth())
                        Text(renderMessage ?: "در حال ساخت خروجی...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Button(
                        enabled = !renderingVideo && !designing,
                        onClick = {
                            scope.launch {
                                renderingVideo = true
                                renderProgress = 0.05f
                                renderMessage = "شروع ساخت ویدئو..."
                                val res = orchestrator.renderAgentVideo(
                                    context = context,
                                    session = activeSession,
                                    settings = settings,
                                    agentStorage = agentStorage,
                                    motionStorage = motionStorage,
                                    onProgress = { p, m ->
                                        renderProgress = p
                                        renderMessage = m
                                    }
                                )
                                renderingVideo = false
                                res.onSuccess { finished ->
                                    persistSession(finished)
                                    showMsg("ویدئو با موفقیت توسط ایجنت ساخته شد و در گالری ذخیره گردید ✅")
                                }.onFailure { err ->
                                    showMsg(err.localizedMessage ?: "خطا در رندر ویدئو")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = Color.Black)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (activeSession.exportedMp4Path.isBlank()) "ساخت ویدئوی نهایی توسط ایجنت (${activeSession.aspectRatio.width}×${activeSession.aspectRatio.height})"
                            else "بازتولید ویدئو با تغییرات جدید (${activeSession.aspectRatio.width}×${activeSession.aspectRatio.height})",
                            color = Color.Black
                        )
                    }

                    OutlinedButton(
                        enabled = !renderingVideo,
                        onClick = { onSendSessionToStudio(activeSession) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("بردن سناریو به استودیوی پروژه (تایم‌لاین کامل + قابلیت بازگشت به ایجنت)")
                    }

                    val mp4File = activeSession.exportedMp4Path.takeIf { it.isNotBlank() }?.let(::File)
                    if (mp4File != null && mp4File.exists()) {
                        InlineVideoPreviewCard(
                            videoPath = mp4File.absolutePath,
                            titleFa = "پیش‌نمایش خروجی ساخته‌شده توسط ایجنت",
                            onRegenerate = {
                                scope.launch {
                                    renderingVideo = true
                                    val res = orchestrator.renderAgentVideo(context, activeSession, settings, agentStorage, motionStorage) { p, m ->
                                        renderProgress = p; renderMessage = m
                                    }
                                    renderingVideo = false
                                    res.onSuccess { persistSession(it) }
                                }
                            }
                        )
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", mp4File)
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری خروجی ایجنت"))
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("اشتراک‌گذاری ویدئو")
                        }
                    }
                }
            }
        }
    }

    if (showAgentMusicDialog) {
        MusicLibraryPickerDialog(
            quickOptions = MotionBgmStyle.entries.toList(),
            selectedQuickOption = activeSession.builtInBgmStyle,
            selectedCustomRecipeId = activeSession.customMusicRecipe?.id,
            optionLabel = { it.titleFa },
            isMuteOption = { it == MotionBgmStyle.NONE },
            synthesizeQuickPreview = { bgm ->
                val out = File(context.cacheDir, "agent_quick_${bgm.name}.wav")
                val pcm = BgmSynthesizer.generateMono44100(
                    style = when (bgm) {
                        MotionBgmStyle.UPBEAT_REELS -> com.dadeyar.studio.data.BgmStyle.UPBEAT_COMMERCIAL
                        MotionBgmStyle.MODERN_TECH -> com.dadeyar.studio.data.BgmStyle.MODERN_TECH
                        MotionBgmStyle.CALM_EDU -> com.dadeyar.studio.data.BgmStyle.LOFI_CHILL
                        MotionBgmStyle.NONE -> com.dadeyar.studio.data.BgmStyle.NONE
                    },
                    durationSec = 4.5f
                )
                WavUtils.writeWav(out, WavUtils.normalizeAndSoftLimit(pcm), 44100, 1)
                out
            },
            onSelectQuickOption = { bgm ->
                persistSession(
                    activeSession.copy(
                        musicMode = if (bgm == MotionBgmStyle.NONE) AgentMusicMode.NONE else AgentMusicMode.LIBRARY_PRESET,
                        builtInBgmStyle = bgm,
                        customMusicRecipe = null
                    )
                )
            },
            onSelectCustomRecipe = { track ->
                persistSession(
                    activeSession.copy(
                        musicMode = AgentMusicMode.CUSTOM_COMPOSED,
                        customMusicRecipe = track
                    )
                )
            },
            onDismiss = { showAgentMusicDialog = false }
        )
    }

    if (pickingTemplateForIdx in activeSession.scenes.indices) {
        val targetScene = activeSession.scenes[pickingTemplateForIdx]
        MotionTemplatePickerDialog(
            currentTemplate = targetScene.template,
            theme = activeSession.builtInTheme,
            onDismiss = { pickingTemplateForIdx = -1 },
            onSelect = { chosenTpl, _ ->
                val list = activeSession.scenes.toMutableList()
                list[pickingTemplateForIdx] = targetScene.copy(template = chosenTpl)
                persistSession(activeSession.copy(scenes = list))
                pickingTemplateForIdx = -1
            }
        )
    }
}
