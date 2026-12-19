---
status: accepted
---

# Independent Fullscreen Caption Geometry and Lossless Playback Segments

Fullscreen subtitles keep fixed layout geometry completely independent of playback control visibility (`toolsVisible`), with separate portrait and landscape contracts: landscape fullscreen renders at most two lines anchored with `0 dp` bottom gap to the fitted picture edge, while portrait fullscreen keeps below-picture or overlay placement. All displayed caption pages and playback groups are built via `CaptionWatchSegment` and `captionDisplayEndMs` over source character ranges and timing anchors without rewriting, dropping, or reordering original subtitle words.

## Considered Options

- **Shifting captions upward when playback controls appear**: Rejected because toggling controls caused captions to jump and rewrap mid-sentence, breaking reading continuity and tap-to-look-up targeting.
- **Rewriting or AI-rephrasing auto-generated captions into cleaner text**: Rejected because it alters the original English heard in the video and breaks exact cue identity and timing anchors.

## Consequences

- `tools/ci/ui_lint.py` (`CaptionChromeCoupling`) rejects any reference to `toolsVisible` inside `FullscreenCaptions` or `LandscapeFullscreenCaption`.
- `FullscreenCaptionUiContractTest`, `CaptionWatchSegmentsTest`, `LandscapeCaptionBoundaryRegressionTest`, `LandscapeCaptionOwnershipRegressionTest`, and their device counterparts enforce lossless text, timing bounds, and tap-to-look-up ownership.
- `PortraitTools` maintains a fixed `96 dp` two-row contract independent of the portrait picture and scrolling transcript layers.
