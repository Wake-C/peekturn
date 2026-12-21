---
status: accepted
---

# Readium Owns EPUB Layout and Passive Reader Chrome

Peekturn delegates EPUB parsing, pagination, text selection, and durable locator persistence to Readium Kotlin Toolkit (`readium-navigator` and `readium-streamer`), keeping reader controls in an overlay that never resizes the publication viewport and keeping `ReaderPosition` strictly passive with zero corner menu buttons. Resizing the navigator or placing persistent buttons on the reading canvas repaginates EPUB chapters, steals page-turn gestures, and breaks long-form immersion.

## Considered Options

- **Custom WebView EPUB renderer**: Rejected because maintaining pagination, EPUB CSS isolation, and durable locators across reflows duplicates a mature library at high defect cost.
- **Persistent corner menu button beside `ReaderPosition`**: Rejected because interactive controls in the reading margin steal Readium gestures and clutter the reading page.

## Consequences

- `tools/ci/ui_lint.py` (`PassiveReaderPosition`) fails CI if `ReaderPosition` adds pointer modifiers or interactive button controls.
- Only a center-page tap toggles `ReaderMenuBar` and expanded narration controls; collapsed read-aloud narration renders only a centered 3-button transport pill (`Previous`, `Play/Pause`, `Next`).
- Showing or hiding controls overlays the page without changing WebView bounds or insets.
