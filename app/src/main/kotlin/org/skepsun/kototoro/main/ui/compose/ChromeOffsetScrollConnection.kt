package org.skepsun.kototoro.main.ui.compose

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Moves the main top chrome with the scroll.
 *
 * Fork: where the pages follow the bar ([contentShift] maps an offset to how far they move, see
 * ChromeScrollCoupling), the part of the scroll they followed is consumed, as Material's AppBarLayout does:
 * the list does not scroll by it as well, so the content still moves exactly with the finger. A bar the
 * pages do not follow keeps the original behaviour below.
 *
 * Why the bar otherwise never consumes:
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
    private val openAfterRest: () -> ChromeOpenAfterRest? = { null },
    private val contentShift: (Float) -> Float = { 0f },
    private val onContentFollowed: (Float) -> Unit = {},
    /**
     * Fork: where the settle after a fling runs. Compose starts the edge (overscroll) effect only once every
     * `onPostFling` has returned, so a settle awaited there held the bounce back until the bar had finished:
     * the list stopped dead at the edge and bounced afterwards. With a scope the settle runs beside it.
     */
    private val settleScope: CoroutineScope? = null,
) : NestedScrollConnection {

    /** Bumped by every dragged scroll, so a settle that is waiting or running gives way to the finger. */
    private var dragGeneration = 0

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput) dragGeneration++
        if (available.y == 0f || !canScroll()) return Offset.Zero
        val old = state.heightOffset
        val new = clampChromeOffset(old + available.y, state.heightOffsetLimit)
        state.heightOffset = new
        val followed = contentShift(new) - contentShift(old)
        if (followed == 0f) return Offset.Zero
        onContentFollowed(followed)
        return Offset(0f, followed)
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (!canScroll()) return Velocity.Zero
        val scope = settleScope
        if (scope == null) {
            settle()
        } else {
            scope.launch { settle() }
        }
        return Velocity.Zero
    }

    private suspend fun settle() {
        openAfterRest()?.let { policy ->
            settleOpen(policy)
            return
        }
        val spec = snapAnimationSpec ?: return
        val target = chromeSettleTarget(state.heightOffset, state.heightOffsetLimit) ?: return
        val generation = dragGeneration
        AnimationState(initialValue = state.heightOffset).animateTo(target, animationSpec = spec) {
            if (generation != dragGeneration) {
                cancelAnimation()
            } else {
                state.heightOffset = clampChromeOffset(value, state.heightOffsetLimit)
            }
        }
    }

    /** See [ChromeOpenAfterRest]: once the bar has rested, a partly shown bar slides fully open. */
    private suspend fun settleOpen(policy: ChromeOpenAfterRest) {
        val generation = dragGeneration
        delay(ChromeOpenAfterRest.REST_MILLIS)
        if (generation != dragGeneration || !canScroll()) return
        val offset = state.heightOffset
        if (offset >= 0f || offset <= state.heightOffsetLimit) return
        val durationMillis = appBarOffsetAnimationMillis(distance = -offset, appBarHeight = policy.appBarHeight())
        AnimationState(initialValue = offset).animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = durationMillis, easing = MaterialDecelerateEasing),
        ) {
            if (generation != dragGeneration) {
                cancelAnimation()
            } else {
                state.heightOffset = clampChromeOffset(value, state.heightOffsetLimit)
            }
        }
    }
}

/**
 * The docked app bar of Material Components as Clio drives it: once no finger is on the screen and
 * the bar has rested for [REST_MILLIS], a bar that is only partly shown slides fully open (it never
 * snaps shut); a fully shown or fully hidden bar stays. The slide is AppBarLayout's own offset
 * animation, see [appBarOffsetAnimationMillis]. [appBarHeight] is the height of the whole app bar
 * (status bar strip and search field), which that animation measures its distance against.
 */
internal class ChromeOpenAfterRest(val appBarHeight: () -> Float) {
    companion object {
        /** Longer than a frame of a fling, so a bar still moving is waited for. */
        const val REST_MILLIS = 80L
    }
}

/**
 * AppBarLayout.BaseBehavior.animateOffsetTo without a velocity (Material Components 1.14, read from
 * its bytecode): `(distance / appBarHeight + 1) * 150` ms, at most 600 ms.
 */
internal fun appBarOffsetAnimationMillis(distance: Float, appBarHeight: Float): Int {
    if (appBarHeight <= 0f) return AppBarMaxOffsetAnimationMillis
    val millis = ((kotlin.math.abs(distance) / appBarHeight + 1f) * 150f).toInt()
    return millis.coerceAtMost(AppBarMaxOffsetAnimationMillis)
}

private const val AppBarMaxOffsetAnimationMillis = 600

/** android.view.animation.DecelerateInterpolator with its default factor of 1, AppBarLayout's offset easing. */
internal val MaterialDecelerateEasing = androidx.compose.animation.core.Easing { t -> 1f - (1f - t) * (1f - t) }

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
    openAfterRest: () -> ChromeOpenAfterRest? = { null },
    contentShift: (Float) -> Float = { 0f },
    onContentFollowed: (Float) -> Unit = {},
): TopAppBarScrollBehavior {
    val currentCanScroll by rememberUpdatedState(canScroll)
    val currentOpenAfterRest by rememberUpdatedState(openAfterRest)
    val currentContentShift by rememberUpdatedState(contentShift)
    val currentOnContentFollowed by rememberUpdatedState(onContentFollowed)
    val settleScope = rememberCoroutineScope()
    return remember(state) {
        ChromeOffsetScrollBehavior(
            state = state,
            nestedScrollConnection = ChromeOffsetScrollConnection(
                state,
                canScroll = { currentCanScroll() },
                openAfterRest = { currentOpenAfterRest() },
                contentShift = { currentContentShift(it) },
                onContentFollowed = { currentOnContentFollowed(it) },
                settleScope = settleScope,
            ),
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
