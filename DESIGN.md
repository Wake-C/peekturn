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
  launcher-background: "#FBD149"
typography:
  screen: {fontFamily: "sans-serif", fontSize: "27px", fontWeight: 700, lineHeight: "33px"}
  section: {fontFamily: "sans-serif", fontSize: "18px", fontWeight: 600, lineHeight: "25px"}
  row: {fontFamily: "sans-serif", fontSize: "15px", fontWeight: 600, lineHeight: "21px"}
  body: {fontFamily: "sans-serif", fontSize: "16px", fontWeight: 400, lineHeight: "24px"}
  metadata: {fontFamily: "sans-serif", fontSize: "12px", fontWeight: 400, lineHeight: "17px"}
rounded: {thumbnail: "8px", card: "18px", group: "20px", resume: "22px", lookup: "24px", dock: "28px"}
spacing: {metadata: "4px", small: "8px", row: "12px", section: "16px", gutter: "20px"}
components:
  video-options: {size: "48px", textColor: "{colors.muted}"}
  resume-row: {backgroundColor: "{colors.surface}", rounded: "{rounded.resume}"}
  lookup: {backgroundColor: "{colors.surface}", rounded: "{rounded.lookup}"}
  primary-action: {backgroundColor: "{colors.primary}", textColor: "{colors.on-primary}"}
  metadata: {typography: "{typography.metadata}", textColor: "{colors.muted}"}
---

# Peekturn design system

## Overview

A book page, a subtitle or a selected word gets the strongest emphasis on its screen. Surrounding shelves, floating docks, sheets and lookup overlays use translucent **Liquid Glass** surfaces (`LiquidGlassCard`, `LiquidGlassPill`, `LiquidGlassSurface`) with directional specular rims, soft sheen gradients and WCAG >= 4.5:1 ink contrast. Reading pages themselves remain calm, uniform paper stocks without ambient glow orbs so long-form reading stays effortless. The localized Chinese app name remains **憩页**.

This is the Android design baseline. The frontmatter expresses **Crystal Glass** (`crystal`, the default theme) at nominal density for design tools. Implement layout in dp and type in sp so display density and the reader's font scale continue to work. Compose color schemes, `LiquidGlassPalette` tokens and theme variants live in [Theme.kt](app/src/main/java/app/peekturn/reader/ui/Theme.kt) and [LiquidGlass.kt](app/src/main/java/app/peekturn/reader/ui/LiquidGlass.kt).

## Colors & Themes

**Crystal Glass** (`crystal`, `冰晶清透`) is the default installation theme: a cool ice-blue canvas (`#EEF5FC`) with translucent glass sheets, `#0C1829` ink, `#425268` secondary ink and `#0066DC` cobalt selection cues. **Satin Frost** (`frost`, `曜石柔雾`) offers a pearl-slate frosted acrylic palette (`#ECEFF4` canvas, `#2454C6` slate-indigo accent, `#111827` ink).

All five established reading stocks are preserved and paired with tailored `LiquidGlassPalette` chrome tokens:
- **Classic White** (`light`, `经典白`): neutral near-white `#FAFAFA` canvas and `#3267C8` blue accent.
- **Warm Paper** (`warm`, `暖纸`): warm parchment `#F5F0E5` canvas and `#38352F` sepia-charcoal ink.
- **Sage** (`sage`, `鼠尾草`): soft vegetal `#E6EDDF` canvas and `#303A2E` forest ink.
- **Focus Dark** (`dark`, `专注深色`): charcoal `#1D1E20` canvas with dark specular glass chrome and `#8AB1F5` accent.
- **Midnight** (`oled`, `午夜黑`): true `#000000` OLED black canvas with `#111214` / `#151820` dark glass overlays.

`LiquidGlassBackdrop` paints subtle radial ambient light behind app shelves, statistics and settings, while publication pages and fullscreen video keep pure paper or black surrounds. The current transcript sentence uses the active theme's primary container tint. Error text uses the semantic error role beside the affected control.

## Typography

The app shell uses Android system sans. Screen headings are 27/33 sp bold, section headings 18/25 sp semibold, row titles 15/21 sp semibold, body text 16/24 sp and metadata 12/17 sp (size/line height). The compact word lookup gives the selected headword a 27/32 sp Source Serif 4 heading (`24/29 sp` in compact landscape video or external overlay mode). Keep the full type hierarchy intact when the system font scale changes up to 2x.

Publication text follows the book and reader preferences (`System font`, `Literata`, `Source Serif 4`, `Noto Serif`, `Atkinson Hyperlegible` and `Source Sans 3`). Quoted source sentences and book shelf titles make selective use of Source Serif 4. Video duration and playback positions use compact clock notation (`01:35 / 05:00`), and statistics use compact unit-attached durations.

## Layout

- **Shelves & visual progress cards.** Start the book and video lists with 20 dp side gutters and 16 dp top padding. Items sit on rounded `LiquidGlassCard` surfaces (`22 dp` strong glass for the `Continue reading` / `Continue watching` hero card; `18 dp` for shelf rows) separated by 10 dp vertical spacing. Video shelf cards display 16:9 thumbnails (`112 dp` wide on hero cards, `104 dp` on standard shelf rows, `88 dp` / `84 dp` on narrow viewports) with bottom-end clock duration badges, a 4 dp horizontal progress track (`HorizontalProgressTrack`), watched position or `Watched` / `Not started` metadata, and offline download state.
- **Floating capsule bottom dock & narrow screens.** `HomeNavigation` floats inside a 28 dp translucent Liquid Glass capsule inset `14 dp` horizontally and `6 dp` vertically above system navigation bars, highlighting the active destination inside a 22 dp specular glass pill. Measure localized labels at the active font scale and switch cleanly to a 2x2 capsule grid when labels cannot fit on one row. `ThemeChoices` adapts column count (`4`, `3`, `2` or `1`) so individual words never split mid-word.
- **Pure center-tap immersive reading & narration.** The book page has zero persistent corner menu buttons: `ReaderPosition` renders only passive, non-interactive 11 dp chapter and progress labels. Only a center-page tap toggles the floating 26 dp Liquid Glass `ReaderMenuBar` (`Contents`, `Layout`, `Features`, `Listen`) and expanded `ReaderNarrationCard`. While chrome is hidden during active read-aloud narration, `ReaderCompactNarration` shows only a centered 3-button translucent Liquid Glass pill (`Previous`, `Play/Pause`, `Next`) with 48 dp touch targets and no persistent "Menu" label.
- **Video and transcripts.** In portrait, the picture sits above a scrollable transcript with tap-to-look-up available in both orientations. Portrait fullscreen preserves below-picture or overlay subtitle placement, while landscape fullscreen limits subtitles to at most two lines anchored to the fitted picture's bottom edge without shifting or rewrapping when playback controls appear.
- **Settings progressive disclosure.** `SettingsScreen` caps content width at 640 dp with 20 dp horizontal padding and groups related rows inside 20 dp `SettingsGroup` glass cards. `AppearancePreference` starts **collapsed**, showing only the active theme summary and color dot until tapped to expand `ThemeChoices` inline (and collapses back on a second tap). AI profiles show concise radio summary rows on the top-level screen; raw credentials and service fields (`API key`, `Base URL`, `Model ID`, `Temperature`) appear only inside `ModelConfigurationDialog` when editing a profile or clicking `Add`.

## Elevation & Depth

Depth comes from translucent glass fills (`glassFill` / `glassFillStrong`), 135-degree specular sheen gradients, 1 dp directional rim borders (`specularTopRim` to `specularBottomRim`) and soft tinted drop shadows (`dropShadowColor`): 2 dp on standard shelf cards, 5 dp on hero resume cards, 6 dp on the floating navigation and reader docks, 8 dp on the in-app `LearningPopup` and modal dialogs, and 2 dp on the external cross-app lookup card.

## Shapes

The shared Liquid Glass squircle corner scale is `8`, `12`, `20`, `24` and `28 dp`. Video thumbnails use `8 dp` corners with a 16:9 crop; icon medallions (`LiquidGlassIconBadge`) use `11 dp` on a `34 dp` square; shelf cards use `18 dp`; grouped settings cards use `20 dp`; hero resume cards and active dock pills use `22 dp`; in-app lookup sheets and dialogs use `24 dp` (`18 dp` for the cross-app overlay); the reader dock uses `26 dp`; modal bottom sheets and the home navigation capsule use `28 dp`; and segmented tabs, filter chips and collapsed transport controls use `CircleShape` pills (`LiquidGlassPill`). Theme swatches remain circular (`46 dp`) with an active primary ring and check badge.

## Components

| Element | Convention to preserve |
| --- | --- |
| Launcher icon | The warm-yellow (`#FBD149`) sculpted 3D tuxedo cat peeking over an open orange-bound book defines the app identity. Keep separate adaptive `@color/launcher_background`, `@drawable/peekturn_foreground` (fitted inside the 66 dp safe zone) and `@drawable/peekturn_monochrome` resources. |
| Interface icons | `PeekturnIcons` use official MIT-licensed Phosphor Icons (`@phosphor-icons/core@2.1.1`) on a `256 × 256` vector grid (rendered at `24 dp`): Regular outlines for resting controls paired with Filled active variants in `HomeNavigation`, video mode toggles, and primary play controls. Directional chevrons and back arrows mirror in RTL; playback transport retains direction. Every interactive icon keeps a >= 48 dp touch target and spoken label; repeated overflow buttons include the book, video or profile title. |
| Bottom navigation | Floating Liquid Glass capsule dock housing Library, Video, Statistics and Settings with icon + visible label and a specular pill on the active tab. |
| Shelf and episode rows | Show cover art or 16:9 video thumbnails with duration badges and 4 dp visual progress tracks. Give cover and title a single `Role.Button` open action, keep up to three title lines on video cards, and place full title, YouTube source link, download and removal in the trailing 48 dp overflow menu. |
| Reader chrome & typography | Pure center-tap immersive page with no corner menu buttons; collapsed narration shows only `Previous`, `Play/Pause` and `Next` in a centered glass pill. `ReaderTypographySheet` preserves live preview, 7-theme picker, font family dialog, primary presets (`Size`, `Line height`, `Side margins`), expandable `More layout options` (`Paragraph spacing`, `Letter spacing`, `Top and bottom space`), and draft commit only on `Apply`. |
| Compact lookup | Inset 24 dp Liquid Glass half-sheet anchored by the serif headword, 48 dp speaker and close buttons, single-line IPA/part-of-speech row, and stable `Explain` / `Dictionary` pill tabs. Show meaning, accent-bar context card, **2 bilingual examples** with independent >= 48 dp speaker controls, **single-row side-by-side Synonyms & Antonyms pills** (wrapping cleanly on narrow widths or 2x font scale), and an initially collapsed `Original sentence` card. |
| Progressive settings & forms | Group settings into translucent cards with 34 dp duotone icon badges. Keep `Appearance` collapsed to its active theme summary until tapped, and keep `API key`, `Base URL`, `Model ID` and `Temperature` inside `ModelConfigurationDialog` (folding `Advanced settings` by default when a profile is already complete). |
| Status, stats & floating lookup | Keep download state and saved position on their item card; provide a plain empty state before learning time is recorded; and explain overlay permission steps before launching Android settings while keeping the external lookup header anchored. |

Sources include [icon geometry](app/src/main/java/app/peekturn/reader/ui/PeekturnIcons.kt), [Liquid Glass primitives](app/src/main/java/app/peekturn/reader/ui/LiquidGlass.kt), [theme palettes](app/src/main/java/app/peekturn/reader/ui/Theme.kt), [launcher layers](app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml), [reader chrome](app/src/main/java/app/peekturn/reader/reader/ReaderChrome.kt), [video shelf](app/src/main/java/app/peekturn/reader/video/VideoLibraryScreen.kt), [lookup](app/src/main/java/app/peekturn/reader/learning/LearningPopup.kt), [settings](app/src/main/java/app/peekturn/reader/ui/SettingsScreen.kt) and [theme choices](app/src/main/java/app/peekturn/reader/ui/ThemeChoices.kt).

## Do's and Don'ts

- Give every small glyph a full >= 48 dp touch target and verify adjacent actions (such as example pronunciation buttons and card overflow menus) do not overlap on narrow screens.
- Keep reading pages calm and free of persistent corner buttons or ambient glow orbs; reserve translucent Liquid Glass elevation for floating chrome, sheets, lookup cards and app shelves.
- Reserve `#FBD149` sunny yellow and peeking-cat artwork for the adaptive app icon; use `MaterialTheme.colorScheme` and `LocalLiquidGlass` tokens for all in-app controls.
- Keep advanced settings and theme grids progressively disclosed until requested, and avoid duplicating an obvious action in a second persistent label or button.
