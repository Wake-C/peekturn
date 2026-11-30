package app.peekturn.reader.video

import org.junit.Assert.assertEquals
import org.junit.Test

class CaptionPageClockTest {
    private val pages = listOf(CaptionDisplayPage(0, 10), CaptionDisplayPage(10, 20), CaptionDisplayPage(20, 30))

    @Test fun aRealInternalPauseKeepsItsPageUntilTheNextSourceAnchor() {
        val anchors = listOf(CaptionTimingAnchor(0, 0), CaptionTimingAnchor(10, 7_500))
        for (at in listOf(0L, 4_200L, 7_499L)) assertEquals(0, captionPageAtPosition(pages, 0, 8_000, at, anchors))
        assertEquals(1, captionPageAtPosition(pages, 0, 8_000, 7_500, anchors))
        assertEquals(2, captionPageAtPosition(pages, 0, 8_000, 7_800, anchors))
        assertEquals(0, captionPageAtPosition(pages, 0, 8_000, 4_200, anchors))
    }

    @Test fun exactWordAnchorsChooseTheirContainingPage() {
        val anchors = listOf(CaptionTimingAnchor(0, 0), CaptionTimingAnchor(6, 400),
            CaptionTimingAnchor(11, 6_000), CaptionTimingAnchor(20, 7_000))
        assertEquals(0, captionPageAtPosition(pages, 0, 8_000, 3_000, anchors))
        assertEquals(1, captionPageAtPosition(pages, 0, 8_000, 6_000, anchors))
        assertEquals(2, captionPageAtPosition(pages, 0, 8_000, 7_000, anchors))
    }

    @Test fun anUntimedCuePagesWithoutCreatingCaptionOrSeekAnchors() {
        assertEquals(0, captionPageAtPosition(pages, 1_000, 4_000, 0))
        assertEquals(0, captionPageAtPosition(pages, 1_000, 4_000, 1_999))
        assertEquals(1, captionPageAtPosition(pages, 1_000, 4_000, 2_000))
        assertEquals(2, captionPageAtPosition(pages, 1_000, 4_000, 4_000))
        assertEquals(0, captionPageAtPosition(emptyList(), 0, 0, 0))
    }
}
