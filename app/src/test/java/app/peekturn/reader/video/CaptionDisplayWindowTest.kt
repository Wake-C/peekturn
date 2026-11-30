package app.peekturn.reader.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptionDisplayWindowTest {
    @Test fun ownershipEndsAtTheNextStrictlyNewerCueWithoutExtendingSourceEnds() {
        val cues = listOf(
            CaptionCue(1, 0, 8_000, "A source display tail."),
            CaptionCue(2, 0, 7_000, "The last same-start cue owns the picture."),
            CaptionCue(3, 2_000, 3_000, "The newer cue."),
            CaptionCue(4, 5_000, 6_000, "After a gap.")
        )
        assertEquals(listOf(2_000L, 2_000L, 3_000L, 6_000L), cues.indices.map { captionDisplayEndMs(cues, it) })
        assertEquals(1, activeCueIndex(cues, 0))
        assertEquals(2, activeCueIndex(cues, 2_000))
        assertEquals(null, activeCueIndex(cues, 3_000))
        assertEquals(listOf(8_000L, 7_000L, 3_000L, 6_000L), cues.map { it.endMs })
    }

    @Test fun anAnchorAtTheOwnershipBoundaryStaysInTheLastReachableSlice() {
        val cue = CaptionCue(1, 0, 8_000, "First middle final", listOf(
            CaptionWord("First", 0), CaptionWord("middle", 1_000), CaptionWord("final", 2_000)))
        val next = CaptionCue(2, 2_000, 9_000, "Next")
        val cues = listOf(cue, next)
        val source = CaptionDocument("boundary", "en", "en", false, "fixture", cues)
        val segments = watchingCaptionSegments(source, cues, CaptionWatchBudget(1, 100, 10_000)).first()
        assertEquals(listOf(0L, 1_000L), segments.map { it.startMs })
        assertEquals(listOf("First ", "middle final"), segments.map { it.text })
        assertEquals(listOf(CaptionTimingAnchor(0, 1_000), CaptionTimingAnchor(7, 2_000)), segments.last().anchors)
        assertTrue("Keeping all source text takes precedence over the watch budget", segments.last().exceedsBudget)
        assertEquals(cue.endMs, segments.last().endMs)
        assertEquals(cue.text, segments.joinToString("") { it.text })
    }
}
