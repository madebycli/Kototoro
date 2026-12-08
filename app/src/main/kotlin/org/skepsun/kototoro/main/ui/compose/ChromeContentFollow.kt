package org.skepsun.kototoro.main.ui.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import org.skepsun.kototoro.core.ui.compose.LocalChromeScrollCoupling
import kotlin.math.roundToInt

/**
 * Moves a page with the bottom edge of the top chrome, as a list under Material's AppBarLayout moves with
 * the bar (Clio's model): when the search field scrolls away the page follows it up, so a list at its top
 * starts right under the tabs instead of under an empty band where the field was.
 *
 * The page grows by the same amount at the bottom, so it still reaches the bottom of the screen. The shift is
 * read in the layout phase: a moving bar only relayouts the page. A page that is no longer the current entry
 * (it is fading out or covered) keeps the shift it had, so it does not jump while the bar resets.
 */
@Composable
internal fun Modifier.followChromeShift(isCurrent: Boolean): Modifier {
    val coupling = LocalChromeScrollCoupling.current ?: return this
    val held = remember { HeldShift() }
    return layout { measurable, constraints ->
        val shift = held.resolve(isCurrent, coupling.topShiftPx()).roundToInt().coerceAtMost(0)
        if (shift == 0 || !constraints.hasBoundedHeight) {
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        } else {
            val height = constraints.maxHeight - shift
            val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
            layout(placeable.width, constraints.maxHeight) { placeable.place(0, shift) }
        }
    }
}

/** The last shift of a page while it was current. */
internal class HeldShift {
    private var value = 0f

    fun resolve(isCurrent: Boolean, shift: Float): Float {
        if (isCurrent) value = shift
        return value
    }
}
