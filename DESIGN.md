---
name: Peekturn
description: Android reading and playback controls on quiet paper-like surfaces.
colors:
  primary: "#3267C8"
  on-primary: "#FFFFFF"
  primary-container: "#E8EFFB"
  background: "#FAFAFA"
  surface: "#FFFFFF"
  surface-low: "#F5F6F7"
  ink: "#282C31"
  muted: "#656A70"
  divider: "#E5E7E9"
  error: "#B3423D"
typography:
  screen: {fontFamily: "sans-serif", fontSize: "28px", fontWeight: 600, lineHeight: "34px"}
  section: {fontFamily: "sans-serif", fontSize: "18px", fontWeight: 600, lineHeight: "26px"}
  row: {fontFamily: "sans-serif", fontSize: "15px", fontWeight: 500, lineHeight: "21px"}
  body: {fontFamily: "sans-serif", fontSize: "16px", fontWeight: 400, lineHeight: "24px"}
  metadata: {fontFamily: "sans-serif", fontSize: "12px", fontWeight: 400, lineHeight: "18px"}
rounded: {thumbnail: "8px", resume: "12px", lookup: "20px"}
spacing: {metadata: "3px", small: "8px", row: "12px", section: "16px", gutter: "20px"}
components:
  video-options: {size: "48px", textColor: "{colors.muted}"}
  resume-row: {backgroundColor: "{colors.surface-low}", rounded: "{rounded.resume}"}
  lookup: {backgroundColor: "{colors.surface}", rounded: "{rounded.lookup}"}
  primary-action: {backgroundColor: "{colors.primary}", textColor: "{colors.on-primary}"}
  metadata: {typography: "{typography.metadata}", textColor: "{colors.muted}"}
---

# Peekturn design system

## Overview

A book page, a subtitle or a selected word gets the strongest emphasis on its screen. The surrounding controls use recognizable outlines, labels and blue selection cues. On the video shelf, the cover and title open the item. The trailing overflow button brings together the full title, the original YouTube link and other actions for that item.

This is the Android design baseline. The frontmatter expresses Classic White at nominal density for design tools. Implement layout in dp and type in sp so display density and the reader’s font scale continue to work. Compose values and theme variants live in [Theme.kt](app/src/main/java/app/peekturn/reader/ui/Theme.kt).

## Colors

Classic White is the default. The near-white canvas and white sheets differ slightly. Strong ink carries titles and reading text, muted ink carries timestamps, authors and secondary actions, and a pale rule divides neighboring rows. Blue marks the primary action, active tab or selection. The current transcript sentence uses the theme’s primary container at 78% opacity. Error text uses the error role and sits near the affected action.

Warm Paper and Sage change the paper and ink together. Charcoal uses a dark gray canvas and a lighter surface; OLED uses a black canvas. Both dark palettes use a lighter blue accent. The theme chooser shows the actual paper and ink of each choice. Fullscreen video uses a black surround and light controls over a dark scrim.

## Typography

The app shell uses Android system sans. Screen headings are 28/34 sp, section headings 18/26 sp, row titles 15/21 sp and metadata 12/18 sp (size/line height). The inline word lookup gives the selection a larger 32/37 sp heading. Keep the whole type hierarchy when the system font size changes.

Publication text follows the book and reader preferences. The fallback book jacket and quoted original sentence make selective use of serif type. Video duration and progress use compact clock notation; the stats screen also has a compact duration format so the unit stays beside its number.

## Layout

- **Shelves.** Start the book and video lists with 20 dp side gutters and 16 dp top padding. Video rows have 12 dp vertical padding and a 12 dp gap between the 84 dp-wide thumbnail and the text. Keep title, author and progress close with 3 dp between lines of metadata. The larger resume row precedes the ordinary list.
- **Narrow screens and large text.** Measure the localized bottom navigation labels at the active font scale. Use two rows when the labels cannot fit in a single row. The theme picker reduces column count when space is tight so individual words stay intact.
- **Video and transcripts.** In portrait, the picture sits above a scrollable transcript. Single-line subtitles keep a comfortable touch target and wrapped lines grow with the text. Preview the selected subtitle size in playback settings. Keep tap-to-look-up available in both orientations.
- **Portrait fullscreen.** Preserve the existing below-picture / overlay placement, padding, wrapping and scrolling. A wide video can use the space immediately below the picture for subtitles; with less room they overlay the picture. Landscape line limits and pagination do not change this layout.
- **Landscape fullscreen.** Measure the text at the active width, subtitle size and font scale; show at most two lines. Anchor the last line box to the actual fitted picture's bottom edge, with no added bottom padding or reserved empty line. A single line uses that same bottom edge. Long text continues in complete, reachable pages while preserving the source text, cue identity, selection offsets and available timing anchors. Playback controls make room for the captions; showing controls must not move or rewrap them.
- **Settings.** The settings page caps content width at 640 dp and uses a 20 dp horizontal inset. Put a short current value in the disclosure row and detailed controls on the next surface. Keep form commit and cancel actions visible while the fields scroll above the keyboard.

## Elevation & Depth

Shelves use hairlines and changes in surface tone. The bottom navigation sits on its own surface with a top divider. The resume row uses a low-contrast fill. Floating help needs stronger separation from the material underneath: the in-app lookup uses a 6 dp shadow and the cross-app overlay uses 1 dp.

## Shapes

The shared Material corner scale is 6, 10, 16, 24 and 28 dp. Component-specific shapes also carry meaning. Video thumbnails have 8 dp corners and a 16:9 crop. The resume row uses 12 dp corners. The in-app lookup uses 20 dp and the smaller external overlay uses 14 dp. Fallback book jackets use tighter corners at the spine than at the fore edge. Theme samples are circular so each paper color is easy to compare.

## Components

| Element | Convention to preserve |
| --- | --- |
| Launcher icon | The black-and-cream animal looking over an orange book on yellow belongs to the app identity. Use the supplied artwork. The adaptive launcher has separate background, foreground and monochrome resources. |
| Toolbar and row icons | Shared Lucide outlines use a 24 dp grid, rounded caps and joins, and a 1.8 dp stroke. Directional navigation mirrors in RTL. Playback transport retains its direction. The shared icon button has a 48 dp target, spoken action name and long-press tooltip. Give repeated overflow buttons the video title in their spoken label. |
| Bottom navigation | Library, Video, Statistics and Settings each have an icon and a visible label. The selected destination gains a tinted pill behind the icon. |
| Shelf and episode rows | Show actual cover art when available. Give the title and cover one local open/select action. Show up to three lines for video titles and expose the complete title and YouTube link in the overflow menu. The episode picker retains source episode numbers after sorting and marks the current episode with a tinted row and play outline. |
| Book contents and search | Expose the authored chapters of the bundled book by name. On search submission, give the results the space occupied by the keyboard and label the count as partial until the search is complete. |
| Lookup | Lead with the selected word and pronunciation control. Keep the Dictionary and Explain tabs in place as the results change. Keep the original sentence collapsed initially so examples and related words have room. A close icon and system Back dismiss the lookup. When model setup is required, offer the offline dictionary and a direct route to the model editor. |
| Forms and choices | Model settings use labeled outlined fields. Provider presets supply editable defaults; advanced settings retain configuration name, Base URL and model ID / alias for OpenAI-compatible services. Show required fields when a new configuration is incomplete. Reading appearance uses selectable paper-and-ink previews with a ring and check on the current choice. An icon can support the adjacent label without repeating it to a screen reader. |
| Status and recovery | Keep download state and saved position with their item. Use a filled button for the main recovery action and a text button for the secondary one. Keep saved subtitle text and source identity available when the stream fails. The article import screen confirms that it found article text before offering import. |
| Statistics | Give new users a plain empty state. Introduce counters and charts once learning time is recorded. Label the cumulative learning time shown with recent videos. |
| Floating lookup | Explain the app selection and return steps before the Android overlay permission screen. Keep the lookup card's header anchored while results change. Tap the floating control for docking and stop actions. |

Sources include [icon geometry](app/src/main/java/app/peekturn/reader/ui/PeekturnIcons.kt), [launcher layers](app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml), [video shelf](app/src/main/java/app/peekturn/reader/video/VideoLibraryScreen.kt), [lookup](app/src/main/java/app/peekturn/reader/learning/LearningPopup.kt) and [theme choices](app/src/main/java/app/peekturn/reader/ui/ThemeChoices.kt).

## Do's and Don'ts

- Give small glyphs a full touch target. Check the neighboring action separately on a narrow phone.
- Let longer captions and translated labels wrap. Keep the current position visible when the surrounding controls change.
- Reserve the launcher yellow for the supplied identity artwork. Use the active theme’s semantic colors for controls.
- Avoid repeating an obvious action in a second label or button. Keep recovery instructions where the next step is genuinely unclear.
