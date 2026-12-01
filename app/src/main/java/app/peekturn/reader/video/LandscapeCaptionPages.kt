package app.peekturn.reader.video

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints

/** Display offsets only. Pages partition the complete reflowed text and never become seek targets. */
internal data class CaptionDisplayPage(val start: Int, val end: Int)

internal fun landscapeCaptionPages(
    text: String,
    measurer: TextMeasurer,
    style: TextStyle,
    widthPx: Int
): List<CaptionDisplayPage> {
    if (text.isEmpty()) return emptyList()
    val pages = ArrayList<CaptionDisplayPage>()
    val constraints = Constraints(maxWidth = widthPx.coerceAtLeast(1))
    var start = 0
    while (start < text.length) {
        // Bound layout work even for one enormous untimed source cue. A three-line measure is
        // enough to discover the next two-line boundary; no source text is cut from the partition.
        var chunkEnd = minOf(text.length, start + 2_048)
        if (chunkEnd < text.length && Character.isHighSurrogate(text[chunkEnd - 1]) &&
            Character.isLowSurrogate(text[chunkEnd])) chunkEnd--
        var layout = measurer.measure(text.substring(start, chunkEnd), style = style,
            constraints = constraints, maxLines = 3, overflow = TextOverflow.Clip)
        while (layout.lineCount <= 2 && chunkEnd < text.length) {
            chunkEnd = minOf(text.length, start + (chunkEnd - start) * 2)
            if (chunkEnd < text.length && Character.isHighSurrogate(text[chunkEnd - 1]) &&
                Character.isLowSurrogate(text[chunkEnd])) chunkEnd--
            layout = measurer.measure(text.substring(start, chunkEnd), style = style,
                constraints = constraints, maxLines = 3, overflow = TextOverflow.Clip)
        }
        var end = if (layout.lineCount > 2) start + layout.getLineEnd(1, visibleEnd = false) else chunkEnd
        if (end < text.length && end > start && Character.isHighSurrogate(text[end - 1]) &&
            Character.isLowSurrogate(text[end])) end--
        if (end <= start) end = start + Character.charCount(text.codePointAt(start))
        // Removing the following line can change shaping at a line boundary. Recheck the exact
        // slice that Text will draw rather than trusting a character-count estimate.
        var exact = measurer.measure(text.substring(start, end), style = style,
            constraints = constraints, maxLines = 3, overflow = TextOverflow.Clip)
        while (exact.lineCount > 2 && end > start + Character.charCount(text.codePointAt(start))) {
            end = text.offsetByCodePoints(end, -1)
            exact = measurer.measure(text.substring(start, end), style = style,
                constraints = constraints, maxLines = 3, overflow = TextOverflow.Clip)
        }
        pages += CaptionDisplayPage(start, end)
        start = end
    }
    return pages
}

/** Use real internal anchors first, interpolating only within an interval without finer timing. */
internal fun captionPageAtPosition(
    pages: List<CaptionDisplayPage>,
    startMs: Long,
    endMs: Long,
    positionMs: Long,
    anchors: List<CaptionTimingAnchor> = listOf(CaptionTimingAnchor(0, startMs))
): Int {
    if (pages.size < 2) return 0
    val ordered = anchors.filter { it.textOffset in 0..pages.last().end && it.startMs in startMs until endMs }
        .distinctBy { it.startMs }.sortedBy { it.startMs }
    val index = ordered.indexOfLast { it.startMs <= positionMs }
    val from = ordered.getOrNull(index) ?: CaptionTimingAnchor(0, startMs)
    val next = ordered.getOrNull(index + 1) ?: CaptionTimingAnchor(pages.last().end, endMs)
    val fraction = ((positionMs - from.startMs).toDouble() / (next.startMs - from.startMs).coerceAtLeast(1L))
        .coerceIn(0.0, 1.0)
    val offset = from.textOffset + fraction * (next.textOffset - from.textOffset).coerceAtLeast(0)
    return pages.indexOfLast { it.start <= offset }.coerceIn(0, pages.lastIndex)
}
