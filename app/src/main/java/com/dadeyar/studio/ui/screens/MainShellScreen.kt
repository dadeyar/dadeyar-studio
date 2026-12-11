package com.dadeyar.studio.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dadeyar.studio.R
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.CommercialAdTemplate
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.ProjectType
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.motion.model.AgentOutputKind
import com.dadeyar.studio.motion.model.AgentSceneDraft
import com.dadeyar.studio.motion.model.AgentSession
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.SampleMotionProjects
import com.dadeyar.studio.motion.storage.AgentStorage
import com.dadeyar.studio.motion.storage.CreativeLibraryStorage
import com.dadeyar.studio.motion.storage.MotionStorage
import com.dadeyar.studio.network.AgentOrchestrator
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.security.LicenseStatus
import com.dadeyar.studio.ui.components.StudioTooltip

enum class StudioDestination(val labelFa: String, val icon: ImageVector, val tooltipFa: String) {
    HOME("خانه", Icons.Rounded.Home, "نمای کلی پروژه‌ها، قالب‌های آماده و شروع سریع"),
    AGENT("ایجنت", Icons.Rounded.AutoAwesome, "طراحی هوشمند ویدئو و موشن‌گرافیک با پرامپت + آهنگ‌سازی و ویرایش زنده"),
    STUDIO("استودیو", Icons.Rounded.MovieCreation, "استودیوی یکپارچه ویدئو، تبلیغات و موشن‌گرافیک"),
    TOOLS("ابزارها", Icons.Rounded.Build, "کارگاه مهارت ویدئو، دوبله، کلون صدا، گفتار به متن، کاراکتر و محیط"),
    SETTINGS("تنظیمات", Icons.Rounded.Settings, "کلیدهای API، موتورهای صدای ایرانی و گزارش‌ها"),
    ABOUT("درباره ما", Icons.Rounded.Info, "معرفی راهکار های داده یار و سازنده برنامه")
}

@Composable
fun MainShellScreen(
    storage: StudioStorage,
    deviceId: String,
    licenseStatus: LicenseStatus,
    aiService: AiProviderService,
    elevenLabsService: ElevenLabsService,
    geminiTtsService: GeminiTtsService
) {
    val context = LocalContext.current
    val motionStorage = remember(context) { MotionStorage(context) }
    val agentStorage = remember(context) { AgentStorage(context) }
    val creativeLibrary = remember(context) { CreativeLibraryStorage(context) }
    val agentOrchestrator = remember(aiService, geminiTtsService) { AgentOrchestrator(aiService, geminiTtsService) }

    var destination by remember { mutableStateOf(StudioDestination.HOME) }
    var studioMode by remember { mutableStateOf(StudioMode.COMMERCIAL) }
    var directToolRoute by remember { mutableStateOf<ToolRoute?>(null) }
    var returnDestinationAfterTool by remember { mutableStateOf<StudioDestination?>(null) }

    var settings by remember { mutableStateOf(storage.getSettings()) }
    var projects by remember { mutableStateOf(storage.getProjects()) }
    var motionProjects by remember { mutableStateOf(motionStorage.loadProjects()) }
    var agentSessions by remember {
        val loaded = agentStorage.loadSessions()
        mutableStateOf(
            loaded.ifEmpty {
                val init = AgentSession(title = "پرامپت جدید")
                agentStorage.upsertSession(init)
            }
        )
    }
    var activeAgentSessionId by remember { mutableStateOf(agentSessions.first().id) }
    var characters by remember { mutableStateOf(storage.getCharacters()) }
    var environments by remember { mutableStateOf(storage.getEnvironments()) }
    var products by remember { mutableStateOf(storage.getProducts()) }
    var voiceProfiles by remember { mutableStateOf(storage.getVoiceProfiles()) }

    val commercialProjects = remember(projects) {
        projects.filter { it.projectType == ProjectType.COMMERCIAL_AD }
    }
    var activeCommercialProjectId by remember {
        mutableStateOf(commercialProjects.firstOrNull()?.id)
    }
    var activeMotionProjectId by remember {
        mutableStateOf(motionProjects.first().id)
    }

    LaunchedEffect(destination) {
        characters = storage.getCharacters()
        environments = storage.getEnvironments()
        products = storage.getProducts()
        voiceProfiles = storage.getVoiceProfiles()
        motionProjects = motionStorage.loadProjects()
    }

    val activeCommercialProject = commercialProjects.firstOrNull { it.id == activeCommercialProjectId }
        ?: commercialProjects.firstOrNull()
    val activeMotionProject = motionProjects.firstOrNull { it.id == activeMotionProjectId }
        ?: motionProjects.first()
    val activeAgentSession = agentSessions.firstOrNull { it.id == activeAgentSessionId }
        ?: agentSessions.first()

    val onSendAgentSessionToStudio: (AgentSession) -> Unit = { session ->
        if (session.outputKind == AgentOutputKind.MOTION_GRAPHICS) {
            val converted = agentOrchestrator.toMotionProject(session, session.linkedMotionProjectId)
            motionProjects = motionStorage.upsertProject(converted)
            agentOrchestrator.copySessionAudiosToMotionProject(session, converted.id, agentStorage, motionStorage)
            val savedSession = session.copy(linkedMotionProjectId = converted.id)
            agentSessions = agentStorage.upsertSession(savedSession)
            activeAgentSessionId = savedSession.id
            activeMotionProjectId = converted.id
            studioMode = StudioMode.MOTION
            destination = StudioDestination.STUDIO
        } else {
            val converted = agentOrchestrator.toCommercialDraftProject(session, agentStorage, session.linkedCommercialProjectId)
            projects = storage.upsertProject(converted)
            val savedSession = session.copy(linkedCommercialProjectId = converted.id)
            agentSessions = agentStorage.upsertSession(savedSession)
            activeAgentSessionId = savedSession.id
            activeCommercialProjectId = converted.id
            studioMode = StudioMode.COMMERCIAL
            destination = StudioDestination.STUDIO
        }
    }

    val onReturnToAgentFromStudio: (String) -> Unit = { sessionId ->
        val existing = agentSessions.firstOrNull { it.id == sessionId }
        if (existing != null) {
            val synced = if (studioMode == StudioMode.COMMERCIAL && activeCommercialProject != null) {
                agentOrchestrator.syncBackFromCommercialProject(existing, activeCommercialProject)
            } else {
                agentOrchestrator.copyMotionAudiosToSession(activeMotionProject, existing.id, motionStorage, agentStorage)
                agentOrchestrator.syncBackFromMotionProject(existing, activeMotionProject)
            }
            agentSessions = agentStorage.upsertSession(synced)
            activeAgentSessionId = synced.id
        }
        destination = StudioDestination.AGENT
    }

    val onCreateMotionProjectFromSkill: (com.dadeyar.studio.motion.model.LearnedVideoSkill, Boolean, Boolean) -> Unit = { skill, applyTheme, applyTemplate ->
        val created = com.dadeyar.studio.engine.VideoSkillLearner.createMotionProjectFromSkill(skill, applyTheme, applyTemplate)
        motionProjects = motionStorage.upsertProject(created)
        activeMotionProjectId = created.id
        studioMode = StudioMode.MOTION
        directToolRoute = null
        returnDestinationAfterTool = null
        destination = StudioDestination.STUDIO
    }

    val onSendSkillToAgent: (com.dadeyar.studio.motion.model.LearnedVideoSkill) -> Unit = { skill ->
        val bp = skill.templateBlueprint
        val preScenes = bp.slots.mapIndexed { idx, slot ->
            AgentSceneDraft(
                orderIndex = idx,
                headline = slot.headlineHintFa.ifBlank { slot.roleNameFa },
                subheadline = slot.subheadlineHintFa,
                narrationText = slot.narrationPacingHintFa,
                captions = listOfNotNull(slot.headlineHintFa.takeIf { it.isNotBlank() }),
                template = slot.template,
                durationSec = slot.recommendedDurationSec
            )
        }
        val nextSession = AgentSession(
            title = "ساخت با «${skill.nameFa}»",
            aspectRatio = bp.aspectRatio,
            transitionStyle = bp.transitionStyle,
            useCustomTheme = true,
            customTheme = skill.themeSpec,
            appliedSkillId = skill.id,
            templateBlueprintNameFa = bp.nameFa,
            builtInBgmStyle = bp.preferredBgmStyle,
            customMusicRecipe = skill.musicRecipe,
            voiceMood = bp.preferredMood,
            scenes = preScenes
        )
        agentSessions = agentStorage.upsertSession(nextSession)
        activeAgentSessionId = nextSession.id
        directToolRoute = null
        returnDestinationAfterTool = null
        destination = StudioDestination.AGENT
    }

    val onCreateProject: (String, String, ProjectType, AspectRatio) -> Unit = { name, client, type, ratio ->
        if (type == ProjectType.COMMERCIAL_AD) {
            val created = StudioProject(
                name = name,
                clientName = client,
                projectType = ProjectType.COMMERCIAL_AD,
                aspectRatio = ratio,
                subtitlesEnabled = settings.defaultSubtitlesEnabled,
                transitionStyle = settings.defaultTransitionStyle,
                introEnabled = false,
                ctaEnabled = false,
                ctaKeywordOrPhone = "",
                ctaMessageFa = "",
                outroEnabled = false,
                outroBrandName = "",
                outroBrandHandle = "",
                scenes = emptyList()
            )
            projects = storage.upsertProject(created)
            activeCommercialProjectId = created.id
            studioMode = StudioMode.COMMERCIAL
            destination = StudioDestination.STUDIO
        } else {
            val createdMotion = SampleMotionProjects.createBlankMotionProject(
                title = name,
                ratio = ratio,
                transition = settings.defaultTransitionStyle
            )
            motionProjects = motionStorage.upsertProject(createdMotion)
            activeMotionProjectId = createdMotion.id
            studioMode = StudioMode.MOTION
            destination = StudioDestination.STUDIO
        }
    }

    val onCreateFromTemplate: (CommercialAdTemplate) -> Unit = { tpl ->
        val base = StudioProject(
            name = "تبلیغ ${tpl.titleFa}",
            subtitlesEnabled = settings.defaultSubtitlesEnabled,
            outroBrandName = settings.defaultBrandName,
            outroBrandHandle = settings.defaultBrandHandle
        )
        val created = tpl.applyToProject(base)
        projects = storage.upsertProject(created)
        activeCommercialProjectId = created.id
        studioMode = StudioMode.COMMERCIAL
        destination = StudioDestination.STUDIO
    }

    val onOpenCommercialProject: (StudioProject) -> Unit = { proj ->
        activeCommercialProjectId = proj.id
        studioMode = StudioMode.COMMERCIAL
        destination = StudioDestination.STUDIO
    }

    val onOpenMotionProject: (MotionProject) -> Unit = { proj ->
        activeMotionProjectId = proj.id
        studioMode = StudioMode.MOTION
        destination = StudioDestination.STUDIO
    }

    val onDeleteCommercialProject: (String) -> Unit = { id ->
        projects = storage.deleteProject(id)
        if (activeCommercialProjectId == id) {
            activeCommercialProjectId = projects.firstOrNull { it.projectType == ProjectType.COMMERCIAL_AD }?.id
        }
    }

    val onDeleteMotionProject: (String) -> Unit = { id ->
        motionProjects = motionStorage.deleteProject(id)
        if (activeMotionProjectId == id || motionProjects.none { it.id == activeMotionProjectId }) {
            activeMotionProjectId = motionProjects.first().id
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTabletWide = maxWidth >= 600.dp

        if (isTabletWide) {
            Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.splash_brand_logo),
                                    contentDescription = "استدیو داده یار",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.height(4.dp))
                                Text("داده‌یار", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    ) {
                        StudioDestination.entries.forEach { item ->
                            NavigationRailItem(
                                selected = destination == item,
                                onClick = {
                                    directToolRoute = null
                                    returnDestinationAfterTool = null
                                    destination = item
                                },
                                icon = {
                                    StudioTooltip(item.tooltipFa) {
                                        Icon(item.icon, contentDescription = item.labelFa)
                                    }
                                },
                                label = { Text(item.labelFa) }
                            )
                        }
                    }

                    VerticalDivider(modifier = Modifier.fillMaxHeight(), color = MaterialTheme.colorScheme.outline)

                    DestinationContent(
                        destination = destination,
                        studioMode = studioMode,
                        onChangeStudioMode = { studioMode = it },
                        storage = storage,
                        motionStorage = motionStorage,
                        agentStorage = agentStorage,
                        creativeLibrary = creativeLibrary,
                        settings = settings,
                        deviceId = deviceId,
                        licenseStatus = licenseStatus,
                        allStudioProjects = projects,
                        commercialProjects = commercialProjects,
                        activeCommercialProject = activeCommercialProject,
                        motionProjects = motionProjects,
                        activeMotionProject = activeMotionProject,
                        agentSessions = agentSessions,
                        activeAgentSession = activeAgentSession,
                        onSelectAgentSession = { activeAgentSessionId = it.id },
                        onAgentSessionsChanged = { agentSessions = it },
                        onCreateBlankAgentSession = {
                            val fresh = AgentSession(
                                title = "پروژه ${agentSessions.size + 1}",
                                aspectRatio = settings.defaultAspectRatio,
                                transitionStyle = settings.defaultTransitionStyle,
                                ttsEngine = settings.aiTtsMode,
                                edgeVoice = settings.defaultEdgeVoice,
                                geminiVoice = settings.defaultGeminiVoice,
                                voiceMood = settings.defaultGeminiMood
                            )
                            agentSessions = agentStorage.upsertSession(fresh)
                            activeAgentSessionId = fresh.id
                        },
                        onDeleteAgentSession = { id ->
                            val next = agentStorage.deleteSession(id)
                            val ensured = next.ifEmpty { agentStorage.upsertSession(AgentSession(title = "پرامپت جدید")) }
                            agentSessions = ensured
                            if (activeAgentSessionId == id) activeAgentSessionId = ensured.first().id
                        },
                        onSendAgentSessionToStudio = onSendAgentSessionToStudio,
                        onReturnToAgentFromStudio = onReturnToAgentFromStudio,
                        onCreateMotionProjectFromSkill = onCreateMotionProjectFromSkill,
                        onSendSkillToAgent = onSendSkillToAgent,
                        characters = characters,
                        environments = environments,
                        products = products,
                        voiceProfiles = voiceProfiles,
                        aiService = aiService,
                        elevenLabsService = elevenLabsService,
                        geminiTtsService = geminiTtsService,
                        onCreateProject = onCreateProject,
                        onCreateFromTemplate = onCreateFromTemplate,
                        onOpenCommercialProject = onOpenCommercialProject,
                        onOpenMotionProject = onOpenMotionProject,
                        onDeleteCommercialProject = onDeleteCommercialProject,
                        onDeleteMotionProject = onDeleteMotionProject,
                        onProjectsChanged = { projects = it },
                        onMotionProjectsChanged = { motionProjects = it },
                        onCharactersChanged = { characters = it },
                        onEnvironmentsChanged = { environments = it },
                        onProductsChanged = { products = it },
                        onVoiceProfilesChanged = { voiceProfiles = it },
                        onSaveSettings = { next ->
                            storage.saveSettings(next)
                            settings = next
                        },
                        onNavigate = { nextDest ->
                            directToolRoute = null
                            returnDestinationAfterTool = null
                            destination = nextDest
                        },
                        directToolRoute = directToolRoute,
                        onOpenDirectTool = { route ->
                            returnDestinationAfterTool = destination
                            directToolRoute = route
                            destination = StudioDestination.TOOLS
                        },
                        onBackFromDirectTool = {
                            val backTo = returnDestinationAfterTool
                            directToolRoute = null
                            returnDestinationAfterTool = null
                            if (backTo != null) destination = backTo
                        }
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        StudioDestination.entries.forEach { item ->
                            NavigationBarItem(
                                selected = destination == item,
                                onClick = {
                                    directToolRoute = null
                                    returnDestinationAfterTool = null
                                    destination = item
                                },
                                icon = {
                                    StudioTooltip(item.tooltipFa) {
                                        Icon(item.icon, contentDescription = item.labelFa)
                                    }
                                },
                                label = { Text(item.labelFa, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            ) { padding ->
                Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                    DestinationContent(
                        destination = destination,
                        studioMode = studioMode,
                        onChangeStudioMode = { studioMode = it },
                        storage = storage,
                        motionStorage = motionStorage,
                        agentStorage = agentStorage,
                        creativeLibrary = creativeLibrary,
                        settings = settings,
                        deviceId = deviceId,
                        licenseStatus = licenseStatus,
                        allStudioProjects = projects,
                        commercialProjects = commercialProjects,
                        activeCommercialProject = activeCommercialProject,
                        motionProjects = motionProjects,
                        activeMotionProject = activeMotionProject,
                        agentSessions = agentSessions,
                        activeAgentSession = activeAgentSession,
                        onSelectAgentSession = { activeAgentSessionId = it.id },
                        onAgentSessionsChanged = { agentSessions = it },
                        onCreateBlankAgentSession = {
                            val fresh = AgentSession(
                                title = "پروژه ${agentSessions.size + 1}",
                                aspectRatio = settings.defaultAspectRatio,
                                transitionStyle = settings.defaultTransitionStyle,
                                ttsEngine = settings.aiTtsMode,
                                edgeVoice = settings.defaultEdgeVoice,
                                geminiVoice = settings.defaultGeminiVoice,
                                voiceMood = settings.defaultGeminiMood
                            )
                            agentSessions = agentStorage.upsertSession(fresh)
                            activeAgentSessionId = fresh.id
                        },
                        onDeleteAgentSession = { id ->
                            val next = agentStorage.deleteSession(id)
                            val ensured = next.ifEmpty { agentStorage.upsertSession(AgentSession(title = "پرامپت جدید")) }
                            agentSessions = ensured
                            if (activeAgentSessionId == id) activeAgentSessionId = ensured.first().id
                        },
                        onSendAgentSessionToStudio = onSendAgentSessionToStudio,
                        onReturnToAgentFromStudio = onReturnToAgentFromStudio,
                        onCreateMotionProjectFromSkill = onCreateMotionProjectFromSkill,
                        onSendSkillToAgent = onSendSkillToAgent,
                        characters = characters,
                        environments = environments,
                        products = products,
                        voiceProfiles = voiceProfiles,
                        aiService = aiService,
                        elevenLabsService = elevenLabsService,
                        geminiTtsService = geminiTtsService,
                        onCreateProject = onCreateProject,
                        onCreateFromTemplate = onCreateFromTemplate,
                        onOpenCommercialProject = onOpenCommercialProject,
                        onOpenMotionProject = onOpenMotionProject,
                        onDeleteCommercialProject = onDeleteCommercialProject,
                        onDeleteMotionProject = onDeleteMotionProject,
                        onProjectsChanged = { projects = it },
                        onMotionProjectsChanged = { motionProjects = it },
                        onCharactersChanged = { characters = it },
                        onEnvironmentsChanged = { environments = it },
                        onProductsChanged = { products = it },
                        onVoiceProfilesChanged = { voiceProfiles = it },
                        onSaveSettings = { next ->
                            storage.saveSettings(next)
                            settings = next
                        },
                        onNavigate = { nextDest ->
                            directToolRoute = null
                            returnDestinationAfterTool = null
                            destination = nextDest
                        },
                        directToolRoute = directToolRoute,
                        onOpenDirectTool = { route ->
                            returnDestinationAfterTool = destination
                            directToolRoute = route
                            destination = StudioDestination.TOOLS
                        },
                        onBackFromDirectTool = {
                            val backTo = returnDestinationAfterTool
                            directToolRoute = null
                            returnDestinationAfterTool = null
                            if (backTo != null) destination = backTo
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DestinationContent(
    destination: StudioDestination,
    studioMode: StudioMode,
    onChangeStudioMode: (StudioMode) -> Unit,
    storage: StudioStorage,
    motionStorage: MotionStorage,
    agentStorage: AgentStorage,
    creativeLibrary: CreativeLibraryStorage,
    settings: AppSettings,
    deviceId: String,
    licenseStatus: LicenseStatus,
    allStudioProjects: List<StudioProject>,
    commercialProjects: List<StudioProject>,
    activeCommercialProject: StudioProject?,
    motionProjects: List<MotionProject>,
    activeMotionProject: MotionProject,
    agentSessions: List<AgentSession>,
    activeAgentSession: AgentSession,
    onSelectAgentSession: (AgentSession) -> Unit,
    onAgentSessionsChanged: (List<AgentSession>) -> Unit,
    onCreateBlankAgentSession: () -> Unit,
    onDeleteAgentSession: (String) -> Unit,
    onSendAgentSessionToStudio: (AgentSession) -> Unit,
    onReturnToAgentFromStudio: (String) -> Unit,
    onCreateMotionProjectFromSkill: (com.dadeyar.studio.motion.model.LearnedVideoSkill, Boolean, Boolean) -> Unit,
    onSendSkillToAgent: (com.dadeyar.studio.motion.model.LearnedVideoSkill) -> Unit,
    characters: List<CharacterPreset>,
    environments: List<EnvironmentPreset>,
    products: List<ProductAsset>,
    voiceProfiles: List<SavedVoiceProfile>,
    aiService: AiProviderService,
    elevenLabsService: ElevenLabsService,
    geminiTtsService: GeminiTtsService,
    onCreateProject: (String, String, ProjectType, AspectRatio) -> Unit,
    onCreateFromTemplate: (CommercialAdTemplate) -> Unit,
    onOpenCommercialProject: (StudioProject) -> Unit,
    onOpenMotionProject: (MotionProject) -> Unit,
    onDeleteCommercialProject: (String) -> Unit,
    onDeleteMotionProject: (String) -> Unit,
    onProjectsChanged: (List<StudioProject>) -> Unit,
    onMotionProjectsChanged: (List<MotionProject>) -> Unit,
    onCharactersChanged: (List<CharacterPreset>) -> Unit,
    onEnvironmentsChanged: (List<EnvironmentPreset>) -> Unit,
    onProductsChanged: (List<ProductAsset>) -> Unit,
    onVoiceProfilesChanged: (List<SavedVoiceProfile>) -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onNavigate: (StudioDestination) -> Unit,
    directToolRoute: ToolRoute? = null,
    onOpenDirectTool: (ToolRoute) -> Unit = {},
    onBackFromDirectTool: () -> Unit = {}
) {
    when (destination) {
        StudioDestination.HOME -> HomeScreen(
            settings = settings,
            licenseStatus = licenseStatus,
            commercialProjects = commercialProjects,
            motionProjects = motionProjects,
            onCreateProject = onCreateProject,
            onCreateFromTemplate = onCreateFromTemplate,
            onOpenCommercialProject = onOpenCommercialProject,
            onOpenMotionProject = onOpenMotionProject,
            onDeleteCommercialProject = onDeleteCommercialProject,
            onDeleteMotionProject = onDeleteMotionProject,
            onGoSettings = { onNavigate(StudioDestination.SETTINGS) },
            onGoTools = { onNavigate(StudioDestination.TOOLS) }
        )
        StudioDestination.AGENT -> AgentScreen(
            settings = settings,
            agentStorage = agentStorage,
            creativeLibrary = creativeLibrary,
            motionStorage = motionStorage,
            aiService = aiService,
            geminiTtsService = geminiTtsService,
            sessions = agentSessions,
            activeSession = activeAgentSession,
            onSelectSession = onSelectAgentSession,
            onSessionsChanged = onAgentSessionsChanged,
            onCreateBlankSession = onCreateBlankAgentSession,
            onDeleteSession = onDeleteAgentSession,
            onSendSessionToStudio = onSendAgentSessionToStudio
        )
        StudioDestination.STUDIO -> UnifiedStudioScreen(
            studioMode = studioMode,
            onChangeStudioMode = onChangeStudioMode,
            storage = storage,
            motionStorage = motionStorage,
            settings = settings,
            commercialProjects = commercialProjects,
            activeCommercialProject = activeCommercialProject,
            motionProjects = motionProjects,
            activeMotionProject = activeMotionProject,
            characters = characters,
            environments = environments,
            products = products,
            voiceProfiles = voiceProfiles,
            aiService = aiService,
            elevenLabsService = elevenLabsService,
            geminiTtsService = geminiTtsService,
            onSelectCommercialProject = onOpenCommercialProject,
            onDeleteCommercialProject = onDeleteCommercialProject,
            onCommercialProjectUpdated = { updated -> onProjectsChanged(storage.upsertProject(updated)) },
            onSelectMotionProject = onOpenMotionProject,
            onDeleteMotionProject = onDeleteMotionProject,
            onMotionProjectsChanged = onMotionProjectsChanged,
            onCreateProject = onCreateProject,
            onProductsChanged = onProductsChanged,
            onEnvironmentsChanged = onEnvironmentsChanged,
            onVoiceProfilesChanged = onVoiceProfilesChanged,
            onSettingsAutoUpdated = onSaveSettings,
            onOpenDirectTool = onOpenDirectTool,
            onReturnToAgent = onReturnToAgentFromStudio
        )
        StudioDestination.TOOLS -> ToolsHubScreen(
            storage = storage,
            settings = settings,
            deviceId = deviceId,
            initialRoute = directToolRoute,
            onBackToCaller = onBackFromDirectTool,
            projects = allStudioProjects,
            characters = characters,
            environments = environments,
            products = products,
            voiceProfiles = voiceProfiles,
            aiService = aiService,
            elevenLabsService = elevenLabsService,
            geminiTtsService = geminiTtsService,
            onProjectsChanged = onProjectsChanged,
            onCharactersChanged = onCharactersChanged,
            onEnvironmentsChanged = onEnvironmentsChanged,
            onProductsChanged = onProductsChanged,
            onVoiceProfilesChanged = onVoiceProfilesChanged,
            onCreateMotionProjectFromSkill = onCreateMotionProjectFromSkill,
            onSendSkillToAgent = onSendSkillToAgent
        )
        StudioDestination.SETTINGS -> SettingsScreen(
            settings = settings,
            deviceId = deviceId,
            licenseStatus = licenseStatus,
            aiService = aiService,
            elevenLabsService = elevenLabsService,
            geminiTtsService = geminiTtsService,
            onSaveSettings = onSaveSettings
        )
        StudioDestination.ABOUT -> com.dadeyar.studio.ui.screens.tools.AboutStudioScreen(
            onBack = null
        )
    }
}
