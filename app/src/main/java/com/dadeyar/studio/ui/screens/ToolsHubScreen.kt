package com.dadeyar.studio.ui.screens

import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Info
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
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.network.OmniVoiceSpaceService
import com.dadeyar.studio.network.StudioAiWorkflows
import com.dadeyar.studio.network.VoiceStudioService
import com.dadeyar.studio.ui.screens.tools.AutoDubScreen
import com.dadeyar.studio.ui.screens.tools.CharacterStudioScreen
import com.dadeyar.studio.ui.screens.tools.EnvironmentStudioScreen
import com.dadeyar.studio.ui.screens.tools.ImageUpscaleStudioScreen
import com.dadeyar.studio.ui.screens.tools.ProductStudioScreen
import com.dadeyar.studio.ui.screens.tools.SpeechToTextScreen
import com.dadeyar.studio.ui.screens.tools.VoiceCloneScreen

enum class ToolRoute {
    IMAGE_UPSCALE,
    AUTO_DUB,
    VOICE_CLONE,
    STT,
    CHARACTERS,
    ENVIRONMENTS,
    PRODUCTS,
    QUALITY_CONTROL,
    ABOUT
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
    projects: List<StudioProject>,
    characters: List<CharacterPreset>,
    environments: List<EnvironmentPreset>,
    products: List<ProductAsset>,
    voiceProfiles: List<SavedVoiceProfile> = emptyList(),
    aiService: AiProviderService,
    voiceStudioService: VoiceStudioService,
    omniVoiceService: OmniVoiceSpaceService,
    geminiTtsService: GeminiTtsService,
    onProjectsChanged: (List<StudioProject>) -> Unit,
    onCharactersChanged: (List<CharacterPreset>) -> Unit,
    onEnvironmentsChanged: (List<EnvironmentPreset>) -> Unit,
    onProductsChanged: (List<ProductAsset>) -> Unit,
    onVoiceProfilesChanged: (List<SavedVoiceProfile>) -> Unit = {}
) {
    var activeRoute by remember { mutableStateOf<ToolRoute?>(null) }
    val workflows = remember(aiService) { StudioAiWorkflows(aiService) }

    when (activeRoute) {
        ToolRoute.IMAGE_UPSCALE -> {
            ImageUpscaleStudioScreen(
                storage = storage,
                defaultPreset = ImageTargetPreset.fromAspectRatio(settings.defaultAspectRatio),
                onProductsChanged = onProductsChanged,
                onEnvironmentsChanged = onEnvironmentsChanged,
                onBack = { activeRoute = null }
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
                onBack = { activeRoute = null }
            )
            return
        }
        ToolRoute.QUALITY_CONTROL -> {
            com.dadeyar.studio.ui.screens.tools.QualityControlScreen(
                settings = settings,
                deviceId = deviceId,
                onBack = { activeRoute = null }
            )
            return
        }
        ToolRoute.ABOUT -> {
            com.dadeyar.studio.ui.screens.tools.AboutStudioScreen(
                onBack = { activeRoute = null }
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
                omniVoiceService = omniVoiceService,
                voiceStudioService = voiceStudioService,
                onProjectsChanged = onProjectsChanged,
                onVoiceProfilesChanged = onVoiceProfilesChanged,
                onBack = { activeRoute = null }
            )
            return
        }
        ToolRoute.AUTO_DUB -> {
            AutoDubScreen(
                settings = settings,
                storage = storage,
                workflows = workflows,
                omniVoiceService = omniVoiceService,
                geminiTtsService = geminiTtsService,
                onBack = { activeRoute = null }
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
                onBack = { activeRoute = null }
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
                onBack = { activeRoute = null }
            )
            return
        }
        ToolRoute.PRODUCTS -> {
            ProductStudioScreen(
                storage = storage,
                products = products,
                environments = environments,
                defaultRatio = settings.defaultAspectRatio,
                onProductsChanged = onProductsChanged,
                onBack = { activeRoute = null }
            )
            return
        }
        null -> Unit
    }

    val modules = listOf(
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
            description = "دریافت ویدئو به هر زبان ← استخراج گفتار زمان‌بندی‌شده ← ترجمه ← تولید دوبله با HuggingFace OmniVoice و میکس صدا.",
            statusBadge = "آماده استفاده ✅",
            icon = Icons.Rounded.Translate,
            accent = Color(0xFF22D3EE)
        ),
        ToolModuleSpec(
            route = ToolRoute.VOICE_CLONE,
            title = "استودیوی کلون صدا (Voice Clone)",
            description = "کلون صدای کاربر روی تبلت (HuggingFace OmniVoice) با متن دلخواه یا تبدیل صدا به صدا (Voice-to-Voice).",
            statusBadge = "آماده استفاده ✅",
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
        ),
        ToolModuleSpec(
            route = ToolRoute.ABOUT,
            title = "درباره برنامه و سازنده",
            description = "معرفی استودیو داده‌یار، اطلاعات نویسنده (احسان الوندی)، تلگرام @ehsanalvandi و سایت.",
            statusBadge = "نسخه ${com.dadeyar.studio.BuildConfig.VERSION_NAME}",
            icon = Icons.Rounded.Info,
            accent = Color(0xFF38BDF8)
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
            "روی هر ابزار بزنید تا مستقیماً باز شود (موتور کلون صدای پیش‌فرض: HuggingFace OmniVoice بدون نیاز به سرور):",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(4.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            modules.forEach { mod ->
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
