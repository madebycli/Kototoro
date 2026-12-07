package org.skepsun.kototoro.main.ui.compose

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import androidx.compose.ui.unit.dp
import org.skepsun.kototoro.core.prefs.TopBarStyle

class SearchStripTopBarTest {

    @Test
    fun `search strip is drawn in the material style on a touch screen`() {
        assertEquals(
            TopBarStyle.SEARCH_STRIP,
            effectiveTopBarStyle(TopBarStyle.SEARCH_STRIP, isIosStyle = false, isTv = false),
        )
    }

    @Test
    fun `search strip falls back to the expanded search bar in the ios style and on tv`() {
        assertEquals(
            TopBarStyle.EXPANDED_SEARCH,
            effectiveTopBarStyle(TopBarStyle.SEARCH_STRIP, isIosStyle = true, isTv = false),
        )
        assertEquals(
            TopBarStyle.EXPANDED_SEARCH,
            effectiveTopBarStyle(TopBarStyle.SEARCH_STRIP, isIosStyle = false, isTv = true),
        )
    }

    @Test
    fun `other styles are never changed`() {
        for (style in listOf(TopBarStyle.EXPANDED_SEARCH, TopBarStyle.COMPACT)) {
            for (ios in listOf(false, true)) {
                for (tv in listOf(false, true)) {
                    assertEquals(style, effectiveTopBarStyle(style, isIosStyle = ios, isTv = tv))
                }
            }
        }
    }

    @Test
    fun `page switcher goes onto the strip`() {
        val switcher = TopBarSegmentedSwitcherState(
            items = listOf(TopBarSegmentedSwitcherItem("a", "A"), TopBarSegmentedSwitcherItem("b", "B")),
            selectedItemId = "a",
            onItemSelected = {},
        )
        assertEquals(SegmentedSwitcherPlacement.STRIP, segmentedSwitcherPlacement(switcher, TopBarStyle.SEARCH_STRIP))
        assertEquals(SegmentedSwitcherPlacement.BELOW_BAR, segmentedSwitcherPlacement(switcher, TopBarStyle.EXPANDED_SEARCH))
        assertEquals(SegmentedSwitcherPlacement.IN_BAR, segmentedSwitcherPlacement(switcher, TopBarStyle.COMPACT))
        assertNull(segmentedSwitcherPlacement(null, TopBarStyle.SEARCH_STRIP))
    }

    @Test
    fun `field row drops the bar bottom margin only above a strip`() {
        assertEquals(64.dp, searchStripFieldRowHeight(64.dp, 44.dp, hasStrip = false))
        // 10 dp above the field, none under it: the strip's touch area starts at the field.
        assertEquals(54.dp, searchStripFieldRowHeight(64.dp, 44.dp, hasStrip = true))
    }

    @Test
    fun `only the search strip ends the chrome in a hard edge`() {
        assertEquals(true, TopBarStyle.SEARCH_STRIP.hasSolidTopEdge())
        assertEquals(false, TopBarStyle.EXPANDED_SEARCH.hasSolidTopEdge())
        assertEquals(false, TopBarStyle.COMPACT.hasSolidTopEdge())
    }

    @Test
    fun `floating search strip falls back like the classic one and keeps the soft edge`() {
        assertEquals(
            TopBarStyle.SEARCH_STRIP_FLOATING,
            effectiveTopBarStyle(TopBarStyle.SEARCH_STRIP_FLOATING, isIosStyle = false, isTv = false),
        )
        assertEquals(
            TopBarStyle.EXPANDED_SEARCH,
            effectiveTopBarStyle(TopBarStyle.SEARCH_STRIP_FLOATING, isIosStyle = true, isTv = false),
        )
        assertEquals(true, TopBarStyle.SEARCH_STRIP_FLOATING.isSearchStrip())
        assertEquals(true, TopBarStyle.SEARCH_STRIP_FLOATING.isFloatingSearchStrip())
        assertEquals(false, TopBarStyle.SEARCH_STRIP.isFloatingSearchStrip())
        assertEquals(false, TopBarStyle.SEARCH_STRIP_FLOATING.hasSolidTopEdge())
        val switcher = TopBarSegmentedSwitcherState(
            items = listOf(TopBarSegmentedSwitcherItem("a", "A")),
            selectedItemId = "a",
            onItemSelected = {},
        )
        assertEquals(
            SegmentedSwitcherPlacement.STRIP,
            segmentedSwitcherPlacement(switcher, TopBarStyle.SEARCH_STRIP_FLOATING),
        )
    }
}
