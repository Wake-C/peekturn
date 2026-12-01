package app.peekturn.reader.video

import app.peekturn.reader.model.FullscreenCaptionLength
import org.junit.Assert.*
import org.junit.Test

class CaptionWatchSegmentsTest {
    private fun document(vararg cues: CaptionCue) =
        CaptionDocument("video", "en", "en", false, "source-hash", cues.toList())

    private fun timed(words: List<String>, step: Long = 100) = CaptionCue(71, 0, words.size * step,
        words.joinToString(" "), words.mapIndexed { index, word -> CaptionWord(word, index * step) })

    private fun assertPartition(cue: CaptionCue, parts: List<CaptionWatchSegment>) {
        assertEquals(cue.text, parts.joinToString("") { it.text })
        assertEquals(0, parts.first().sourceStart)
        assertEquals(cue.text.length, parts.last().sourceEnd)
        assertEquals(cue.startMs, parts.first().startMs)
        assertEquals(cue.endMs, parts.last().endMs)
        parts.forEach { assertEquals(cue.text.substring(it.sourceStart, it.sourceEnd), it.text) }
        parts.zipWithNext().forEach { (before, after) ->
            assertEquals(before.sourceEnd, after.sourceStart)
            assertEquals(before.endMs, after.startMs)
        }
    }

    @Test fun standardAndShortBudgetsSplitOnlyAtExistingWordAnchors() {
        val cue = timed(List(48) { "word" })
        for (length in FullscreenCaptionLength.entries) {
            val budget = length.watchBudget()
            val parts = watchingCaptionSegments(document(cue), listOf(cue), budget).single()
            assertPartition(cue, parts)
            assertTrue(parts.size > 1)
            parts.forEach { part ->
                assertTrue(captionWordCount(part.text) <= budget.maxWords)
                assertTrue(part.text.codePointCount(0, part.text.length) <= budget.maxCharacters)
                assertTrue(part.endMs - part.startMs <= budget.maxDurationMs)
                assertTrue(part.startMs in cue.words!!.map { it.startMs })
                assertFalse(part.exceedsBudget)
            }
        }
        assertEquals(CaptionWatchBudget(16, 90, 6_000), FullscreenCaptionLength.SHORT.watchBudget())
        assertEquals(CaptionWatchBudget(24, 140, 8_000), FullscreenCaptionLength.STANDARD.watchBudget())
    }

    @Test fun exactWordAndDurationLimitsDoNotSplitPrematurely() {
        val cue = timed(List(25) { "a" }, step = 250)
        val wordParts = watchingCaptionSegments(document(cue), listOf(cue), CaptionWatchBudget(24, 1_000, 10_000)).single()
        assertEquals(listOf(24, 1), wordParts.map { captionWordCount(it.text) })
        val timeParts = watchingCaptionSegments(document(cue), listOf(cue), CaptionWatchBudget(100, 1_000, 6_000)).single()
        assertEquals(listOf(6_000L, 250L), timeParts.map { it.endMs - it.startMs })
        assertPartition(cue, wordParts)
        assertPartition(cue, timeParts)
    }

    @Test fun characterBudgetCountsUnicodeCodePointsAndKeepsExactWhitespace() {
        val cue = CaptionCue(71, 0, 300, " 🌙\t🌍  🌟 ", listOf(
            CaptionWord("🌙", 0), CaptionWord("🌍", 100), CaptionWord("🌟", 200)))
        val parts = watchingCaptionSegments(document(cue), listOf(cue), CaptionWatchBudget(10, 6, 1_000)).single()
        assertPartition(cue, parts)
        assertEquals(2, parts.size)
        assertEquals(" 🌙\t🌍  ", parts.first().text)
        assertEquals(6, parts.first().text.codePointCount(0, parts.first().text.length))
        assertEquals(200L, parts.last().startMs)
    }

    @Test fun anUntimedOversizedBlockRemainsWholeForMeasuredPaging() {
        val cue = CaptionCue(7, 1_000, 30_000, "This is a long original sentence. ".repeat(30))
        val parts = watchingCaptionSegments(document(cue), listOf(cue), FullscreenCaptionLength.SHORT.watchBudget()).single()
        assertPartition(cue, parts)
        assertEquals(1, parts.size)
        assertTrue(parts.single().exceedsBudget)
        assertFalse(parts.single().hasInternalTiming)
        assertEquals(listOf(CaptionTimingAnchor(0, 1_000)), parts.single().anchors)
    }

    @Test fun realSourceAndWordAnchorsSurviveInsideOneMergedSegment() {
        val first = CaptionCue(1, 0, 7_500, "We wait here")
        val second = CaptionCue(2, 7_500, 8_000, "and leave.")
        val source = document(first, second)
        val merged = sentenceCaptions(source)
        assertEquals(1, merged.size)
        val parts = watchingCaptionSegments(source, merged).single()
        assertEquals(1, parts.size)
        assertEquals(listOf(CaptionTimingAnchor(0, 0), CaptionTimingAnchor(13, 7_500)), parts.single().anchors)
        val words = timed(listOf("Wait", "here", "then", "leave."), 500)
        assertEquals(listOf(0L, 500L, 1_000L, 1_500L),
            watchingCaptionSegments(document(words), listOf(words)).single().single().anchors.map { it.startMs })
        assertEquals(listOf(first, second), source.cues)
        assertEquals("source-hash", source.sourceHash)
    }

    @Test fun repeatedWordsUseTheCompleteSourceSequenceRatherThanSubstringMatching() {
        val source = document(CaptionCue(1, 0, 1_000, "go go"), CaptionCue(2, 1_000, 2_000, "go stop."))
        val merged = sentenceCaptions(source)
        val part = watchingCaptionSegments(source, merged).single().single()
        assertEquals("go go go stop.", part.text)
        assertEquals(listOf(CaptionTimingAnchor(0, 0), CaptionTimingAnchor(6, 1_000)), part.anchors)
    }

    @Test fun aTransitionalUnmatchedSourceUsesTheVisibleCueWithoutDroppingWords() {
        val stale = document(CaptionCue(1, 0, 1_000, "old source"))
        val current = CaptionCue(17, 5_000, 10_000, "a different current subtitle")
        val parts = watchingCaptionSegments(stale, listOf(current)).single()
        assertPartition(current, parts)
        assertEquals(listOf(CaptionTimingAnchor(0, 5_000)), parts.single().anchors)
    }

    @Test fun backwardOrDuplicateWordAnchorsDoNotCreateInvalidIntervals() {
        val words = listOf(CaptionWord("First", 0), CaptionWord("second", 2_000),
            CaptionWord("third", 2_000), CaptionWord("fourth", 1_000), CaptionWord("last.", 4_000))
        val cue = CaptionCue(1, 0, 5_000, words.joinToString(" ") { it.text }, words)
        val parts = watchingCaptionSegments(document(cue), listOf(cue), CaptionWatchBudget(1, 10, 1_000)).single()
        assertPartition(cue, parts)
        assertTrue(parts.all { it.endMs > it.startMs })
        assertTrue(parts.zipWithNext().all { (a, b) -> a.startMs < b.startMs })
        assertTrue(parts.flatMap { it.anchors }.all { it.startMs in setOf(0L, 1_000L, 2_000L, 4_000L) })
    }

    @Test fun emptyAndWhitespaceCaptionsAreSafeAndLossless() {
        assertTrue(watchingCaptionSegments(null, emptyList()).isEmpty())
        val cue = CaptionCue(1, 0, 1_000, " \n\t ")
        assertPartition(cue, watchingCaptionSegments(document(cue), listOf(cue)).single())
    }
}
