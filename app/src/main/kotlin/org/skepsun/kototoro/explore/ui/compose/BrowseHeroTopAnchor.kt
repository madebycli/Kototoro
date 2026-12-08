package org.skepsun.kototoro.explore.ui.compose

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot

/**
 * Keeps the browse list at its top when the recommendations hero arrives after the source rows.
 *
 * The hero is a spacer item put in front of the rows once the tracking recommendations load. A lazy list
 * holds on to the first visible item by key, so a page that was resting at its top stayed on the source
 * header and the new hero ended up scrolled half out of view: the page jumped. A list that was at its top
 * goes back to the top; a list the reader had scrolled keeps its position.
 */
@Composable
internal fun KeepBrowseListAtTopWhenHeroArrives(listState: LazyListState, heroShown: Boolean) {
    val anchor = remember { BrowseHeroTopAnchor() }
    anchor.update(listState, heroShown)
}

private class BrowseHeroTopAnchor {
    private var heroShown: Boolean? = null

    fun update(listState: LazyListState, shown: Boolean) {
        val previous = heroShown
        heroShown = shown
        if (previous != false || !shown) return
        // Read without subscribing: the page must not recompose on every scroll frame for this.
        val atTop = Snapshot.withoutReadObservation {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
        if (atTop) listState.requestScrollToItem(0)
    }
}
