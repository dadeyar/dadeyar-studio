# Graph Report - video-generator  (2026-12-05)

## Corpus Check
- 92 files · ~92,716 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 15 file(s) not represented in the graph (top: .xml 7, .ttf 3, .properties 2)

## Summary
- 1462 nodes · 5349 edges · 62 communities (34 shown, 28 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 106 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `e30af61e`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- MotionStudioScreen.kt
- ColorTheme
- file
- SceneTransitionStyle
- SceneTemplate
- AutoDubScreen
- ImageUpscaleAndReframeEngine.kt
- ToolSectionCard
- JalaliDate
- GeminiVoice
- StudioStorage
- CinematicTransitionEffects.kt
- AppSettings
- AiProviderService
- CardBitmapRenderer.kt
- BgmStyle
- WavUtils
- MotionScenesAndTemplatesTab
- MotionStorage
- BaleAndEmailReporter
- CommercialVideoMerger.kt
- SubjectCompositor.kt
- MotionVideoExporter
- GatewayRelayConfig
- MotionBackgroundPattern
- MediaOverlayRenderer.kt
- [9] تاریخچه تغییرات (`Changelog`)
- [9] تاریخچه تغییرات (`Changelog`)
- StudioProject
- CommercialAdTemplate
- Phase2EnginesTests.kt
- InstagramScheduleWorker.kt
- TemplateCategory
- ToolRoute
- MotionModels.kt
- MainActivity.kt
- Phase4MotionAndTemplatesTests.kt
- Theme.kt
- LicenseCrypto
- VideoAnalyzer.kt
- MotionProject
- Phase4MotionAndTemplatesTests
- MainShellScreen.kt
- VoiceStudioService
- .muxVideoWithDubbedWav
- MotionTemplatePickerDialog
- MediaExitAnim
- .mergeCommercialProject
- MotionVoiceSource
- DubVoiceMode
- MediaVisualStyle
- FlowDownloadsHelper.kt
- SceneAudioChoice
- RawVideoFrameProvider.kt
- MotionBgmStyle

## God Nodes (most connected - your core abstractions)
1. `ColorTheme` - 95 edges
2. `MotionSceneItem` - 85 edges
3. `AppSettings` - 80 edges
4. `SceneTemplate` - 72 edges
5. `StudioStorage` - 62 edges
6. `AiProviderService` - 52 edges
7. `StudioProject` - 45 edges
8. `MotionSceneCardItem` - 41 edges
9. `MotionProject` - 40 edges
10. `AspectRatio` - 34 edges

## Surprising Connections (you probably didn't know these)
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `ProjectType`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `VoiceSource`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `VoiceStudioVoice`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[9] تاریخچه تغییرات (`Changelog`)` --references--> `CharacterPreset`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `۵. فازبندی پیاده‌سازی` --references--> `SceneTransitionStyle`  [INFERRED]
  DESIGN_SPEC.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt

## Import Cycles
- None detected.

## Communities (62 total, 28 thin omitted)

### Community 1 - "ColorTheme"
Cohesion: 0.08
Nodes (25): MotionCanvasRenderer, Particle, BrandingTechTemplates, EduDataTemplates, SocialCtaTemplates, TemplateDrawPrimitives, TypoCompareTemplates, ColorTheme (+17 more)

### Community 3 - "SceneTransitionStyle"
Cohesion: 0.19
Nodes (10): SceneTransitionStyle, CROSS_FADE, CURTAIN_WIPE, CUT, DIP_TO_BLACK, FLASH_WHITE, LIGHT_LEAK, WHIP_PAN_LEFT (+2 more)

### Community 4 - "SceneTemplate"
Cohesion: 0.04
Nodes (57): SceneTemplate, API_PIPELINE_STEPS, APP_MOCKUP_HIGHLIGHT, BAR_CHART_RISING, BEFORE_AFTER_SPLIT, BIG_STAT_COUNTER, BOLD_CTA, BOLD_STATEMENT_STACK (+49 more)

### Community 5 - "AutoDubScreen"
Cohesion: 0.09
Nodes (19): VoiceConfig, VoiceMood, EXCITED, FRIENDLY, LUXURY, OFFICIAL, VoiceSource, FLOW_NATIVE (+11 more)

### Community 6 - "ImageUpscaleAndReframeEngine.kt"
Cohesion: 0.09
Nodes (17): ImageEnhanceConfig, ImageFitMode, BLUR_BACKDROP, CLEAN_WHITE_PAD, SMART_CROP, STUDIO_DARK_PAD, ImageProcessResult, ImageTargetPreset (+9 more)

### Community 7 - "ToolSectionCard"
Cohesion: 0.11
Nodes (17): WizardStep1Brief(), WizardStep2Character(), WizardStep3Product(), WizardStep4Environment(), AboutStudioScreen(), CharacterStudioScreen(), EnvironmentStudioScreen(), ImageUpscaleReframeDialog() (+9 more)

### Community 8 - "JalaliDate"
Cohesion: 0.15
Nodes (5): JalaliCalendar, JalaliDate, JalaliDateTime, JalaliDateTimePickerDialog(), TimeStepper()

### Community 9 - "GeminiVoice"
Cohesion: 0.20
Nodes (10): GeminiVoice, AOEDE, CHARON, DESPINA, KORE, ORION, PUCK, VoiceGender (+2 more)

### Community 12 - "AppSettings"
Cohesion: 0.13
Nodes (13): AppSettings, DubSegment, DubTargetLanguage, ARABIC, ENGLISH, PERSIAN, TURKISH, CharacterPromptBundle (+5 more)

### Community 13 - "AiProviderService"
Cohesion: 0.10
Nodes (8): AiThinkingEffort, AUTO, HIGH, LOW, MEDIUM, MotionAiGenerator, AiProviderService, GatewayAndMultiModelTests

### Community 15 - "BgmStyle"
Cohesion: 0.20
Nodes (6): BgmStyle, LUXURY_WARM, MODERN_TECH, NONE, UPBEAT_COMMERCIAL, BgmSynthesizer

### Community 16 - "WavUtils"
Cohesion: 0.21
Nodes (3): WavData, MotionAudioMixer, MotionBgmSynthesizer

### Community 17 - "MotionScenesAndTemplatesTab"
Cohesion: 0.16
Nodes (12): SavedVoiceProfile, PreviewAudioPlayer, VoiceRecorder, OmniVoiceSpaceService, MotionEditorColumn(), MotionProjectAndAiTab(), MotionScenesAndTemplatesTab(), MotionStudioScreen() (+4 more)

### Community 19 - "BaleAndEmailReporter"
Cohesion: 0.07
Nodes (18): BaleAndEmailReporter, QualityLogEntry, QualityReportCategory, APP_CRASH, MEDIA_RENDER, SERVICE_UNAVAILABLE, SETTINGS_OR_API, USER_FEEDBACK (+10 more)

### Community 23 - "GatewayRelayConfig"
Cohesion: 0.08
Nodes (11): VoiceReplacementResult, InstagramPublisher, GatewayRelayConfig, HuggingFaceSpaceResolver, ResolvedSpace, SeedVcResult, SeedVcService, 1. هویت پروژه و مسیرها (+3 more)

### Community 24 - "MotionBackgroundPattern"
Cohesion: 0.08
Nodes (23): MotionBackgroundPattern, AQUA_DOTS, BRUTALIST_DIAGONAL, CINEMA_SPOTLIGHT, CYBER_GRID, EDITORIAL_FRAME, LUXURY_ART_DECO, MINIMAL_CLEAN (+15 more)

### Community 25 - "MediaOverlayRenderer.kt"
Cohesion: 0.14
Nodes (10): MediaOverlayRenderer, OverlayTransform, MediaPlacement, BOTTOM_CARD, CENTER_CARD, FULL_BACKGROUND, TOP_CARD, TOP_LEFT_PIP (+2 more)

### Community 27 - "[9] تاریخچه تغییرات (`Changelog`)"
Cohesion: 0.20
Nodes (7): CommercialAdTemplate, CommercialAdTemplates, CharacterOutfitPresets, OutfitPreset, AboutAuthorSectionCard(), StudioAboutInfo, [9] تاریخچه تغییرات (`Changelog`)

### Community 30 - "StudioProject"
Cohesion: 0.10
Nodes (31): AiProviderType, GEMINI, OPENAI_COMPATIBLE, AiTtsMode, AUTO, GEMINI_TTS, OPENAI_SPEECH, AspectRatio (+23 more)

### Community 31 - "CommercialAdTemplate"
Cohesion: 0.29
Nodes (6): سند جامع تحلیل و طراحی پروژه «داده‌یار استادیو» (`Dadeyar Studio`), ۱. چشم‌انداز و خط‌های تولید, ۲. قوانین طلایی به‌دست‌آمده از تست عملی Google Flow, ۳. پوشش کامل ویژگی‌های کلیدی (۱ تا ۱۶), ۴. پروتکل رمزنگاری فعال‌سازی (`Dadeyar Authenticator` ↔ `Dadeyar Studio`), ۵. فازبندی پیاده‌سازی

### Community 34 - "TemplateCategory"
Cohesion: 0.22
Nodes (9): TemplateCategory, AI_TECH, BRANDING_INTRO, COMPARE_VERSUS, CTA_OUTRO, EDUCATION_LISTS, SOCIAL_PRODUCT, STATS_DATA (+1 more)

### Community 35 - "ToolRoute"
Cohesion: 0.20
Nodes (10): ToolRoute, ABOUT, AUTO_DUB, CHARACTERS, ENVIRONMENTS, IMAGE_UPSCALE, PRODUCTS, QUALITY_CONTROL (+2 more)

### Community 36 - "MotionModels.kt"
Cohesion: 0.11
Nodes (20): CommentCtaConfig, InstagramPublishMode, AUTO_GRAPH_API, SMART_NOTIFY_REELS, MediaEnterAnim, BOUNCE_POP, FADE_IN, ROTATE_IN (+12 more)

### Community 37 - "MainActivity.kt"
Cohesion: 0.13
Nodes (13): MainActivity, ActivationOutcome, Failure, Success, LicenseManager, LicenseStateStore, LicenseStatus, Active (+5 more)

### Community 40 - "LicenseCrypto"
Cohesion: 0.07
Nodes (15): LicenseCrypto, LicenseDuration, LIFETIME, ONE_MONTH, ONE_YEAR, THREE_MONTHS, VerificationResult, AlreadyUsed (+7 more)

### Community 43 - "MotionProject"
Cohesion: 0.31
Nodes (4): ProjectSceneAssembler, BrandOutroConfig, MotionProject, SampleMotionProjects

### Community 45 - "MainShellScreen.kt"
Cohesion: 0.10
Nodes (13): ProjectType, COMMERCIAL_AD, MOTION_GRAPHICS, CreateProjectDialog(), HomeScreen(), ProjectRowCard(), DestinationContent(), StudioDestination (+5 more)

### Community 46 - "VoiceStudioService"
Cohesion: 0.30
Nodes (3): VoiceStudioVoice, VoiceStudioService, SettingsScreen()

### Community 49 - "MediaExitAnim"
Cohesion: 0.33
Nodes (6): MediaExitAnim, FADE_OUT, NONE, SLIDE_DOWN, SLIDE_LEFT, ZOOM_OUT

### Community 52 - "MotionVoiceSource"
Cohesion: 0.40
Nodes (5): MotionVoiceSource, GEMINI_TTS, MANUAL_MIC, OMNIVOICE_FREE_CLONE, VOICESTUDIO_CLONE

### Community 53 - "DubVoiceMode"
Cohesion: 0.50
Nodes (4): DubVoiceMode, CLONE_CUSTOM, CLONE_ORIGINAL, GEMINI_TTS

### Community 57 - "MediaVisualStyle"
Cohesion: 0.22
Nodes (9): MediaVisualStyle, CINEMATIC_VIGNETTE, CIRCLE_BADGE, CLEAN_ROUNDED, CYBER_TINT, GRAYSCALE, NEON_GLOW, POLAROID_GLASS (+1 more)

### Community 59 - "SceneAudioChoice"
Cohesion: 0.50
Nodes (4): SceneAudioChoice, CLONED_SYNCED, CUSTOM_VOICEOVER, FLOW_ORIGINAL

### Community 62 - "MotionBgmStyle"
Cohesion: 0.40
Nodes (5): MotionBgmStyle, CALM_EDU, MODERN_TECH, NONE, UPBEAT_REELS

## Knowledge Gaps
- **230 isolated node(s):** `GEMINI`, `OPENAI_COMPATIBLE`, `AUTO`, `LOW`, `MEDIUM` (+225 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 399 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **28 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppSettings` connect `AppSettings` to `MotionStudioScreen.kt`, `Phase2EnginesTests.kt`, `file`, `SceneTransitionStyle`, `AutoDubScreen`, `MainActivity.kt`, `ToolSectionCard`, `Phase4MotionAndTemplatesTests.kt`, `StudioStorage`, `MotionAudioMixer.kt`, `AiProviderService`, `MainShellScreen.kt`, `VoiceStudioService`, `MotionScenesAndTemplatesTab`, `MotionStorage`, `BaleAndEmailReporter`, `GatewayRelayConfig`, `StudioProject`?**
  _High betweenness centrality (0.095) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `AppSettings` (e.g. with `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` and `[5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`)`) actually correct?**
  _`AppSettings` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `GEMINI`, `OPENAI_COMPATIBLE`, `AUTO` to the rest of the system?**
  _230 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `MotionStudioScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.05378659693380505 - nodes in this community are weakly interconnected._
- **Why does `ColorTheme` connect `ColorTheme` to `MotionStudioScreen.kt`, `file`, `MotionModels.kt`, `Phase4MotionAndTemplatesTests.kt`, `MotionProject`, `MotionTemplatePickerDialog`, `MotionBackgroundPattern`, `MediaOverlayRenderer.kt`?**
  _High betweenness centrality (0.070) - this node is a cross-community bridge._
- **Should `ColorTheme` be split into smaller, more focused modules?**
  _Cohesion score 0.07822390174775626 - nodes in this community are weakly interconnected._
- **Why does `StudioStorage` connect `StudioStorage` to `MotionStudioScreen.kt`, `InstagramScheduleWorker.kt`, `MainActivity.kt`, `AutoDubScreen`, `ToolSectionCard`, `AppSettings`, `MainShellScreen.kt`, `MotionStorage`, `BaleAndEmailReporter`, `StudioProject`?**
  _High betweenness centrality (0.056) - this node is a cross-community bridge._