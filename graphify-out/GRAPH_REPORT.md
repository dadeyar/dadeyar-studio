# Graph Report - video-generator  (2026-12-04)

## Corpus Check
- 81 files · ~74,809 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 15 file(s) not represented in the graph (top: .xml 7, .ttf 3, .properties 2)

## Summary
- 1259 nodes · 4492 edges · 55 communities (38 shown, 17 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 70 edges (avg confidence: 0.88)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Community 0
- Community 1
- Community 2
- Community 4
- Community 5
- Community 6
- Community 7
- Community 8
- Community 9
- Community 10
- Community 11
- Community 12
- Community 13
- Community 14
- Community 16
- Community 17
- Community 18
- Community 19
- Community 20
- Community 21
- Community 22
- Community 23
- Community 24
- Community 25
- Community 26
- Community 27
- Community 28
- Community 29
- Community 30
- Community 31
- Community 32
- Community 33
- Community 34
- Community 35
- Community 36
- Community 37
- Community 39
- Community 40
- Community 41
- Community 42
- Community 43
- Community 44
- Community 45
- Community 46
- Community 47
- Community 48
- Community 49
- Community 50
- Community 51

## God Nodes (most connected - your core abstractions)
1. `ColorTheme` - 94 edges
2. `MotionSceneItem` - 85 edges
3. `SceneTemplate` - 72 edges
4. `AppSettings` - 64 edges
5. `StudioStorage` - 50 edges
6. `StudioProject` - 45 edges
7. `MotionSceneCardItem` - 41 edges
8. `MotionProject` - 40 edges
9. `AiProviderService` - 38 edges
10. `AspectRatio` - 31 edges

## Surprising Connections (you probably didn't know these)
- `[5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`)` --references--> `AppSettings`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `[4.2] ماژول‌های جدید فاز ۲ (`engine/`, `network/`, `ui/screens/tools/`)` --references--> `PreviewAudioPlayer`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/engine/VoiceRecorder.kt
- `2. قرارداد فنی کلیدی` --references--> `HuggingFaceSpaceResolver`  [INFERRED]
  memory.md → app/src/main/java/com/dadeyar/studio/network/HuggingFaceSpaceResolver.kt
- `[4.1] موتور کلون صدا بدون سرور روی تبلت (`HuggingFace OmniVoice`)` --references--> `OmniVoiceSpaceService`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/network/OmniVoiceSpaceService.kt
- `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` --references--> `AspectRatio`  [INFERRED]
  PROJECT_DOCUMENTATION.md → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt

## Import Cycles
- None detected.

## Communities (55 total, 17 thin omitted)

### Community 0 - "Community 0"
Cohesion: 0.11
Nodes (22): MotionCanvasRenderer, Particle, BrandingTechTemplates, EduDataTemplates, SocialCtaTemplates, TemplateDrawPrimitives, TypoCompareTemplates, ColorTheme (+14 more)

### Community 1 - "Community 1"
Cohesion: 0.05
Nodes (30): VoiceStudioVoice, MainActivity, VoiceStudioService, LicenseCrypto, LicenseDuration, LIFETIME, ONE_MONTH, ONE_YEAR (+22 more)

### Community 2 - "Community 2"
Cohesion: 0.06
Nodes (5): FlowDownloadsHelper, RecentDeviceVideo, VideoAnalyzer, KeyframesResult, RawVideoFrameProvider

### Community 5 - "Community 5"
Cohesion: 0.04
Nodes (57): SceneTemplate, API_PIPELINE_STEPS, APP_MOCKUP_HIGHLIGHT, BAR_CHART_RISING, BEFORE_AFTER_SPLIT, BIG_STAT_COUNTER, BOLD_CTA, BOLD_STATEMENT_STACK (+49 more)

### Community 6 - "Community 6"
Cohesion: 0.11
Nodes (16): AppSettings, CharacterPreset, DubSegment, EnvironmentPreset, VoiceGender, FEMALE, MALE, CharacterPromptBundle (+8 more)

### Community 8 - "Community 8"
Cohesion: 0.08
Nodes (35): AiProviderType, GEMINI, OPENAI_COMPATIBLE, DubTargetLanguage, ARABIC, ENGLISH, PERSIAN, TURKISH (+27 more)

### Community 9 - "Community 9"
Cohesion: 0.11
Nodes (6): JalaliCalendar, JalaliDate, JalaliDateTime, JalaliDateTimePickerDialog(), TimeStepper(), Phase4MotionAndTemplatesTests

### Community 11 - "Community 11"
Cohesion: 0.18
Nodes (5): SavedVoiceProfile, StudioLibrarySnapshot, StudioStorage, DestinationContent(), MainShellScreen()

### Community 13 - "Community 13"
Cohesion: 0.11
Nodes (12): SceneTransitionStyle, CROSS_FADE, CURTAIN_WIPE, CUT, DIP_TO_BLACK, FLASH_WHITE, LIGHT_LEAK, WHIP_PAN_LEFT (+4 more)

### Community 14 - "Community 14"
Cohesion: 0.14
Nodes (7): BgmStyle, LUXURY_WARM, MODERN_TECH, NONE, UPBEAT_COMMERCIAL, BgmSynthesizer, CommercialAudioAssembler

### Community 16 - "Community 16"
Cohesion: 0.21
Nodes (5): MotionProject, SampleMotionProjects, ScheduledPost, MotionStorage, MotionCtaAndScheduleTab()

### Community 17 - "Community 17"
Cohesion: 0.15
Nodes (5): VoiceReplacementResult, OmniVoiceSpaceService, SeedVcResult, SeedVcService, [9] تاریخچه تغییرات (`Changelog`)

### Community 18 - "Community 18"
Cohesion: 0.16
Nodes (5): PreviewAudioPlayer, VoiceRecorder, TemplatePreviewCatalog, MotionScenesAndTemplatesTab(), MotionTemplatePickerDialog()

### Community 19 - "Community 19"
Cohesion: 0.20
Nodes (4): WavUtils, WavData, MotionAudioMixer, MotionBgmSynthesizer

### Community 21 - "Community 21"
Cohesion: 0.20
Nodes (10): LipSyncVoiceReplacer, CommercialWizardScreen(), WizardStep1Brief(), WizardStep2Character(), WizardStep3Product(), WizardStep4Environment(), WizardStep7AudioAndLipSync(), WizardStep8OutroAndMerge() (+2 more)

### Community 22 - "Community 22"
Cohesion: 0.17
Nodes (4): Listener, MotionVideoExporter, EncodedPacket, ExportResult

### Community 23 - "Community 23"
Cohesion: 0.14
Nodes (16): CommentCtaConfig, InstagramPublishMode, AUTO_GRAPH_API, SMART_NOTIFY_REELS, MediaExitAnim, FADE_OUT, NONE, SLIDE_DOWN (+8 more)

### Community 25 - "Community 25"
Cohesion: 0.21
Nodes (9): MotionTimeline, MotionTimelineEntry, MotionAiGenerator, MotionEditorColumn(), MotionPreviewColumn(), MotionProjectAndAiTab(), MotionStudioScreen(), MotionThemesAndTransitionsTab() (+1 more)

### Community 26 - "Community 26"
Cohesion: 0.12
Nodes (8): ScheduleStatus, CANCELLED, FAILED, PUBLISHED, READY_FOR_TAP, RUNNING, SCHEDULED, InstagramScheduleWorker

### Community 27 - "Community 27"
Cohesion: 0.11
Nodes (17): [0] فهرست هوشمند سرفصل‌ها و نقشه فایل‌ها, [1] معماری کلان، دستگاه هدف و پشته فنی, [2.2] ساختار ماژول‌های `Dadeyar Authenticator`, [2] سیستم لایسنس امنیتی آفلاین و اپلیکیشن `Dadeyar Authenticator`, [3] هسته `Dadeyar Studio`، مدل‌های داده، تنظیمات API و موتورهای صوتی, [4.1] موتور کلون صدا بدون سرور روی تبلت (`HuggingFace OmniVoice`), [4.2] ماژول‌های جدید فاز ۲ (`engine/`, `network/`, `ui/screens/tools/`), [4] استودیوهای مستقل (فاز ۲ — تکمیل‌شده) (+9 more)

### Community 28 - "Community 28"
Cohesion: 0.29
Nodes (4): AspectRatio, LANDSCAPE_16_9, PORTRAIT_9_16, CardBitmapRenderer

### Community 29 - "Community 29"
Cohesion: 0.24
Nodes (5): ProductAsset, CommercialScenarioEngine, QualityCheckResult, WizardStep5Scenario(), WizardStep6FlowShots()

### Community 30 - "Community 30"
Cohesion: 0.20
Nodes (3): VoiceConfig, GeminiTtsService, AutoDubScreen()

### Community 31 - "Community 31"
Cohesion: 0.24
Nodes (3): HuggingFaceSpaceResolver, ResolvedSpace, Phase3CommercialTests

### Community 32 - "Community 32"
Cohesion: 0.18
Nodes (8): CommercialAdTemplate, CommercialAdTemplates, سند جامع تحلیل و طراحی پروژه «داده‌یار استادیو» (`Dadeyar Studio`), ۱. چشم‌انداز و خط‌های تولید, ۲. قوانین طلایی به‌دست‌آمده از تست عملی Google Flow, ۳. پوشش کامل ویژگی‌های کلیدی (۱ تا ۱۶), ۴. پروتکل رمزنگاری فعال‌سازی (`Dadeyar Authenticator` ↔ `Dadeyar Studio`), ۵. فازبندی پیاده‌سازی

### Community 34 - "Community 34"
Cohesion: 0.18
Nodes (11): MotionBackgroundPattern, AQUA_DOTS, BRUTALIST_DIAGONAL, CINEMA_SPOTLIGHT, CYBER_GRID, EDITORIAL_FRAME, LUXURY_ART_DECO, MINIMAL_CLEAN (+3 more)

### Community 37 - "Community 37"
Cohesion: 0.20
Nodes (8): ToolModuleSpec, ToolRoute, AUTO_DUB, CHARACTERS, ENVIRONMENTS, PRODUCTS, STT, VOICE_CLONE

### Community 39 - "Community 39"
Cohesion: 0.22
Nodes (9): MediaVisualStyle, CINEMATIC_VIGNETTE, CIRCLE_BADGE, CLEAN_ROUNDED, CYBER_TINT, GRAYSCALE, NEON_GLOW, POLAROID_GLASS (+1 more)

### Community 40 - "Community 40"
Cohesion: 0.22
Nodes (9): TemplateCategory, AI_TECH, BRANDING_INTRO, COMPARE_VERSUS, CTA_OUTRO, EDUCATION_LISTS, SOCIAL_PRODUCT, STATS_DATA (+1 more)

### Community 41 - "Community 41"
Cohesion: 0.33
Nodes (4): CreateProjectDialog(), HomeScreen(), ProjectRowCard(), QuickStartCard()

### Community 42 - "Community 42"
Cohesion: 0.25
Nodes (8): MediaEnterAnim, BOUNCE_POP, FADE_IN, ROTATE_IN, SLIDE_LEFT, SLIDE_RIGHT, SLIDE_UP, ZOOM_IN

### Community 43 - "Community 43"
Cohesion: 0.29
Nodes (7): GeminiVoice, AOEDE, CHARON, DESPINA, KORE, ORION, PUCK

### Community 46 - "Community 46"
Cohesion: 0.29
Nodes (7): MediaPlacement, BOTTOM_CARD, CENTER_CARD, FULL_BACKGROUND, TOP_CARD, TOP_LEFT_PIP, TOP_RIGHT_PIP

### Community 47 - "Community 47"
Cohesion: 0.29
Nodes (6): StudioDestination, COMMERCIAL, HOME, MOTION, SETTINGS, TOOLS

### Community 48 - "Community 48"
Cohesion: 0.40
Nodes (5): VoiceMood, EXCITED, FRIENDLY, LUXURY, OFFICIAL

### Community 49 - "Community 49"
Cohesion: 0.40
Nodes (5): MotionBgmStyle, CALM_EDU, MODERN_TECH, NONE, UPBEAT_REELS

### Community 50 - "Community 50"
Cohesion: 0.40
Nodes (4): 1. هویت پروژه و مسیرها, 2. قرارداد فنی کلیدی, 3. وضعیت فازها, Memory — Dadeyar Studio (`داده‌یار استادیو`)

### Community 51 - "Community 51"
Cohesion: 0.50
Nodes (4): DubVoiceMode, CLONE_CUSTOM, CLONE_ORIGINAL, GEMINI_TTS

## Knowledge Gaps
- **201 isolated node(s):** `GEMINI`, `OPENAI_COMPATIBLE`, `PORTRAIT_9_16`, `LANDSCAPE_16_9`, `COMMERCIAL_AD` (+196 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 364 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **17 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `SceneTemplate` connect `Community 5` to `Community 0`, `Community 2`, `Community 3`, `Community 40`, `Community 45`, `Community 14`, `Community 15`, `Community 18`, `Community 23`?**
  _High betweenness centrality (0.153) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `AppSettings` (e.g. with `[3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱` and `[5.1] تبدیل صدای لب‌خوانی با کشف خودکار سرور (`Seed-VC` + `OmniVoice WSOLA`)`) actually correct?**
  _`AppSettings` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `GEMINI`, `OPENAI_COMPATIBLE`, `PORTRAIT_9_16` to the rest of the system?**
  _201 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Community 0` be split into smaller, more focused modules?**
  _Cohesion score 0.11023133053873622 - nodes in this community are weakly interconnected._
- **Why does `SceneTransitionStyle` connect `Community 13` to `Community 32`, `Community 0`, `Community 2`, `Community 4`, `Community 6`, `Community 7`, `Community 8`, `Community 10`, `Community 12`, `Community 14`, `Community 15`, `Community 16`, `Community 23`?**
  _High betweenness centrality (0.077) - this node is a cross-community bridge._
- **Should `Community 1` be split into smaller, more focused modules?**
  _Cohesion score 0.05185779203421545 - nodes in this community are weakly interconnected._
- **Why does `AppSettings` connect `Community 6` to `Community 1`, `Community 2`, `Community 3`, `Community 4`, `Community 7`, `Community 8`, `Community 10`, `Community 11`, `Community 13`, `Community 16`, `Community 17`, `Community 18`, `Community 20`, `Community 21`, `Community 25`, `Community 27`, `Community 28`, `Community 29`, `Community 30`, `Community 35`, `Community 38`, `Community 41`?**
  _High betweenness centrality (0.070) - this node is a cross-community bridge._