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
): Int {
    if (lastDocumentSection < 0) return 0
    if (atDocumentEnd || hasScrolledPastSections) return lastDocumentSection

    val containing = visibleSections.lastOrNull { it.top <= activationLinePx }
        ?: visibleSections.firstOrNull()
    return (containing?.index ?: 0).coerceIn(0, lastDocumentSection)
}

/**
 * How much of the footer must be on screen before the document counts as finished.
 *
 * The footer is tall (~500px) and shows up long before max scroll, so "the footer is
 * visible at all" fires on a 1px sliver and steals the highlight from the section
 * being read. A third of the viewport, capped, needs the reader to actually be at the
 * bottom while staying well clear of a peeking footer.
 */
internal fun endZonePx(viewportHeightPx: Int, capPx: Int): Int =
    if (viewportHeightPx <= 0) 0 else minOf(viewportHeightPx * 3 / 10, capPx)

/** Vertical overlap of an item with the viewport, clamped to `0..viewportHeight`. */
internal fun visibleOverlapPx(offsetPx: Int, sizePx: Int, viewportHeightPx: Int): Int {
    if (viewportHeightPx <= 0 || sizePx <= 0) return 0
    val top = maxOf(offsetPx, 0)
    val bottom = minOf(offsetPx + sizePx, viewportHeightPx)
    return (bottom - top).coerceAtLeast(0)
}

/**
 * True when the document body is finished: the list cannot scroll further, or the
 * footer covers at least [endZonePx] of the viewport.
 *
 * The offset check keeps short documents that fit on one screen from being forced to
 * their last section.
 */
internal fun isDocumentEnd(
    canScrollForward: Boolean,
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    footerVisiblePx: Int = 0,
    endZonePx: Int = Int.MAX_VALUE,
): Boolean {
    val scrolled = firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0
    if (!scrolled) return false
    if (!canScrollForward) return true
    return endZonePx > 0 && footerVisiblePx >= endZonePx
}
