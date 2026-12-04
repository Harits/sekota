package id.sekota.feature.legal.presentation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ActiveSectionTest {

    private val line = 108

    private fun spans(vararg pairs: Pair<Int, Int>) =
        pairs.map { (index, top) -> SectionSpan(index, top) }

    private fun active(
        sections: List<SectionSpan>,
        atEnd: Boolean = false,
        pastSections: Boolean = false,
        last: Int = 9,
    ) = resolveActiveSectionIndex(sections, line, last, atEnd, pastSections)

    @Test
    fun readingLineAboveSectionsSelectsFirst() {
        assertEquals(0, active(spans(0 to 400)))
    }

    @Test
    fun nextSectionWinsAsSoonAsItsTopCrossesTheLine() {
        assertEquals(9, active(spans(8 to -50, 9 to 100)))
    }

    @Test
    fun previousSectionWinsWhileItsBodyOwnsTheLine() {
        assertEquals(8, active(spans(8 to -500, 9 to 150)))
    }

    @Test
    fun previousSectionPaddingAloneDoesNotKeepItActive() {
        assertEquals(9, active(spans(8 to -44, 9 to 20)))
    }

    @Test
    fun endOfDocumentAlwaysSelectsLastSection() {
        // Reported bug: the final heading never reaches the line on a tall viewport.
        assertEquals(9, active(spans(8 to -20, 9 to 120), atEnd = true))
    }

    @Test
    fun footerOnlyKeepsLastSectionActive() {
        assertEquals(9, active(emptyList(), pastSections = true))
    }

    @Test
    fun secondToLastClickAfterScrollUpSelectsIt() {
        assertEquals(8, active(spans(7 to -400, 8 to 108, 9 to 480)))
    }

    @Test
    fun shortSectionsSelectTheOneUnderTheLine() {
        assertEquals(3, active(spans(2 to -100, 3 to 50, 4 to 150)))
    }

    @Test
    fun fastFlingSkipsIntermediateSections() {
        assertEquals(8, active(spans(5 to -500, 8 to 60, 9 to 400)))
    }

    @Test
    fun boundaryEqualitySelectsTheNextSection() {
        assertEquals(1, active(spans(0 to -200, 1 to 108)))
    }

    @Test
    fun shortDocumentThatFitsIsNotForcedToLast() {
        assertEquals(0, active(spans(0 to 60, 1 to 200), last = 1))
    }

    @Test
    fun emptyDocumentIsDefensive() {
        assertEquals(0, resolveActiveSectionIndex(emptyList(), line, -1, false))
    }

    @Test
    fun tocClickPinOutranksTheEndOverride() {
        // A click can land at max scroll on a short desktop page; the chosen section
        // must stay active instead of jumping to the last one.
        assertEquals(
            8,
            resolveActiveSectionIndex(
                visibleSections = spans(8 to 100),
                activationLinePx = line,
                lastDocumentSection = 9,
                atDocumentEnd = true,
                pinnedSection = 8,
            ),
        )
    }

    @Test
    fun pinOutsideTheDocumentIsIgnored() {
        assertEquals(
            9,
            resolveActiveSectionIndex(
                visibleSections = spans(9 to 100),
                activationLinePx = line,
                lastDocumentSection = 9,
                atDocumentEnd = false,
                pinnedSection = 42,
            ),
        )
        assertEquals(0, resolveActiveSectionIndex(emptyList(), line, -1, false, pinnedSection = 0))
    }

    @Test
    fun documentEndRequiresNoForwardScrollAndSomeOffset() {
        assertFalse(isDocumentEnd(canScrollForward = true, firstVisibleItemIndex = 3, firstVisibleItemScrollOffset = 200))
        assertFalse(isDocumentEnd(canScrollForward = false, firstVisibleItemIndex = 0, firstVisibleItemScrollOffset = 0))
        assertTrue(isDocumentEnd(canScrollForward = false, firstVisibleItemIndex = 2, firstVisibleItemScrollOffset = 0))
        // Short overflow: item 0 is still first, but the list is scrolled.
        assertTrue(isDocumentEnd(canScrollForward = false, firstVisibleItemIndex = 0, firstVisibleItemScrollOffset = 100))
    }

    @Test
    fun nearMaxScrollEndsDocumentWhileStillScrollable() {
        // First report: ~40px before max scroll the last heading can no longer reach
        // the reading line, so the highlight lagged one section behind.
        assertTrue(end(remaining = 0))
        assertTrue(end(remaining = 40))
        assertTrue(end(remaining = 96))
        assertFalse(end(remaining = 97))
    }

    @Test
    fun peekingFooterFarFromMaxKeepsTheReadingLine() {
        // Second report: a footer sliver left ~280-310px of scroll, which is not the
        // end of the document, so the highlight must stay on the section being read.
        assertFalse(end(remaining = 276))
        assertFalse(end(remaining = 310))
    }

    @Test
    fun remainingScrollMatchesFooterGeometry() {
        // Footer bottom is 268px below the viewport bottom.
        assertEquals(268, remainingScrollPx(offsetPx = 700, sizePx = 400, viewportHeightPx = 832))
        // Nearly scrolled out: 68px left.
        assertEquals(68, remainingScrollPx(offsetPx = -200, sizePx = 1100, viewportHeightPx = 832))
        // Footer entirely below the fold.
        assertEquals(468, remainingScrollPx(offsetPx = 900, sizePx = 400, viewportHeightPx = 832))
        // Content ends inside the viewport: already at the end.
        assertEquals(0, remainingScrollPx(offsetPx = 10, sizePx = 50, viewportHeightPx = 832))
        assertEquals(0, remainingScrollPx(offsetPx = 0, sizePx = 400, viewportHeightPx = 0))
    }

    @Test
    fun unscrolledDocumentIgnoresAReadingLineNearTheEnd() {
        // A document that fits on one screen must not be forced to its last section.
        assertFalse(
            isDocumentEnd(
                canScrollForward = true,
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0,
                remainingScrollPx = 10,
                tolerancePx = 96,
            ),
        )
    }

    @Test
    fun maxScrollStillEndsDocumentWithoutFooterData() {
        assertTrue(isDocumentEnd(canScrollForward = false, firstVisibleItemIndex = 2, firstVisibleItemScrollOffset = 0))
    }

    @Test
    fun scrollingUpReleasesTheEndOverride() {
        assertEquals(8, active(spans(7 to -400, 8 to 108, 9 to 480), atEnd = end(remaining = 300)))
        assertEquals(9, active(spans(7 to -400, 8 to -60, 9 to 100), atEnd = end(remaining = 40)))
    }

    private fun end(remaining: Int, tolerance: Int = 96) = isDocumentEnd(
        canScrollForward = true,
        firstVisibleItemIndex = 7,
        firstVisibleItemScrollOffset = 120,
        remainingScrollPx = remaining,
        tolerancePx = tolerance,
    )
}
