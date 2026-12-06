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
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.network.OmniVoiceSpaceService
import com.dadeyar.studio.network.VoiceStudioService
import com.dadeyar.studio.security.LicenseStatus
import com.dadeyar.studio.ui.screens.commercial.CommercialWizardScreen
import com.dadeyar.studio.ui.screens.motion.MotionStudioScreen

enum class StudioDestination(val labelFa: String, val icon: ImageVector) {
    HOME("خانه", Icons.Rounded.Home),
    COMMERCIAL("تبلیغات", Icons.Rounded.MovieCreation),
    MOTION("موشن‌گرافیک", Icons.Rounded.AutoAwesome),
    TOOLS("ابزارها", Icons.Rounded.Build),
    SETTINGS("تنظیمات", Icons.Rounded.Settings),
    ABOUT("درباره ما", Icons.Rounded.Info)
}

@Composable
fun MainShellScreen(
    storage: StudioStorage,
    deviceId: String,
    licenseStatus: LicenseStatus,
    aiService: AiProviderService,
    voiceStudioService: VoiceStudioService,
    omniVoiceService: OmniVoiceSpaceService,
    geminiTtsService: GeminiTtsService
) {
    var destination by remember { mutableStateOf(StudioDestination.HOME) }
    var directToolRoute by remember { mutableStateOf<ToolRoute?>(null) }
    var returnDestinationAfterTool by remember { mutableStateOf<StudioDestination?>(null) }
    var settings by remember { mutableStateOf(storage.getSettings()) }
    var projects by remember { mutableStateOf(storage.getProjects()) }
    var characters by remember { mutableStateOf(storage.getCharacters()) }
    var environments by remember { mutableStateOf(storage.getEnvironments()) }
    var products by remember { mutableStateOf(storage.getProducts()) }
    var voiceProfiles by remember { mutableStateOf(storage.getVoiceProfiles()) }
    var activeProjectId by remember { mutableStateOf(projects.firstOrNull()?.id) }

    LaunchedEffect(destination) {
        characters = storage.getCharacters()
        environments = storage.getEnvironments()
        products = storage.getProducts()
        voiceProfiles = storage.getVoiceProfiles()
    }

    val activeProject = projects.firstOrNull { it.id == activeProjectId } ?: projects.firstOrNull()

    val onCreateProject: (String, String, ProjectType, AspectRatio) -> Unit = { name, client, type, ratio ->
        val created = StudioProject(
            name = name,
            clientName = client,
            projectType = type,
            aspectRatio = ratio,
            subtitlesEnabled = settings.defaultSubtitlesEnabled,
            transitionStyle = settings.defaultTransitionStyle,
            outroBrandName = settings.defaultBrandName,
            outroBrandHandle = settings.defaultBrandHandle
        )
        projects = storage.upsertProject(created)
        activeProjectId = created.id
        destination = if (type == ProjectType.COMMERCIAL_AD) {
            StudioDestination.COMMERCIAL
        } else {
            StudioDestination.MOTION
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
        activeProjectId = created.id
        destination = StudioDestination.COMMERCIAL
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTabletWide = maxWidth >= 600.dp

        if (isTabletWide) {
            // Xiaomi Pad 7 / Tablet wide layout (NavigationRail)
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
                                    contentDescription = "داده‌یار استادیو",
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
                                onClick = { destination = item },
                                icon = { Icon(item.icon, contentDescription = item.labelFa) },
                                label = { Text(item.labelFa) }
                            )
                        }
                    }

                    VerticalDivider(modifier = Modifier.fillMaxHeight(), color = MaterialTheme.colorScheme.outline)

                    DestinationContent(
                        destination = destination,
                        storage = storage,
                        settings = settings,
                        deviceId = deviceId,
                        licenseStatus = licenseStatus,
                        projects = projects,
                        activeProject = activeProject,
                        characters = characters,
                        environments = environments,
                        products = products,
                        voiceProfiles = voiceProfiles,
                        aiService = aiService,
                        voiceStudioService = voiceStudioService,
                        omniVoiceService = omniVoiceService,
                        geminiTtsService = geminiTtsService,
                        onCreateProject = onCreateProject,
                        onCreateFromTemplate = onCreateFromTemplate,
                        onOpenProject = { proj ->
                            activeProjectId = proj.id
                            destination = if (proj.projectType == ProjectType.COMMERCIAL_AD) {
                                StudioDestination.COMMERCIAL
                            } else {
                                StudioDestination.MOTION
                            }
                        },
                        onDeleteProject = { id -> projects = storage.deleteProject(id) },
                        onProjectsChanged = { projects = it },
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
            // Compact / Phone / Split-Screen layout (Bottom NavigationBar)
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
                                icon = { Icon(item.icon, contentDescription = item.labelFa) },
                                label = { Text(item.labelFa, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            ) { padding ->
                Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                    DestinationContent(
                        destination = destination,
                        storage = storage,
                        settings = settings,
                        deviceId = deviceId,
                        licenseStatus = licenseStatus,
                        projects = projects,
                        activeProject = activeProject,
                        characters = characters,
                        environments = environments,
                        products = products,
                        voiceProfiles = voiceProfiles,
                        aiService = aiService,
                        voiceStudioService = voiceStudioService,
                        omniVoiceService = omniVoiceService,
                        geminiTtsService = geminiTtsService,
                        onCreateProject = onCreateProject,
                        onCreateFromTemplate = onCreateFromTemplate,
                        onOpenProject = { proj ->
                            activeProjectId = proj.id
                            destination = if (proj.projectType == ProjectType.COMMERCIAL_AD) {
                                StudioDestination.COMMERCIAL
                            } else {
                                StudioDestination.MOTION
                            }
                        },
                        onDeleteProject = { id -> projects = storage.deleteProject(id) },
                        onProjectsChanged = { projects = it },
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
    storage: StudioStorage,
    settings: AppSettings,
    deviceId: String,
    licenseStatus: LicenseStatus,
    projects: List<StudioProject>,
    activeProject: StudioProject?,
    characters: List<CharacterPreset>,
    environments: List<EnvironmentPreset>,
    products: List<ProductAsset>,
    voiceProfiles: List<SavedVoiceProfile>,
    aiService: AiProviderService,
    voiceStudioService: VoiceStudioService,
    omniVoiceService: OmniVoiceSpaceService,
    geminiTtsService: GeminiTtsService,
    onCreateProject: (String, String, ProjectType, AspectRatio) -> Unit,
    onCreateFromTemplate: (CommercialAdTemplate) -> Unit,
    onOpenProject: (StudioProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onProjectsChanged: (List<StudioProject>) -> Unit,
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
            projects = projects,
            onCreateProject = onCreateProject,
            onCreateFromTemplate = onCreateFromTemplate,
            onOpenProject = onOpenProject,
            onDeleteProject = onDeleteProject,
            onGoSettings = { onNavigate(StudioDestination.SETTINGS) },
            onGoTools = { onNavigate(StudioDestination.TOOLS) }
        )
        StudioDestination.COMMERCIAL -> CommercialWizardScreen(
            storage = storage,
            settings = settings,
            project = activeProject,
            characters = characters,
            environments = environments,
            products = products,
            voiceProfiles = voiceProfiles,
            aiService = aiService,
            omniVoiceService = omniVoiceService,
            onProjectUpdated = { updated ->
                onProjectsChanged(storage.upsertProject(updated))
            },
            onCreateDefaultProject = {
                onCreateProject("تبلیغ جدید", "", ProjectType.COMMERCIAL_AD, settings.defaultAspectRatio)
            },
            onProductsChanged = onProductsChanged,
            onEnvironmentsChanged = onEnvironmentsChanged,
            onVoiceProfilesChanged = onVoiceProfilesChanged,
            onSettingsAutoUpdated = onSaveSettings,
            onGoTools = { onNavigate(StudioDestination.TOOLS) },
            onOpenDirectTool = onOpenDirectTool
        )
        StudioDestination.MOTION -> MotionStudioScreen(
            settings = settings,
            aiService = aiService,
            voiceStudioService = voiceStudioService,
            omniVoiceService = omniVoiceService,
            geminiTtsService = geminiTtsService,
            voiceProfiles = voiceProfiles
        )
        StudioDestination.TOOLS -> ToolsHubScreen(
            storage = storage,
            settings = settings,
            deviceId = deviceId,
            initialRoute = directToolRoute,
            onBackToCaller = onBackFromDirectTool,
            projects = projects,
            characters = characters,
            environments = environments,
            products = products,
            voiceProfiles = voiceProfiles,
            aiService = aiService,
            voiceStudioService = voiceStudioService,
            omniVoiceService = omniVoiceService,
            geminiTtsService = geminiTtsService,
            onProjectsChanged = onProjectsChanged,
            onCharactersChanged = onCharactersChanged,
            onEnvironmentsChanged = onEnvironmentsChanged,
            onProductsChanged = onProductsChanged,
            onVoiceProfilesChanged = onVoiceProfilesChanged
        )
        StudioDestination.SETTINGS -> SettingsScreen(
            settings = settings,
            deviceId = deviceId,
            licenseStatus = licenseStatus,
            aiService = aiService,
            voiceStudioService = voiceStudioService,
            onSaveSettings = onSaveSettings
        )
        StudioDestination.ABOUT -> com.dadeyar.studio.ui.screens.tools.AboutStudioScreen(
            onBack = null
        )
    }
}
