---
status: accepted
---

# Content-Hugging Word Lookup Sheet with Monotonic Tab Height Floor

In portrait mode, `LearningPopup` sizes itself dynamically to content (`heightIn(min = lockedMinHeight, max = maxSheetHeight)`) with an inline `[Explain | Dictionary]` header pill on standard screens so normal lookups display meaning, context strip, two bilingual examples, and relations in one pass with zero scrolling on open. To prevent the top header and tab bar from jumping downward when switching from a tall AI explanation to a shorter offline dictionary entry, `lockedMinHeight` monotonically records the tallest measured height for the current selection.

## Considered Options

- **Fixed half-screen bottom sheet**: Rejected because short dictionary lookups left excessive blank space while rich explanations still forced scrolling on initial open.
- **Unconstrained `wrapContentHeight` without a floor**: Rejected because switching `Explain ↔ Dictionary` shifted the vertical coordinate of the tab buttons right under the user's thumb.

## Consequences

- On narrow viewports, external Floating Lookup overlays, long multi-word selections (`> 18` chars), or accessibility font scales (`>= 1.25x`, including `2x`), tabs automatically stack into a full-width pill row and body content scrolls cleanly within `maxSheetHeight`.
- `CompactLearningPopupUiTest`, `CompactLearningPopupGeometryTest`, and `ExplanationRelationsUiTest` guard tab coordinate stability, inline context display, and 2x font-scale legibility.
