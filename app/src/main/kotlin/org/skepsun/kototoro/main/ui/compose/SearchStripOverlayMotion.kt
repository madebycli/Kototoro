package org.skepsun.kototoro.main.ui.compose

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * Where the search strip's field was last drawn, in root coordinates. The open search grows out of it.
 *
 * Written while the strip is placed and read once the search opens; a plain field, since nothing has to
 * recompose when it moves.
 */
internal object SearchStripFieldAnchor {
    var boundsInRoot: Rect? = null
}

/*
 * Timing of the open search in the search strip, after the Material Components SearchView that expands
 * from its SearchBar (SearchViewAnimationHelper in com.google.android.material 1.14): the surface grows
 * out of the field in 300 ms and shrinks back in 250 ms, both fast-out-slow-in; the content fades in after
 * 75 ms over 150 ms and out over 83 ms, linear, and scales from 95 %; the scrim follows after 100 ms.
 */
private const val ExpandMillis = 300
private const val CollapseMillis = 250
private const val ContentInDelayMillis = 75
private const val ContentInMillis = 150
private const val ContentOutMillis = 83
private const val ScrimInDelayMillis = 100
private const val ContentFromScale = 0.95f

/** The animated values of the open search in the search strip. */
internal class SearchStripOverlayMotion(
    private val expansionState: State<Float>,
    private val contentAlphaState: State<Float>,
    private val contentScaleState: State<Float>,
    private val scrimState: State<Float>,
) {
    val expansion: Float get() = expansionState.value
    val contentAlpha: Float get() = contentAlphaState.value
    val contentScale: Float get() = contentScaleState.value
    val scrim: Float get() = scrimState.value

    /** The magnifier has turned into the back arrow by the middle of the expansion. */
    val backArrowShown: Float get() = (expansion * 2f).coerceIn(0f, 1f)

    /** The overlay's own position in the root, to turn the anchor into local coordinates. */
    var originInRoot by mutableStateOf(Offset.Zero)
}

@Composable
internal fun rememberSearchStripOverlayMotion(transition: Transition<Boolean>): SearchStripOverlayMotion {
    val expansion = transition.animateFloat(
        transitionSpec = {
            tween(if (targetState) ExpandMillis else CollapseMillis, easing = FastOutSlowInEasing)
        },
        label = "search_strip_overlay_expansion",
    ) { if (it) 1f else 0f }
    val contentAlpha = transition.animateFloat(
        transitionSpec = {
            if (targetState) {
                tween(ContentInMillis, delayMillis = ContentInDelayMillis, easing = LinearEasing)
            } else {
                tween(ContentOutMillis, easing = LinearEasing)
            }
        },
        label = "search_strip_overlay_content_alpha",
    ) { if (it) 1f else 0f }
    val contentScale = transition.animateFloat(
        transitionSpec = {
            tween(if (targetState) ExpandMillis else CollapseMillis, easing = FastOutSlowInEasing)
        },
        label = "search_strip_overlay_content_scale",
    ) { if (it) 1f else ContentFromScale }
    val scrim = transition.animateFloat(
        transitionSpec = {
            if (targetState) {
                tween(ExpandMillis, delayMillis = ScrimInDelayMillis, easing = LinearEasing)
            } else {
                tween(CollapseMillis, easing = FastOutSlowInEasing)
            }
        },
        label = "search_strip_overlay_scrim",
    ) { if (it) 1f else 0f }
    return remember(transition) { SearchStripOverlayMotion(expansion, contentAlpha, contentScale, scrim) }
}

/** Records the overlay's position, so the surface can start exactly on the strip's field. */
internal fun Modifier.searchStripOverlayOrigin(motion: SearchStripOverlayMotion): Modifier =
    onPlaced { motion.originInRoot = it.positionInRoot() }

/**
 * The surface of the open search: clipped to the strip's field when closed and to the whole overlay when
 * open, its corners going from the field's capsule to square on the way.
 */
internal fun Modifier.searchStripOverlaySurface(
    motion: SearchStripOverlayMotion,
    fallbackAnchor: (Density) -> Rect,
): Modifier = graphicsLayer {
    val anchor = resolvedAnchor(motion, this, fallbackAnchor)
    shape = ExpandingFieldShape(anchor, motion.expansion)
    clip = true
}

/**
 * Keeps the open search's field on the strip's field while it grows: when the strip had been pushed up
 * by scrolling, the field starts there and slides down into place.
 */
internal fun Modifier.searchStripOverlayHeader(
    motion: SearchStripOverlayMotion,
    fallbackAnchor: (Density) -> Rect,
): Modifier = graphicsLayer {
    val anchor = resolvedAnchor(motion, this, fallbackAnchor)
    val expected = fallbackAnchor(this)
    translationY = (anchor.top - expected.top) * (1f - motion.expansion)
}

/** Everything below the field: fades in late and grows from 95 %, as the content of a search view does. */
internal fun Modifier.searchStripOverlayContent(motion: SearchStripOverlayMotion): Modifier = graphicsLayer {
    alpha = motion.contentAlpha
    scaleX = motion.contentScale
    scaleY = motion.contentScale
}

/**
 * The strip's field in overlay coordinates. A field that had scrolled mostly out of view is not a good
 * start: the surface then grows from where the field sits when the strip is shown.
 */
private fun resolvedAnchor(
    motion: SearchStripOverlayMotion,
    density: Density,
    fallbackAnchor: (Density) -> Rect,
): Rect {
    val expected = fallbackAnchor(density)
    val recorded = SearchStripFieldAnchor.boundsInRoot?.translate(-motion.originInRoot)
    return if (recorded != null && recorded.height >= expected.height / 2f) {
        recorded
    } else {
        expected
    }
}

/** Where the strip's field sits when the strip is fully shown, below a status bar of [statusBarTopPx]. */
internal fun searchStripFieldRect(density: Density, statusBarTopPx: Float, widthPx: Float): Rect = with(density) {
    val margin = 16.dp.toPx()
    val top = statusBarTopPx + SearchBarMarginVertical.toPx()
    Rect(margin, top, widthPx - margin, top + SearchBarHeight.toPx())
}

private class ExpandingFieldShape(
    private val anchor: Rect,
    private val expansion: Float,
) : Shape {

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val radius = lerp(anchor.height / 2f, 0f, expansion)
        return Outline.Rounded(
            RoundRect(
                left = lerp(anchor.left, 0f, expansion),
                top = lerp(anchor.top, 0f, expansion),
                right = lerp(anchor.right, size.width, expansion),
                bottom = lerp(anchor.bottom, size.height, expansion),
                cornerRadius = CornerRadius(radius),
            ),
        )
    }
}
