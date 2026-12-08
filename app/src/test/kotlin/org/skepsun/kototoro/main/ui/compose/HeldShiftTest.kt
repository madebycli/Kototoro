package org.skepsun.kototoro.main.ui.compose

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HeldShiftTest {

    @Test
    fun `the current page takes the live shift`() {
        val held = HeldShift()

        assertEquals(-40f, held.resolve(isCurrent = true, shift = -40f))
        assertEquals(-90f, held.resolve(isCurrent = true, shift = -90f))
    }

    @Test
    fun `a page that is no longer current keeps its last shift`() {
        val held = HeldShift()
        held.resolve(isCurrent = true, shift = -120f)

        assertEquals(-120f, held.resolve(isCurrent = false, shift = 0f))
        assertEquals(0f, held.resolve(isCurrent = true, shift = 0f))
    }
}
