# Graph Report - video-generator  (2026-12-05)

## Corpus Check
- 97 files · ~101,807 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 15 file(s) not represented in the graph (top: .xml 7, .ttf 3, .properties 2)

## Summary
- 1537 nodes · 5793 edges · 55 communities (33 shown, 22 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 116 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `e3ddbe1b`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- CommercialWizardSteps5to8.kt
- ColorTheme
- file
- SceneTransitionStyle
- SceneTemplate
- StudioProject
- ImageUpscaleAndReframeEngine.kt
- ToolSectionCard
- JalaliDate
- GeminiTtsService
- StudioStorage
- CinematicTransitionEffects.kt
- AppSettings
- AiProviderService
- CardBitmapRenderer.kt
- BgmStyle
- AutoDubScreen
- MotionScenesAndTemplatesTab
- MotionStorage
- BaleAndEmailReporter
- CommercialVideoMerger.kt
- SubjectCompositor.kt
- .exportToGallery
- GatewayRelayConfig
- TemplateCategory
- SettingsScreen.kt
- HomeScreen.kt
- MotionBackgroundPattern
- [9] تاریخچه تغییرات (`Changelog`)
- AspectRatio
- StudioDestination
- InstagramScheduleWorker.kt
- TimelineBlockKind
- ToolRoute
- MotionModels.kt
- JalaliDateTimePickerDialog.kt
- ActivationScreen.kt
- LicenseCrypto
- VideoAnalyzer.kt
- BrandOutroConfig
- Phase4MotionAndTemplatesTests
- OmniVoiceSpaceService
- MotionTemplatePickerDialog
- MotionVoiceSource
- DubVoiceMode
- RawVideoFrameProvider.kt
- MotionBgmStyle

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
- `[9] تاریخچه تغییرات (`Changelog`)` --references--> `AiThinkingEffort`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[9] تاریخچه تغییرات (`Changelog`)` --references--> `AiTtsMode`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `AspectRatio`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `VoiceStudioVoice`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `CharacterPreset`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt

## Import Cycles
- None detected.

## Communities (55 total, 22 thin omitted)

### Community 1 - "ColorTheme"
Cohesion: 0.08
Nodes (24): MediaOverlayRenderer, OverlayTransform, MotionCanvasRenderer, Particle, BrandingTechTemplates, EduDataTemplates, SocialCtaTemplates, TemplateDrawPrimitives (+16 more)

### Community 2 - "file"
Cohesion: 0.06
Nodes (6): AudioDecoder, FlowDownloadsHelper, RecentDeviceVideo, VoiceReplacementResult, ProductImageEnhancer, WavUtils

### Community 3 - "SceneTransitionStyle"
Cohesion: 0.10
Nodes (18): CommercialAdTemplate, CommercialAdTemplates, SceneTransitionStyle, CROSS_FADE, CURTAIN_WIPE, CUT, DIP_TO_BLACK, FLASH_WHITE (+10 more)

### Community 4 - "SceneTemplate"
Cohesion: 0.04
Nodes (57): SceneTemplate, API_PIPELINE_STEPS, APP_MOCKUP_HIGHLIGHT, BAR_CHART_RISING, BEFORE_AFTER_SPLIT, BIG_STAT_COUNTER, BOLD_CTA, BOLD_STATEMENT_STACK (+49 more)

### Community 5 - "StudioProject"
Cohesion: 0.07
Nodes (40): AiProviderType, GEMINI, OPENAI_COMPATIBLE, AiTtsMode, AUTO, GEMINI_TTS, OPENAI_SPEECH, ProductAsset (+32 more)

### Community 6 - "ImageUpscaleAndReframeEngine.kt"
Cohesion: 0.09
Nodes (17): ImageEnhanceConfig, ImageFitMode, BLUR_BACKDROP, CLEAN_WHITE_PAD, SMART_CROP, STUDIO_DARK_PAD, ImageProcessResult, ImageTargetPreset (+9 more)

### Community 7 - "ToolSectionCard"
Cohesion: 0.12
Nodes (17): EnvironmentPreset, WizardStep1Brief(), WizardStep2Character(), WizardStep3Product(), WizardStep4Environment(), AboutAuthorSectionCard(), AboutStudioScreen(), CharacterStudioScreen() (+9 more)

### Community 8 - "JalaliDate"
Cohesion: 0.15
Nodes (5): JalaliCalendar, JalaliDate, JalaliDateTime, JalaliDateTimePickerDialog(), TimeStepper()

### Community 9 - "GeminiTtsService"
Cohesion: 0.16
Nodes (8): GeminiVoice, AOEDE, CHARON, DESPINA, KORE, ORION, PUCK, GeminiTtsService

### Community 10 - "StudioStorage"
Cohesion: 0.23
Nodes (3): StudioLibrarySnapshot, StudioStorage, MainShellScreen()

### Community 11 - "CinematicTransitionEffects.kt"
Cohesion: 0.16
Nodes (3): CinematicTransitionMatrix, CinematicTransitionOverlay, CommercialVideoMerger

### Community 12 - "AppSettings"
Cohesion: 0.13
Nodes (11): AppSettings, SavedVoiceProfile, LipSyncVoiceReplacer, CommercialTimelineStudio(), CommercialWizardScreen(), WizardStep7AudioAndLipSync(), WizardStep8OutroAndMerge(), VoiceCloneScreen() (+3 more)

### Community 13 - "AiProviderService"
Cohesion: 0.06
Nodes (19): AiThinkingEffort, AUTO, HIGH, LOW, MEDIUM, DubSegment, DubTargetLanguage, ARABIC (+11 more)

### Community 15 - "BgmStyle"
Cohesion: 0.20
Nodes (7): BgmStyle, LUXURY_WARM, MODERN_TECH, NONE, UPBEAT_COMMERCIAL, BgmSynthesizer, CommercialAudioAssembler

### Community 16 - "AutoDubScreen"
Cohesion: 0.13
Nodes (4): DubTrackAssembler, WavData, AutoDubScreen(), SpeechToTextScreen()

### Community 17 - "MotionScenesAndTemplatesTab"
Cohesion: 0.16
Nodes (9): PreviewAudioPlayer, VoiceRecorder, MotionAiGenerator, MotionEditorColumn(), MotionProjectAndAiTab(), MotionScenesAndTemplatesTab(), MotionStudioScreen(), MotionThemesAndTransitionsTab() (+1 more)

### Community 18 - "MotionStorage"
Cohesion: 0.15
Nodes (4): MotionProject, SampleMotionProjects, MotionStorage, MotionCtaAndScheduleTab()

### Community 19 - "BaleAndEmailReporter"
Cohesion: 0.06
Nodes (19): BaleAndEmailReporter, QualityLogEntry, QualityReportCategory, APP_CRASH, MEDIA_RENDER, SERVICE_UNAVAILABLE, SETTINGS_OR_API, USER_FEEDBACK (+11 more)

### Community 22 - ".exportToGallery"
Cohesion: 0.18
Nodes (5): MotionVideoExporter, EncodedPacket, MotionTimeline, MotionTimelineEntry, MotionPreviewColumn()

### Community 23 - "GatewayRelayConfig"
Cohesion: 0.10
Nodes (10): InstagramPublisher, GatewayRelayConfig, HuggingFaceSpaceResolver, ResolvedSpace, SeedVcResult, SeedVcService, 1. هویت پروژه و مسیرها, 2. قرارداد فنی کلیدی (+2 more)

### Community 24 - "TemplateCategory"
Cohesion: 0.10
Nodes (19): TemplateCategory, AI_TECH, BRANDING_INTRO, COMPARE_VERSUS, CTA_OUTRO, EDUCATION_LISTS, SOCIAL_PRODUCT, STATS_DATA (+11 more)

### Community 28 - "MotionBackgroundPattern"
Cohesion: 0.18
Nodes (11): MotionBackgroundPattern, AQUA_DOTS, BRUTALIST_DIAGONAL, CINEMA_SPOTLIGHT, CYBER_GRID, EDITORIAL_FRAME, LUXURY_ART_DECO, MINIMAL_CLEAN (+3 more)

### Community 30 - "AspectRatio"
Cohesion: 0.14
Nodes (12): AspectRatio, LANDSCAPE_16_9, PORTRAIT_9_16, CharacterOutfitPresets, CharacterPreset, OutfitPreset, CommercialScenarioEngine, QualityCheckResult (+4 more)

### Community 32 - "StudioDestination"
Cohesion: 0.29
Nodes (6): StudioDestination, COMMERCIAL, HOME, MOTION, SETTINGS, TOOLS

### Community 34 - "TimelineBlockKind"
Cohesion: 0.40
Nodes (5): TimelineBlockKind, BRAND_OUTRO, CTA_PACKSHOT, INTRO, SCENE_CLIP

### Community 35 - "ToolRoute"
Cohesion: 0.20
Nodes (10): ToolRoute, ABOUT, AUTO_DUB, CHARACTERS, ENVIRONMENTS, IMAGE_UPSCALE, PRODUCTS, QUALITY_CONTROL (+2 more)

### Community 36 - "MotionModels.kt"
Cohesion: 0.06
Nodes (43): CommentCtaConfig, InstagramPublishMode, AUTO_GRAPH_API, SMART_NOTIFY_REELS, MediaEnterAnim, BOUNCE_POP, FADE_IN, ROTATE_IN (+35 more)

### Community 40 - "LicenseCrypto"
Cohesion: 0.06
Nodes (29): MainActivity, LicenseCrypto, LicenseDuration, LIFETIME, ONE_MONTH, ONE_YEAR, THREE_MONTHS, VerificationResult (+21 more)

### Community 43 - "BrandOutroConfig"
Cohesion: 0.09
Nodes (22): SceneAudioChoice, CLONED_SYNCED, CUSTOM_VOICEOVER, FLOW_ORIGINAL, ProjectSceneAssembler, BrandOutroConfig, TimelineClipBlock, TimelineLayoutEngine (+14 more)

### Community 46 - "OmniVoiceSpaceService"
Cohesion: 0.13
Nodes (8): VoiceStudioVoice, OmniVoiceSpaceService, VoiceStudioService, DestinationContent(), MotionTimelineStudioPanel(), SettingsScreen(), [4.1] موتور کلون صدا بدون سرور روی تبلت (`HuggingFace OmniVoice`), [4] استودیوهای مستقل (فاز ۲ — تکمیل‌شده)

### Community 52 - "MotionVoiceSource"
Cohesion: 0.40
Nodes (5): MotionVoiceSource, GEMINI_TTS, MANUAL_MIC, OMNIVOICE_FREE_CLONE, VOICESTUDIO_CLONE

### Community 53 - "DubVoiceMode"
Cohesion: 0.50
Nodes (4): DubVoiceMode, CLONE_CUSTOM, CLONE_ORIGINAL, GEMINI_TTS

### Community 62 - "MotionBgmStyle"
Cohesion: 0.24
Nodes (7): MotionAudioMixer, MotionBgmSynthesizer, MotionBgmStyle, CALM_EDU, MODERN_TECH, NONE, UPBEAT_REELS

## Knowledge Gaps
- **238 isolated node(s):** `GEMINI`, `OPENAI_COMPATIBLE`, `AUTO`, `LOW`, `MEDIUM` (+233 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 420 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **22 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppSettings` connect `AppSettings` to `CommercialWizardSteps5to8.kt`, `file`, `SceneTransitionStyle`, `StudioProject`, `ToolSectionCard`, `GeminiTtsService`, `StudioStorage`, `AiProviderService`, `AutoDubScreen`, `MotionScenesAndTemplatesTab`, `MotionStorage`, `BaleAndEmailReporter`, `SettingsScreen.kt`, `HomeScreen.kt`, `AspectRatio`, `MotionScheduleSection.kt`, `LicenseCrypto`, `MotionStudioScreen.kt`, `OmniVoiceSpaceService`?**
  _High betweenness centrality (0.106) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `AppSettings` (e.g. with `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` and `[5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`)`) actually correct?**
  _`AppSettings` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `GEMINI`, `OPENAI_COMPATIBLE`, `AUTO` to the rest of the system?**
  _238 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `ColorTheme` be split into smaller, more focused modules?**
  _Cohesion score 0.07765706188001889 - nodes in this community are weakly interconnected._
- **Why does `SceneTransitionStyle` connect `SceneTransitionStyle` to `CommercialWizardSteps5to8.kt`, `ColorTheme`, `file`, `MotionModels.kt`, `StudioProject`, `MotionAudioMixer.kt`, `CinematicTransitionEffects.kt`, `AppSettings`, `BrandOutroConfig`, `MotionStudioScreen.kt`, `MotionStorage`, `BaleAndEmailReporter`, `CommercialVideoMerger.kt`, `TemplateCategory`, `SettingsScreen.kt`, `StudioTimelineBoard.kt`, `AspectRatio`?**
  _High betweenness centrality (0.047) - this node is a cross-community bridge._
- **Should `file` be split into smaller, more focused modules?**
  _Cohesion score 0.06347469220246238 - nodes in this community are weakly interconnected._
- **Why does `ColorTheme` connect `ColorTheme` to `file`, `MotionModels.kt`, `MotionAudioMixer.kt`, `MotionStudioScreen.kt`, `MotionTemplatePickerDialog`, `MotionStorage`, `TemplateCategory`, `MotionBackgroundPattern`?**
  _High betweenness centrality (0.045) - this node is a cross-community bridge._