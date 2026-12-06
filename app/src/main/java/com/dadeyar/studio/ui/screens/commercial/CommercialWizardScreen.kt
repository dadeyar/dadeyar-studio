package com.dadeyar.studio.ui.screens.commercial

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.engine.LipSyncVoiceReplacer
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.CommercialScenarioEngine
import com.dadeyar.studio.network.OmniVoiceSpaceService
import com.dadeyar.studio.network.StudioAiWorkflows
import kotlinx.coroutines.launch

@Composable
fun CommercialWizardScreen(
    storage: StudioStorage,
    settings: AppSettings,
    project: StudioProject?,
    characters: List<CharacterPreset>,
    environments: List<EnvironmentPreset>,
    products: List<ProductAsset>,
    voiceProfiles: List<SavedVoiceProfile>,
    aiService: AiProviderService,
    omniVoiceService: OmniVoiceSpaceService,
    onProjectUpdated: (StudioProject) -> Unit,
    onCreateDefaultProject: () -> Unit,
    onProductsChanged: (List<ProductAsset>) -> Unit = {},
    onEnvironmentsChanged: (List<EnvironmentPreset>) -> Unit = {},
    onVoiceProfilesChanged: (List<SavedVoiceProfile>) -> Unit,
    onSettingsAutoUpdated: (AppSettings) -> Unit,
    onGoTools: () -> Unit,
    onOpenDirectTool: (com.dadeyar.studio.ui.screens.ToolRoute) -> Unit = {}
) {
    if (project == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("هنوز پروژه تبلیغاتی فعالی انتخاب نشده است.", style = MaterialTheme.typography.titleLarge)
                Button(onClick = onCreateDefaultProject) {
                    Text("شروع پروژه تبلیغاتی جدید", color = Color.Black)
                }
            }
        }
        return
    }

    val stepTitles = listOf(
        "۱. بریف و فرمت",
        "۲. کاراکتر",
        "۳. محصول",
        "۴. محیط",
        "۵. سناریو",
        "۶. ساخت کلیپ‌های شات",
        "۷. صدا و لب‌خوانی",
        "۸. ادغام و تحویل"
    )

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var stepIndex by remember(project.id) { mutableIntStateOf(project.wizardStepIndex.coerceIn(0, 7)) }
    var useTimelineStudio by remember(project.id) { mutableStateOf(project.scenes.isNotEmpty() && project.wizardStepIndex >= 5) }

    val scenarioEngine = remember(aiService) { CommercialScenarioEngine(aiService) }
    val workflows = remember(aiService) { StudioAiWorkflows(aiService) }
    val lipSyncReplacer = remember(omniVoiceService) { LipSyncVoiceReplacer(omniVoiceService = omniVoiceService) }

    val selectedChar = characters.firstOrNull { it.id == project.characterId }
    val selectedEnv = environments.firstOrNull { it.id == project.environmentId }
    val selectedProd = products.firstOrNull { it.id == project.productId }

    val persistUpdate: (StudioProject) -> Unit = { updated ->
        onProjectUpdated(updated.copy(wizardStepIndex = stepIndex))
    }

    val showMsg: (String) -> Unit = { msg ->
        scope.launch { snackbar.showSnackbar(msg) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (!useTimelineStudio) {
                Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            enabled = stepIndex > 0,
                            onClick = {
                                if (stepIndex > 0) {
                                    stepIndex--
                                    onProjectUpdated(project.copy(wizardStepIndex = stepIndex))
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("مرحله قبل")
                        }

                        Text(
                            "گام ${stepIndex + 1} از ${stepTitles.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Button(
                            enabled = stepIndex < stepTitles.lastIndex,
                            onClick = {
                                if (stepIndex < stepTitles.lastIndex) {
                                    stepIndex++
                                    onProjectUpdated(project.copy(wizardStepIndex = stepIndex))
                                }
                            }
                        ) {
                            Text("مرحله بعد", color = Color.Black)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color.Black)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(project.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        project.aspectRatio.labelFa,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !useTimelineStudio,
                        onClick = { useTimelineStudio = false },
                        label = { Text("ویزارد ۸ مرحله‌ای") }
                    )
                    FilterChip(
                        selected = useTimelineStudio,
                        onClick = { useTimelineStudio = true },
                        label = { Text("تایم‌لاین تدوین (Timeline Studio)") }
                    )
                }
                if (!useTimelineStudio) {
                    LinearProgressIndicator(
                        progress = { (stepIndex + 1).toFloat() / stepTitles.size.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(5.dp)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(stepTitles) { i, title ->
                            FilterChip(
                                selected = stepIndex == i,
                                onClick = {
                                    stepIndex = i
                                    onProjectUpdated(project.copy(wizardStepIndex = i))
                                },
                                label = { Text(title) }
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 960.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (useTimelineStudio) {
                        CommercialTimelineStudio(
                            settings = settings,
                            storage = storage,
                            project = project,
                            character = selectedChar,
                            environment = selectedEnv,
                            product = selectedProd,
                            voiceProfiles = voiceProfiles,
                            lipSyncReplacer = lipSyncReplacer,
                            onUpdate = persistUpdate,
                            onSettingsAutoUpdated = onSettingsAutoUpdated,
                            onOpenWizardStep = { targetStep ->
                                stepIndex = targetStep.coerceIn(0, 7)
                                useTimelineStudio = false
                                onProjectUpdated(project.copy(wizardStepIndex = stepIndex))
                            },
                            onShowMessage = showMsg
                        )
                    } else {
                        when (stepIndex) {
                        0 -> WizardStep1Brief(project = project, onUpdate = persistUpdate, onShowMessage = showMsg)
                        1 -> WizardStep2Character(
                            project = project,
                            characters = characters,
                            onUpdate = persistUpdate,
                            onOpenTools = { onOpenDirectTool(com.dadeyar.studio.ui.screens.ToolRoute.CHARACTERS) },
                            onShowMessage = showMsg
                        )
                        2 -> WizardStep3Product(
                            project = project,
                            products = products,
                            storage = storage,
                            onProductsChanged = onProductsChanged,
                            onUpdate = persistUpdate,
                            onOpenTools = { onOpenDirectTool(com.dadeyar.studio.ui.screens.ToolRoute.PRODUCTS) },
                            onShowMessage = showMsg
                        )
                        3 -> WizardStep4Environment(
                            project = project,
                            environments = environments,
                            storage = storage,
                            onEnvironmentsChanged = onEnvironmentsChanged,
                            onUpdate = persistUpdate,
                            onOpenTools = { onOpenDirectTool(com.dadeyar.studio.ui.screens.ToolRoute.ENVIRONMENTS) },
                            onShowMessage = showMsg
                        )
                        4 -> WizardStep5Scenario(
                            settings = settings,
                            project = project,
                            character = selectedChar,
                            environment = selectedEnv,
                            product = selectedProd,
                            scenarioEngine = scenarioEngine,
                            workflows = workflows,
                            onUpdate = persistUpdate,
                            onShowMessage = showMsg
                        )
                        5 -> WizardStep6FlowShots(
                            settings = settings,
                            storage = storage,
                            project = project,
                            character = selectedChar,
                            environment = selectedEnv,
                            product = selectedProd,
                            scenarioEngine = scenarioEngine,
                            onSettingsAutoUpdated = onSettingsAutoUpdated,
                            onUpdate = persistUpdate,
                            onShowMessage = showMsg
                        )
                        6 -> WizardStep7AudioAndLipSync(
                            settings = settings,
                            storage = storage,
                            project = project,
                            selectedCharacter = selectedChar,
                            voiceProfiles = voiceProfiles,
                            lipSyncReplacer = lipSyncReplacer,
                            onVoiceProfilesChanged = onVoiceProfilesChanged,
                            onSettingsAutoUpdated = onSettingsAutoUpdated,
                            onUpdate = persistUpdate,
                            onShowMessage = showMsg
                        )
                        7 -> WizardStep8OutroAndMerge(
                            storage = storage,
                            project = project,
                            product = selectedProd,
                            onUpdate = persistUpdate,
                            onShowMessage = showMsg
                        )
                        }
                    }
                }
            }
        }
    }
}
