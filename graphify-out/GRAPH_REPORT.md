# Graph Report - video-generator  (2026-12-04)

## Corpus Check
- Corpus is ~16,120 words - fits in a single context window. You may not need a graph.

## Summary
- 416 nodes · 1002 edges · 23 communities (9 shown, 14 thin omitted)
- Extraction: 99% EXTRACTED · 1% INFERRED · 0% AMBIGUOUS · INFERRED: 9 edges (avg confidence: 0.81)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Offline License Cryptography & Manager
- Audio WAV & MediaCodec Decoding
- App Entry & Activation Gate UI
- Tools Hub & Studio Placeholders UI
- Core Studio Domain Models
- Home Screen & Project List UI
- Brand Splash Screen Overlay
- Flexible AI Provider Client
- JSON Studio Storage Layer
- Project Creation & Types
- VoiceStudio Local REST Client
- Dark Studio RTL Theme
- AI Provider & Aspect Ratio Config
- Voice Presets & Gemini TTS
- Studio Navigation Destinations
- Project Lifecycle Stages
- Library Snapshot Persistence

## God Nodes (most connected - your core abstractions)
1. `AiProviderService` - 24 edges
2. `StudioProject` - 21 edges
3. `StudioStorage` - 20 edges
4. `AppSettings` - 19 edges
5. `LicenseStatus` - 18 edges
6. `VoiceStudioService` - 17 edges
7. `MainShellScreen()` - 16 edges
8. `LicenseCrypto` - 15 edges
9. `DestinationContent()` - 14 edges
10. `LicenseDuration` - 13 edges

## Surprising Connections (you probably didn't know these)
- `DestinationContent()` --calls--> `SettingsScreen()`  [INFERRED]
  app/src/main/java/com/dadeyar/studio/ui/screens/MainShellScreen.kt → app/src/main/java/com/dadeyar/studio/ui/screens/SettingsScreen.kt
- `DestinationContent()` --calls--> `ToolsHubScreen()`  [INFERRED]
  app/src/main/java/com/dadeyar/studio/ui/screens/MainShellScreen.kt → app/src/main/java/com/dadeyar/studio/ui/screens/ToolsHubScreen.kt
- `CreateProjectDialog()` --references--> `AspectRatio`  [EXTRACTED]
  app/src/main/java/com/dadeyar/studio/ui/screens/HomeScreen.kt → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `StudioLibrarySnapshot` --references--> `CharacterPreset`  [EXTRACTED]
  app/src/main/java/com/dadeyar/studio/data/StudioStorage.kt → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt
- `StudioLibrarySnapshot` --references--> `EnvironmentPreset`  [EXTRACTED]
  app/src/main/java/com/dadeyar/studio/data/StudioStorage.kt → app/src/main/java/com/dadeyar/studio/data/StudioModels.kt

## Import Cycles
- None detected.

## Communities (23 total, 14 thin omitted)

### Community 0 - "Offline License Cryptography & Manager"
Cohesion: 0.06
Nodes (24): LicenseCrypto, LicenseDuration, LIFETIME, ONE_MONTH, ONE_YEAR, THREE_MONTHS, VerificationResult, AlreadyUsed (+16 more)

### Community 1 - "Audio WAV & MediaCodec Decoding"
Cohesion: 0.07
Nodes (5): AudioDecoder, WavUtils, WavData, GeminiTtsService, OmniVoiceSpaceService

### Community 4 - "Core Studio Domain Models"
Cohesion: 0.12
Nodes (24): CharacterPreset, EnvironmentPreset, ProductAsset, SceneItem, VoiceConfig, VoiceGender, FEMALE, MALE (+16 more)

### Community 11 - "Project Creation & Types"
Cohesion: 0.24
Nodes (10): ProjectType, COMMERCIAL_AD, MOTION_GRAPHICS, StudioProject, CreateProjectDialog(), HomeScreen(), ProjectRowCard(), DestinationContent() (+2 more)

### Community 12 - "VoiceStudio Local REST Client"
Cohesion: 0.34
Nodes (3): VoiceStudioVoice, VoiceStudioService, SettingsScreen()

### Community 14 - "AI Provider & Aspect Ratio Config"
Cohesion: 0.22
Nodes (7): AiProviderType, GEMINI, OPENAI_COMPATIBLE, AppSettings, AspectRatio, LANDSCAPE_16_9, PORTRAIT_9_16

### Community 15 - "Voice Presets & Gemini TTS"
Cohesion: 0.29
Nodes (7): GeminiVoice, AOEDE, CHARON, DESPINA, KORE, ORION, PUCK

### Community 16 - "Studio Navigation Destinations"
Cohesion: 0.29
Nodes (6): StudioDestination, COMMERCIAL, HOME, MOTION, SETTINGS, TOOLS

### Community 17 - "Project Lifecycle Stages"
Cohesion: 0.33
Nodes (6): ProjectStage, ASSEMBLED, BRIEF, FLOW_IN_PROGRESS, PUBLISHED, SCENARIO_READY

## Knowledge Gaps
- **45 isolated node(s):** `GEMINI`, `OPENAI_COMPATIBLE`, `PORTRAIT_9_16`, `LANDSCAPE_16_9`, `COMMERCIAL_AD` (+40 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 146 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **14 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `VoiceStudioService` connect `VoiceStudio Local REST Client` to `Audio WAV & MediaCodec Decoding`, `App Entry & Activation Gate UI`, `JSON Studio Storage Layer`, `Responsive Tablet Shell Navigation`, `API & VoiceStudio Settings UI`, `Project Creation & Types`, `AI Provider & Aspect Ratio Config`?**
  _High betweenness centrality (0.100) - this node is a cross-community bridge._
- **What connects `GEMINI`, `OPENAI_COMPATIBLE`, `PORTRAIT_9_16` to the rest of the system?**
  _45 weakly-connected nodes found - possible missing edges._
- **Should `Offline License Cryptography & Manager` be split into smaller, more focused modules?**
  _Cohesion score 0.06340326340326341 - nodes in this community are weakly interconnected._
- **Why does `AppSettings` connect `AI Provider & Aspect Ratio Config` to `Offline License Cryptography & Manager`, `Audio WAV & MediaCodec Decoding`, `Core Studio Domain Models`, `Home Screen & Project List UI`, `Flexible AI Provider Client`, `JSON Studio Storage Layer`, `Responsive Tablet Shell Navigation`, `API & VoiceStudio Settings UI`, `Project Creation & Types`, `VoiceStudio Local REST Client`, `Library Snapshot Persistence`?**
  _High betweenness centrality (0.081) - this node is a cross-community bridge._
- **Should `Audio WAV & MediaCodec Decoding` be split into smaller, more focused modules?**
  _Cohesion score 0.0670762928827445 - nodes in this community are weakly interconnected._
- **Why does `StudioProject` connect `Project Creation & Types` to `Offline License Cryptography & Manager`, `Tools Hub & Studio Placeholders UI`, `Core Studio Domain Models`, `Home Screen & Project List UI`, `JSON Studio Storage Layer`, `Responsive Tablet Shell Navigation`, `AI Provider & Aspect Ratio Config`, `Project Lifecycle Stages`, `Library Snapshot Persistence`?**
  _High betweenness centrality (0.080) - this node is a cross-community bridge._
- **Should `App Entry & Activation Gate UI` be split into smaller, more focused modules?**
  _Cohesion score 0.08199643493761141 - nodes in this community are weakly interconnected._