# Graph Report - video-generator  (2026-12-07)

## Corpus Check
- 109 files · ~125,623 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 17 file(s) not represented in the graph (top: .xml 7, .ttf 3, .ipynb 2)

## Summary
- 1704 nodes · 6623 edges · 77 communities (49 shown, 28 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 132 edges (avg confidence: 0.9)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `ae26abf3`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- CommercialWizardSteps5to8.kt
- ColorTheme
- dispatchers
- SceneTransitionStyle
- SceneTemplate
- CharacterPreset
- ImageUpscaleAndReframeEngine.kt
- StudioProject
- JalaliDate
- GeminiTtsService
- StudioStorage
- BgmStyle
- AiProviderService
- .decodeFileToMono44100Wav
- WavUtils
- MotionScenesAndTemplatesTab
- MotionProject
- BaleAndEmailReporter
- CommercialVideoMerger.kt
- MotionProject
- .exportToGallery
- OmniVoiceSpaceService
- مستندات فنی جامع پروژه «داده‌یار استادیو» (`Dadeyar Studio`)
- SettingsScreen.kt
- HomeScreen
- ToolsHubScreen
- [9] تاریخچه تغییرات (`Changelog`)
- AspectRatio
- SettingsScreen.kt
- StudioDestination
- InstagramScheduleWorker.kt
- MultiSourceVideoGenerator
- ToolRoute
- MotionModels.kt
- SceneMediaOverlay
- LicenseCrypto
- VideoAnalyzer.kt
- MotionAudioMixer.kt
- TimelineLayoutEngine
- VoiceCloneScreen
- .parseGradioSse
- AppSettings
- AutoDubScreen
- MotionTemplatePickerDialog
- AiImageGeneratorService
- MotionBackgroundPattern
- DubVoiceMode
- FlowDownloadsHelper.kt
- MotionCtaAndScheduleTab
- Test
- MotionTimelineStudioPanel
- RawVideoFrameProvider.kt
- MotionBgmStyle
- VoiceEffectPreset
- MediaVisualStyle
- TemplateCategory
- MediaEnterAnim
- GeminiVoice
- MediaPlacement
- ProjectStage
- VideoGenSource
- MediaExitAnim
- MotionVoiceSource
- Test
- TimelineBlockKind
- TimelineTrackType

## God Nodes (most connected - your core abstractions)
1. `AppSettings` - 111 edges
2. `ColorTheme` - 100 edges
3. `MotionSceneItem` - 90 edges
4. `SceneTemplate` - 78 edges
5. `StudioStorage` - 66 edges
6. `AiProviderService` - 56 edges
7. `StudioProject` - 53 edges
8. `MotionProject` - 47 edges
9. `AspectRatio` - 46 edges
10. `MotionSceneCardItem` - 41 edges

## Surprising Connections (you probably didn't know these)
- `[5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`)` --references--> `AppSettings`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `2. قرارداد فنی کلیدی` --references--> `HuggingFaceSpaceResolver`  [INFERRED]
  memory.md → app/src/main/java/com/dadeyar/studio/network/HuggingFaceSpaceResolver.kt
- `[4.1] موتور کلون صدا بدون سرور روی تبلت (`HuggingFace OmniVoice`)` --references--> `OmniVoiceSpaceService`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/network/OmniVoiceSpaceService.kt
- `۵. فازبندی پیاده‌سازی` --references--> `CommercialAdTemplates`  [INFERRED]
  DESIGN_SPEC.md → app/src/main/java/com/dadeyar/studio/data/CommercialAdTemplates.kt
- `[9] تاریخچه تغییرات (`Changelog`)` --references--> `CommercialAdTemplates`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/CommercialAdTemplates.kt

## Import Cycles
- None detected.

## Communities (77 total, 28 thin omitted)

### Community 1 - "ColorTheme"
Cohesion: 0.09
Nodes (22): MotionCanvasRenderer, Particle, BrandingTechTemplates, EduDataTemplates, SocialCtaTemplates, TemplateDrawPrimitives, TypoCompareTemplates, ColorTheme (+14 more)

### Community 3 - "SceneTransitionStyle"
Cohesion: 0.06
Nodes (20): SceneTransitionStyle, CROSS_FADE, CURTAIN_WIPE, CUT, DIP_TO_BLACK, FLASH_WHITE, LIGHT_LEAK, WHIP_PAN_LEFT (+12 more)

### Community 4 - "SceneTemplate"
Cohesion: 0.04
Nodes (57): SceneTemplate, API_PIPELINE_STEPS, APP_MOCKUP_HIGHLIGHT, BAR_CHART_RISING, BEFORE_AFTER_SPLIT, BIG_STAT_COUNTER, BOLD_CTA, BOLD_STATEMENT_STACK (+49 more)

### Community 5 - "CharacterPreset"
Cohesion: 0.06
Nodes (42): AiProviderType, GEMINI, OPENAI_COMPATIBLE, AiTtsMode, AUTO, GEMINI_TTS, OPENAI_SPEECH, CharacterOutfitPresets (+34 more)

### Community 6 - "ImageUpscaleAndReframeEngine.kt"
Cohesion: 0.07
Nodes (19): ImageEnhanceConfig, ImageFitMode, BLUR_BACKDROP, CLEAN_WHITE_PAD, SMART_CROP, STUDIO_DARK_PAD, ImageProcessResult, ImageTargetPreset (+11 more)

### Community 7 - "StudioProject"
Cohesion: 0.15
Nodes (17): ProductAsset, SceneItem, StudioProject, CommercialShotGeneratorDialog(), CommercialTimelineStudio(), CommercialWizardScreen(), WizardStep1Brief(), WizardStep2Character() (+9 more)

### Community 8 - "JalaliDate"
Cohesion: 0.11
Nodes (6): JalaliCalendar, JalaliDate, JalaliDateTime, JalaliDateTimePickerDialog(), TimeStepper(), Phase4MotionAndTemplatesTests

### Community 10 - "StudioStorage"
Cohesion: 0.22
Nodes (6): EnvironmentPreset, SavedVoiceProfile, StudioLibrarySnapshot, StudioStorage, DestinationContent(), MainShellScreen()

### Community 12 - "BgmStyle"
Cohesion: 0.11
Nodes (16): CommercialAdTemplate, CommercialAdTemplates, BgmStyle, ACOUSTIC_CAFE, ENERGETIC_FITNESS, EPIC_CINEMATIC, HIPHOP_URBAN, LOFI_CHILL (+8 more)

### Community 13 - "AiProviderService"
Cohesion: 0.11
Nodes (7): AiThinkingEffort, AUTO, HIGH, LOW, MEDIUM, AiProviderService, GatewayAndMultiModelTests

### Community 16 - "WavUtils"
Cohesion: 0.15
Nodes (4): CommercialAudioAssembler, WavUtils, WavData, MotionBgmSynthesizer

### Community 17 - "MotionScenesAndTemplatesTab"
Cohesion: 0.14
Nodes (10): PreviewAudioPlayer, VoiceRecorder, MotionAiGenerator, MotionEditorColumn(), MotionPreviewColumn(), MotionProjectAndAiTab(), MotionScenesAndTemplatesTab(), MotionStudioScreen() (+2 more)

### Community 19 - "BaleAndEmailReporter"
Cohesion: 0.07
Nodes (17): BaleAndEmailReporter, QualityLogEntry, QualityReportCategory, APP_CRASH, MEDIA_RENDER, SERVICE_UNAVAILABLE, SETTINGS_OR_API, USER_FEEDBACK (+9 more)

### Community 21 - "MotionProject"
Cohesion: 0.30
Nodes (5): ProjectSceneAssembler, BrandOutroConfig, MotionProject, SampleMotionProjects, TimelineEngineTests

### Community 22 - ".exportToGallery"
Cohesion: 0.23
Nodes (4): MotionVideoExporter, EncodedPacket, MotionTimeline, MotionTimelineEntry

### Community 23 - "OmniVoiceSpaceService"
Cohesion: 0.09
Nodes (12): LipSyncVoiceReplacer, VoiceReplacementResult, InstagramPublisher, GatewayRelayConfig, HuggingFaceSpaceResolver, ResolvedSpace, OmniVoiceSpaceService, SeedVcResult (+4 more)

### Community 24 - "مستندات فنی جامع پروژه «داده‌یار استادیو» (`Dadeyar Studio`)"
Cohesion: 0.13
Nodes (14): [0] فهرست هوشمند سرفصل‌ها و نقشه فایل‌ها, [1] معماری کلان، دستگاه هدف و پشته فنی, [2.2] ساختار ماژول‌های `Dadeyar Authenticator`, [2] سیستم لایسنس امنیتی آفلاین و اپلیکیشن `Dadeyar Authenticator`, [3] هسته `Dadeyar Studio`، مدل‌های داده، تنظیمات API و موتورهای صوتی, [4.1] موتور کلون صدا بدون سرور روی تبلت (`HuggingFace OmniVoice`), [4] استودیوهای مستقل (فاز ۲ — تکمیل‌شده), [6] استودیوی موشن‌گرافیک (فاز ۴ — تکمیل‌شده) (+6 more)

### Community 27 - "HomeScreen"
Cohesion: 0.70
Nodes (3): CreateProjectDialog(), HomeScreen(), ProjectRowCard()

### Community 28 - "ToolsHubScreen"
Cohesion: 0.11
Nodes (12): ImageZoomModal(), AboutStudioScreen(), CharacterStudioScreen(), EnvironmentStudioScreen(), ImageUpscaleReframeDialog(), ImageUpscaleStudioScreen(), ProductStudioScreen(), LocalThumbnailImage() (+4 more)

### Community 30 - "AspectRatio"
Cohesion: 0.23
Nodes (3): CommercialScenarioEngine, QualityCheckResult, WizardStep5Scenario()

### Community 31 - "SettingsScreen.kt"
Cohesion: 0.07
Nodes (14): HelpInfoButton(), HelpTopic, API_CHANNELS_OVERVIEW, CHARACTER_IDENTITY_OUTFIT, COLAB_KAGGLE_30SEC, FREE_QUICK_SETUP, GATEWAY_RELAY, QUALITY_CONTROL (+6 more)

### Community 32 - "StudioDestination"
Cohesion: 0.25
Nodes (7): StudioDestination, ABOUT, COMMERCIAL, HOME, MOTION, SETTINGS, TOOLS

### Community 34 - "MultiSourceVideoGenerator"
Cohesion: 0.12
Nodes (13): AspectRatio, LANDSCAPE_16_9, PORTRAIT_9_16, KenBurnsStyle, PAN_LEFT_TO_RIGHT, PAN_RIGHT_TO_LEFT, ZOOM_IN, ZOOM_OUT (+5 more)

### Community 35 - "ToolRoute"
Cohesion: 0.17
Nodes (10): ToolModuleSpec, ToolRoute, AUTO_DUB, CHARACTERS, ENVIRONMENTS, IMAGE_UPSCALE, PRODUCTS, QUALITY_CONTROL (+2 more)

### Community 36 - "MotionModels.kt"
Cohesion: 0.19
Nodes (12): CommentCtaConfig, InstagramPublishMode, AUTO_GRAPH_API, SMART_NOTIFY_REELS, ScheduledPost, ScheduleStatus, CANCELLED, FAILED (+4 more)

### Community 37 - "SceneMediaOverlay"
Cohesion: 0.29
Nodes (3): MediaOverlayRenderer, OverlayTransform, SceneMediaOverlay

### Community 40 - "LicenseCrypto"
Cohesion: 0.05
Nodes (29): MainActivity, LicenseCrypto, LicenseDuration, LIFETIME, ONE_MONTH, ONE_YEAR, THREE_MONTHS, VerificationResult (+21 more)

### Community 41 - "VideoAnalyzer.kt"
Cohesion: 0.23
Nodes (3): VideoAnalyzer, KeyframesResult, AutoDubScreen()

### Community 43 - "TimelineLayoutEngine"
Cohesion: 0.20
Nodes (10): TimelineClipBlock, TimelineLayoutEngine, TimelineSnapshot, formatSec(), StudioTimelineBoard(), SubtitleOverlayTrackCell(), TimelineMainClipCard(), TrackHeaderPill() (+2 more)

### Community 44 - "VoiceCloneScreen"
Cohesion: 0.22
Nodes (4): VoiceStudioVoice, ColabNotebookHelper, VoiceStudioService, SettingsScreen()

### Community 45 - ".parseGradioSse"
Cohesion: 0.20
Nodes (3): GradioSseParser, GradioSseResult, Phase2EnginesTests

### Community 46 - "AppSettings"
Cohesion: 0.20
Nodes (5): AppSettings, CharacterPromptBundle, StudioAiWorkflows, SpeechToTextScreen(), VoiceCloneScreen()

### Community 49 - "AiImageGeneratorService"
Cohesion: 0.16
Nodes (7): AiImageGeneratorService, ApiChannelResolver, ResolvedApiChannel, 1. هویت پروژه و مسیرها, 2. قرارداد فنی کلیدی, 3. وضعیت فازها, Memory — Dadeyar Studio (`داده‌یار استادیو`)

### Community 52 - "MotionBackgroundPattern"
Cohesion: 0.18
Nodes (11): MotionBackgroundPattern, AQUA_DOTS, BRUTALIST_DIAGONAL, CINEMA_SPOTLIGHT, CYBER_GRID, EDITORIAL_FRAME, LUXURY_ART_DECO, MINIMAL_CLEAN (+3 more)

### Community 53 - "DubVoiceMode"
Cohesion: 0.50
Nodes (4): DubVoiceMode, CLONE_CUSTOM, CLONE_ORIGINAL, GEMINI_TTS

### Community 58 - "MotionCtaAndScheduleTab"
Cohesion: 0.20
Nodes (3): InlineVideoPreviewCard(), VideoPreviewModal(), MotionCtaAndScheduleTab()

### Community 62 - "MotionBgmStyle"
Cohesion: 0.40
Nodes (5): MotionBgmStyle, CALM_EDU, MODERN_TECH, NONE, UPBEAT_REELS

### Community 63 - "VoiceEffectPreset"
Cohesion: 0.22
Nodes (7): VoiceEffectPreset, ENERGETIC_AD, NATURAL, RADIO_WARM, SOFT_HALL_ECHO, STUDIO_CRISP, VoiceEffectsProcessor

### Community 64 - "MediaVisualStyle"
Cohesion: 0.22
Nodes (9): MediaVisualStyle, CINEMATIC_VIGNETTE, CIRCLE_BADGE, CLEAN_ROUNDED, CYBER_TINT, GRAYSCALE, NEON_GLOW, POLAROID_GLASS (+1 more)

### Community 65 - "TemplateCategory"
Cohesion: 0.22
Nodes (9): TemplateCategory, AI_TECH, BRANDING_INTRO, COMPARE_VERSUS, CTA_OUTRO, EDUCATION_LISTS, SOCIAL_PRODUCT, STATS_DATA (+1 more)

### Community 66 - "MediaEnterAnim"
Cohesion: 0.25
Nodes (8): MediaEnterAnim, BOUNCE_POP, FADE_IN, ROTATE_IN, SLIDE_LEFT, SLIDE_RIGHT, SLIDE_UP, ZOOM_IN

### Community 67 - "GeminiVoice"
Cohesion: 0.29
Nodes (7): GeminiVoice, AOEDE, CHARON, DESPINA, KORE, ORION, PUCK

### Community 68 - "MediaPlacement"
Cohesion: 0.29
Nodes (7): MediaPlacement, BOTTOM_CARD, CENTER_CARD, FULL_BACKGROUND, TOP_CARD, TOP_LEFT_PIP, TOP_RIGHT_PIP

### Community 69 - "ProjectStage"
Cohesion: 0.33
Nodes (6): ProjectStage, ASSEMBLED, BRIEF, FLOW_IN_PROGRESS, PUBLISHED, SCENARIO_READY

### Community 70 - "VideoGenSource"
Cohesion: 0.33
Nodes (6): VideoGenSource, COLAB_KAGGLE_GPU, HF_FREE_VIDEO_SPACE, OFFLINE_KEN_BURNS, OFFLINE_MOTION_TEMPLATE, VIDEO_API

### Community 71 - "MediaExitAnim"
Cohesion: 0.33
Nodes (6): MediaExitAnim, FADE_OUT, NONE, SLIDE_DOWN, SLIDE_LEFT, ZOOM_OUT

### Community 72 - "MotionVoiceSource"
Cohesion: 0.33
Nodes (6): MotionVoiceSource, GEMINI_TTS, MANUAL_MIC, OFFLINE_ANDROID_TTS, OMNIVOICE_FREE_CLONE, VOICESTUDIO_CLONE

### Community 74 - "TimelineBlockKind"
Cohesion: 0.40
Nodes (5): TimelineBlockKind, BRAND_OUTRO, CTA_PACKSHOT, INTRO, SCENE_CLIP

### Community 75 - "TimelineTrackType"
Cohesion: 0.40
Nodes (5): TimelineTrackType, BGM, SUBTITLE_OVERLAY, VIDEO_MAIN, VOICE_AUDIO

## Knowledge Gaps
- **271 isolated node(s):** `GEMINI`, `OPENAI_COMPATIBLE`, `AUTO`, `LOW`, `MEDIUM` (+266 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 467 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **28 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppSettings` connect `AppSettings` to `CommercialWizardSteps5to8.kt`, `dispatchers`, `SceneTransitionStyle`, `CharacterPreset`, `StudioProject`, `GeminiTtsService`, `StudioStorage`, `AiProviderService`, `MotionScenesAndTemplatesTab`, `BaleAndEmailReporter`, `OmniVoiceSpaceService`, `SettingsScreen.kt`, `HomeScreen`, `ToolsHubScreen`, `[9] تاریخچه تغییرات (`Changelog`)`, `AspectRatio`, `SettingsScreen.kt`, `MultiSourceVideoGenerator`, `ActivationScreen.kt`, `LicenseCrypto`, `VideoAnalyzer.kt`, `VoiceCloneScreen`, `.parseGradioSse`, `AiImageGeneratorService`, `MotionTimelineStudioPanel.kt`, `MotionCtaAndScheduleTab`, `Test`, `MotionTimelineStudioPanel`, `VideoGenSource`, `Test`?**
  _High betweenness centrality (0.113) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `AppSettings` (e.g. with `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` and `[5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`)`) actually correct?**
  _`AppSettings` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `GEMINI`, `OPENAI_COMPATIBLE`, `AUTO` to the rest of the system?**
  _271 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `ColorTheme` be split into smaller, more focused modules?**
  _Cohesion score 0.08736383442265795 - nodes in this community are weakly interconnected._
- **Why does `SceneTemplate` connect `SceneTemplate` to `CommercialWizardSteps5to8.kt`, `ColorTheme`, `MultiSourceVideoGenerator`, `TemplateCategory`, `MotionModels.kt`, `dispatchers`, `MotionAudioMixer.kt`, `MotionTemplatePickerDialog`, `MotionTimelineStudioPanel.kt`, `CommercialVideoMerger.kt`, `MotionProject`, `SettingsScreen.kt`?**
  _High betweenness centrality (0.097) - this node is a cross-community bridge._
- **Should `SceneTransitionStyle` be split into smaller, more focused modules?**
  _Cohesion score 0.062146892655367235 - nodes in this community are weakly interconnected._
- **Why does `ColorTheme` connect `ColorTheme` to `CommercialWizardSteps5to8.kt`, `MultiSourceVideoGenerator`, `dispatchers`, `MotionModels.kt`, `SceneMediaOverlay`, `ActivationScreen.kt`, `MotionAudioMixer.kt`, `MotionTemplatePickerDialog`, `CommercialVideoMerger.kt`, `MotionBackgroundPattern`, `MotionProject`, `مستندات فنی جامع پروژه «داده‌یار استادیو» (`Dadeyar Studio`)`, `SettingsScreen.kt`?**
  _High betweenness centrality (0.075) - this node is a cross-community bridge._