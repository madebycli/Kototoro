package org.skepsun.kototoro.main.ui.compose

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import androidx.compose.ui.unit.dp
import org.skepsun.kototoro.core.prefs.InterfaceStyle
import org.skepsun.kototoro.core.prefs.TopBarStyle
import kotlin.math.roundToInt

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
    fun `field row is the material search bar with its default margins`() {
        assertEquals(88.dp, searchStripFieldRowHeight())
    }

    @Test
    fun `over rails the classic field ends at the bar and the floating one keeps a narrow gap`() {
        assertEquals(16.dp, searchStripFieldBottomMargin(hasRails = false, floating = false))
        assertEquals(16.dp, searchStripFieldBottomMargin(hasRails = false, floating = true))
        assertEquals(0.dp, searchStripFieldBottomMargin(hasRails = true, floating = false))
        assertEquals(4.dp, searchStripFieldBottomMargin(hasRails = true, floating = true))
        assertEquals(72.dp, searchStripFieldRowHeight(bottomMargin = 0.dp))
    }

    @Test
    fun `classic strip collapses the field row and the floating one the status bar as well`() {
        assertEquals(231, searchStripCollapseRange(231, 128, floating = false))
        assertEquals(359, searchStripCollapseRange(231, 128, floating = true))
    }

    @Test
    fun `tabs follow the field and stop once it has gone`() {
        assertEquals(-100f, searchStripRailsOffset(-100f, 231))
        assertEquals(-231f, searchStripRailsOffset(-359f, 231))
    }

    @Test
    fun `classic field fades out over the first half of its way`() {
        assertEquals(1f, searchStripFieldAlpha(0f, 200))
        assertEquals(0.5f, searchStripFieldAlpha(-50f, 200))
        assertEquals(0f, searchStripFieldAlpha(-100f, 200))
        assertEquals(0f, searchStripFieldAlpha(-200f, 200))
    }

    @Test
    fun `selected tab switches at half the swipe`() {
        assertEquals(0, selectedTabForPosition(0.49f))
        assertEquals(1, selectedTabForPosition(0.51f))
    }

    @Test
    fun `elastic indicator leads with the edge in the direction of travel`() {
        val (left, right) = elasticIndicator(0f, 100f, 200f, 300f, 0.5f)
        // Moving right: the right edge (decelerating curve) is ahead of the left one.
        assertEquals(true, right - 100f > left)
        assertEquals(200f to 300f, elasticIndicator(0f, 100f, 200f, 300f, 1f).let { it.first.roundToInt().toFloat() to it.second.roundToInt().toFloat() })
    }

    @Test
    fun `tabs position setting is hidden only where the strip is drawn`() {
        assertEquals(true, TopBarStyle.SEARCH_STRIP.drawsOwnFavoritesTabs(InterfaceStyle.MATERIAL_3_EXPRESSIVE))
        assertEquals(false, TopBarStyle.SEARCH_STRIP.drawsOwnFavoritesTabs(InterfaceStyle.IOS))
        assertEquals(false, TopBarStyle.EXPANDED_SEARCH.drawsOwnFavoritesTabs(InterfaceStyle.MATERIAL_3_EXPRESSIVE))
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
