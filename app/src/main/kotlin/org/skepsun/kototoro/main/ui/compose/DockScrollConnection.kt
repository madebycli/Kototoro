package org.skepsun.kototoro.main.ui.compose

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The bottom dock's way out and back with [org.skepsun.kototoro.core.prefs.ChromeScrollBehavior.CLIO].
 *
 * - It follows what the content really scrolled, not every drag: a list that cannot scroll, or a pull to refresh,
 *   leaves it alone. Pulling down at the top of a list (the unconsumed downward part) brings it back.
 * - It moves at the top bar's pace ([ratio] = dock height / app bar height), so both leave together.
 * - Once scrolling has stopped (the finger lifted and any fling ended) it settles fully open or fully closed,
 *   whichever is nearer, so it never hangs halfway.
 *
 * [offset] is how far the dock has slid down, 0 (shown) to [range] (gone). Nothing is consumed.
 */
internal class DockScrollConnection(
    private val offset: () -> Float,
    private val onOffsetChange: (Float) -> Unit,
    private val range: () -> Float,
    private val ratio: () -> Float,
    private val enabled: () -> Boolean,
    /** Where the settle after a fling runs, so it does not hold back the edge effect (see ChromeOffsetScrollConnection). */
    private val settleScope: CoroutineScope? = null,
) : NestedScrollConnection {

    /** Bumped by every dragged scroll, so a settle that is running gives way to the finger. */
    private var dragGeneration = 0

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput) dragGeneration++
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (!enabled()) return Offset.Zero
        val travel = dockScrollTravel(consumed.y, available.y)
        if (travel != 0f) {
            onOffsetChange((offset() + travel * ratio()).coerceIn(0f, range().coerceAtLeast(0f)))
        }
        return Offset.Zero
    }

    /**
     * The content moved by [dy] together with the top bar without the list scrolling (the bar took that part
     * of the scroll); the dock moves as if the list had scrolled by it.
     */
    fun onContentFollowedChrome(dy: Float) {
        if (!enabled()) return
        val travel = dockScrollTravel(dy, 0f)
        if (travel != 0f) {
            onOffsetChange((offset() + travel * ratio()).coerceIn(0f, range().coerceAtLeast(0f)))
        }
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (!enabled()) return Velocity.Zero
        val scope = settleScope
        if (scope == null) {
            settle()
        } else {
            scope.launch { settle() }
        }
        return Velocity.Zero
    }

    private suspend fun settle() {
        val generation = dragGeneration
        val start = offset()
        val target = dockSettleTarget(start, range())
        if (start == target) return
        AnimationState(initialValue = start).animateTo(
            targetValue = target,
            animationSpec = tween(durationMillis = DOCK_SETTLE_MILLIS, easing = MaterialDecelerateEasing),
        ) {
            if (generation != dragGeneration || !enabled()) {
                cancelAnimation()
            } else {
                onOffsetChange(value)
            }
        }
    }

    companion object {
        /** A short animation (150 ms) with a decelerating curve. */
        const val DOCK_SETTLE_MILLIS = 150
    }
}

/**
 * How far the content's scroll moves the dock, positive towards hidden. Compose reports a scroll towards the end
 * of a list as a negative y; the unconsumed part only counts when it pulls down at the top.
 */
internal fun dockScrollTravel(consumedY: Float, availableY: Float): Float =
    -(consumedY + availableY.coerceAtLeast(0f))

/** Fully shown below half of the range, fully gone from half on. */
internal fun dockSettleTarget(offset: Float, range: Float): Float = when {
    range <= 0f -> 0f
    offset < range / 2f -> 0f
    else -> range
}

/** The dock's pace relative to the top bar, so both bars leave together; 1 when the bar has no height. */
internal fun dockScrollRatio(dockHeightPx: Int, appBarHeightPx: Int): Float =
    if (dockHeightPx <= 0 || appBarHeightPx <= 0) 1f else dockHeightPx.toFloat() / appBarHeightPx
