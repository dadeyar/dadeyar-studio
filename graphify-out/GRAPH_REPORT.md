# Graph Report - video-generator  (2026-12-04)

## Corpus Check
- Corpus is ~29,375 words - fits in a single context window. You may not need a graph.

## Summary
- 600 nodes · 1892 edges · 21 communities (10 shown, 11 thin omitted)
- Extraction: 99% EXTRACTED · 1% INFERRED · 0% AMBIGUOUS · INFERRED: 25 edges (avg confidence: 0.83)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Community 0
- Community 1
- Community 2
- Community 3
- Community 5
- Community 7
- Community 10
- Community 11
- Community 12
- Community 13
- Community 14
- Community 15
- Community 16

## God Nodes (most connected - your core abstractions)
1. `AppSettings` - 41 edges
2. `StudioStorage` - 39 edges
3. `AiProviderService` - 31 edges
4. `StudioProject` - 28 edges
5. `StudioAiWorkflows` - 27 edges
6. `AutoDubScreen()` - 26 edges
7. `VoiceCloneScreen()` - 25 edges
8. `ToolsHubScreen()` - 22 edges
9. `VoiceStudioService` - 21 edges
10. `MainShellScreen()` - 20 edges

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

## Communities (21 total, 11 thin omitted)

### Community 1 - "Community 1"
Cohesion: 0.06
Nodes (27): MainActivity, LicenseCrypto, LicenseDuration, LIFETIME, ONE_MONTH, ONE_YEAR, THREE_MONTHS, VerificationResult (+19 more)

### Community 2 - "Community 2"
Cohesion: 0.08
Nodes (22): AppSettings, CharacterPreset, EnvironmentPreset, ProductAsset, StudioProject, StudioLibrarySnapshot, StudioStorage, CharacterPromptBundle (+14 more)

### Community 3 - "Community 3"
Cohesion: 0.08
Nodes (9): AudioDecoder, VideoAnalyzer, KeyframesResult, VideoAudioMuxer, WavUtils, WavData, GeminiTtsService, OmniVoiceSpaceService (+1 more)

### Community 5 - "Community 5"
Cohesion: 0.06
Nodes (46): AiProviderType, GEMINI, OPENAI_COMPATIBLE, DubSegment, DubTargetLanguage, ARABIC, ENGLISH, PERSIAN (+38 more)

### Community 7 - "Community 7"
Cohesion: 0.12
Nodes (6): AspectRatio, LANDSCAPE_16_9, PORTRAIT_9_16, DubTrackAssembler, AiProviderService, Phase2EnginesTests

### Community 10 - "Community 10"
Cohesion: 0.34
Nodes (3): VoiceStudioVoice, VoiceStudioService, SettingsScreen()

### Community 13 - "Community 13"
Cohesion: 0.20
Nodes (8): ToolModuleSpec, ToolRoute, AUTO_DUB, CHARACTERS, ENVIRONMENTS, PRODUCTS, STT, VOICE_CLONE

### Community 14 - "Community 14"
Cohesion: 0.33
Nodes (4): CreateProjectDialog(), HomeScreen(), ProjectRowCard(), QuickStartCard()

### Community 15 - "Community 15"
Cohesion: 0.29
Nodes (6): StudioDestination, COMMERCIAL, HOME, MOTION, SETTINGS, TOOLS

### Community 16 - "Community 16"
Cohesion: 0.50
Nodes (4): DubVoiceMode, CLONE_CUSTOM, CLONE_ORIGINAL, GEMINI_TTS

## Knowledge Gaps
- **58 isolated node(s):** `GEMINI`, `OPENAI_COMPATIBLE`, `PORTRAIT_9_16`, `LANDSCAPE_16_9`, `COMMERCIAL_AD` (+53 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 163 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **11 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppSettings` connect `Community 2` to `Community 0`, `Community 1`, `Community 3`, `Community 4`, `Community 5`, `Community 6`, `Community 7`, `Community 8`, `Community 10`, `Community 14`?**
  _High betweenness centrality (0.104) - this node is a cross-community bridge._
- **What connects `GEMINI`, `OPENAI_COMPATIBLE`, `PORTRAIT_9_16` to the rest of the system?**
  _58 weakly-connected nodes found - possible missing edges._
- **Should `Community 0` be split into smaller, more focused modules?**
  _Cohesion score 0.05269497139415839 - nodes in this community are weakly interconnected._
- **Why does `AiProviderService` connect `Community 7` to `Community 0`, `Community 1`, `Community 2`, `Community 6`, `Community 8`, `Community 10`?**
  _High betweenness centrality (0.060) - this node is a cross-community bridge._
- **Should `Community 1` be split into smaller, more focused modules?**
  _Cohesion score 0.055944055944055944 - nodes in this community are weakly interconnected._
- **Why does `StudioProject` connect `Community 2` to `Community 1`, `Community 4`, `Community 5`, `Community 6`, `Community 7`, `Community 8`, `Community 14`?**
  _High betweenness centrality (0.053) - this node is a cross-community bridge._
- **Should `Community 2` be split into smaller, more focused modules?**
  _Cohesion score 0.08257229832572298 - nodes in this community are weakly interconnected._