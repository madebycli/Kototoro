package org.skepsun.kototoro.main.ui.compose

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

@OptIn(ExperimentalMaterial3Api::class)
class ChromeOffsetScrollConnectionTest {

    private fun state(limit: Float = -200f, offset: Float = 0f) = TopAppBarState(
        initialHeightOffsetLimit = limit,
        initialHeightOffset = offset,
        initialContentOffset = 0f,
    )

    @Test
    fun `pre scroll never consumes the delta while the bar moves`() {
        val state = state()
        val connection = ChromeOffsetScrollConnection(state, canScroll = { true }, snapAnimationSpec = null)

        val consumed = connection.onPreScroll(Offset(0f, -50f), NestedScrollSource.UserInput)

        assertEquals(Offset.Zero, consumed)
        assertEquals(-50f, state.heightOffset)
    }

    @Test
    fun `offset stays clamped between the limit and zero`() {
        val state = state(limit = -200f)
        val connection = ChromeOffsetScrollConnection(state, canScroll = { true }, snapAnimationSpec = null)

        assertEquals(Offset.Zero, connection.onPreScroll(Offset(0f, -500f), NestedScrollSource.UserInput))
        assertEquals(-200f, state.heightOffset)

        assertEquals(Offset.Zero, connection.onPreScroll(Offset(0f, 900f), NestedScrollSource.SideEffect))
        assertEquals(0f, state.heightOffset)
    }

    @Test
    fun `disabled chrome scroll leaves the offset alone`() {
        val state = state(offset = -40f)
        val connection = ChromeOffsetScrollConnection(state, canScroll = { false }, snapAnimationSpec = null)

        assertEquals(Offset.Zero, connection.onPreScroll(Offset(0f, -30f), NestedScrollSource.UserInput))
        assertEquals(-40f, state.heightOffset)
    }

    @Test
    fun `horizontal pager deltas do not move the bar`() {
        val state = state(offset = -40f)
        val connection = ChromeOffsetScrollConnection(state, canScroll = { true }, snapAnimationSpec = null)

        assertEquals(Offset.Zero, connection.onPreScroll(Offset(120f, 0f), NestedScrollSource.UserInput))
        assertEquals(-40f, state.heightOffset)
    }

    // Fork: pages that follow the bar get the part of the scroll they moved by consumed.
    @Test
    fun `scroll the pages followed is consumed and reported`() {
        val state = state(limit = -200f)
        val followed = mutableListOf<Float>()
        val connection = ChromeOffsetScrollConnection(
            state,
            canScroll = { true },
            snapAnimationSpec = null,
            contentShift = { it },
            onContentFollowed = { followed += it },
        )

        assertEquals(Offset(0f, -50f), connection.onPreScroll(Offset(0f, -50f), NestedScrollSource.UserInput))
        assertEquals(-50f, state.heightOffset)
        // Only the rest of the bar's way is taken; the list scrolls the remainder itself.
        assertEquals(Offset(0f, -150f), connection.onPreScroll(Offset(0f, -400f), NestedScrollSource.UserInput))
        assertEquals(-200f, state.heightOffset)
        // Pulling down shows the bar first, before a pull-to-refresh or the list gets anything.
        assertEquals(Offset(0f, 80f), connection.onPreScroll(Offset(0f, 80f), NestedScrollSource.UserInput))
        assertEquals(listOf(-50f, -150f, 80f), followed)
    }

    @Test
    fun `rails that stop under the status bar consume only their own way`() {
        val state = state(limit = -200f)
        val connection = ChromeOffsetScrollConnection(
            state,
            canScroll = { true },
            snapAnimationSpec = null,
            contentShift = { searchStripRailsOffset(it, fieldRowHeightPx = 120) },
        )

        assertEquals(Offset(0f, -120f), connection.onPreScroll(Offset(0f, -300f), NestedScrollSource.UserInput))
        assertEquals(-200f, state.heightOffset)
    }

    @Test
    fun `a held pull to refresh keeps the whole scroll`() {
        val state = state(limit = -200f, offset = -200f)
        val connection = ChromeOffsetScrollConnection(
            state,
            canScroll = { false },
            snapAnimationSpec = null,
            contentShift = { it },
        )

        assertEquals(Offset.Zero, connection.onPreScroll(Offset(0f, 60f), NestedScrollSource.UserInput))
        assertEquals(-200f, state.heightOffset)
    }

    @Test
    fun `clamp tolerates the unmeasured limit`() {
        assertEquals(-10f, clampChromeOffset(-10f, -Float.MAX_VALUE))
        assertEquals(0f, clampChromeOffset(5f, -100f))
        assertEquals(-100f, clampChromeOffset(-150f, -100f))
        assertEquals(0f, clampChromeOffset(-5f, 0f))
    }

    @Test
    fun `settle target snaps to the nearer end`() {
        assertEquals(0f, chromeSettleTarget(-40f, -200f))
        assertEquals(-200f, chromeSettleTarget(-120f, -200f))
        assertNull(chromeSettleTarget(0f, -200f))
        assertNull(chromeSettleTarget(-200f, -200f))
        assertNull(chromeSettleTarget(-40f, -Float.MAX_VALUE))
        assertNull(chromeSettleTarget(-40f, 0f))
    }
}
