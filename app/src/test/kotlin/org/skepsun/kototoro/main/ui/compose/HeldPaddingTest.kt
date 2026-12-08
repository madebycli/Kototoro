package org.skepsun.kototoro.main.ui.compose

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HeldPaddingTest {

    private val tall = PaddingValues(top = 140.dp, bottom = 80.dp)
    private val short = PaddingValues(top = 100.dp, bottom = 80.dp)

    @Test
    fun `selected page follows the live padding`() {
        val held = HeldPadding(tall)
        assertEquals(short, held.resolve(isLeaving = false, padding = short))
    }

    @Test
    fun `leaving page keeps the padding it had while selected`() {
        val held = HeldPadding(tall)
        held.resolve(isLeaving = false, padding = tall)
        assertEquals(tall, held.resolve(isLeaving = true, padding = short))
        assertEquals(tall, held.resolve(isLeaving = true, padding = PaddingValues(0.dp)))
    }

    @Test
    fun `page selected again takes the live padding`() {
        val held = HeldPadding(tall)
        held.resolve(isLeaving = true, padding = short)
        assertEquals(short, held.resolve(isLeaving = false, padding = short))
    }
}
