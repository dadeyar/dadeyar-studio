package com.dadeyar.studio.ui.screens

import androidx.compose.material.icons.rounded.BugReport
import com.dadeyar.studio.data.SavedVoiceProfile

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.engine.ImageTargetPreset
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.network.StudioAiWorkflows
import com.dadeyar.studio.ui.components.StudioTooltip
import com.dadeyar.studio.ui.screens.tools.AutoDubScreen
import com.dadeyar.studio.ui.screens.tools.CharacterStudioScreen
import com.dadeyar.studio.ui.screens.tools.EnvironmentStudioScreen
import com.dadeyar.studio.ui.screens.tools.ImageUpscaleStudioScreen
import com.dadeyar.studio.ui.screens.tools.ProductStudioScreen
import com.dadeyar.studio.ui.screens.tools.SpeechToTextScreen
import com.dadeyar.studio.ui.screens.tools.VideoSkillWorkshopScreen
import com.dadeyar.studio.ui.screens.tools.VoiceCloneScreen

enum class ToolRoute {
    VIDEO_SKILL_WORKSHOP,
    IMAGE_UPSCALE,
    AUTO_DUB,
    VOICE_CLONE,
    STT,
    CHARACTERS,
    ENVIRONMENTS,
    PRODUCTS,
    QUALITY_CONTROL
}

private data class ToolModuleSpec(
    val route: ToolRoute,
    val title: String,
    val description: String,
    val statusBadge: String,
    val icon: ImageVector,
    val accent: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsHubScreen(
    storage: StudioStorage,
    settings: AppSettings,
    deviceId: String = "",
    initialRoute: ToolRoute? = null,
    onBackToCaller: (() -> Unit)? = null,
    projects: List<StudioProject>,
    characters: List<CharacterPreset>,
    environments: List<EnvironmentPreset>,
    products: List<ProductAsset>,
    voiceProfiles: List<SavedVoiceProfile> = emptyList(),
    aiService: AiProviderService,
    elevenLabsService: ElevenLabsService,
    geminiTtsService: GeminiTtsService,
    onProjectsChanged: (List<StudioProject>) -> Unit,
    onCharactersChanged: (List<CharacterPreset>) -> Unit,
    onEnvironmentsChanged: (List<EnvironmentPreset>) -> Unit,
    onProductsChanged: (List<ProductAsset>) -> Unit,
    onVoiceProfilesChanged: (List<SavedVoiceProfile>) -> Unit = {},
    onCreateMotionProjectFromSkill: (skill: com.dadeyar.studio.motion.model.LearnedVideoSkill, applyTheme: Boolean, applyTemplate: Boolean) -> Unit = { _, _, _ -> },
    onSendSkillToAgent: (skill: com.dadeyar.studio.motion.model.LearnedVideoSkill) -> Unit = {}
) {
    var activeRoute by remember(initialRoute) { mutableStateOf<ToolRoute?>(initialRoute) }
    val workflows = remember(aiService) { StudioAiWorkflows(aiService) }
    val handleChildBack: () -> Unit = {
        if (onBackToCaller != null && initialRoute != null) {
            onBackToCaller()
        } else {
            activeRoute = null
        }
    }

    when (activeRoute) {
        ToolRoute.VIDEO_SKILL_WORKSHOP -> {
            VideoSkillWorkshopScreen(
                settings = settings,
                storage = storage,
                aiService = aiService,
                onCreateMotionProjectFromSkill = onCreateMotionProjectFromSkill,
                onSendSkillToAgent = onSendSkillToAgent,
                onBack = handleChildBack
            )
            return
        }
        ToolRoute.IMAGE_UPSCALE -> {
            ImageUpscaleStudioScreen(
                storage = storage,
                defaultPreset = ImageTargetPreset.fromAspectRatio(settings.defaultAspectRatio),
                onProductsChanged = onProductsChanged,
                onEnvironmentsChanged = onEnvironmentsChanged,
                onBack = handleChildBack
            )
            return
        }
        ToolRoute.STT -> {
            SpeechToTextScreen(
                settings = settings,
                storage = storage,
                projects = projects,
                workflows = workflows,
                onProjectsChanged = onProjectsChanged,
                onBack = handleChildBack
            )
            return
        }
        ToolRoute.QUALITY_CONTROL -> {
            com.dadeyar.studio.ui.screens.tools.QualityControlScreen(
                settings = settings,
                deviceId = deviceId,
                onBack = handleChildBack
            )
            return
        }
        ToolRoute.VOICE_CLONE -> {
            VoiceCloneScreen(
                settings = settings,
                storage = storage,
                projects = projects,
                voiceProfiles = voiceProfiles,
                workflows = workflows,
                elevenLabsService = elevenLabsService,
                geminiTtsService = geminiTtsService,
                onProjectsChanged = onProjectsChanged,
                onVoiceProfilesChanged = onVoiceProfilesChanged,
                onBack = handleChildBack
            )
            return
        }
        ToolRoute.AUTO_DUB -> {
            AutoDubScreen(
                settings = settings,
                storage = storage,
                workflows = workflows,
                elevenLabsService = elevenLabsService,
                geminiTtsService = geminiTtsService,
                onBack = handleChildBack
            )
            return
        }
        ToolRoute.CHARACTERS -> {
            CharacterStudioScreen(
                settings = settings,
                storage = storage,
                characters = characters,
                voiceProfiles = voiceProfiles,
                workflows = workflows,
                onCharactersChanged = onCharactersChanged,
                onBack = handleChildBack
            )
            return
        }
        ToolRoute.ENVIRONMENTS -> {
            EnvironmentStudioScreen(
                settings = settings,
                storage = storage,
                environments = environments,
                workflows = workflows,
                onEnvironmentsChanged = onEnvironmentsChanged,
                onBack = handleChildBack
            )
            return
        }
        ToolRoute.PRODUCTS -> {
            ProductStudioScreen(
                storage = storage,
                products = products,
                environments = environments,
                defaultRatio = settings.defaultAspectRatio,
                settings = settings,
                onProductsChanged = onProductsChanged,
                onBack = handleChildBack
            )
            return
        }
        null -> Unit
    }

    val modules = listOf(
        ToolModuleSpec(
            route = ToolRoute.VIDEO_SKILL_WORKSHOP,
            title = "کارگاه مهارت‌آموزی از ویدئو (Skill Workshop)",
            description = "یادگیری خودکار سبک ساخت، تم رنگی، تایپوگرافی، ترنزیشن، آهنگ و قالب از ویدئوی نمونه + Import/Export و Share.",
            statusBadge = "جدید ✨",
            icon = Icons.Rounded.AutoAwesome,
            accent = Color(0xFFA855F7)
        ),
        ToolModuleSpec(
            route = ToolRoute.IMAGE_UPSCALE,
            title = "ارتقای کیفیت، آپ‌اسکیل و ابعاد استاندارد تصویر",
            description = "افزایش وضوح و شارپنس (۲× تا ۴K) + تنظیم دقیق ابعاد ۹:۱۶، ۱۶:۹، ۱:۱ و ۴:۵ بدون کشیدگی برای ویدئو و موشن‌گرافیک.",
            statusBadge = "ابزار جدید ✨",
            icon = Icons.Rounded.AspectRatio,
            accent = Color(0xFF06B6D4)
        ),
        ToolModuleSpec(
            route = ToolRoute.AUTO_DUB,
            title = "دوبله‌ی خودکار ویدئو (Auto-Dub)",
            description = "استخراج گفتار زمان‌بندی‌شده (تکه‌تکه ۴۵ ثانیه‌ای برای فایل‌های حجیم) ← ترجمه ← گوینده ایرانی (edge-tts / Gemini Audio) یا کلون ElevenLabs.",
            statusBadge = "آماده استفاده ✅",
            icon = Icons.Rounded.Translate,
            accent = Color(0xFF22D3EE)
        ),
        ToolModuleSpec(
            route = ToolRoute.VOICE_CLONE,
            title = "استودیوی کلون صدا (Voice Clone)",
            description = "خزانه صدای کاربر روی تبلت و کلون تجاری آینده‌نگر با API رسمی ElevenLabs (تبدیل متن یا صدا به صدا).",
            statusBadge = "خزانه صدا ✅",
            icon = Icons.Rounded.GraphicEq,
            accent = Color(0xFF818CF8)
        ),
        ToolModuleSpec(
            route = ToolRoute.STT,
            title = "تبدیل صدا به متن (Speech-to-Text)",
            description = "ضبط میکروفون یا ورود فایل صوتی/ویدئویی و تبدیل دقیق با اعراب فارسی قابل ارسال مستقیم به سناریوی پروژه.",
            statusBadge = "آماده استفاده ✅",
            icon = Icons.Rounded.Mic,
            accent = Color(0xFF34D399)
        ),
        ToolModuleSpec(
            route = ToolRoute.CHARACTERS,
            title = "استودیوی کاراکتر + الگو از ویدئو",
            description = "ساخت کاراکتر از پرسشنامه، عکس مرجع یا استخراج خودکار الگوی کاراکتری از ویدئوی نمونه.",
            statusBadge = "${characters.size} کاراکتر",
            icon = Icons.Rounded.FaceRetouchingNatural,
            accent = Color(0xFFF472B6)
        ),
        ToolModuleSpec(
            route = ToolRoute.ENVIRONMENTS,
            title = "محیط کسب‌وکار + جداسازی سوژه (ML Kit)",
            description = "آپلود محیط فروشگاه، الگوبرداری محیط از ویدئو، و جداسازی آفلاین سوژه انسانی با پرسپکتیو.",
            statusBadge = "${environments.size} محیط",
            icon = Icons.Rounded.Landscape,
            accent = Color(0xFFFBBF24)
        ),
        ToolModuleSpec(
            route = ToolRoute.PRODUCTS,
            title = "ارتقای سینمایی تصاویر محصول",
            description = "ورود ۱ تا ۳ زاویه عکس خانگی، ارتقای آفلاین نور/کنتراست و پرامپت استودیویی آماده Google Flow.",
            statusBadge = "${products.size} محصول",
            icon = Icons.Rounded.AutoFixHigh,
            accent = Color(0xFF38BDF8)
        ),
        ToolModuleSpec(
            route = ToolRoute.QUALITY_CONTROL,
            title = "کنترل کیفیت و گزارش خطاها (QC)",
            description = "ارسال لحظه‌ای خطاها و بازخورد به ربات بله + جمع‌بندی دسته‌بندی‌شده ایمیل (۸، ۱۴ و ۲۰).",
            statusBadge = if (settings.baleInstantReportsEnabled) "بله فعال" else "آماده",
            icon = Icons.Rounded.BugReport,
            accent = Color(0xFFF97316)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("استودیوهای مستقل و کتابخانه‌ها", style = MaterialTheme.typography.headlineMedium)
        Text(
            "روی هر ابزار بزنید تا مستقیماً باز شود (موتور گوینده فارسی پیش‌فرض: edge-tts ایرانی سریع + گیت‌وی هوشمند):",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(4.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            modules.forEach { mod ->
                StudioTooltip("باز کردن ${mod.title}") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .width(340.dp)
                            .border(1.dp, mod.accent.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                            .clickable { activeRoute = mod.route }
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(mod.icon, contentDescription = null, tint = mod.accent, modifier = Modifier.size(28.dp))
                                AssistChip(
                                    onClick = { activeRoute = mod.route },
                                    label = { Text(mod.statusBadge) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = mod.accent.copy(alpha = 0.16f),
                                        labelColor = mod.accent
                                    )
                                )
                            }
                            Text(mod.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                mod.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
