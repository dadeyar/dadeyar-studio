# Graph Report - video-generator  (2026-12-04)

## Corpus Check
- Corpus is ~41,180 words - fits in a single context window. You may not need a graph.

## Summary
- 758 nodes · 2562 edges · 38 communities (16 shown, 22 thin omitted)
- Extraction: 99% EXTRACTED · 1% INFERRED · 0% AMBIGUOUS · INFERRED: 33 edges (avg confidence: 0.84)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Community 1
- Community 2
- Community 3
- Community 4
- Community 5
- Community 6
- Community 7
- Community 8
- Community 9
- Community 11
- Community 12
- Community 13
- Community 14
- Community 15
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
- Community 27
- Community 28
- Community 29
- Community 30
- Community 31
- Community 33

## God Nodes (most connected - your core abstractions)
1. `AppSettings` - 52 edges
2. `StudioStorage` - 48 edges
3. `StudioProject` - 43 edges
4. `AiProviderService` - 34 edges
5. `StudioAiWorkflows` - 31 edges
6. `VoiceCloneScreen()` - 27 edges
7. `AspectRatio` - 26 edges
8. `EnvironmentPreset` - 26 edges
9. `AutoDubScreen()` - 26 edges
10. `CharacterPreset` - 25 edges

## Surprising Connections (you probably didn't know these)
- `DestinationContent()` --calls--> `HomeScreen()`  [INFERRED]
  app/src/main/java/com/dadeyar/studio/ui/screens/MainShellScreen.kt → app/src/main/java/com/dadeyar/studio/ui/screens/HomeScreen.kt
- `DestinationContent()` --calls--> `SettingsScreen()`  [INFERRED]
  app/src/main/java/com/dadeyar/studio/ui/screens/MainShellScreen.kt → app/src/main/java/com/dadeyar/studio/ui/screens/SettingsScreen.kt
- `AutoDubScreen()` --calls--> `ToolSectionCard()`  [INFERRED]
  app/src/main/java/com/dadeyar/studio/ui/screens/tools/AutoDubScreen.kt → app/src/main/java/com/dadeyar/studio/ui/screens/tools/ToolScaffold.kt
- `AutoDubScreen()` --calls--> `ToolStudioScaffold()`  [INFERRED]
  app/src/main/java/com/dadeyar/studio/ui/screens/tools/AutoDubScreen.kt → app/src/main/java/com/dadeyar/studio/ui/screens/tools/ToolScaffold.kt
- `CreateProjectDialog()` --references--> `AspectRatio`  [EXTRACTED]
  app/src/main/java/com/dadeyar/studio/ui/screens/HomeScreen.kt → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt

## Import Cycles
- None detected.

## Communities (38 total, 22 thin omitted)

### Community 1 - "Community 1"
Cohesion: 0.06
Nodes (38): AppSettings, AspectRatio, LANDSCAPE_16_9, PORTRAIT_9_16, CharacterPreset, EnvironmentPreset, ProductAsset, SavedVoiceProfile (+30 more)

### Community 2 - "Community 2"
Cohesion: 0.07
Nodes (5): AudioDecoder, FlowDownloadsHelper, RecentDeviceVideo, VideoAnalyzer, KeyframesResult

### Community 3 - "Community 3"
Cohesion: 0.05
Nodes (50): AiProviderType, GEMINI, OPENAI_COMPATIBLE, DubSegment, DubTargetLanguage, ARABIC, ENGLISH, PERSIAN (+42 more)

### Community 4 - "Community 4"
Cohesion: 0.21
Nodes (3): WavUtils, WavData, AutoDubScreen()

### Community 8 - "Community 8"
Cohesion: 0.20
Nodes (5): LicenseCrypto, VerificationResult, AlreadyUsed, InvalidOrExpired, Valid

### Community 9 - "Community 9"
Cohesion: 0.27
Nodes (6): FileLicenseStateStore, LicenseManager, LicenseStateStore, PersistedLicenseState, DadeyarStudioCoreTests, InMemoryLicenseStore

### Community 11 - "Community 11"
Cohesion: 0.16
Nodes (7): BgmStyle, LUXURY_WARM, MODERN_TECH, NONE, UPBEAT_COMMERCIAL, BgmSynthesizer, CommercialAudioAssembler

### Community 12 - "Community 12"
Cohesion: 0.34
Nodes (3): VoiceStudioVoice, VoiceStudioService, SettingsScreen()

### Community 16 - "Community 16"
Cohesion: 0.23
Nodes (10): LicenseDuration, LIFETIME, ONE_MONTH, ONE_YEAR, THREE_MONTHS, LicenseStatus, Active, ClockTampered (+2 more)

### Community 18 - "Community 18"
Cohesion: 0.25
Nodes (3): MainActivity, SplashScreenOverlay(), ActivationScreen()

### Community 20 - "Community 20"
Cohesion: 0.27
Nodes (3): VoiceReplacementResult, SeedVcResult, SeedVcService

### Community 22 - "Community 22"
Cohesion: 0.20
Nodes (8): ToolModuleSpec, ToolRoute, AUTO_DUB, CHARACTERS, ENVIRONMENTS, PRODUCTS, STT, VOICE_CLONE

### Community 23 - "Community 23"
Cohesion: 0.33
Nodes (4): CreateProjectDialog(), HomeScreen(), ProjectRowCard(), QuickStartCard()

### Community 29 - "Community 29"
Cohesion: 0.29
Nodes (6): StudioDestination, COMMERCIAL, HOME, MOTION, SETTINGS, TOOLS

### Community 31 - "Community 31"
Cohesion: 0.47
Nodes (3): ActivationOutcome, Failure, Success

### Community 33 - "Community 33"
Cohesion: 0.50
Nodes (4): DubVoiceMode, CLONE_CUSTOM, CLONE_ORIGINAL, GEMINI_TTS

## Knowledge Gaps
- **65 isolated node(s):** `GEMINI`, `OPENAI_COMPATIBLE`, `PORTRAIT_9_16`, `LANDSCAPE_16_9`, `COMMERCIAL_AD` (+60 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 188 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **22 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppSettings` connect `Community 1` to `Community 0`, `Community 2`, `Community 3`, `Community 4`, `Community 5`, `Community 9`, `Community 12`, `Community 17`, `Community 20`, `Community 23`?**
  _High betweenness centrality (0.102) - this node is a cross-community bridge._
- **What connects `GEMINI`, `OPENAI_COMPATIBLE`, `PORTRAIT_9_16` to the rest of the system?**
  _65 weakly-connected nodes found - possible missing edges._
- **Should `Community 0` be split into smaller, more focused modules?**
  _Cohesion score 0.05657805044308112 - nodes in this community are weakly interconnected._
- **Why does `StudioProject` connect `Community 1` to `Community 0`, `Community 3`, `Community 6`, `Community 9`, `Community 11`, `Community 23`, `Community 24`?**
  _High betweenness centrality (0.079) - this node is a cross-community bridge._
- **Should `Community 1` be split into smaller, more focused modules?**
  _Cohesion score 0.05831285831285831 - nodes in this community are weakly interconnected._
- **Why does `AspectRatio` connect `Community 1` to `Community 0`, `Community 2`, `Community 3`, `Community 9`, `Community 10`, `Community 11`, `Community 13`, `Community 17`, `Community 23`?**
  _High betweenness centrality (0.066) - this node is a cross-community bridge._
- **Should `Community 2` be split into smaller, more focused modules?**
  _Cohesion score 0.06811263318112633 - nodes in this community are weakly interconnected._