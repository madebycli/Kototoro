package org.skepsun.kototoro.core.ui.compose

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChromeScrollCouplingTest {

    @Test
    fun `the chrome is free while no pull-to-refresh holds it`() {
        val coupling = ChromeScrollCoupling()
        assertFalse(coupling.isHeldByContent())
        coupling.hold { false }
        assertFalse(coupling.isHeldByContent())
    }

    @Test
    fun `a pulled indicator holds the chrome until it is back or released`() {
        val coupling = ChromeScrollCoupling()
        var pulled = true
        val release = coupling.hold { pulled }
        coupling.hold { false }
        assertTrue(coupling.isHeldByContent())
        pulled = false
        assertFalse(coupling.isHeldByContent())
        pulled = true
        release()
        assertFalse(coupling.isHeldByContent())
    }
}
