---
name: Peekturn
description: Android reading and video language-learning surfaces rendered in translucent Liquid Glass over calm paper stocks.
colors:
  primary: "#0066DC"
  on-primary: "#FFFFFF"
  primary-container: "#D9EAFF"
  background: "#EEF5FC"
  surface: "#F9FCFF"
  surface-low: "#F3F8FD"
  ink: "#0C1829"
  muted: "#425268"
  divider: "#D2E0EE"
  error: "#A93530"
  launcher-background: "#F6ECD1"
typography:
  screen: {fontFamily: "sans-serif", fontSize: "27px", fontWeight: 700, lineHeight: "33px"}
  section: {fontFamily: "sans-serif", fontSize: "18px", fontWeight: 600, lineHeight: "25px"}
  row: {fontFamily: "sans-serif", fontSize: "15px", fontWeight: 600, lineHeight: "21px"}
  body: {fontFamily: "sans-serif", fontSize: "16px", fontWeight: 400, lineHeight: "24px"}
  metadata: {fontFamily: "sans-serif", fontSize: "12px", fontWeight: 400, lineHeight: "17px"}
rounded: {thumbnail: "10px", inline-video: "16px", card: "18px", group: "20px", resume: "22px", lookup: "24px", dock: "28px"}
spacing: {metadata: "4px", small: "8px", row: "12px", section: "16px", gutter: "20px"}
components:
  video-options: {size: "48px", textColor: "{colors.muted}"}
  resume-row: {backgroundColor: "{colors.surface}", rounded: "{rounded.resume}"}
  lookup: {backgroundColor: "{colors.surface}", rounded: "{rounded.lookup}"}
  primary-action: {backgroundColor: "{colors.primary}", textColor: "{colors.on-primary}"}
  metadata: {typography: "{typography.metadata}", textColor: "{colors.muted}"}
---

# Peekturn Design System

## Overview

A book page, a video subtitle, or a selected word gets the strongest emphasis on its screen. Surrounding shelves, floating docks, sheets, and lookup overlays use translucent **Liquid Glass** surfaces (`LiquidGlassCard`, `LiquidGlassPill`, `liquidGlassSurface`) with directional specular rims, soft sheen gradients, and WCAG AA `>= 4.5:1` composited contrast. Reading pages themselves remain calm, uniform paper stocks without ambient glow orbs so long-form reading stays effortless.

- **Brand name**: **Peekturn** (English) / **憩页** (Simplified Chinese).
- **Frontmatter baseline**: Expresses **Crystal Glass** (`crystal`, default installation theme) at nominal density for design tooling. Implement all Android layout in `dp` and typography in `sp` so display density and accessibility font scale (up to `2x`) continue to work.
- **Canonical token sources**: [Theme.kt](app/src/main/java/app/peekturn/reader/ui/Theme.kt), [LiquidGlass.kt](app/src/main/java/app/peekturn/reader/ui/LiquidGlass.kt), and [PeekturnIcons.kt](app/src/main/java/app/peekturn/reader/ui/PeekturnIcons.kt).

## Brand & Launcher Icon

- **Background**: Warm pale cream `#F6ECD1` (`@color/launcher_background`, 4-corner mean sampled from `ios-cat-2-pale-cream.jpg`), reserved exclusively for the adaptive launcher icon and brand mark—never used as an in-app UI tint.
- **Foreground**: The **Cat 2 Pale Cream Layered Paper peeking tuxedo cat** over an open terracotta-bound cream book (`@drawable/peekturn_foreground`), extracted cleanly with transparent background, solid book pages, and soft contact shadow inside Android's `66 dp` (`132 px` radius, `max_radius <= 127 px`) adaptive circular safe zone with zero halo fringe.
- **Monochrome**: Matching simplified silhouette in `@drawable/peekturn_monochrome` for Android themed icons.
- **Layers**: Keep `@color/launcher_background`, `@drawable/peekturn_foreground`, and `@drawable/peekturn_monochrome` separated in [ic_launcher.xml](app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml).

## In-App Icon System

- **Single source**: Official MIT-licensed **Phosphor Icons** (`@phosphor-icons/core@2.1.1`) deterministically converted into 41 Compose `ImageVector` entries in [PeekturnIcons.kt](app/src/main/java/app/peekturn/reader/ui/PeekturnIcons.kt) (`256 × 256` viewport, `24 dp` default size, `SolidColor(Color.Black)` filled paths). License provenance is kept in `app/src/main/assets/licenses/LICENSE-Phosphor.txt` and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
- **State pairing**: Use **Outline (`Regular`)** for unselected/resting controls and **Solid (`Fill`)** for active/selected states:
  - `HomeNavigation`: `BookOpen`/`BookOpenFilled`, `Video`/`VideoFilled`, `Statistics`/`StatisticsFilled`, `Settings`/`SettingsFilled`.
  - `VideoModeMenu`: `VideoFilled`/`Video` (`Watch`) and `BookOpenFilled`/`BookOpen` (`Read`).
  - Primary playback and video thumbnail placeholder medallions: `PlayFilled` / `PauseFilled`.
- **Directionality & targets**: Directional chevrons and back arrows mirror in RTL; playback transport retains direction. Every interactive icon control maintains a `>= 48 dp` touch target and spoken accessibility label; repeated overflow buttons include the book, video, or profile title.
- **Hard rules**:
  - **NEVER** hand-write raw LLM SVG paths for app icons.
  - **NEVER** use muddy 20%-alpha duotone strokes inside small icons or icon medallions (`LiquidGlassIconBadge` uses crisp single-tint Phosphor vectors on a translucent primary-container squircle).

## Colors & Themes

Seven themes are supported, all verified at WCAG AA `>= 4.5:1` contrast across text, container, and error roles (`ThemePaletteTest`, `LiquidGlassIconsUnitTest`):

| Theme key | Name (EN / ZH) | Canvas | Accent | Notes |
| --- | --- | --- | --- | --- |
| `crystal` | Crystal Glass / 冰晶清透 | `#EEF5FC` | `#0066DC` | Default installation theme; cool ice-blue glass with `#0C1829` ink and `#425268` muted ink |
| `frost` | Satin Frost / 曜石柔雾 | `#ECEFF4` | `#2454C6` | Pearl-slate frosted acrylic with `#111827` ink |
| `light` | Classic White / 经典白 | `#FAFAFA` | `#3267C8` | Neutral near-white paper stock |
| `warm` | Warm Paper / 暖纸 | `#F5F0E5` | `#3267C8` | Warm parchment stock with `#38352F` sepia-charcoal ink |
| `sage` | Sage / 鼠尾草 | `#E6EDDF` | `#3166C7` | Soft vegetal stock with `#303A2E` forest ink |
| `dark` | Focus Dark / 专注深色 | `#1D1E20` | `#8AB1F5` | Charcoal stock with dark specular glass chrome |
| `oled` | Midnight / 午夜黑 | `#000000` | `#8AB1F5` | True OLED black canvas with stepping dark surfaces (`#111214` / `#151820`) |

`LiquidGlassBackdrop` paints subtle radial ambient light behind shelves, statistics, and settings. Publication reading pages and fullscreen video keep pure paper or black surrounds with no ambient orbs. Error text uses the semantic `error` role beside the affected control.

## Typography

- **App shell**: Android system sans. Screen headings `27/33 sp` bold, section headings `18/25 sp` semibold, row titles `15/21 sp` semibold, body text `16/24 sp`, metadata `12/17 sp`.
- **Headword & editorial accents**: `LearningPopup` sets the selected headword in Source Serif 4 (`21/25 sp` when inline tabs are active, `24/29 sp` stacked, `23/28 sp` in compact video or external overlay mode). Quoted source sentences and fallback clothbound book covers also use serif typography.
- **Numbers & time**: Video clocks (`01:35 / 05:00`), transcript timestamps, and statistics figures use tabular numerals (`fontFeatureSettings = "tnum"`) with compact unit-attached durations (`1h 26m`) in metric columns so narrow phones never orphan units.
- **Publication body**: Follows reader preferences (`System font`, `Literata`, `Source Serif 4`, `Noto Serif`, `Atkinson Hyperlegible`, `Source Sans 3`) and preserves hierarchy up to `2x` system font scale.

## Elevation, Surfaces & Shapes

Depth comes from translucent glass fills (`glassFill` / `glassFillStrong`), 135-degree specular sheen gradients, `1 dp` directional rim borders (`specularTopRim` to `specularBottomRim`), and soft tinted drop shadows (`dropShadowColor`):
- Standard shelf cards: `18 dp` corners, `2 dp` elevation.
- Grouped settings cards: `20 dp` corners.
- Hero resume cards (`Continue reading` / `Continue watching`) and active dock pills: `22 dp` corners, `strong = true`, `5 dp` elevation.
- In-app `LearningPopup` and modal dialogs: `24 dp` corners, `strong = true`, `8 dp` elevation (`18 dp` corners, `2 dp` elevation for cross-app Floating Lookup overlay).
- Floating `ReaderMenuBar` dock: `26 dp` corners.
- Floating `HomeNavigation` dock and modal bottom sheets: `28 dp` corners (`8 dp` elevation on `HomeNavigation`).
- Video thumbnails: `10 dp` corners (square `0 dp` when full-bleed inside the `22 dp` hero card); portrait inline 16:9 video frame: `16 dp` corners; icon medallions (`LiquidGlassIconBadge`): `11 dp` on a `34 dp` square; segmented tabs, filter chips, and collapsed transport pills: `CircleShape`.

### No-Bleed Floating Surfaces

Floating navigation chrome over scrollable text must never create double-text bleed-through. `HomeNavigation` uses `liquidGlassSurface(..., strong = true, modal = true, elevation = 8.dp)` (adding a 96%-opacity surface backing beneath the specular glass fill) combined with a vertical bottom edge fade scrim (`0%` transparent → `35%` `0.72` → `100%` `0.94` background) across all light and dark themes.

## Screen & Component Contracts

### Navigation Dock (`HomeNavigation`)

- Floats inside a `28 dp` frosted Liquid Glass capsule inset `14 dp` horizontally and `6 dp` vertically above system navigation bars (`MainActivity.kt`).
- Four destinations: Library, Video, Statistics, Settings—each with visible label and Phosphor icon (`Regular` unselected, `Filled` selected inside a `22 dp` tinted specular pill).
- Measures localized labels at the active font scale and switches cleanly to a `2 × 2` capsule grid when any label cannot fit on one row.

### Book Library & Editorial Clothbound Covers

- `20 dp` side gutters, `16 dp` top padding, `10 dp` vertical card spacing, `104 dp` bottom scroll clearance above the floating dock.
- Asymmetric book-jacket cover shape (`3 dp` spine start, `8 dp` page end, `2:3` aspect ratio).
- Books without embedded cover art render deterministic **editorial clothbound covers** ([BookCover.kt](app/src/main/java/app/peekturn/reader/ui/BookCover.kt)) drawn from 5 low-saturation palettes (`Slate Navy`, `Warm Terracotta`, `Forest Sage`, `Espresso Umber`, `Deep Plum`), with a `3 dp` left spine highlight sheen, cream rule, and `FontFamily.Serif` mini-title (up to 3 lines)—never flat grey monogram boxes.

### Video Library & `Continue watching` Hero Card

- **`Continue watching` hero card** ([VideoLibraryScreen.kt](app/src/main/java/app/peekturn/reader/video/VideoLibraryScreen.kt)): `22 dp` strong Liquid Glass card with a full-bleed 16:9-cropped top thumbnail (`148 dp` tall, `128 dp` on narrow viewports) and soft bottom scrim, up to **3 title lines** (`maxLines = 3`), channel subtitle, trailing `48 dp` overflow menu, progress line, and download status.
- **Shelf rows & playlists**: `18 dp` Liquid Glass cards with `104 dp` wide (`84 dp` narrow) 16:9 thumbnails, up to **3 title lines** (`maxLines = 3`), bottom-end clock duration badge, and a full-width `3 dp` translucent bottom progress track inside the thumbnail.
- **Missing video thumbnails** ([VideoThumbnail.kt](app/src/main/java/app/peekturn/reader/video/VideoThumbnail.kt)): Dark-slate cinema gradient (`#334E68 → #1B2838 → #0F172A`) with a centered `34 dp` frosted circular `PlayFilled` medallion—never an empty grey box.

### Video Player, Transcript & Background Audio

- **Top bar (Option 1)** ([VideoScreen.kt](app/src/main/java/app/peekturn/reader/video/VideoScreen.kt)): Back button, single-line title (tap for episode sheet or full title), compact 2-icon segmented Liquid Glass pill `[VideoFilled/Video | BookOpenFilled/BookOpen]` (`Watch | Read`, `34 dp` pill inside `48 dp` touch wrapper), `Sliders` settings icon, and `Fullscreen` / `ExitFullscreen`.
- **No `"仅音频"` (`Audio only`) control in the top bar**: Background and screen-off audio runs automatically through `VideoPlaybackService` (`MediaSessionService`) independently of `audioOnly`. Internal `audioOnly` state remains in `VideoViewModel` / `PeekturnStore` solely for Read-mode audio-only streaming and offline audio downloads.
- **Portrait inline video & transcript**: Inline 16:9 video frame has `12 dp` horizontal inset (`4 dp` vertical padding) and `16 dp` rounded corners. No redundant `"Subtitles"` header divider appears above the transcript. Inactive `VideoTranscriptRow` cues stay calm and borderless; **only the active current sentence** renders the highlighted glass card (`activeSentenceBackground` with `1 dp` primary border).
- **Hard playback & caption invariants**:
  - `PortraitTools` keeps the `96 dp` 2-row contract (`PortraitToolsHeight = 96.dp`, plus navigation bar inset).
  - `FullscreenCaptions` / `LandscapeFullscreenCaption` keeps subtitles at most **2 lines**, anchored to the fitted picture's bottom edge (`0 dp` bottom gap), with **zero coupling to `toolsVisible`** (enforced by `tools/ci/ui_lint.py` `CaptionChromeCoupling` and `FullscreenCaptionUiContractTest`).
  - Portrait fullscreen preserves its separate below-picture or overlay subtitle contract.

### Word Lookup Popup (`LearningPopup`)

- **Dynamic content-hugging height** ([LearningPopup.kt](app/src/main/java/app/peekturn/reader/learning/LearningPopup.kt)): Portrait popups use `heightIn(min = lockedMinHeight, max = maxSheetHeight)` (`68%` normal, `92%` expanded or showing original sentence; `84%`/`88%` in landscape/compact video) so normal lookups show **all content in one pass with zero scrolling on open**.
- **Header**: Serif headword with speaker button hugging the headword + compact inline `[Explain | Dictionary]` Liquid Glass pill (used when `!externalOverlay`, `fontScale < 1.25`, `maxWidth >= 340 dp`, and selection is single-line `<= 18` chars; stacks to a full-width pill row otherwise) + `48 dp` close button, followed by a single stable IPA / part-of-speech line.
- **Body**:
  - Meaning line (`15.5 sp` semibold on Explain, `15 sp` regular on Dictionary).
  - Borderless left-accented (`2.5 dp` primary bar + subtle primary tint) inline **Context** strip.
  - **2 bilingual examples** separated by whisper hairlines (`onSurface` `7%` alpha), each with an independent `48 dp` wide (`44–48 dp` high) speaker button aligned to the first line.
  - Clean editorial inline **Synonyms / Antonyms** (`FlowRow`, no boxed chips), paired with optional sentence `Replay`. The footer row and its divider are omitted when neither relations nor `Replay` is present.
- **Tab-switch height floor**: `lockedMinHeight` records the highest measured height for the active selection so vertical tab coordinates stay locked across `Explain ↔ Dictionary` switches. At `2x` accessibility font scale, tabs stack full-width and body content scrolls cleanly (`CompactLearningPopupUiTest`, `CompactLearningPopupGeometryTest`, `ExplanationRelationsUiTest`).

### Immersive EPUB Reader & Typography Sheet

- **Zero persistent corner menu controls** ([ReaderChrome.kt](app/src/main/java/app/peekturn/reader/reader/ReaderChrome.kt)): `ReaderPosition` renders only passive, non-interactive `11 dp` chapter and progress labels (`PassiveReaderPosition` enforced by `tools/ci/ui_lint.py`). Only a center-page tap toggles the floating `26 dp` Liquid Glass `ReaderMenuBar` (`Contents`, `Layout`, `Features`, `Listen`) and expanded `ReaderNarrationCard`.
- **Collapsed narration pill**: While chrome is hidden during active narration, `ReaderCompactNarration` shows only a centered 3-button translucent Liquid Glass pill (`Previous`, `Play/Pause`, `Next`) with `48 dp` touch targets and no persistent "Menu" label.
- **Typography sheet**: `ReaderTypographySheet` preserves live preview, 7-theme picker, font family dialog, primary presets (`Size`, `Line height`, `Side margins`), expandable `More layout options`, and draft commit only on `Apply`.

### Statistics Screen

- Top bar pairs the screen title with a `[7 days | 30 days]` segmented Liquid Glass pill ([StatisticsScreen.kt](app/src/main/java/app/peekturn/reader/ui/StatisticsScreen.kt)).
- Summary card highlights `Today` as a primary-tinted hero figure (`38/42 sp` bold, tabular numerals) alongside `This week` and `Total`.
- `ReadingChart` (`164 dp` height) draws whisper dashed horizontal gridlines (`onSurface` `7%` alpha), localized 7-day weekday ticks (`EEE`) with a bold primary label for today (or start/end dates in 30-day mode), and a primary vertical-gradient active bar for today with a subtle top highlight.
- Shows a plain, honest empty state before learning time is recorded.

### Settings Progressive Disclosure

- `SettingsScreen` caps content width at `640 dp` with `20 dp` horizontal padding and groups rows inside `20 dp` `SettingsGroup` glass cards with `34 dp` `LiquidGlassIconBadge` Phosphor medallions ([SettingsScreen.kt](app/src/main/java/app/peekturn/reader/ui/SettingsScreen.kt)).
- `AppearancePreference` starts **collapsed** to the active theme summary and color dot, expanding `ThemeChoices` inline on tap (and collapsing back on a second tap). `ThemeChoices` adapts column count (`4`, `3`, `2`, or `1`) so words never split mid-word.
- AI profiles show concise radio summary rows on the top-level screen; raw credentials and fields (`API key`, `Base URL`, `Model ID`, `Temperature`) stay inside `ModelConfigurationDialog` with `Advanced settings` collapsed by default for already-configured profiles.

## Do's and Don'ts

- **Do** give every interactive icon a `>= 48 dp` touch target and verify adjacent targets never overlap on narrow viewports or `2x` font scale.
- **Do** use generated Phosphor `Regular`/`Fill` icons from `PeekturnIcons.kt` and `MaterialTheme.colorScheme` / `LocalLiquidGlass` tokens for all in-app UI.
- **Do** keep reading pages calm and free of ambient glow orbs or persistent corner controls, and keep floating docks frosted (`modal = true` + fade scrim) so scrolled text never bleeds through.
- **Don't** hand-write raw LLM SVG paths or add muddy 20%-alpha duotone strokes to small icons or badges.
- **Don't** add `"Audio only"` / `"仅音频"` back to `VideoTopBar` or couple fullscreen caption layout to `toolsVisible`.
- **Don't** use launcher pale cream `#F6ECD1` inside app screens, or duplicate obvious actions with redundant headers or secondary labels.
