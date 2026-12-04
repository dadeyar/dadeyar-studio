# Graph Report - video-generator  (2026-12-05)

## Corpus Check
- 90 files · ~88,531 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 15 file(s) not represented in the graph (top: .xml 7, .ttf 3, .properties 2)

## Summary
- 1415 nodes · 5149 edges · 63 communities (37 shown, 26 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 106 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `4dd97e0c`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- MotionStudioScreen.kt
- ColorTheme
- LicenseStatus
- SceneTemplate
- GeminiTtsService
- ImageUpscaleAndReframeEngine.kt
- ToolSectionCard
- JalaliDate
- StudioProject
- StudioStorage
- CinematicTransitionEffects.kt
- AppSettings
- AiProviderService
- CardBitmapRenderer.kt
- Phase4MotionAndTemplatesTests.kt
- WavUtils
- MotionScenesAndTemplatesTab
- MotionStorage
- BaleAndEmailReporter
- SubjectCompositor.kt
- .exportToGallery
- HuggingFaceSpaceResolver
- MotionBackgroundPattern
- MediaOverlayRenderer.kt
- MotionVideoExporter.kt
- ScheduleStatus
- .convertVoicePreservingTiming
- [9] تاریخچه تغییرات (`Changelog`)
- CommercialScenarioEngine.kt
- CommercialAdTemplate
- OmniVoiceSpaceService
- InstagramScheduleWorker.kt
- DadeyarStudioCoreTests.kt
- ToolRoute
- MotionModels.kt
- MainActivity.kt
- HomeScreen
- Theme.kt
- LicenseCrypto
- VideoAnalyzer.kt
- MotionAudioMixer.kt
- MotionProject
- Phase4MotionAndTemplatesTests
- StudioDestination
- VoiceStudioService
- MotionTemplatePickerDialog
- MotionBackgroundPattern
- .mergeCommercialProject
- ProductImageEnhancer.kt
- DubVoiceMode
- MediaVisualStyle
- FlowDownloadsHelper.kt
- MediaPlacement
- ExportResult
- RawVideoFrameProvider.kt
- MotionBgmStyle

## God Nodes (most connected - your core abstractions)
1. `ColorTheme` - 95 edges
2. `MotionSceneItem` - 85 edges
3. `SceneTemplate` - 72 edges
4. `AppSettings` - 68 edges
5. `StudioStorage` - 62 edges
6. `StudioProject` - 45 edges
7. `MotionSceneCardItem` - 41 edges
8. `MotionProject` - 40 edges
9. `AiProviderService` - 38 edges
10. `AspectRatio` - 34 edges

## Surprising Connections (you probably didn't know these)
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `VoiceStudioVoice`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `CharacterPreset`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[9] تاریخچه تغییرات (`Changelog`)` --references--> `CharacterPreset`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[9] تاریخچه تغییرات (`Changelog`)` --references--> `CharacterOutfitPresets`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `EnvironmentPreset`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt

## Import Cycles
- None detected.

## Communities (63 total, 26 thin omitted)

### Community 1 - "ColorTheme"
Cohesion: 0.09
Nodes (22): MotionCanvasRenderer, Particle, BrandingTechTemplates, EduDataTemplates, SocialCtaTemplates, TemplateDrawPrimitives, TypoCompareTemplates, ColorTheme (+14 more)

### Community 3 - "LicenseStatus"
Cohesion: 0.12
Nodes (14): LicenseDuration, LIFETIME, ONE_MONTH, ONE_YEAR, THREE_MONTHS, VerificationResult, AlreadyUsed, InvalidOrExpired (+6 more)

### Community 4 - "SceneTemplate"
Cohesion: 0.04
Nodes (57): SceneTemplate, API_PIPELINE_STEPS, APP_MOCKUP_HIGHLIGHT, BAR_CHART_RISING, BEFORE_AFTER_SPLIT, BIG_STAT_COUNTER, BOLD_CTA, BOLD_STATEMENT_STACK (+49 more)

### Community 5 - "GeminiTtsService"
Cohesion: 0.19
Nodes (8): VoiceConfig, VoiceMood, EXCITED, FRIENDLY, LUXURY, OFFICIAL, GeminiTtsService, AutoDubScreen()

### Community 6 - "ImageUpscaleAndReframeEngine.kt"
Cohesion: 0.09
Nodes (17): ImageEnhanceConfig, ImageFitMode, BLUR_BACKDROP, CLEAN_WHITE_PAD, SMART_CROP, STUDIO_DARK_PAD, ImageProcessResult, ImageTargetPreset (+9 more)

### Community 7 - "ToolSectionCard"
Cohesion: 0.11
Nodes (20): CharacterPreset, ProductAsset, CommercialWizardScreen(), WizardStep1Brief(), WizardStep2Character(), WizardStep3Product(), WizardStep4Environment(), WizardStep8OutroAndMerge() (+12 more)

### Community 8 - "JalaliDate"
Cohesion: 0.15
Nodes (5): JalaliCalendar, JalaliDate, JalaliDateTime, JalaliDateTimePickerDialog(), TimeStepper()

### Community 9 - "StudioProject"
Cohesion: 0.06
Nodes (51): AiProviderType, GEMINI, OPENAI_COMPATIBLE, AspectRatio, LANDSCAPE_16_9, PORTRAIT_9_16, CharacterOutfitPresets, DubSegment (+43 more)

### Community 10 - "StudioStorage"
Cohesion: 0.20
Nodes (7): EnvironmentPreset, SavedVoiceProfile, StudioLibrarySnapshot, StudioStorage, WizardStep7AudioAndLipSync(), DestinationContent(), MainShellScreen()

### Community 11 - "CinematicTransitionEffects.kt"
Cohesion: 0.11
Nodes (12): SceneTransitionStyle, CROSS_FADE, CURTAIN_WIPE, CUT, DIP_TO_BLACK, FLASH_WHITE, LIGHT_LEAK, WHIP_PAN_LEFT (+4 more)

### Community 12 - "AppSettings"
Cohesion: 0.17
Nodes (7): AppSettings, CharacterPromptBundle, StudioAiWorkflows, SpeechToTextScreen(), VoiceCloneScreen(), [5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`), [5] استودیوی تبلیغاتی گام‌به‌گام (فاز ۳ — تکمیل‌شده)

### Community 15 - "Phase4MotionAndTemplatesTests.kt"
Cohesion: 0.13
Nodes (12): CommercialAdTemplate, CommercialAdTemplates, BgmStyle, LUXURY_WARM, MODERN_TECH, NONE, UPBEAT_COMMERCIAL, BgmSynthesizer (+4 more)

### Community 16 - "WavUtils"
Cohesion: 0.17
Nodes (4): WavUtils, WavData, MotionAudioMixer, MotionBgmSynthesizer

### Community 17 - "MotionScenesAndTemplatesTab"
Cohesion: 0.16
Nodes (9): PreviewAudioPlayer, VoiceRecorder, MotionAiGenerator, MotionEditorColumn(), MotionProjectAndAiTab(), MotionScenesAndTemplatesTab(), MotionStudioScreen(), MotionThemesAndTransitionsTab() (+1 more)

### Community 18 - "MotionStorage"
Cohesion: 0.14
Nodes (5): ScheduledPost, InstagramPublisher, MotionStorage, InstagramScheduleWorker, MotionCtaAndScheduleTab()

### Community 19 - "BaleAndEmailReporter"
Cohesion: 0.07
Nodes (18): BaleAndEmailReporter, QualityLogEntry, QualityReportCategory, APP_CRASH, MEDIA_RENDER, SERVICE_UNAVAILABLE, SETTINGS_OR_API, USER_FEEDBACK (+10 more)

### Community 22 - ".exportToGallery"
Cohesion: 0.18
Nodes (5): MotionVideoExporter, EncodedPacket, MotionTimeline, MotionTimelineEntry, MotionPreviewColumn()

### Community 23 - "HuggingFaceSpaceResolver"
Cohesion: 0.18
Nodes (6): HuggingFaceSpaceResolver, ResolvedSpace, 1. هویت پروژه و مسیرها, 2. قرارداد فنی کلیدی, 3. وضعیت فازها, Memory — Dadeyar Studio (`داده‌یار استادیو`)

### Community 24 - "MotionBackgroundPattern"
Cohesion: 0.09
Nodes (21): TemplateCategory, AI_TECH, BRANDING_INTRO, COMPARE_VERSUS, CTA_OUTRO, EDUCATION_LISTS, SOCIAL_PRODUCT, STATS_DATA (+13 more)

### Community 27 - "ScheduleStatus"
Cohesion: 0.29
Nodes (7): ScheduleStatus, CANCELLED, FAILED, PUBLISHED, READY_FOR_TAP, RUNNING, SCHEDULED

### Community 28 - ".convertVoicePreservingTiming"
Cohesion: 0.25
Nodes (4): LipSyncVoiceReplacer, VoiceReplacementResult, SeedVcResult, SeedVcService

### Community 30 - "CommercialScenarioEngine.kt"
Cohesion: 0.21
Nodes (4): CommercialScenarioEngine, QualityCheckResult, WizardStep5Scenario(), WizardStep6FlowShots()

### Community 31 - "CommercialAdTemplate"
Cohesion: 0.29
Nodes (6): سند جامع تحلیل و طراحی پروژه «داده‌یار استادیو» (`Dadeyar Studio`), ۱. چشم‌انداز و خط‌های تولید, ۲. قوانین طلایی به‌دست‌آمده از تست عملی Google Flow, ۳. پوشش کامل ویژگی‌های کلیدی (۱ تا ۱۶), ۴. پروتکل رمزنگاری فعال‌سازی (`Dadeyar Authenticator` ↔ `Dadeyar Studio`), ۵. فازبندی پیاده‌سازی

### Community 32 - "OmniVoiceSpaceService"
Cohesion: 0.17
Nodes (5): OmniVoiceSpaceService, Phase2EnginesTests, [4.1] موتور کلون صدا بدون سرور روی تبلت (`HuggingFace OmniVoice`), [4.2] ماژول‌های جدید فاز ۲ (`engine/`, `network/`, `ui/screens/tools/`), [4] استودیوهای مستقل (فاز ۲ — تکمیل‌شده)

### Community 34 - "DadeyarStudioCoreTests.kt"
Cohesion: 0.25
Nodes (6): FileLicenseStateStore, LicenseManager, LicenseStateStore, PersistedLicenseState, DadeyarStudioCoreTests, InMemoryLicenseStore

### Community 35 - "ToolRoute"
Cohesion: 0.20
Nodes (10): ToolRoute, ABOUT, AUTO_DUB, CHARACTERS, ENVIRONMENTS, IMAGE_UPSCALE, PRODUCTS, QUALITY_CONTROL (+2 more)

### Community 36 - "MotionModels.kt"
Cohesion: 0.10
Nodes (24): CommentCtaConfig, InstagramPublishMode, AUTO_GRAPH_API, SMART_NOTIFY_REELS, MediaEnterAnim, BOUNCE_POP, FADE_IN, ROTATE_IN (+16 more)

### Community 37 - "MainActivity.kt"
Cohesion: 0.19
Nodes (6): MainActivity, ActivationOutcome, Failure, Success, SplashScreenOverlay(), ActivationScreen()

### Community 38 - "HomeScreen"
Cohesion: 0.33
Nodes (4): CreateProjectDialog(), HomeScreen(), ProjectRowCard(), QuickStartCard()

### Community 43 - "MotionProject"
Cohesion: 0.24
Nodes (4): ProjectSceneAssembler, BrandOutroConfig, MotionProject, SampleMotionProjects

### Community 45 - "StudioDestination"
Cohesion: 0.29
Nodes (6): StudioDestination, COMMERCIAL, HOME, MOTION, SETTINGS, TOOLS

### Community 46 - "VoiceStudioService"
Cohesion: 0.34
Nodes (3): VoiceStudioVoice, VoiceStudioService, SettingsScreen()

### Community 49 - "MotionBackgroundPattern"
Cohesion: 0.18
Nodes (11): MotionBackgroundPattern, AQUA_DOTS, BRUTALIST_DIAGONAL, CINEMA_SPOTLIGHT, CYBER_GRID, EDITORIAL_FRAME, LUXURY_ART_DECO, MINIMAL_CLEAN (+3 more)

### Community 53 - "DubVoiceMode"
Cohesion: 0.50
Nodes (4): DubVoiceMode, CLONE_CUSTOM, CLONE_ORIGINAL, GEMINI_TTS

### Community 57 - "MediaVisualStyle"
Cohesion: 0.22
Nodes (9): MediaVisualStyle, CINEMATIC_VIGNETTE, CIRCLE_BADGE, CLEAN_ROUNDED, CYBER_TINT, GRAYSCALE, NEON_GLOW, POLAROID_GLASS (+1 more)

### Community 59 - "MediaPlacement"
Cohesion: 0.29
Nodes (7): MediaPlacement, BOTTOM_CARD, CENTER_CARD, FULL_BACKGROUND, TOP_CARD, TOP_LEFT_PIP, TOP_RIGHT_PIP

### Community 62 - "MotionBgmStyle"
Cohesion: 0.40
Nodes (5): MotionBgmStyle, CALM_EDU, MODERN_TECH, NONE, UPBEAT_REELS

## Knowledge Gaps
- **223 isolated node(s):** `GEMINI`, `OPENAI_COMPATIBLE`, `PORTRAIT_9_16`, `LANDSCAPE_16_9`, `COMMERCIAL_AD` (+218 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 390 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **26 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppSettings` connect `AppSettings` to `MotionStudioScreen.kt`, `file`, `GeminiTtsService`, `ToolSectionCard`, `StudioProject`, `StudioStorage`, `CinematicTransitionEffects.kt`, `AiProviderService`, `Phase4MotionAndTemplatesTests.kt`, `MotionScenesAndTemplatesTab`, `MotionStorage`, `BaleAndEmailReporter`, `.convertVoicePreservingTiming`, `CommercialScenarioEngine.kt`, `OmniVoiceSpaceService`, `DadeyarStudioCoreTests.kt`, `HomeScreen`, `VoiceStudioService`, `file`?**
  _High betweenness centrality (0.083) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `AppSettings` (e.g. with `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` and `[5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`)`) actually correct?**
  _`AppSettings` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `GEMINI`, `OPENAI_COMPATIBLE`, `PORTRAIT_9_16` to the rest of the system?**
  _223 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `MotionStudioScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.05203252032520325 - nodes in this community are weakly interconnected._
- **Why does `ColorTheme` connect `ColorTheme` to `MotionStudioScreen.kt`, `file`, `MotionModels.kt`, `MotionProject`, `Phase4MotionAndTemplatesTests.kt`, `MotionTemplatePickerDialog`, `MotionBackgroundPattern`, `MotionBackgroundPattern`, `MediaOverlayRenderer.kt`?**
  _High betweenness centrality (0.073) - this node is a cross-community bridge._
- **Should `ColorTheme` be split into smaller, more focused modules?**
  _Cohesion score 0.087893864013267 - nodes in this community are weakly interconnected._
- **Why does `AspectRatio` connect `StudioProject` to `OmniVoiceSpaceService`, `MotionStudioScreen.kt`, `DadeyarStudioCoreTests.kt`, `MotionModels.kt`, `ImageUpscaleAndReframeEngine.kt`, `ToolSectionCard`, `HomeScreen`, `MotionProject`, `AppSettings`, `CardBitmapRenderer.kt`, `Phase4MotionAndTemplatesTests.kt`, `ProductImageEnhancer.kt`, `CommercialScenarioEngine.kt`?**
  _High betweenness centrality (0.068) - this node is a cross-community bridge._