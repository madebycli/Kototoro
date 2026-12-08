package org.skepsun.kototoro.settings.sources.unified

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** The filter pill names its group until something is picked, then the first pick and how many follow. */
class FilterMenuLabelTest {

    @Test
    fun `nothing picked shows the group`() {
        assertEquals("Content types", filterMenuLabel("Content types", emptyList()))
    }

    @Test
    fun `one pick shows that pick`() {
        assertEquals("Manga", filterMenuLabel("Content types", listOf("Manga")))
    }

    @Test
    fun `several picks show the first and the rest as a count`() {
        assertEquals("Manga +2", filterMenuLabel("Content types", listOf("Manga", "Novel", "Video")))
    }
}
