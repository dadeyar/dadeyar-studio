# Graph Report - video-generator  (2026-12-04)

## Corpus Check
- 89 files · ~87,375 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 15 file(s) not represented in the graph (top: .xml 7, .ttf 3, .properties 2)

## Summary
- 1405 nodes · 5082 edges · 56 communities (38 shown, 18 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 97 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `25b440b5`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- CommercialWizardSteps5to8.kt
- ColorTheme
- file
- DadeyarStudioCoreTests.kt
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
- CommercialVideoMerger.kt
- SubjectCompositor.kt
- .exportToGallery
- HuggingFaceSpaceResolver
- MotionBackgroundPattern
- MediaOverlayRenderer.kt
- MotionStudioScreen.kt
- ScheduleStatus
- .convertVoicePreservingTiming
- [9] تاریخچه تغییرات (`Changelog`)
- MotionEditorColumn
- CommercialAdTemplate
- OmniVoiceSpaceService
- InstagramScheduleWorker.kt
- HomeScreen.kt
- ToolRoute
- MotionModels.kt
- HomeScreen
- ActivationScreen.kt
- ToolsHubScreen.kt
- VideoAnalyzer.kt
- SceneTransitionStyle
- MotionProject
- Phase4MotionAndTemplatesTests
- StudioDestination
- GeminiVoice
- DubTargetLanguage
- MotionTemplatePickerDialog
- WizardStep8OutroAndMerge
- .mixTimelineToStereo44100
- DubVoiceMode

## God Nodes (most connected - your core abstractions)
1. `ColorTheme` - 95 edges
2. `MotionSceneItem` - 85 edges
3. `SceneTemplate` - 72 edges
4. `AppSettings` - 66 edges
5. `StudioStorage` - 62 edges
6. `StudioProject` - 45 edges
7. `MotionSceneCardItem` - 41 edges
8. `MotionProject` - 40 edges
9. `AiProviderService` - 38 edges
10. `AspectRatio` - 35 edges

## Surprising Connections (you probably didn't know these)
- `[5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`)` --references--> `AppSettings`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[4.1] موتور کلون صدا بدون سرور روی تبلت (`HuggingFace OmniVoice`)` --references--> `OmniVoiceSpaceService`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/network/OmniVoiceSpaceService.kt
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `VoiceSource`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `VoiceStudioVoice`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `۵. فازبندی پیاده‌سازی` --references--> `SceneTransitionStyle`  [INFERRED]
  DESIGN_SPEC.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt

## Import Cycles
- None detected.

## Communities (56 total, 18 thin omitted)

### Community 0 - "CommercialWizardSteps5to8.kt"
Cohesion: 0.13
Nodes (3): AudioDecoder, ProductImageEnhancer, VideoAudioMuxer

### Community 1 - "ColorTheme"
Cohesion: 0.09
Nodes (22): MotionCanvasRenderer, Particle, BrandingTechTemplates, EduDataTemplates, SocialCtaTemplates, TemplateDrawPrimitives, TypoCompareTemplates, ColorTheme (+14 more)

### Community 3 - "DadeyarStudioCoreTests.kt"
Cohesion: 0.06
Nodes (27): MainActivity, LicenseCrypto, LicenseDuration, LIFETIME, ONE_MONTH, ONE_YEAR, THREE_MONTHS, VerificationResult (+19 more)

### Community 4 - "SceneTemplate"
Cohesion: 0.04
Nodes (57): SceneTemplate, API_PIPELINE_STEPS, APP_MOCKUP_HIGHLIGHT, BAR_CHART_RISING, BEFORE_AFTER_SPLIT, BIG_STAT_COUNTER, BOLD_CTA, BOLD_STATEMENT_STACK (+49 more)

### Community 5 - "GeminiTtsService"
Cohesion: 0.10
Nodes (18): VoiceConfig, VoiceMood, EXCITED, FRIENDLY, LUXURY, OFFICIAL, VoiceSource, FLOW_NATIVE (+10 more)

### Community 6 - "ImageUpscaleAndReframeEngine.kt"
Cohesion: 0.12
Nodes (10): ImageEnhanceConfig, ImageFitMode, BLUR_BACKDROP, CLEAN_WHITE_PAD, SMART_CROP, STUDIO_DARK_PAD, ImageProcessResult, ImageUpscaleAndReframeEngine (+2 more)

### Community 7 - "ToolSectionCard"
Cohesion: 0.10
Nodes (19): ImageTargetPreset, KEEP_RATIO_2X, KEEP_RATIO_4X, PORTRAIT_4_5, POST_1_1, REELS_9_16, YOUTUBE_16_9, WizardStep1Brief() (+11 more)

### Community 8 - "JalaliDate"
Cohesion: 0.15
Nodes (5): JalaliCalendar, JalaliDate, JalaliDateTime, JalaliDateTimePickerDialog(), TimeStepper()

### Community 9 - "StudioProject"
Cohesion: 0.10
Nodes (31): AiProviderType, GEMINI, OPENAI_COMPATIBLE, AspectRatio, LANDSCAPE_16_9, PORTRAIT_9_16, CharacterOutfitPresets, CharacterPreset (+23 more)

### Community 10 - "StudioStorage"
Cohesion: 0.16
Nodes (8): SavedVoiceProfile, StudioLibrarySnapshot, StudioStorage, LipSyncVoiceReplacer, CommercialWizardScreen(), WizardStep7AudioAndLipSync(), DestinationContent(), MainShellScreen()

### Community 12 - "AppSettings"
Cohesion: 0.17
Nodes (7): AppSettings, DubSegment, CharacterPromptBundle, StudioAiWorkflows, SpeechToTextScreen(), VoiceCloneScreen(), ToolsHubScreen()

### Community 13 - "AiProviderService"
Cohesion: 0.14
Nodes (4): VoiceStudioVoice, AiProviderService, VoiceStudioService, SettingsScreen()

### Community 15 - "Phase4MotionAndTemplatesTests.kt"
Cohesion: 0.14
Nodes (6): BgmStyle, LUXURY_WARM, MODERN_TECH, NONE, UPBEAT_COMMERCIAL, BgmSynthesizer

### Community 16 - "WavUtils"
Cohesion: 0.17
Nodes (4): DubTrackAssembler, WavUtils, WavData, Phase2EnginesTests

### Community 17 - "MotionScenesAndTemplatesTab"
Cohesion: 0.18
Nodes (6): PreviewAudioPlayer, VoiceRecorder, MotionScenesAndTemplatesTab(), [4.1] موتور کلون صدا بدون سرور روی تبلت (`HuggingFace OmniVoice`), [4.2] ماژول‌های جدید فاز ۲ (`engine/`, `network/`, `ui/screens/tools/`), [4] استودیوهای مستقل (فاز ۲ — تکمیل‌شده)

### Community 18 - "MotionStorage"
Cohesion: 0.14
Nodes (4): InstagramPublisher, MotionStorage, InstagramScheduleWorker, MotionCtaAndScheduleTab()

### Community 19 - "BaleAndEmailReporter"
Cohesion: 0.07
Nodes (18): BaleAndEmailReporter, QualityLogEntry, QualityReportCategory, APP_CRASH, MEDIA_RENDER, SERVICE_UNAVAILABLE, SETTINGS_OR_API, USER_FEEDBACK (+10 more)

### Community 20 - "CommercialVideoMerger.kt"
Cohesion: 0.13
Nodes (3): CommercialVideoMerger, Listener, ExportResult

### Community 22 - ".exportToGallery"
Cohesion: 0.22
Nodes (4): MotionVideoExporter, EncodedPacket, MotionTimeline, MotionTimelineEntry

### Community 23 - "HuggingFaceSpaceResolver"
Cohesion: 0.19
Nodes (6): HuggingFaceSpaceResolver, ResolvedSpace, 1. هویت پروژه و مسیرها, 2. قرارداد فنی کلیدی, 3. وضعیت فازها, Memory — Dadeyar Studio (`داده‌یار استادیو`)

### Community 24 - "MotionBackgroundPattern"
Cohesion: 0.06
Nodes (32): MotionBackgroundPattern, AQUA_DOTS, BRUTALIST_DIAGONAL, CINEMA_SPOTLIGHT, CYBER_GRID, EDITORIAL_FRAME, LUXURY_ART_DECO, MINIMAL_CLEAN (+24 more)

### Community 25 - "MediaOverlayRenderer.kt"
Cohesion: 0.15
Nodes (9): MediaOverlayRenderer, OverlayTransform, MediaPlacement, BOTTOM_CARD, CENTER_CARD, FULL_BACKGROUND, TOP_CARD, TOP_LEFT_PIP (+1 more)

### Community 27 - "ScheduleStatus"
Cohesion: 0.29
Nodes (7): ScheduleStatus, CANCELLED, FAILED, PUBLISHED, READY_FOR_TAP, RUNNING, SCHEDULED

### Community 29 - "[9] تاریخچه تغییرات (`Changelog`)"
Cohesion: 0.36
Nodes (3): TimeSyncAudioEngine, Phase3CommercialTests, [9] تاریخچه تغییرات (`Changelog`)

### Community 30 - "MotionEditorColumn"
Cohesion: 0.26
Nodes (6): MotionAiGenerator, MotionEditorColumn(), MotionPreviewColumn(), MotionProjectAndAiTab(), MotionThemesAndTransitionsTab(), ScheduledPostItemAlias

### Community 31 - "CommercialAdTemplate"
Cohesion: 0.20
Nodes (8): CommercialAdTemplate, CommercialAdTemplates, سند جامع تحلیل و طراحی پروژه «داده‌یار استادیو» (`Dadeyar Studio`), ۱. چشم‌انداز و خط‌های تولید, ۲. قوانین طلایی به‌دست‌آمده از تست عملی Google Flow, ۳. پوشش کامل ویژگی‌های کلیدی (۱ تا ۱۶), ۴. پروتکل رمزنگاری فعال‌سازی (`Dadeyar Authenticator` ↔ `Dadeyar Studio`), ۵. فازبندی پیاده‌سازی

### Community 32 - "OmniVoiceSpaceService"
Cohesion: 0.13
Nodes (3): VoiceReplacementResult, OmniVoiceSpaceService, AutoDubScreen()

### Community 35 - "ToolRoute"
Cohesion: 0.22
Nodes (9): ToolRoute, AUTO_DUB, CHARACTERS, ENVIRONMENTS, IMAGE_UPSCALE, PRODUCTS, QUALITY_CONTROL, STT (+1 more)

### Community 36 - "MotionModels.kt"
Cohesion: 0.06
Nodes (39): CommentCtaConfig, InstagramPublishMode, AUTO_GRAPH_API, SMART_NOTIFY_REELS, MediaEnterAnim, BOUNCE_POP, FADE_IN, ROTATE_IN (+31 more)

### Community 38 - "HomeScreen"
Cohesion: 0.70
Nodes (3): CreateProjectDialog(), HomeScreen(), ProjectRowCard()

### Community 41 - "VideoAnalyzer.kt"
Cohesion: 0.20
Nodes (3): VideoAnalyzer, KeyframesResult, RawVideoFrameProvider

### Community 42 - "SceneTransitionStyle"
Cohesion: 0.19
Nodes (10): SceneTransitionStyle, CROSS_FADE, CURTAIN_WIPE, CUT, DIP_TO_BLACK, FLASH_WHITE, LIGHT_LEAK, WHIP_PAN_LEFT (+2 more)

### Community 43 - "MotionProject"
Cohesion: 0.24
Nodes (5): ProjectSceneAssembler, BrandOutroConfig, MotionProject, SampleMotionProjects, MotionStudioScreen()

### Community 45 - "StudioDestination"
Cohesion: 0.29
Nodes (6): StudioDestination, COMMERCIAL, HOME, MOTION, SETTINGS, TOOLS

### Community 46 - "GeminiVoice"
Cohesion: 0.20
Nodes (10): GeminiVoice, AOEDE, CHARON, DESPINA, KORE, ORION, PUCK, VoiceGender (+2 more)

### Community 47 - "DubTargetLanguage"
Cohesion: 0.40
Nodes (5): DubTargetLanguage, ARABIC, ENGLISH, PERSIAN, TURKISH

### Community 49 - "WizardStep8OutroAndMerge"
Cohesion: 0.40
Nodes (4): WizardStep8OutroAndMerge(), [5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`), [5.2] سناریونویسی، کارت‌های Flow و ادغام سخت‌افزاری (`Media3 Transformer`), [5] استودیوی تبلیغاتی گام‌به‌گام (فاز ۳ — تکمیل‌شده)

### Community 53 - "DubVoiceMode"
Cohesion: 0.50
Nodes (4): DubVoiceMode, CLONE_CUSTOM, CLONE_ORIGINAL, GEMINI_TTS

## Knowledge Gaps
- **222 isolated node(s):** `GEMINI`, `OPENAI_COMPATIBLE`, `PORTRAIT_9_16`, `LANDSCAPE_16_9`, `COMMERCIAL_AD` (+217 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 386 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **18 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppSettings` connect `AppSettings` to `CommercialWizardSteps5to8.kt`, `file`, `DadeyarStudioCoreTests.kt`, `ToolSectionCard`, `StudioProject`, `StudioStorage`, `AiProviderService`, `WavUtils`, `MotionScenesAndTemplatesTab`, `MotionStorage`, `BaleAndEmailReporter`, `MotionStudioScreen.kt`, `MotionEditorColumn`, `OmniVoiceSpaceService`, `HomeScreen.kt`, `SettingsScreen.kt`, `HomeScreen`, `ActivationScreen.kt`, `ToolsHubScreen.kt`, `SceneTransitionStyle`, `MotionProject`, `WizardStep8OutroAndMerge`?**
  _High betweenness centrality (0.091) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `AppSettings` (e.g. with `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` and `[5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`)`) actually correct?**
  _`AppSettings` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `GEMINI`, `OPENAI_COMPATIBLE`, `PORTRAIT_9_16` to the rest of the system?**
  _222 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `CommercialWizardSteps5to8.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.12800819252432155 - nodes in this community are weakly interconnected._
- **Why does `ColorTheme` connect `ColorTheme` to `file`, `HomeScreen.kt`, `MotionModels.kt`, `MotionProject`, `Phase4MotionAndTemplatesTests.kt`, `MotionTemplatePickerDialog`, `MotionBackgroundPattern`, `MediaOverlayRenderer.kt`, `MotionStudioScreen.kt`?**
  _High betweenness centrality (0.074) - this node is a cross-community bridge._
- **Should `ColorTheme` be split into smaller, more focused modules?**
  _Cohesion score 0.0912560721721027 - nodes in this community are weakly interconnected._
- **Why does `SceneTransitionStyle` connect `SceneTransitionStyle` to `CommercialWizardSteps5to8.kt`, `ColorTheme`, `file`, `MotionModels.kt`, `SettingsScreen.kt`, `StudioProject`, `CinematicTransitionEffects.kt`, `AppSettings`, `MotionProject`, `Phase4MotionAndTemplatesTests.kt`, `WizardStep8OutroAndMerge`, `CommercialVideoMerger.kt`, `MotionBackgroundPattern`, `MotionStudioScreen.kt`, `[9] تاریخچه تغییرات (`Changelog`)`, `CommercialAdTemplate`?**
  _High betweenness centrality (0.072) - this node is a cross-community bridge._