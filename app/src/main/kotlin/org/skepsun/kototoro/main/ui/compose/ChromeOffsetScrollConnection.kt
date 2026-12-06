package org.skepsun.kototoro.main.ui.compose

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.spring
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/**
 * Moves the main top chrome with the scroll without ever taking the scroll away from the content.
 *
 * Material3's `enterAlwaysScrollBehavior` returns the whole vertical delta from `onPreScroll` as
 * consumed for as long as `heightOffset` changes, so the list stood still until the bar had
 * fully collapsed or expanded. The chrome is drawn over the content, so it can follow the finger
 * on its own: this connection only moves `heightOffset` (clamped to `heightOffsetLimit..0`) and
 * always reports [Offset.Zero] / [Velocity.Zero], which leaves the full delta to the list from the
 * first frame. After a gesture it snaps a half-shown bar like the Material behavior did.
 */
@OptIn(ExperimentalMaterial3Api::class)
internal class ChromeOffsetScrollConnection(
    private val state: TopAppBarState,
    private val canScroll: () -> Boolean,
    private val snapAnimationSpec: AnimationSpec<Float>? = spring(stiffness = Spring.StiffnessMediumLow),
) : NestedScrollConnection {

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y != 0f && canScroll()) {
            state.heightOffset = clampChromeOffset(state.heightOffset + available.y, state.heightOffsetLimit)
        }
        return Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        val spec = snapAnimationSpec ?: return Velocity.Zero
        if (!canScroll()) return Velocity.Zero
        val target = chromeSettleTarget(state.heightOffset, state.heightOffsetLimit) ?: return Velocity.Zero
        AnimationState(initialValue = state.heightOffset).animateTo(target, animationSpec = spec) {
            state.heightOffset = clampChromeOffset(value, state.heightOffsetLimit)
        }
        return Velocity.Zero
    }
}

/**
 * Drop-in for `TopAppBarDefaults.enterAlwaysScrollBehavior` with the same state and `canScroll`
 * contract, whose connection never consumes the scroll (see [ChromeOffsetScrollConnection]).
 * Kept in its own file so the shell only swaps one call and upstream merges stay trivial.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberChromeOffsetScrollBehavior(
    state: TopAppBarState,
    canScroll: () -> Boolean,
): TopAppBarScrollBehavior {
    val currentCanScroll by rememberUpdatedState(canScroll)
    return remember(state) {
        ChromeOffsetScrollBehavior(
            state = state,
            nestedScrollConnection = ChromeOffsetScrollConnection(state, canScroll = { currentCanScroll() }),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private class ChromeOffsetScrollBehavior(
    override val state: TopAppBarState,
    override val nestedScrollConnection: NestedScrollConnection,
) : TopAppBarScrollBehavior {
    override val isPinned: Boolean = false
    override val snapAnimationSpec: AnimationSpec<Float>? = null
    override val flingAnimationSpec: DecayAnimationSpec<Float>? = null
}

/** Clamps a chrome offset into `limit..0`; a not-yet-measured limit (`-Float.MAX_VALUE`) is valid. */
internal fun clampChromeOffset(offset: Float, limit: Float): Float = offset.coerceIn(minOf(limit, 0f), 0f)

/**
 * Where a bar left between fully shown and fully hidden should snap to, or `null` when it already
 * rests at either end (or the limit is unknown). Same rule as Material3: below half collapsed it
 * comes back, otherwise it hides.
 */
internal fun chromeSettleTarget(offset: Float, limit: Float): Float? {
    if (limit >= 0f || limit == -Float.MAX_VALUE) return null
    if (offset >= 0f || offset <= limit) return null
    return if (offset / limit < 0.5f) 0f else limit
}
