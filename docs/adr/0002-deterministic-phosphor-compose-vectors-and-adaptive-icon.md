---
status: accepted
---

# Deterministic Phosphor Compose Vectors and Separate Adaptive Launcher Identity

Peekturn generates all 41 in-app interface icons deterministically from official MIT-licensed Phosphor Icons (`@phosphor-icons/core@2.1.1`) into native Compose `ImageVector` filled paths (`256 × 256` viewport, `24 dp` default size) in `PeekturnIcons.kt`, pairing `Regular` outlines for resting states with `Fill` solids for active/selected states. Hand-written LLM SVG paths and 20%-alpha duotone strokes inside small icons or medallions are forbidden because they drift geometrically and look muddy at `18–24 dp`. The brand launcher icon remains visually separate: the A1 Satin Sharp 3D peeking tuxedo cat over an open orange book on warm sunny yellow `#FBD149` (`@color/launcher_background`), fitted inside Android's `66 dp` (`132 px` radius, `max_radius <= 130 px`) adaptive safe zone with a matching monochrome vector silhouette.

## Considered Options

- **Material Icons runtime dependency (`material-icons-extended`)**: Rejected due to APK bloat and weaker editorial cohesion with Liquid Glass surfaces.
- **Hand-authored or LLM-generated SVG paths and duotone fills**: Rejected after visual audits showed inconsistent stroke optical weight, misalignment, and muddy low-alpha fills inside `34 dp` badges.

## Consequences

- Zero runtime icon library dependency is shipped; upstream license provenance is tracked in `app/src/main/assets/licenses/LICENSE-Phosphor.txt` and `THIRD_PARTY_NOTICES.md`.
- `LiquidGlassIconsUnitTest` verifies all 41 `256 × 256` vectors, RTL mirroring for directional icons, and fixed playback direction for transport icons.
- Sunny yellow `#FBD149` is reserved exclusively for the adaptive launcher icon and never used for in-app controls.
