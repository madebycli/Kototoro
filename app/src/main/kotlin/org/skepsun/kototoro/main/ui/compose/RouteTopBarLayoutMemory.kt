package org.skepsun.kototoro.main.ui.compose

/**
 * Remembers the last tab or page-switcher layout each route reported to the top bar.
 *
 * A route reports its layout from a SideEffect, so after the first frame, and clears it when it leaves the
 * composition. On every return to a tab the bar is therefore drawn once without the route's tabs: the bar is
 * shorter, the content's top inset shrinks, and both jump back a frame later when the report arrives. Showing
 * the route's last known tabs until it reports again keeps the bar's height steady.
 *
 * Only the layout is kept. A contextual state (a selection bar) is dropped, so a selection never comes back
 * on its own.
 */
internal class RouteTopBarLayoutMemory {

    private val layouts = HashMap<String, TopBarOverrideState>()

    fun keep(ownerRoute: String, state: TopBarOverrideState) {
        val layout = when (state) {
            is LayeredTopBarOverrideState -> state.copy(contextualOverrideState = null)
            is CompactTabsTopBarOverrideState, is TopBarSegmentedSwitcherState -> state
            else -> null
        }
        if (layout != null) layouts[ownerRoute] = layout
    }

    fun recall(ownerRoute: String): TopBarOverrideState? = layouts[ownerRoute]
}
