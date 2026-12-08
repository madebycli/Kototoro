package org.skepsun.kototoro.main.ui.compose

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DockScrollConnectionTest {

    @Test
    fun `travel follows the consumed scroll and only an unconsumed pull at the top`() {
        // Scrolling towards the end of the list: content consumed -30, the dock moves 30 towards hidden.
        assertEquals(30f, dockScrollTravel(consumedY = -30f, availableY = 0f))
        // A list at its end cannot scroll further: the leftover drag does not hide the dock.
        assertEquals(0f, dockScrollTravel(consumedY = 0f, availableY = -40f), 0f)
        // Pulling down at the top: the unconsumed part brings the dock back.
        assertEquals(-25f, dockScrollTravel(consumedY = 0f, availableY = 25f))
        assertEquals(-35f, dockScrollTravel(consumedY = 10f, availableY = 25f))
    }

    @Test
    fun `settle opens below half and closes from half on`() {
        assertEquals(0f, dockSettleTarget(offset = 49f, range = 100f))
        assertEquals(100f, dockSettleTarget(offset = 50f, range = 100f))
        assertEquals(100f, dockSettleTarget(offset = 80f, range = 100f))
        assertEquals(0f, dockSettleTarget(offset = 0f, range = 100f))
        assertEquals(0f, dockSettleTarget(offset = 30f, range = 0f))
    }

    @Test
    fun `ratio is dock over app bar and falls back to one`() {
        assertEquals(0.5f, dockScrollRatio(dockHeightPx = 100, appBarHeightPx = 200))
        assertEquals(1f, dockScrollRatio(dockHeightPx = 100, appBarHeightPx = 0))
        assertEquals(1f, dockScrollRatio(dockHeightPx = 0, appBarHeightPx = 200))
    }

    @Test
    fun `post scroll moves the dock at the ratio and clamps to the range`() {
        var offset = 0f
        val connection = DockScrollConnection(
            offset = { offset },
            onOffsetChange = { offset = it },
            range = { 100f },
            ratio = { 0.5f },
            enabled = { true },
        )

        val result = connection.onPostScroll(Offset(0f, -60f), Offset.Zero, NestedScrollSource.UserInput)
        assertEquals(Offset.Zero, result)
        assertEquals(30f, offset)

        connection.onPostScroll(Offset(0f, -400f), Offset.Zero, NestedScrollSource.UserInput)
        assertEquals(100f, offset)

        connection.onPostScroll(Offset(0f, 0f), Offset(0f, 1000f), NestedScrollSource.UserInput)
        assertEquals(0f, offset)
    }

    @Test
    fun `disabled connection leaves the dock alone`() {
        var offset = 20f
        val connection = DockScrollConnection(
            offset = { offset },
            onOffsetChange = { offset = it },
            range = { 100f },
            ratio = { 1f },
            enabled = { false },
        )

        connection.onPostScroll(Offset(0f, -60f), Offset.Zero, NestedScrollSource.UserInput)

        assertEquals(20f, offset)
    }

    // Fork: content that moved with the top bar moves the dock as a scrolled list would.
    @Test
    fun `content following the top bar moves the dock`() {
        var offset = 0f
        val connection = DockScrollConnection(
            offset = { offset },
            onOffsetChange = { offset = it },
            range = { 100f },
            ratio = { 0.5f },
            enabled = { true },
        )

        connection.onContentFollowedChrome(-80f)
        assertEquals(40f, offset)
        connection.onContentFollowedChrome(30f)
        assertEquals(25f, offset)
    }
}
