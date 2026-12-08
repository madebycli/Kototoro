package org.skepsun.kototoro.core.ui.compose

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Links a page's pull-to-refresh to the main chrome drawn over it.
 *
 * Compose offers a nested pre-scroll to the ancestors before the child that dispatched it, so the main
 * chrome saw an upward drag before the pull-to-refresh took it back from its indicator: the bar hid while
 * the list stood still. A pull-to-refresh registers while its indicator is out and the chrome then leaves
 * the drag alone (in a View hierarchy the SwipeRefreshLayout also gets the pre-scroll before the app bar).
 *
 * [topShiftPx] is how far the bottom edge of the top chrome has moved up from where the page's top inset
 * assumes it. The shell moves the pages by it (Clio's model: the content follows the bar), so everything
 * inside a page, its pull-to-refresh indicator included, stays right under the visible bar. Read it in the
 * layout or draw phase: it reads the chrome's offset state, so a moving bar only relayouts the pages.
 * [shiftOfOffset] maps a chrome offset to that shift, so the chrome's scroll connection can take exactly the
 * part of a scroll that the pages followed; [onContentFollowed] hears about it (the dock moves with it).
 */
@Stable
class ChromeScrollCoupling {
    var topShiftPx: () -> Float by mutableStateOf({ 0f })
    var shiftOfOffset: (Float) -> Float by mutableStateOf({ 0f })
    var onContentFollowed: (Float) -> Unit = {}

    // Only touched from the main thread (composition, effects and nested scroll callbacks).
    private val holders = ArrayList<() -> Boolean>(2)

    /** True while a page's pull-to-refresh owns the drag. */
    fun isHeldByContent(): Boolean = holders.any { it() }

    /** Registers [isHolding]; call the returned function to unregister. */
    fun hold(isHolding: () -> Boolean): () -> Unit {
        holders += isHolding
        return { holders -= isHolding }
    }
}

val LocalChromeScrollCoupling = staticCompositionLocalOf<ChromeScrollCoupling?> { null }
