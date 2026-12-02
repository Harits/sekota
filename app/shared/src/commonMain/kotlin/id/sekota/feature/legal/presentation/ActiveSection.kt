package id.sekota.feature.legal.presentation

/**
 * A legal section item that intersects the LazyColumn viewport.
 *
 * @param index 0-based index in the document's section list (not the LazyColumn item index)
 * @param top item top edge in pixels, relative to the viewport top
 */
internal data class SectionSpan(
    val index: Int,
    val top: Int,
)

/**
 * Resolves the section that owns the reading line.
 *
 * "First visible item" is not a reliable anchor: `visibleItemsInfo` also contains
 * items whose remaining pixels sit behind the 80dp overlay header, and every
 * section item carries 44dp of trailing padding. That makes the highlight lag by
 * one section, permanently so at max scroll, where the penultimate item's tail can
 * never leave the viewport.
 *
 * Rules, in order:
 *  1. At the end of a scrollable document, the last section is active.
 *  2. If only the trailing "next"/footer items remain, the last section is active.
 *  3. Otherwise the active section is the last one whose top crossed the line.
 *  4. If the line is still above every visible section, the first one is active.
 */
internal fun resolveActiveSectionIndex(
    visibleSections: List<SectionSpan>,
    activationLinePx: Int,
    lastDocumentSection: Int,
    atDocumentEnd: Boolean,
    hasScrolledPastSections: Boolean = false,
    pinnedSection: Int = -1,
): Int {
    if (lastDocumentSection < 0) return 0
    // A TOC click keeps its target active until the reader scrolls again. On a short
    // desktop page the target can sit at max scroll, where the end override would
    // otherwise steal the highlight for the last section.
    if (pinnedSection in 0..lastDocumentSection) return pinnedSection
    if (atDocumentEnd || hasScrolledPastSections) return lastDocumentSection

    val containing = visibleSections.lastOrNull { it.top <= activationLinePx }
        ?: visibleSections.firstOrNull()
    return (containing?.index ?: 0).coerceIn(0, lastDocumentSection)
}

/**
 * Pixels the list can still scroll before reaching the end, based on the last item.
 *
 * A footer-height sliver is not a signal that the reader is done: the footer is tall
 * and appears long before max scroll, so "footer visible" fired while the reading
 * line was still several sections up. What distinguished the reports was how close
 * the list was to its maximum scroll, not how much footer was on screen.
 */
internal fun remainingScrollPx(offsetPx: Int, sizePx: Int, viewportHeightPx: Int): Int {
    if (viewportHeightPx <= 0) return 0
    return (offsetPx + sizePx - viewportHeightPx).coerceAtLeast(0)
}

/**
 * True when the document body is finished: the list cannot scroll further, or the
 * reader is within [tolerancePx] of the end.
 *
 * The tolerance covers the last wheel notch: a reader a few dozen pixels from the
 * bottom already sees the page as finished, and the last heading can no longer move
 * up to the reading line. It must stay well below a peeking-footer sliver.
 *
 * The offset check keeps short documents that fit on one screen from being forced to
 * their last section.
 */
internal fun isDocumentEnd(
    canScrollForward: Boolean,
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    remainingScrollPx: Int = Int.MAX_VALUE,
    tolerancePx: Int = 0,
): Boolean {
    val scrolled = firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0
    if (!scrolled) return false
    if (!canScrollForward) return true
    return tolerancePx > 0 && remainingScrollPx <= tolerancePx
}
