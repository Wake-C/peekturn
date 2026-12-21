# Peekturn

## Purpose

An Android app (**Peekturn** / **憩页**) for people who know some English and want to enjoy books, articles and videos that still feel difficult. Connect unfamiliar words with their meaning in context, pronunciation and the scenes where they occur.

Help people stay with content they care about and finish more of it. Reading, listening and watching remain the main experience; learning tools support them.

## UX taste

- Keep help close at hand, brief and easy to dismiss.
- Protect continuity. Looking up a word, opening controls or changing presentation should preserve the user's place and playback intent.
- Trust familiar reading and playback habits. Do not explain or duplicate actions the interface already makes clear.
- Keep frequent actions within reach. Put occasional choices and technical details behind clearly named controls; keep them discoverable and editable.
- Make shared actions, reading preferences and controls consistent across books and videos.
- Keep normal operation quiet. Show honest empty states and clear, recoverable failures.

## UI taste

- Calm, polished and reader-like, not a technical dashboard.
- Use typography, spacing and alignment to establish hierarchy before adding borders, cards or decoration.
- Keep controls compact but comfortable to touch (`>= 48 dp` interactive hit targets). Minimal does not mean cramped, obscure or low-contrast (`>= 4.5:1` WCAG AA across all 7 themes).
- Use official MIT-licensed Phosphor Icons (`PeekturnIcons.kt`, Regular outlines for resting states, Filled solids for active states) with accessible labels. Never hand-write raw LLM SVG paths or muddy 20%-alpha duotone strokes inside small icons or badges.
- Keep floating docks and sheets frosted (`modal = true` + edge fade scrim) so scrolled text never bleeds through. Keep reading pages calm and free of ambient glow orbs or persistent corner controls.
- Reserve `#F6ECD1` pale cream and the Cat 2 layered-paper peeking tuxedo cat artwork exclusively for the adaptive launcher icon. Extend the existing visual language in [DESIGN.md](DESIGN.md).

## Code preferences

- Prefer mature, widely used, actively maintained libraries and platform APIs over building common capabilities from scratch. Check fit, license, maintenance and integration cost.
- Use intended APIs and extension points rather than rebuilding library internals. Readium owns EPUB layout and navigation; preserve the original publication and its locators.
- Reuse existing project solutions before adding dependencies or abstractions. Keep custom code small and specific to Peekturn.
- Give each rule one owner. Keep policy, parsing and persistence below the UI, with explicit, local orchestration.
- Do not add complexity for hypothetical needs. Explain material tradeoffs before expanding scope.

## Validation

- Add or update the smallest useful regression tests for changed behavior and its callers. Run targeted tests; reserve full suites for cross-cutting changes or requested release gates, not packaging alone.
- When local unit tests and API 35 emulator E2E checks have already passed on the exact verified commit, do not re-run the full local suite again immediately before pushing for GitHub release packaging.
- Verify behavior changes end to end through real screens and controls in the installed signed production app. Repeat the affected journey and relevant reopen, background and offline transitions.
- Use real content and services when the behavior depends on them. Mocks, controller calls and successful builds do not replace user-level acceptance.
- Inspect device screenshots for UI consistency, readability, spacing and touch targets. Verify audible behavior when changing speech or playback.
- After substantial features or refactors, build and verify a signed production APK using the existing release key (`cdd2c4fb...`). Report its path, version, installation result and checks performed.
- Report passed, failed and unavailable checks separately. A skipped or blocked check is not a pass. Documentation-only changes need document and Python lint/test checks (`python3 tools/ci/ui_lint.py` and `python3 -m unittest discover -s tools/tests`), not an app build.

## Working boundaries

- Read the affected code and tests before changing behavior. Preserve unrelated work in a dirty worktree.
- Keep credentials and reading content private, including in logs and test artifacts. Never clear user data or uninstall the app to bypass a test or installation failure.
- Commit, push, tag and publish only on explicit request. A version-tag push can publish automatically.
- VibeReading is a separate product, not a source of code or assets.
- Update this guide only when intent, design principles or working standards change. Keep implementation detail beside code and history in Git; do not append task diaries or feature inventories. README files are for users.

## Enforced contracts

| Rule | Enforcement |
| --- | --- |
| Keep fullscreen subtitle geometry independent of playback controls, with separate portrait and landscape contracts. | `tools/ci/ui_lint.py` (`CaptionChromeCoupling`) rejects `toolsVisible` coupling; `FullscreenCaptionUiContractTest` checks native layout. |
| Keep immersive reader position labels passive with zero persistent corner menu controls. | `tools/ci/ui_lint.py` (`PassiveReaderPosition`) rejects gesture modifiers and buttons inside `ReaderPosition`; `tools/tests/test_ui_lint.py` guards the rule. |
| Display pages must retain the original text, cue identity and available timing anchors. | `CaptionWatchSegment` owns source ranges and anchors; `captionDisplayEndMs` owns display time bounds. `CaptionWatchSegmentsTest`, `LandscapeCaptionBoundaryRegressionTest`, `LandscapeCaptionOwnershipRegressionTest` and their device tests cover lossless text, timing, lookup and touch transitions. |
| Video top bar exposes only `Watch` and `Read` modes (no `"Audio only"` control); background audio runs automatically via `VideoPlaybackService`. | `VideoTopBarModeToggleTest` checks the 2-mode pill and absence of `"Audio only"`; `VideoPlaybackServiceTest` checks service session ownership. |
| In-app icons use deterministic `256 × 256` Phosphor Regular/Fill vectors, and all 7 themes meet WCAG AA `>= 4.5:1` contrast. | `LiquidGlassIconsUnitTest` verifies all 41 vectors and RTL rules; `ThemePaletteTest` verifies 7-theme contrast and Readium mapping. |
| Word lookup keeps vertical tab coordinates stable across `Explain ↔ Dictionary` switches and fits normal content cleanly. | `CompactLearningPopupUiTest`, `CompactLearningPopupGeometryTest`, and `ExplanationRelationsUiTest` guard layout, inline context, and `2x` font scale. |
| Provider presets must leave custom endpoint and model identifiers editable and intact. | `ModelConfigurationUiTest` exercises advanced fields; `ModelProfilePersistenceTest` checks reload; `ExplanationClientTest` checks the transmitted model and endpoint. |
| Publish a GitHub release from the reviewed main commit and its named version tag. | `tools/release.sh github <tag>` checks the commit and pushes the two refs atomically. The Release APK workflow builds and signs the download. |
| Identify the failed signing credential lookup and its exit status, and keep release signer continuity (`cdd2c4fb...`). | Both local packagers use `tools/lib/signed-gradle.sh`; `tools/local-release.sh` verifies signer SHA-256; `tools/tests/test_local_release.py` exercises Keychain failures. |

## Read when relevant (Single source of truth)

- [Domain terminology](CONTEXT.md): ubiquitous language and terms to avoid.
- [Design system](DESIGN.md): Liquid Glass tokens, 7 themes, Phosphor icons, adaptive launcher icon, and screen/component contracts.
- [Architecture decisions](docs/adr/): durable trade-offs and boundaries (Readium chrome, icons, automatic background audio, fullscreen captions, lookup geometry, signing continuity, and Google Play commercialization risks).
- [Integration constraints](agent-doc/essential/ARCHITECTURE.md): external library and platform traps, only for the integration being changed.
- [Validation and delivery](agent-doc/essential/DELIVERY.md): test entry points, local production packaging and device checks.
- [Release](RELEASE.md) and [third-party notices](THIRD_PARTY_NOTICES.md): signing setup, Play Store prerequisites, and dependency provenance.
