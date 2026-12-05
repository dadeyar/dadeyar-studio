# Graph Report - video-generator  (2026-12-05)

## Corpus Check
- 97 files · ~102,430 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 15 file(s) not represented in the graph (top: .xml 7, .ttf 3, .properties 2)

## Summary
- 1534 nodes · 5811 edges · 69 communities (39 shown, 30 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 119 edges (avg confidence: 0.9)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `20597acb`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- CommercialWizardSteps5to8.kt
- ColorTheme
- dispatchers
- SceneTransitionStyle
- SceneTemplate
- StudioProject
- ImageUpscaleAndReframeEngine.kt
- ToolSectionCard
- JalaliDate
- GeminiTtsService
- StudioStorage
- ProductAsset
- AiProviderService
- CardBitmapRenderer.kt
- WavUtils
- MotionScenesAndTemplatesTab
- MotionStorage
- BaleAndEmailReporter
- HuggingFaceSpaceResolver
- .exportToGallery
- GatewayRelayConfig
- TemplateCategory
- HomeScreen
- MotionBackgroundPattern
- [9] تاریخچه تغییرات (`Changelog`)
- AspectRatio
- StudioDestination
- InstagramScheduleWorker.kt
- TimelineModels.kt
- ToolRoute
- MotionModels.kt
- MediaOverlayRenderer.kt
- ActivationScreen.kt
- LicenseCrypto
- VideoAnalyzer.kt
- TimelineLayoutEngine
- MotionProject
- AppSettings
- AutoDubScreen
- MotionTemplatePickerDialog
- MediaVisualStyle
- TemplateCategory
- MotionVoiceSource
- DubVoiceMode
- FlowDownloadsHelper.kt
- MediaEnterAnim
- .replaceClipVoice
- MediaPlacement
- RawVideoFrameProvider.kt
- MotionBgmStyle
- ExportResult
- MediaExitAnim
- Memory — Dadeyar Studio (`داده‌یار استادیو`)
- AboutStudioScreen

## God Nodes (most connected - your core abstractions)
1. `ColorTheme` - 95 edges
2. `MotionSceneItem` - 90 edges
3. `AppSettings` - 84 edges
4. `SceneTemplate` - 73 edges
5. `StudioStorage` - 64 edges
6. `AiProviderService` - 52 edges
7. `StudioProject` - 51 edges
8. `MotionProject` - 45 edges
9. `MotionSceneCardItem` - 41 edges
10. `SceneTransitionStyle` - 38 edges

## Surprising Connections (you probably didn't know these)
- `[5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`)` --references--> `AppSettings`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `2. قرارداد فنی کلیدی` --references--> `HuggingFaceSpaceResolver`  [INFERRED]
  memory.md → app/src/main/java/com/dadeyar/studio/network/HuggingFaceSpaceResolver.kt
- `[9] تاریخچه تغییرات (`Changelog`)` --references--> `AiThinkingEffort`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[9] تاریخچه تغییرات (`Changelog`)` --references--> `AiTtsMode`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `AspectRatio`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt

## Import Cycles
- None detected.

## Communities (69 total, 30 thin omitted)

### Community 1 - "ColorTheme"
Cohesion: 0.09
Nodes (22): MotionCanvasRenderer, Particle, BrandingTechTemplates, EduDataTemplates, SocialCtaTemplates, TemplateDrawPrimitives, TypoCompareTemplates, ColorTheme (+14 more)

### Community 3 - "SceneTransitionStyle"
Cohesion: 0.07
Nodes (20): CommercialAdTemplate, CommercialAdTemplates, SceneTransitionStyle, CROSS_FADE, CURTAIN_WIPE, CUT, DIP_TO_BLACK, FLASH_WHITE (+12 more)

### Community 4 - "SceneTemplate"
Cohesion: 0.04
Nodes (57): SceneTemplate, API_PIPELINE_STEPS, APP_MOCKUP_HIGHLIGHT, BAR_CHART_RISING, BEFORE_AFTER_SPLIT, BIG_STAT_COUNTER, BOLD_CTA, BOLD_STATEMENT_STACK (+49 more)

### Community 5 - "StudioProject"
Cohesion: 0.06
Nodes (40): AiProviderType, GEMINI, OPENAI_COMPATIBLE, AiTtsMode, AUTO, GEMINI_TTS, OPENAI_SPEECH, CharacterOutfitPresets (+32 more)

### Community 6 - "ImageUpscaleAndReframeEngine.kt"
Cohesion: 0.09
Nodes (17): ImageEnhanceConfig, ImageFitMode, BLUR_BACKDROP, CLEAN_WHITE_PAD, SMART_CROP, STUDIO_DARK_PAD, ImageProcessResult, ImageTargetPreset (+9 more)

### Community 7 - "ToolSectionCard"
Cohesion: 0.09
Nodes (21): EnvironmentPreset, WizardStep1Brief(), WizardStep2Character(), WizardStep3Product(), WizardStep4Environment(), WizardStep6FlowShots(), WizardStep8OutroAndMerge(), CharacterStudioScreen() (+13 more)

### Community 8 - "JalaliDate"
Cohesion: 0.10
Nodes (7): JalaliCalendar, JalaliDate, JalaliDateTime, JalaliDateTimePickerDialog(), TimeStepper(), MotionCtaAndScheduleTab(), Phase4MotionAndTemplatesTests

### Community 9 - "GeminiTtsService"
Cohesion: 0.15
Nodes (10): GeminiVoice, AOEDE, CHARON, DESPINA, KORE, ORION, PUCK, VoiceConfig (+2 more)

### Community 10 - "StudioStorage"
Cohesion: 0.20
Nodes (8): SavedVoiceProfile, StudioProject, StudioLibrarySnapshot, StudioStorage, WizardStep7AudioAndLipSync(), DestinationContent(), MainShellScreen(), VoiceCloneScreen()

### Community 12 - "ProductAsset"
Cohesion: 0.14
Nodes (11): ProductAsset, SceneItem, CommercialVideoMerger, LipSyncVoiceReplacer, OmniVoiceSpaceService, CommercialTimelineStudio(), CommercialWizardScreen(), TimelineEngineTests (+3 more)

### Community 13 - "AiProviderService"
Cohesion: 0.07
Nodes (15): AiThinkingEffort, AUTO, HIGH, LOW, MEDIUM, BgmStyle, LUXURY_WARM, MODERN_TECH (+7 more)

### Community 16 - "WavUtils"
Cohesion: 0.16
Nodes (5): DubTrackAssembler, WavUtils, WavData, MotionAudioMixer, MotionBgmSynthesizer

### Community 17 - "MotionScenesAndTemplatesTab"
Cohesion: 0.17
Nodes (9): PreviewAudioPlayer, VoiceRecorder, MotionAiGenerator, MotionEditorColumn(), MotionProjectAndAiTab(), MotionScenesAndTemplatesTab(), MotionStudioScreen(), MotionThemesAndTransitionsTab() (+1 more)

### Community 19 - "BaleAndEmailReporter"
Cohesion: 0.07
Nodes (18): BaleAndEmailReporter, QualityLogEntry, QualityReportCategory, APP_CRASH, MEDIA_RENDER, SERVICE_UNAVAILABLE, SETTINGS_OR_API, USER_FEEDBACK (+10 more)

### Community 22 - ".exportToGallery"
Cohesion: 0.20
Nodes (5): MotionVideoExporter, EncodedPacket, MotionTimeline, MotionTimelineEntry, MotionPreviewColumn()

### Community 23 - "GatewayRelayConfig"
Cohesion: 0.14
Nodes (4): InstagramPublisher, GatewayRelayConfig, SeedVcResult, SeedVcService

### Community 24 - "TemplateCategory"
Cohesion: 0.15
Nodes (12): [0] فهرست هوشمند سرفصل‌ها و نقشه فایل‌ها, [1] معماری کلان، دستگاه هدف و پشته فنی, [2.2] ساختار ماژول‌های `Dadeyar Authenticator`, [2] سیستم لایسنس امنیتی آفلاین و اپلیکیشن `Dadeyar Authenticator`, [3] هسته `Dadeyar Studio`، مدل‌های داده، تنظیمات API و موتورهای صوتی, [6] استودیوی موشن‌گرافیک (فاز ۴ — تکمیل‌شده), [7] قوانین طلایی Google Flow و محدودیت‌های شناخته‌شده, [8.1] متغیرهای محیطی بیلد (PowerShell) (+4 more)

### Community 27 - "HomeScreen"
Cohesion: 0.33
Nodes (4): CreateProjectDialog(), HomeScreen(), ProjectRowCard(), QuickStartCard()

### Community 28 - "MotionBackgroundPattern"
Cohesion: 0.18
Nodes (11): MotionBackgroundPattern, AQUA_DOTS, BRUTALIST_DIAGONAL, CINEMA_SPOTLIGHT, CYBER_GRID, EDITORIAL_FRAME, LUXURY_ART_DECO, MINIMAL_CLEAN (+3 more)

### Community 30 - "AspectRatio"
Cohesion: 0.16
Nodes (8): AspectRatio, LANDSCAPE_16_9, PORTRAIT_9_16, CharacterPreset, CommercialScenarioEngine, QualityCheckResult, WizardStep5Scenario(), Phase3CommercialTests

### Community 32 - "StudioDestination"
Cohesion: 0.25
Nodes (7): StudioDestination, ABOUT, COMMERCIAL, HOME, MOTION, SETTINGS, TOOLS

### Community 34 - "TimelineModels.kt"
Cohesion: 0.13
Nodes (14): SceneAudioChoice, CLONED_SYNCED, CUSTOM_VOICEOVER, FLOW_ORIGINAL, TimelineBlockKind, BRAND_OUTRO, CTA_PACKSHOT, INTRO (+6 more)

### Community 35 - "ToolRoute"
Cohesion: 0.22
Nodes (9): ToolRoute, AUTO_DUB, CHARACTERS, ENVIRONMENTS, IMAGE_UPSCALE, PRODUCTS, QUALITY_CONTROL, STT (+1 more)

### Community 36 - "MotionModels.kt"
Cohesion: 0.19
Nodes (12): CommentCtaConfig, InstagramPublishMode, AUTO_GRAPH_API, SMART_NOTIFY_REELS, ScheduledPost, ScheduleStatus, CANCELLED, FAILED (+4 more)

### Community 37 - "MediaOverlayRenderer.kt"
Cohesion: 0.32
Nodes (3): MediaOverlayRenderer, OverlayTransform, SceneMediaOverlay

### Community 39 - "ActivationScreen.kt"
Cohesion: 0.06
Nodes (3): SplashScreenOverlay(), ToolModuleSpec, DadeyarStudioTheme()

### Community 40 - "LicenseCrypto"
Cohesion: 0.06
Nodes (29): VoiceStudioVoice, VoiceStudioService, LicenseCrypto, LicenseDuration, LIFETIME, ONE_MONTH, ONE_YEAR, THREE_MONTHS (+21 more)

### Community 43 - "TimelineLayoutEngine"
Cohesion: 0.19
Nodes (10): TimelineClipBlock, TimelineLayoutEngine, TimelineSnapshot, formatSec(), StudioTimelineBoard(), SubtitleOverlayTrackCell(), TimelineMainClipCard(), TrackHeaderPill() (+2 more)

### Community 44 - "MotionProject"
Cohesion: 0.27
Nodes (4): ProjectSceneAssembler, BrandOutroConfig, MotionProject, SampleMotionProjects

### Community 46 - "AppSettings"
Cohesion: 0.15
Nodes (8): AppSettings, DubSegment, VoiceGender, FEMALE, MALE, CharacterPromptBundle, StudioAiWorkflows, Phase2EnginesTests

### Community 49 - "MediaVisualStyle"
Cohesion: 0.22
Nodes (9): MediaVisualStyle, CINEMATIC_VIGNETTE, CIRCLE_BADGE, CLEAN_ROUNDED, CYBER_TINT, GRAYSCALE, NEON_GLOW, POLAROID_GLASS (+1 more)

### Community 50 - "TemplateCategory"
Cohesion: 0.22
Nodes (9): TemplateCategory, AI_TECH, BRANDING_INTRO, COMPARE_VERSUS, CTA_OUTRO, EDUCATION_LISTS, SOCIAL_PRODUCT, STATS_DATA (+1 more)

### Community 52 - "MotionVoiceSource"
Cohesion: 0.40
Nodes (5): MotionVoiceSource, GEMINI_TTS, MANUAL_MIC, OMNIVOICE_FREE_CLONE, VOICESTUDIO_CLONE

### Community 53 - "DubVoiceMode"
Cohesion: 0.50
Nodes (4): DubVoiceMode, CLONE_CUSTOM, CLONE_ORIGINAL, GEMINI_TTS

### Community 58 - "MediaEnterAnim"
Cohesion: 0.25
Nodes (8): MediaEnterAnim, BOUNCE_POP, FADE_IN, ROTATE_IN, SLIDE_LEFT, SLIDE_RIGHT, SLIDE_UP, ZOOM_IN

### Community 60 - "MediaPlacement"
Cohesion: 0.29
Nodes (7): MediaPlacement, BOTTOM_CARD, CENTER_CARD, FULL_BACKGROUND, TOP_CARD, TOP_LEFT_PIP, TOP_RIGHT_PIP

### Community 62 - "MotionBgmStyle"
Cohesion: 0.40
Nodes (5): MotionBgmStyle, CALM_EDU, MODERN_TECH, NONE, UPBEAT_REELS

### Community 64 - "MediaExitAnim"
Cohesion: 0.33
Nodes (6): MediaExitAnim, FADE_OUT, NONE, SLIDE_DOWN, SLIDE_LEFT, ZOOM_OUT

### Community 66 - "Memory — Dadeyar Studio (`داده‌یار استادیو`)"
Cohesion: 0.40
Nodes (4): 1. هویت پروژه و مسیرها, 2. قرارداد فنی کلیدی, 3. وضعیت فازها, Memory — Dadeyar Studio (`داده‌یار استادیو`)

## Knowledge Gaps
- **238 isolated node(s):** `GEMINI`, `OPENAI_COMPATIBLE`, `AUTO`, `LOW`, `MEDIUM` (+233 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 418 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **30 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `SceneTemplate` connect `SceneTemplate` to `ColorTheme`, `dispatchers`, `MotionModels.kt`, `MotionProject`, `AiProviderService`, `MotionTemplatePickerDialog`, `TemplateCategory`, `SettingsScreen.kt`, `CommercialTimelineStudio.kt`?**
  _High betweenness centrality (0.097) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `AppSettings` (e.g. with `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` and `[5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`)`) actually correct?**
  _`AppSettings` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `GEMINI`, `OPENAI_COMPATIBLE`, `AUTO` to the rest of the system?**
  _238 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `CommercialWizardSteps5to8.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.1310734463276836 - nodes in this community are weakly interconnected._
- **Why does `AppSettings` connect `AppSettings` to `CommercialWizardSteps5to8.kt`, `dispatchers`, `SceneTransitionStyle`, `StudioProject`, `ToolSectionCard`, `JalaliDate`, `GeminiTtsService`, `StudioStorage`, `ProductAsset`, `AiProviderService`, `file`, `MotionScenesAndTemplatesTab`, `BaleAndEmailReporter`, `SettingsScreen.kt`, `HomeScreen`, `AspectRatio`, `CommercialTimelineStudio.kt`, `ActivationScreen.kt`, `LicenseCrypto`, `MotionStudioScreen.kt`, `AutoDubScreen`, `.replaceClipVoice`?**
  _High betweenness centrality (0.085) - this node is a cross-community bridge._
- **Should `ColorTheme` be split into smaller, more focused modules?**
  _Cohesion score 0.087893864013267 - nodes in this community are weakly interconnected._
- **Why does `SceneTransitionStyle` connect `SceneTransitionStyle` to `CommercialWizardSteps5to8.kt`, `ColorTheme`, `dispatchers`, `TimelineModels.kt`, `MotionModels.kt`, `StudioProject`, `ToolSectionCard`, `StudioStorage`, `TimelineLayoutEngine`, `ProductAsset`, `MotionProject`, `AppSettings`, `MotionStudioScreen.kt`, `AiProviderService`, `CommercialVideoMerger.kt`, `TemplateCategory`, `SettingsScreen.kt`, `StudioTimelineBoard.kt`?**
  _High betweenness centrality (0.070) - this node is a cross-community bridge._