package org.skepsun.kototoro.main.ui.compose

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** The bar keeps a route's tabs while the route re-reports them, never its selection bar. */
class RouteTopBarLayoutMemoryTest {

    private val tabs = CompactTabsTopBarOverrideState(items = emptyList(), selectedItemId = 1L, onItemSelected = {})
    private val selection = object : TopBarOverrideState {}

    @Test
    fun `a layered layout comes back without its contextual state`() {
        val memory = RouteTopBarLayoutMemory()
        memory.keep("explore", LayeredTopBarOverrideState(tabsState = tabs, contextualOverrideState = selection))

        val recalled = memory.recall("explore") as LayeredTopBarOverrideState
        assertEquals(tabs, recalled.tabsState)
        assertNull(recalled.contextualOverrideState)
    }

    @Test
    fun `plain tabs are kept as they are`() {
        val memory = RouteTopBarLayoutMemory()
        memory.keep("history", tabs)

        assertEquals(tabs, memory.recall("history"))
    }

    @Test
    fun `a bare contextual state is not kept`() {
        val memory = RouteTopBarLayoutMemory()
        memory.keep("feed", selection)

        assertNull(memory.recall("feed"))
    }
}
