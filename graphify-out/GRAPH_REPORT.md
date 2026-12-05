# Graph Report - video-generator  (2026-12-06)

## Corpus Check
- 104 files · ~113,828 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 16 file(s) not represented in the graph (top: .xml 7, .ttf 3, .properties 2)

## Summary
- 1630 nodes · 6308 edges · 63 communities (42 shown, 21 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 127 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `6132a441`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- ColorTheme
- SceneTransitionStyle
- SceneTemplate
- StudioProject
- ImageUpscaleAndReframeEngine.kt
- StudioProject
- JalaliDate
- GeminiTtsService
- StudioStorage
- MotionVideoExporter.kt
- ProductAsset
- AiProviderService
- SubjectCompositor.kt
- .replaceClipVoice
- WavUtils
- MotionScenesAndTemplatesTab
- MotionProject
- BaleAndEmailReporter
- HuggingFaceSpaceResolver
- .exportToGallery
- GatewayRelayConfig
- MotionBackgroundPattern
- StudioTimelineBoard.kt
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
- MediaOverlayRenderer.kt
- BaleAndEmailReporter.kt
- ActivationScreen.kt
- LicenseCrypto
- VideoAnalyzer.kt
- MotionAudioMixer.kt
- TimelineLayoutEngine
- VoiceCloneScreen
- [9] تاریخچه تغییرات (`Changelog`)
- AppSettings
- AutoDubScreen
- MotionTemplatePickerDialog
- AspectRatio
- .renderKenBurnsShotMp4
- DubTargetLanguage
- DubVoiceMode
- FlowDownloadsHelper.kt
- .generateMono44100
- AppSettings
- RawVideoFrameProvider.kt
- MotionBgmStyle
- AboutStudioScreen

## God Nodes (most connected - your core abstractions)
1. `AppSettings` - 109 edges
2. `ColorTheme` - 100 edges
3. `MotionSceneItem` - 90 edges
4. `SceneTemplate` - 78 edges
5. `StudioStorage` - 66 edges
6. `AiProviderService` - 54 edges
7. `StudioProject` - 53 edges
8. `MotionProject` - 47 edges
9. `AspectRatio` - 46 edges
10. `MotionSceneCardItem` - 41 edges

## Surprising Connections (you probably didn't know these)
- `[5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`)` --references--> `AppSettings`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[4.1] موتور کلون صدا بدون سرور روی تبلت (`HuggingFace OmniVoice`)` --references--> `OmniVoiceSpaceService`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/network/OmniVoiceSpaceService.kt
- `[9] تاریخچه تغییرات (`Changelog`)` --references--> `AiThinkingEffort`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `AspectRatio`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `VoiceStudioVoice`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt

## Import Cycles
- None detected.

## Communities (63 total, 21 thin omitted)

### Community 1 - "ColorTheme"
Cohesion: 0.09
Nodes (22): MotionCanvasRenderer, Particle, BrandingTechTemplates, EduDataTemplates, SocialCtaTemplates, TemplateDrawPrimitives, TypoCompareTemplates, ColorTheme (+14 more)

### Community 3 - "SceneTransitionStyle"
Cohesion: 0.05
Nodes (24): CommercialAdTemplate, CommercialAdTemplates, SceneTransitionStyle, CROSS_FADE, CURTAIN_WIPE, CUT, DIP_TO_BLACK, FLASH_WHITE (+16 more)

### Community 4 - "SceneTemplate"
Cohesion: 0.04
Nodes (57): SceneTemplate, API_PIPELINE_STEPS, APP_MOCKUP_HIGHLIGHT, BAR_CHART_RISING, BEFORE_AFTER_SPLIT, BIG_STAT_COUNTER, BOLD_CTA, BOLD_STATEMENT_STACK (+49 more)

### Community 5 - "StudioProject"
Cohesion: 0.09
Nodes (32): AiProviderType, GEMINI, OPENAI_COMPATIBLE, DubSegment, EnvironmentPreset, ProjectStage, ASSEMBLED, BRIEF (+24 more)

### Community 6 - "ImageUpscaleAndReframeEngine.kt"
Cohesion: 0.09
Nodes (18): ImageEnhanceConfig, ImageFitMode, BLUR_BACKDROP, CLEAN_WHITE_PAD, SMART_CROP, STUDIO_DARK_PAD, ImageProcessResult, ImageTargetPreset (+10 more)

### Community 7 - "StudioProject"
Cohesion: 0.20
Nodes (13): StudioProject, CommercialWizardScreen(), WizardStep1Brief(), WizardStep2Character(), WizardStep3Product(), WizardStep4Environment(), WizardStep6FlowShots(), WizardStep7AudioAndLipSync() (+5 more)

### Community 8 - "JalaliDate"
Cohesion: 0.12
Nodes (6): JalaliCalendar, JalaliDate, JalaliDateTime, JalaliDateTimePickerDialog(), TimeStepper(), Phase4MotionAndTemplatesTests

### Community 9 - "GeminiTtsService"
Cohesion: 0.16
Nodes (8): GeminiVoice, AOEDE, CHARON, DESPINA, KORE, ORION, PUCK, GeminiTtsService

### Community 10 - "StudioStorage"
Cohesion: 0.17
Nodes (6): SavedVoiceProfile, StudioLibrarySnapshot, StudioStorage, DestinationContent(), MainShellScreen(), CharacterStudioScreen()

### Community 12 - "ProductAsset"
Cohesion: 0.10
Nodes (19): BgmStyle, LUXURY_WARM, MODERN_TECH, NONE, UPBEAT_COMMERCIAL, ProductAsset, SceneAudioChoice, CLONED_SYNCED (+11 more)

### Community 13 - "AiProviderService"
Cohesion: 0.11
Nodes (7): AiThinkingEffort, AUTO, HIGH, LOW, MEDIUM, AiProviderService, GatewayAndMultiModelTests

### Community 15 - ".replaceClipVoice"
Cohesion: 0.36
Nodes (3): LipSyncVoiceReplacer, VoiceReplacementResult, SeedVcService

### Community 17 - "MotionScenesAndTemplatesTab"
Cohesion: 0.15
Nodes (8): PreviewAudioPlayer, VoiceRecorder, MotionAiGenerator, MotionEditorColumn(), MotionProjectAndAiTab(), MotionScenesAndTemplatesTab(), MotionThemesAndTransitionsTab(), ScheduledPostItemAlias

### Community 18 - "MotionProject"
Cohesion: 0.14
Nodes (4): MotionProject, SampleMotionProjects, MotionStorage, MotionCtaAndScheduleTab()

### Community 19 - "BaleAndEmailReporter"
Cohesion: 0.08
Nodes (12): BaleAndEmailReporter, QualityLogEntry, QualitySeverity, CRITICAL, ERROR, INFO, WARNING, QualityTelemetryStorage (+4 more)

### Community 21 - "HuggingFaceSpaceResolver"
Cohesion: 0.19
Nodes (6): HuggingFaceSpaceResolver, ResolvedSpace, 1. هویت پروژه و مسیرها, 2. قرارداد فنی کلیدی, 3. وضعیت فازها, Memory — Dadeyar Studio (`داده‌یار استادیو`)

### Community 22 - ".exportToGallery"
Cohesion: 0.16
Nodes (8): MotionVideoExporter, EncodedPacket, ProjectSceneAssembler, BrandOutroConfig, MotionTimeline, MotionTimelineEntry, MotionPreviewColumn(), MotionStudioScreen()

### Community 23 - "GatewayRelayConfig"
Cohesion: 0.16
Nodes (4): InstagramPublisher, GatewayRelayConfig, OmniVoiceSpaceService, SeedVcResult

### Community 24 - "MotionBackgroundPattern"
Cohesion: 0.05
Nodes (37): MotionBackgroundPattern, AQUA_DOTS, BRUTALIST_DIAGONAL, CINEMA_SPOTLIGHT, CYBER_GRID, EDITORIAL_FRAME, LUXURY_ART_DECO, MINIMAL_CLEAN (+29 more)

### Community 27 - "HomeScreen"
Cohesion: 0.33
Nodes (4): CreateProjectDialog(), HomeScreen(), ProjectRowCard(), QuickStartCard()

### Community 28 - "ToolsHubScreen"
Cohesion: 0.15
Nodes (6): ProductImageEnhancer, EnvironmentStudioScreen(), ProductStudioScreen(), SpeechToTextScreen(), ToolStudioScaffold(), ToolsHubScreen()

### Community 30 - "AspectRatio"
Cohesion: 0.18
Nodes (6): CharacterOutfitPresets, CharacterPreset, OutfitPreset, CommercialScenarioEngine, QualityCheckResult, WizardStep5Scenario()

### Community 31 - "SettingsScreen.kt"
Cohesion: 0.07
Nodes (14): HelpInfoButton(), HelpTopic, API_CHANNELS_OVERVIEW, CHARACTER_IDENTITY_OUTFIT, COLAB_KAGGLE_30SEC, FREE_QUICK_SETUP, GATEWAY_RELAY, QUALITY_CONTROL (+6 more)

### Community 32 - "StudioDestination"
Cohesion: 0.25
Nodes (7): StudioDestination, ABOUT, COMMERCIAL, HOME, MOTION, SETTINGS, TOOLS

### Community 34 - "MultiSourceVideoGenerator"
Cohesion: 0.26
Nodes (3): MultiSourceVideoGenerator, ParsedVideoResponse, VideoGenResult

### Community 35 - "ToolRoute"
Cohesion: 0.17
Nodes (10): ToolModuleSpec, ToolRoute, AUTO_DUB, CHARACTERS, ENVIRONMENTS, IMAGE_UPSCALE, PRODUCTS, QUALITY_CONTROL (+2 more)

### Community 36 - "MotionModels.kt"
Cohesion: 0.14
Nodes (17): CommentCtaConfig, InstagramPublishMode, AUTO_GRAPH_API, SMART_NOTIFY_REELS, MotionVoiceSource, GEMINI_TTS, MANUAL_MIC, OMNIVOICE_FREE_CLONE (+9 more)

### Community 37 - "MediaOverlayRenderer.kt"
Cohesion: 0.06
Nodes (33): MediaOverlayRenderer, OverlayTransform, MediaEnterAnim, BOUNCE_POP, FADE_IN, ROTATE_IN, SLIDE_LEFT, SLIDE_RIGHT (+25 more)

### Community 38 - "BaleAndEmailReporter.kt"
Cohesion: 0.11
Nodes (6): QualityReportCategory, APP_CRASH, MEDIA_RENDER, SERVICE_UNAVAILABLE, SETTINGS_OR_API, USER_FEEDBACK

### Community 40 - "LicenseCrypto"
Cohesion: 0.06
Nodes (27): MainActivity, LicenseCrypto, LicenseDuration, LIFETIME, ONE_MONTH, ONE_YEAR, THREE_MONTHS, VerificationResult (+19 more)

### Community 42 - "MotionAudioMixer.kt"
Cohesion: 0.20
Nodes (3): CommercialAudioAssembler, DubTrackAssembler, WavUtils

### Community 43 - "TimelineLayoutEngine"
Cohesion: 0.12
Nodes (15): TimelineBlockKind, BRAND_OUTRO, CTA_PACKSHOT, INTRO, SCENE_CLIP, TimelineClipBlock, TimelineLayoutEngine, TimelineSnapshot (+7 more)

### Community 44 - "VoiceCloneScreen"
Cohesion: 0.25
Nodes (4): VoiceStudioVoice, VoiceStudioService, SettingsScreen(), VoiceCloneScreen()

### Community 45 - "[9] تاریخچه تغییرات (`Changelog`)"
Cohesion: 0.19
Nodes (7): AiTtsMode, AUTO, GEMINI_TTS, OPENAI_SPEECH, StudioAboutInfo, Phase2EnginesTests, [9] تاریخچه تغییرات (`Changelog`)

### Community 46 - "AppSettings"
Cohesion: 0.23
Nodes (5): VoiceGender, FEMALE, MALE, CharacterPromptBundle, StudioAiWorkflows

### Community 48 - "MotionTemplatePickerDialog"
Cohesion: 0.31
Nodes (3): TemplatePreviewCatalog, MotionTemplatePickerDialog(), MotionTimelineStudioPanel()

### Community 49 - "AspectRatio"
Cohesion: 0.33
Nodes (4): AspectRatio, LANDSCAPE_16_9, PORTRAIT_9_16, AiImageGeneratorService

### Community 50 - ".renderKenBurnsShotMp4"
Cohesion: 0.23
Nodes (7): KenBurnsStyle, PAN_LEFT_TO_RIGHT, PAN_RIGHT_TO_LEFT, ZOOM_IN, ZOOM_OUT, KenBurnsMatrix, OfflineShotGenerator

### Community 52 - "DubTargetLanguage"
Cohesion: 0.40
Nodes (5): DubTargetLanguage, ARABIC, ENGLISH, PERSIAN, TURKISH

### Community 53 - "DubVoiceMode"
Cohesion: 0.50
Nodes (4): DubVoiceMode, CLONE_CUSTOM, CLONE_ORIGINAL, GEMINI_TTS

### Community 59 - "AppSettings"
Cohesion: 0.14
Nodes (10): AppSettings, VideoGenSource, COLAB_KAGGLE_GPU, HF_FREE_VIDEO_SPACE, OFFLINE_KEN_BURNS, OFFLINE_MOTION_TEMPLATE, VIDEO_API, ApiChannelResolver (+2 more)

### Community 62 - "MotionBgmStyle"
Cohesion: 0.24
Nodes (7): MotionAudioMixer, MotionBgmSynthesizer, MotionBgmStyle, CALM_EDU, MODERN_TECH, NONE, UPBEAT_REELS

## Knowledge Gaps
- **257 isolated node(s):** `GEMINI`, `OPENAI_COMPATIBLE`, `AUTO`, `LOW`, `MEDIUM` (+252 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 438 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **21 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppSettings` connect `AppSettings` to `CommercialWizardSteps5to8.kt`, `dispatchers`, `SceneTransitionStyle`, `StudioProject`, `StudioProject`, `GeminiTtsService`, `StudioStorage`, `ProductAsset`, `AiProviderService`, `.replaceClipVoice`, `WavUtils`, `MotionScenesAndTemplatesTab`, `MotionProject`, `BaleAndEmailReporter`, `.exportToGallery`, `MotionBackgroundPattern`, `SettingsScreen.kt`, `HomeScreen`, `ToolsHubScreen`, `AspectRatio`, `SettingsScreen.kt`, `MultiSourceVideoGenerator`, `BaleAndEmailReporter.kt`, `ActivationScreen.kt`, `LicenseCrypto`, `MotionAudioMixer.kt`, `VoiceCloneScreen`, `[9] تاریخچه تغییرات (`Changelog`)`, `AppSettings`, `MotionTemplatePickerDialog`, `AspectRatio`?**
  _High betweenness centrality (0.111) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `AppSettings` (e.g. with `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` and `[5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`)`) actually correct?**
  _`AppSettings` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `GEMINI`, `OPENAI_COMPATIBLE`, `AUTO` to the rest of the system?**
  _257 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `CommercialWizardSteps5to8.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.12515090543259558 - nodes in this community are weakly interconnected._
- **Why does `SceneTemplate` connect `SceneTemplate` to `CommercialWizardSteps5to8.kt`, `ColorTheme`, `dispatchers`, `MultiSourceVideoGenerator`, `MotionModels.kt`, `MotionAudioMixer.kt`, `MotionTemplatePickerDialog`, `.renderKenBurnsShotMp4`, `CommercialVideoMerger.kt`, `.exportToGallery`, `MotionBackgroundPattern`, `SettingsScreen.kt`?**
  _High betweenness centrality (0.079) - this node is a cross-community bridge._
- **Should `ColorTheme` be split into smaller, more focused modules?**
  _Cohesion score 0.087893864013267 - nodes in this community are weakly interconnected._
- **Why does `ColorTheme` connect `ColorTheme` to `CommercialWizardSteps5to8.kt`, `dispatchers`, `MultiSourceVideoGenerator`, `MotionModels.kt`, `MediaOverlayRenderer.kt`, `MotionAudioMixer.kt`, `MotionTemplatePickerDialog`, `.renderKenBurnsShotMp4`, `MotionProject`, `CommercialVideoMerger.kt`, `MotionBackgroundPattern`, `SettingsScreen.kt`?**
  _High betweenness centrality (0.075) - this node is a cross-community bridge._