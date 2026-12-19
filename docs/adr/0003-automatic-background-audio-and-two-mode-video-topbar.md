---
status: accepted
---

# Automatic Background Audio and Two-Mode Video Top Bar

Background and screen-off video audio runs automatically via `VideoPlaybackService` (`MediaSessionService`), so `VideoTopBar` exposes only a compact two-icon segmented Liquid Glass pill (`Watch | Read`) and never displays an `"Audio only"` (`"仅音频"`) mode toggle. Keeping `"Audio only"` in the top bar created a misleading third mode that implied users had to switch modes manually before locking the screen, while competing for horizontal space next to the video title, `Sliders`, and `Fullscreen`.

## Considered Options

- **Three-way `[Watch | Audio only | Read]` dropdown or segmented control**: Rejected because background playback already works automatically in Watch mode and a separate audio-only chrome toggle adds confusion without unique user value.
- **Removing `audioOnly` from state and storage entirely**: Rejected because `Read` mode still uses audio-only streaming to save bandwidth and explicit offline audio downloads still depend on audio-only tracks.

## Consequences

- `audioOnly` remains an internal field in `VideoViewModel` and `PeekturnStore` solely for Read-mode audio streaming and offline audio downloads; it must not be resurfaced as a top-bar mode control.
- `VideoTopBarModeToggleTest` asserts that only `Watch` and `Read` exist in `VideoModeMenu` and that `"Audio only"` is absent.
- `VideoPlaybackService` owns the single Media3 `Player` and `MediaSession` lifetime independently of `VideoActivity` configuration changes or background transitions.
