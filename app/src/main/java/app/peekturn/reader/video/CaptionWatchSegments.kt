package app.peekturn.reader.video

import app.peekturn.reader.model.FullscreenCaptionLength

internal fun FullscreenCaptionLength.watchBudget(): CaptionWatchBudget = when (this) {
    FullscreenCaptionLength.SHORT -> CaptionWatchBudget(16, 90, 6_000L)
    FullscreenCaptionLength.STANDARD -> CaptionWatchBudget()
}

/** A real source anchor; offset is UTF-16 within the segment, never a new seek target. */
internal data class CaptionTimingAnchor(val textOffset: Int, val startMs: Long)

/** Watching-only budgets; reading sentences, cached source cues and seek targets do not change. */
internal data class CaptionWatchBudget(
    val maxWords: Int = 24,
    val maxCharacters: Int = 140,
    val maxDurationMs: Long = 8_000L
) {
    init {
        require(maxWords > 0 && maxCharacters > 0 && maxDurationMs > 0)
    }
}

/**
 * A lossless slice of one displayed cue. Offsets are UTF-16 and [sourceEnd] is exclusive.
 * [startMs] and [endMs] use existing source anchors, never word-count interpolation.
 *
 * An indivisible source block may set [exceedsBudget] to true: text must not be discarded to satisfy
 * a budget. The measured two-line presentation can page that block without making those pages
 * new caption/word timestamps. [hasInternalTiming] says whether distinct source anchors exist
 * inside this segment; it does not promise timing for every word or visual page.
 */
internal data class CaptionWatchSegment(
    val text: String,
    val sourceStart: Int,
    val sourceEnd: Int,
    val startMs: Long,
    val endMs: Long,
    val timingApproximate: Boolean,
    val exceedsBudget: Boolean,
    val hasInternalTiming: Boolean,
    val anchors: List<CaptionTimingAnchor> = listOf(CaptionTimingAnchor(0, startMs))
)

private val watchCaptionToken = Regex("[^\\s\\p{Z}\\u0085]+")

/** Transient display ownership only; source end times remain the lookup/replay bounds. */
internal fun captionDisplayEndMs(cues: List<CaptionCue>, cueIndex: Int): Long {
    val cue = cues[cueIndex]
    for (index in cueIndex + 1 until cues.size) {
        val nextStart = cues[index].startMs
        if (nextStart > cue.startMs) return minOf(cue.endMs, nextStart)
    }
    return cue.endMs
}

/**
 * Preserves the caller's cue indexes and exact text, including whitespace. Only the watching
 * surface consumes these slices; replay, previous/next, reading positions and lookup identity
 * continue to use [cues]. A selection in a slice maps back by adding its [CaptionWatchSegment.sourceStart].
 *
 * Reading sentences are a lossless partition of the source text. Match that complete token
 * sequence before borrowing source timestamps, rather than guessing a repeated phrase's origin
 * from a substring or a cue id. If a transitional state does not match, use each visible cue's
 * own anchors instead. A missing timing map must never make words disappear.
 */
internal fun watchingCaptionSegments(
    source: CaptionDocument?,
    cues: List<CaptionCue>,
    budget: CaptionWatchBudget = CaptionWatchBudget()
): List<List<CaptionWatchSegment>> {
    if (cues.isEmpty()) return emptyList()
    val tokens = cues.map { watchCaptionToken.findAll(it.text).toList() }
    val timeline = captionTextTimeline(source?.cues ?: cues)
    var sourceIndex = 0
    val matches = tokens.all { row -> row.all { token ->
        val span = timeline.spans.getOrNull(sourceIndex++)
        span != null && span.through - span.from == token.value.length &&
            timeline.text.regionMatches(span.from, token.value, 0, token.value.length)
    } } && sourceIndex == timeline.spans.size
    sourceIndex = 0
    return cues.mapIndexed { index, cue ->
        val row = tokens[index]
        val spans = if (matches) timeline.spans.subList(sourceIndex, sourceIndex + row.size)
            else captionTextTimeline(listOf(cue)).spans
        sourceIndex += row.size
        watchSegmentsForCue(cue, row, spans, captionDisplayEndMs(cues, index), budget)
    }
}

private data class WatchAnchor(
    val firstToken: Int,
    var throughToken: Int,
    val startMs: Long,
    val approximate: Boolean
)

private data class WatchUnit(
    val sourceStart: Int,
    val sourceEnd: Int,
    val startMs: Long,
    val endMs: Long,
    val words: Int,
    val characters: Int,
    val approximate: Boolean
)

private fun watchSegmentsForCue(
    cue: CaptionCue,
    tokens: List<MatchResult>,
    spans: List<CaptionTextSpan>,
    displayEndMs: Long,
    budget: CaptionWatchBudget
): List<CaptionWatchSegment> {
    if (tokens.isEmpty()) return listOf(CaptionWatchSegment(cue.text, 0, cue.text.length,
        cue.startMs, cue.endMs, cue.timingApproximate,
        overWatchBudget(0, cue.text.codePointCount(0, cue.text.length), cue.endMs - cue.startMs, budget), false))

    val anchors = ArrayList<WatchAnchor>()
    anchors += WatchAnchor(0, 1, cue.startMs,
        cue.timingApproximate || !spans.first().precise || spans.first().startMs != cue.startMs)
    for (index in 1 until tokens.size) {
        val span = spans[index]
        val beginsSourceCue = span.cue !== spans[index - 1].cue
        val at = if (beginsSourceCue && !span.precise) span.cue.startMs else span.startMs
        if ((!span.precise && !beginsSourceCue) || at >= cue.endMs) {
            anchors.last().throughToken = index + 1
            continue
        }
        var first = index
        var start = maxOf(cue.startMs, at)
        var approximate = at < cue.startMs
        // Same or backward source anchors cannot support independent display/seek intervals.
        // Merge ranges without repeatedly copying text, exactly as the reading timeline does.
        while (anchors.isNotEmpty() && start <= anchors.last().startMs) {
            val previous = anchors.removeAt(anchors.lastIndex)
            first = previous.firstToken
            approximate = approximate || previous.approximate || start < previous.startMs
            start = minOf(previous.startMs, start)
        }
        anchors += WatchAnchor(first, index + 1, start, approximate)
    }

    val wordTotals = IntArray(tokens.size + 1)
    tokens.forEachIndexed { index, token -> wordTotals[index + 1] = wordTotals[index] + captionWordCount(token.value) }
    val units = anchors.mapIndexed { index, anchor ->
        val from = if (anchor.firstToken == 0) 0 else tokens[anchor.firstToken].range.first
        val through = if (anchor.throughToken == tokens.size) cue.text.length else tokens[anchor.throughToken].range.first
        WatchUnit(from, through, anchor.startMs, anchors.getOrNull(index + 1)?.startMs ?: cue.endMs,
            wordTotals[anchor.throughToken] - wordTotals[anchor.firstToken],
            cue.text.codePointCount(from, through), anchor.approximate)
    }
    val output = ArrayList<CaptionWatchSegment>()
    var first = 0
    var words = 0
    var characters = 0
    var approximate = false
    fun emit(through: Int) {
        val from = units[first]
        val last = units[through]
        output += CaptionWatchSegment(cue.text.substring(from.sourceStart, last.sourceEnd),
            from.sourceStart, last.sourceEnd, from.startMs, last.endMs, approximate,
            overWatchBudget(words, characters, last.endMs - from.startMs, budget), through > first,
            units.subList(first, through + 1).map {
                CaptionTimingAnchor(it.sourceStart - from.sourceStart, it.startMs)
            })
    }
    for ((index, unit) in units.withIndex()) {
        // A newer cue can own the picture before this source cue ends. Keep later source units
        // in the last reachable slice instead of scheduling their text outside its display window.
        // The slice retains its full source interval and every anchor; only its page clock is bounded.
        if (index > first && unit.startMs < displayEndMs &&
            overWatchBudget(words + unit.words, characters + unit.characters,
                unit.endMs - units[first].startMs, budget)) {
            emit(index - 1)
            first = index
            words = 0
            characters = 0
            approximate = false
        }
        words += unit.words
        characters += unit.characters
        approximate = approximate || unit.approximate
    }
    emit(units.lastIndex)
    return output
}

private fun overWatchBudget(words: Int, characters: Int, durationMs: Long, budget: CaptionWatchBudget): Boolean =
    words > budget.maxWords || characters > budget.maxCharacters || durationMs > budget.maxDurationMs
