package com.dadeyar.studio.ui.screens.commercial

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.ProjectStage
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.engine.LipSyncVoiceReplacer
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.CommercialScenarioEngine
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.network.StudioAiWorkflows
import com.dadeyar.studio.ui.components.StudioTooltip
import com.dadeyar.studio.ui.screens.ToolRoute
import kotlinx.coroutines.launch

private enum class CommercialSetupSheet {
    BRIEF_AND_TEMPLATES,
    CHARACTER_AND_OUTFIT,
    PRODUCT,
    ENVIRONMENT
}

@Composable
fun CommercialStudioScreen(
    storage: StudioStorage,
    settings: AppSettings,
    project: StudioProject?,
    characters: List<CharacterPreset>,
    environments: List<EnvironmentPreset>,
    products: List<ProductAsset>,
    voiceProfiles: List<SavedVoiceProfile>,
    aiService: AiProviderService,
    elevenLabsService: ElevenLabsService,
    onProjectUpdated: (StudioProject) -> Unit,
    onCreateDefaultProject: () -> Unit,
    onProductsChanged: (List<ProductAsset>) -> Unit = {},
    onEnvironmentsChanged: (List<EnvironmentPreset>) -> Unit = {},
    onVoiceProfilesChanged: (List<SavedVoiceProfile>) -> Unit,
    onSettingsAutoUpdated: (AppSettings) -> Unit,
    onOpenDirectTool: (ToolRoute) -> Unit = {}
) {
    if (project == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("هنوز پروژه ویدئویی یا تبلیغاتی فعالی انتخاب نشده است.", style = MaterialTheme.typography.titleLarge)
                Button(onClick = onCreateDefaultProject) {
                    Text("شروع پروژه تبلیغاتی جدید", color = Color.Black)
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var activeSetupSheet by remember(project.id) { mutableStateOf<CommercialSetupSheet?>(null) }
    var generatingScenario by remember(project.id) { mutableStateOf(false) }

    val scenarioEngine = remember(aiService) { CommercialScenarioEngine(aiService) }
    val workflows = remember(aiService) { StudioAiWorkflows(aiService) }
    val lipSyncReplacer = remember(elevenLabsService) { LipSyncVoiceReplacer(elevenLabsService = elevenLabsService) }

    val selectedChar = characters.firstOrNull { it.id == project.characterId }
    val selectedEnv = environments.firstOrNull { it.id == project.environmentId }
    val selectedProd = products.firstOrNull { it.id == project.productId }

    val showMsg: (String) -> Unit = { msg ->
        scope.launch { snackbar.showSnackbar(msg) }
    }

    val runAiScenario: () -> Unit = {
        scope.launch {
            generatingScenario = true
            val res = scenarioEngine.generateCommercialScenario(
                settings = settings,
                productName = selectedProd?.name ?: project.name,
                clientName = project.clientName,
                briefGoalFa = project.briefGoalFa,
                aspectRatio = project.aspectRatio,
                targetDurationSec = project.targetDurationSec,
                voiceModeIsFlowLipSync = project.voiceModeIsFlowLipSync,
                character = selectedChar,
                environment = selectedEnv,
                product = selectedProd,
                outfitOverrideEn = project.characterOutfitOverrideEn,
                outfitOverrideFa = project.characterOutfitOverrideFa,
                requestedShotCount = project.resolvedShotCount()
            )
            generatingScenario = false
            res.onSuccess { scenes ->
                onProjectUpdated(project.copy(scenes = scenes, stage = ProjectStage.SCENARIO_READY))
                showMsg("${scenes.size} شات استاندارد تولید و روی تایم‌لاین چیده شد ✅")
            }.onFailure { err ->
                showMsg(err.localizedMessage ?: "خطا در تولید سناریو")
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Production Setup Strip (merges Wizard Steps 1-5 seamlessly above the Timeline)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    val briefReady = project.templateId.isNotBlank() || project.briefGoalFa.isNotBlank()
                    StudioTooltip("تنظیم قالب آماده (۳۲ قالب)، مشخصات سفارش، ابعاد و مدت هدف") {
                        FilterChip(
                            selected = briefReady,
                            onClick = { activeSetupSheet = CommercialSetupSheet.BRIEF_AND_TEMPLATES },
                            leadingIcon = {
                                Icon(
                                    if (briefReady) Icons.Rounded.CheckCircle else Icons.Rounded.ViewCarousel,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("بریف و قالب (${project.resolvedShotCount()} شات)") }
                        )
                    }
                }
                item {
                    StudioTooltip("انتخاب کاراکتر ثابت با چهره قفل‌شده و تغییر لباس برای این تبلیغ") {
                        FilterChip(
                            selected = selectedChar != null,
                            onClick = { activeSetupSheet = CommercialSetupSheet.CHARACTER_AND_OUTFIT },
                            leadingIcon = {
                                Icon(
                                    if (selectedChar != null) Icons.Rounded.CheckCircle else Icons.Rounded.Face,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(selectedChar?.name?.let { "کاراکتر: $it" } ?: "کاراکتر و لباس") }
                        )
                    }
                }
                item {
                    StudioTooltip("انتخاب تصویر محصول، کپی پرامپت استودیویی و آپ‌اسکیل ابعاد") {
                        FilterChip(
                            selected = selectedProd != null,
                            onClick = { activeSetupSheet = CommercialSetupSheet.PRODUCT },
                            leadingIcon = {
                                Icon(
                                    if (selectedProd != null) Icons.Rounded.CheckCircle else Icons.Rounded.Inventory2,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(selectedProd?.name?.let { "محصول: $it" } ?: "محصول") }
                        )
                    }
                }
                item {
                    StudioTooltip("انتخاب محیط و پس‌زمینه تبلیغ یا الگوبرداری از ویدئو") {
                        FilterChip(
                            selected = selectedEnv != null,
                            onClick = { activeSetupSheet = CommercialSetupSheet.ENVIRONMENT },
                            leadingIcon = {
                                Icon(
                                    if (selectedEnv != null) Icons.Rounded.CheckCircle else Icons.Rounded.Landscape,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(selectedEnv?.name?.let { "محیط: $it" } ?: "محیط") }
                        )
                    }
                }
                item {
                    StudioTooltip("تولید خودکار سناریو و دیالوگ اعراب‌گذاری‌شده توسط هوش مصنوعی روی تایم‌لاین") {
                        Button(
                            enabled = !generatingScenario,
                            onClick = runAiScenario
                        ) {
                            if (generatingScenario) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.Black)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("سناریوی هوشمند AI (${project.resolvedShotCount()} شات)", color = Color.Black)
                        }
                    }
                }
                if (project.scenes.isNotEmpty()) {
                    item {
                        StudioTooltip("ارسال متن کامل سناریو و دیالوگ شات‌ها برای تایید مشتری") {
                            OutlinedButton(onClick = {
                                val shareTxt = buildString {
                                    appendLine("سناریوی پیشنهادی تبلیغ: ${project.name}")
                                    if (project.clientName.isNotBlank()) appendLine("مشتری: ${project.clientName}")
                                    appendLine()
                                    project.scenes.forEachIndexed { i, sc ->
                                        appendLine("شات ${i + 1} (${sc.title}):")
                                        appendLine("دیالوگ: ${sc.dialogueFaDiacritized}")
                                        appendLine()
                                    }
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareTxt)
                                }
                                context.startActivity(Intent.createChooser(intent, "ارسال سناریو برای تایید مشتری"))
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ارسال سناریو")
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 980.dp)
                        .fillMaxWidth()
                ) {
                    key(project.id) {
                        CommercialTimelineStudio(
                            settings = settings,
                            storage = storage,
                            project = project,
                            character = selectedChar,
                            environment = selectedEnv,
                            product = selectedProd,
                            voiceProfiles = voiceProfiles,
                            scenarioEngine = scenarioEngine,
                            workflows = workflows,
                            lipSyncReplacer = lipSyncReplacer,
                            onUpdate = onProjectUpdated,
                            onVoiceProfilesChanged = onVoiceProfilesChanged,
                            onSettingsAutoUpdated = onSettingsAutoUpdated,
                            onOpenBriefTemplates = { activeSetupSheet = CommercialSetupSheet.BRIEF_AND_TEMPLATES },
                            onGenerateAiScenario = runAiScenario,
                            isGeneratingScenario = generatingScenario,
                            onShowMessage = showMsg
                        )
                    }
                }
            }
        }
    }

    when (activeSetupSheet) {
        CommercialSetupSheet.BRIEF_AND_TEMPLATES -> BriefAndTemplatesDialog(
            project = project,
            onUpdate = onProjectUpdated,
            onShowMessage = showMsg,
            onDismiss = { activeSetupSheet = null }
        )
        CommercialSetupSheet.CHARACTER_AND_OUTFIT -> CharacterAndOutfitDialog(
            project = project,
            characters = characters,
            onUpdate = onProjectUpdated,
            onOpenCharacterStudio = { onOpenDirectTool(ToolRoute.CHARACTERS) },
            onShowMessage = showMsg,
            onDismiss = { activeSetupSheet = null }
        )
        CommercialSetupSheet.PRODUCT -> ProductSetupDialog(
            project = project,
            products = products,
            storage = storage,
            onProductsChanged = onProductsChanged,
            onUpdate = onProjectUpdated,
            onOpenProductStudio = { onOpenDirectTool(ToolRoute.PRODUCTS) },
            onShowMessage = showMsg,
            onDismiss = { activeSetupSheet = null }
        )
        CommercialSetupSheet.ENVIRONMENT -> EnvironmentSetupDialog(
            project = project,
            environments = environments,
            storage = storage,
            onEnvironmentsChanged = onEnvironmentsChanged,
            onUpdate = onProjectUpdated,
            onOpenEnvironmentStudio = { onOpenDirectTool(ToolRoute.ENVIRONMENTS) },
            onShowMessage = showMsg,
            onDismiss = { activeSetupSheet = null }
        )
        null -> Unit
    }
}
