package org.skepsun.kototoro.main.ui.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.PathEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.skepsun.kototoro.R
import org.skepsun.kototoro.core.prefs.InterfaceStyle
import org.skepsun.kototoro.core.prefs.TopBarStyle
import org.skepsun.kototoro.core.ui.adaptive.LocalUiPresentationConfig
import org.skepsun.kototoro.core.ui.adaptive.tvDownFocusLink
import org.skepsun.kototoro.core.ui.adaptive.tvFocusable
import org.skepsun.kototoro.core.ui.compose.ContentSourceIcon
import org.skepsun.kototoro.core.ui.theme.LocalInterfaceStyle
import org.skepsun.kototoro.core.ui.topbar.RailSurface
import org.skepsun.kototoro.core.ui.topbar.TopBarFilterRail
import org.skepsun.kototoro.core.ui.topbar.TopBarSearchPillContent
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * TopBarStyle.SEARCH_STRIP and SEARCH_STRIP_FLOATING: the main screen's top bar as Clio draws it
 * with Material Components (a Material 3 Expressive SearchBar in an AppBarLayout, the category tabs a
 * scrollable TabLayout under it), rebuilt here in Compose from the library's own values. The
 * numbers come from Material Components 1.14 (its resources and bytecode), not from Clio's code.
 *
 *  - Only the search field leaves on scroll; the tabs stop under the status bar (Clio's Favourites).
 *  - Classic: a solid header with a fixed status bar strip, the field fades out in it while it slides
 *    up (gone at half its way). Floating: no header, the field (with a shadow) leaves upwards past the
 *    status bar, the tabs are a floating rounded bar.
 *  - A bar left partly shown slides fully open once it rests (see ChromeOpenAfterRest).
 *
 * Kept in its own file; the existing top bar only branches into it, so upstream merges stay small.
 */

/**
 * The style the chrome really draws. The search strip is a Material layout: the iOS style keeps its
 * floating glass controls and a television keeps the bar its focus paths were built for, so both
 * fall back to [TopBarStyle.EXPANDED_SEARCH].
 */
internal fun effectiveTopBarStyle(style: TopBarStyle, isIosStyle: Boolean, isTv: Boolean): TopBarStyle =
    if (style.isSearchStrip() && (isIosStyle || isTv)) TopBarStyle.EXPANDED_SEARCH else style

/** Both search strip variants: the classic one on a solid header and the floating one. */
internal fun TopBarStyle.isSearchStrip(): Boolean =
    this == TopBarStyle.SEARCH_STRIP || this == TopBarStyle.SEARCH_STRIP_FLOATING

internal fun TopBarStyle.isFloatingSearchStrip(): Boolean = this == TopBarStyle.SEARCH_STRIP_FLOATING

@Composable
internal fun TopBarStyle.effectiveForChrome(): TopBarStyle = effectiveTopBarStyle(
    style = this,
    isIosStyle = LocalInterfaceStyle.current == InterfaceStyle.IOS,
    isTv = LocalUiPresentationConfig.current.isTv,
)

/**
 * True when the top chrome ends in a hard edge: the classic search strip draws a solid header, so the
 * soft top immersive edge (blur and gradient) would only blur the content right under that edge. The
 * floating variant keeps the soft edge like the other styles.
 */
internal fun TopBarStyle.hasSolidTopEdge(): Boolean = this == TopBarStyle.SEARCH_STRIP

/** Material 3 SearchBar: m3_comp_search_bar_container_height. */
internal val SearchBarHeight = 56.dp

/** Material 3 SearchBar's default margins (m3_searchbar_margin_horizontal). */
private val SearchBarMarginHorizontal = 16.dp

/** Material 3 SearchBar's default margins (m3_searchbar_margin_vertical), above and below the bar. */
internal val SearchBarMarginVertical = 16.dp


/** Clio's floating search bar and floating tabs: 6 dp elevation. */
private val FloatingElevation = 6.dp

/** Clio's floating tabs: 12 dp side margins, 4 dp below the bar, the indicator 6 dp above the bottom. */
private val FloatingTabsMargin = 12.dp
private val FloatingTabsGap = 4.dp
private val FloatingTabsIndicatorInset = 6.dp

/**
 * The field's margin below it. Over tabs, switcher or filters the rails' own touch area already holds
 * them clear of the field, so the classic strip ends at the field (as it did before the Material margins)
 * and the floating one keeps a narrow gap above its capsule. Alone, the field keeps the Material margin.
 */
internal fun searchStripFieldBottomMargin(hasRails: Boolean, floating: Boolean): Dp = when {
    !hasRails -> SearchBarMarginVertical
    floating -> FloatingFieldRailsGap
    else -> 0.dp
}

private val FloatingFieldRailsGap = 4.dp

/** Height of the field row: the search bar, the Material margin above it and [bottomMargin] below. */
internal fun searchStripFieldRowHeight(
    barHeight: Dp = SearchBarHeight,
    bottomMargin: Dp = SearchBarMarginVertical,
): Dp = SearchBarMarginVertical + barHeight + bottomMargin

/**
 * How far the search strip's chrome scrolls away: the field row, and with the floating bar the status
 * bar strip above it as well (that bar leaves the screen, the classic one fades out under the strip).
 */
internal fun searchStripCollapseRange(fieldRowHeightPx: Int, statusBarPx: Int, floating: Boolean): Int =
    if (floating) fieldRowHeightPx + statusBarPx else fieldRowHeightPx

/** The field's offset is the chrome offset itself; the tabs stop once the field row has gone. */
internal fun searchStripRailsOffset(offset: Float, fieldRowHeightPx: Int): Float =
    max(offset, -fieldRowHeightPx.toFloat())

/**
 * The classic field's opacity: Clio's docked Favourites fades the search bar out over the first half
 * of its way up, `1 + offset / (range / 2)`.
 */
internal fun searchStripFieldAlpha(offset: Float, rangePx: Int): Float =
    if (rangePx <= 0) 1f else (1f + offset / (rangePx / 2f)).coerceIn(0f, 1f)

/**
 * The classic header's solid surface, from the top of the screen (status bar strip included) down to
 * the tabs' bottom: it shrinks with the field row and keeps the status bar strip and the tabs, so the
 * content always ends in a hard edge under it and never reaches into the status bar or the cutout.
 */
@Composable
internal fun Modifier.searchStripPlate(enabled: Boolean, offset: () -> Float, fieldRowHeightPx: () -> Int): Modifier {
    if (!enabled) return this
    val color = MaterialTheme.colorScheme.surface
    return drawBehind {
        val bottom = size.height + searchStripRailsOffset(offset(), fieldRowHeightPx())
        if (bottom > 0f) drawRect(color = color, size = Size(size.width, bottom))
    }
}

/** The floating rails each sit on a rounded bar with a shadow, like Clio's floating tabs. */
private val FloatingRailSurface: RailSurface = { capsuleModifier ->
    Surface(
        shape = Capsule(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = FloatingElevation,
        modifier = capsuleModifier,
    ) {}
}

/** The classic strip draws its rails straight on the header's surface. */
private val StripRailSurface: RailSurface = {}

/**
 * The search field row: Kototoro's own search pill (icon, hint, colour and buttons) at the size of
 * Material 3's SearchBar (56 dp tall, 16 dp margins), with [actions] inside it on the end side.
 * [offset] moves it with the chrome; [alpha] is applied on top of that.
 */
@Composable
internal fun SearchStripFieldRow(
    query: String,
    onSearchClick: () -> Unit,
    iconSize: Dp,
    alpha: () -> Float,
    offset: () -> Float,
    downFocus: FocusRequester?,
    floating: Boolean,
    hasRails: Boolean,
    actions: (@Composable RowScope.() -> Unit)?,
    onHeightChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { onHeightChanged(it.height) }
            .offset { IntOffset(0, offset().roundToInt()) }
            .padding(
                start = SearchBarMarginHorizontal,
                top = SearchBarMarginVertical,
                end = SearchBarMarginHorizontal,
                bottom = searchStripFieldBottomMargin(hasRails, floating),
            )
            .graphicsLayer { this.alpha = alpha() },
    ) {
        Surface(
            shape = Capsule(),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            shadowElevation = if (floating) FloatingElevation else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(SearchBarHeight)
                .onGloballyPositioned { SearchStripFieldAnchor.boundsInRoot = it.boundsInRoot() },
        ) {
            Row(
                // Expressive SearchBar: 4 dp end padding after the menu buttons.
                modifier = Modifier.padding(end = if (actions != null) 4.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopBarSearchPillContent(
                    query = query,
                    placeholder = stringResource(R.string.search_bar_placeholder),
                    searchIcon = rememberVectorPainter(Icons.Filled.Search),
                    onClick = onSearchClick,
                    modifier = Modifier
                        .weight(1f)
                        .tvFocusable(shape = Capsule(), addFocusTarget = false)
                        .tvDownFocusLink(downFocus),
                    iconSize = iconSize,
                    searchLabel = stringResource(R.string.search),
                )
                actions?.invoke(this)
            }
        }
    }
}

/**
 * Everything under the field: the page switcher and category tabs as Material tab strips and the
 * quick filters, each on its own row. Classic, on the header's surface edge to edge; floating, each on
 * a rounded bar. They follow the field up and stop where it has gone ([searchStripRailsOffset]).
 */
@Composable
internal fun SearchStripRails(
    switcher: TopBarSegmentedSwitcherState?,
    tabs: CompactTabsTopBarOverrideState?,
    filterRail: CompactFilterRailOverrideState?,
    floating: Boolean,
    alpha: () -> Float,
    offset: () -> Float,
    fieldRowHeightPx: () -> Int,
    modifier: Modifier = Modifier,
) {
    if (switcher == null && tabs == null && filterRail == null) return
    // New rails (another page's tabs or switcher) fade in with the page's own cross-fade instead of
    // standing there before it; switching a category keeps the same rails and does not fade.
    val railsKey = listOf(switcher?.items?.map { it.id }, tabs?.items?.map { it.id }, filterRail != null)
    val appear = remember(railsKey) { Animatable(0f) }
    LaunchedEffect(appear) {
        appear.animateTo(1f, tween(MainNavigationMotion.FadeMillis, easing = LinearEasing))
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(0, searchStripRailsOffset(offset(), fieldRowHeightPx()).roundToInt()) }
            .graphicsLayer { this.alpha = alpha() * appear.value },
    ) {
        if (switcher != null) {
            val titles = remember(switcher.items) { switcher.items.map { it.title } }
            val selectedIndex = switcher.items.indexOfFirst { it.id == switcher.selectedItemId }
            StripTabsContainer(floating) { indicatorInset ->
                MaterialTabStrip(
                    titles = titles,
                    selectedIndex = selectedIndex,
                    pagePosition = switcher.selectionPosition,
                    onTabClick = { index -> switcher.items.getOrNull(index)?.let { switcher.onItemSelected(it.id) } },
                    indicatorBottomInset = indicatorInset,
                )
            }
        }
        if (tabs != null) {
            val titles = remember(tabs.items) { tabs.items.map { it.title } }
            val selectedIndex = tabs.items.indexOfFirst { it.id == tabs.selectedItemId }
            StripTabsContainer(floating) { indicatorInset ->
                MaterialTabStrip(
                    titles = titles,
                    selectedIndex = selectedIndex,
                    pagePosition = tabs.pagePosition,
                    onTabClick = { index -> tabs.items.getOrNull(index)?.let { tabs.onItemSelected(it.id) } },
                    indicatorBottomInset = indicatorInset,
                    downFocusRequester = tabs.downFocusRequester,
                )
            }
        }
        if (filterRail != null) {
            TopBarFilterRail(
                items = filterRail.items,
                key = { it.id },
                title = { it.title },
                isSelected = { it.isSelected },
                onClick = { it.onClick() },
                surface = if (floating) FloatingRailSurface else StripRailSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (floating) FloatingTabsMargin else 0.dp),
                leading = { item, loadEnabled ->
                    item.source?.let { source ->
                        ContentSourceIcon(
                            source = source,
                            loadEnabled = loadEnabled,
                            throttleNetworkLoad = loadEnabled,
                            modifier = Modifier.size(16.dp),
                            contentDescription = null,
                        )
                    }
                },
            )
        }
    }
}

/** Classic tabs run edge to edge; floating ones sit on a rounded bar with Clio's margins and shadow. */
@Composable
private fun StripTabsContainer(floating: Boolean, content: @Composable (indicatorInset: Dp) -> Unit) {
    if (!floating) {
        content(0.dp)
        return
    }
    Surface(
        shape = Capsule(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = FloatingElevation,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = FloatingTabsMargin, end = FloatingTabsMargin, top = FloatingTabsGap),
    ) {
        content(FloatingTabsIndicatorInset)
    }
}

// --- Material tab strip -------------------------------------------------------------------------------

/** TabLayout: 48 dp tall, scrollable tabs 72..264 dp wide with 12 dp side padding. */
private val TabHeight = 48.dp
private val TabMinWidth = 72.dp
private val TabMaxWidth = 264.dp
private val TabPadding = 12.dp

/** m3_tabs_rounded_line_indicator: 3 dp, top corners 3 dp, 2 dp in from each side of the content. */
private val IndicatorHeight = 3.dp
private val IndicatorSideInset = 2.dp

/** TabIndicatorInterpolator: the indicator is at least 24 dp wide. */
private val IndicatorMinWidth = 24.dp

/** A click slides the indicator and the strip over ?motionDurationLong2, 500 ms in Material 3 themes. */
private const val TabSelectMillis = 500

/** ?motionEasingEmphasizedInterpolator, m3_sys_motion_easing_emphasized_path_data. */
private val EmphasizedEasing = PathEasing(
    Path().apply {
        moveTo(0f, 0f)
        cubicTo(0.05f, 0f, 0.133333f, 0.06f, 0.166666f, 0.4f)
        cubicTo(0.208333f, 0.82f, 0.25f, 1f, 1f, 1f)
    },
)

/** ElasticTabIndicatorInterpolator's two curves. */
internal fun elasticAccelerate(fraction: Float): Float = (1.0 - cos(fraction * PI / 2.0)).toFloat()
internal fun elasticDecelerate(fraction: Float): Float = sin(fraction * PI / 2.0).toFloat()

/**
 * The elastic indicator between two content rects: moving right its left edge accelerates and its right
 * edge decelerates (and the other way round), so it stretches and then catches up.
 */
internal fun elasticIndicator(
    startLeft: Float,
    startRight: Float,
    endLeft: Float,
    endRight: Float,
    fraction: Float,
): Pair<Float, Float> {
    val movingRight = startLeft < endLeft
    val leftFraction = if (movingRight) elasticAccelerate(fraction) else elasticDecelerate(fraction)
    val rightFraction = if (movingRight) elasticDecelerate(fraction) else elasticAccelerate(fraction)
    return (startLeft + (endLeft - startLeft) * leftFraction) to (startRight + (endRight - startRight) * rightFraction)
}

/**
 * TabLayoutMediator's selected tab while a pager moves: `round(position + offset)`, so the colour
 * changes at the half of the swipe together with the indicator, not after the page has settled.
 */
internal fun selectedTabForPosition(position: Float): Int = position.roundToInt()

private class TabStripGeometry(count: Int) {
    val tabLeft = FloatArray(count)
    val tabWidth = FloatArray(count)
    val textWidth = FloatArray(count)
    var viewportWidth = 0f

    val count get() = tabWidth.size
    fun isReady(index: Int) = index in 0 until count && tabWidth[index] > 0f

    /** calculateTabViewContentBounds: the text, at least [minWidth] wide, centred in its tab. */
    fun contentLeft(index: Int, minWidth: Float): Float {
        val width = max(textWidth[index], minWidth)
        return tabLeft[index] + tabWidth[index] / 2f - width / 2f
    }

    fun contentRight(index: Int, minWidth: Float): Float {
        val width = max(textWidth[index], minWidth)
        return tabLeft[index] + tabWidth[index] / 2f + width / 2f
    }

    /** TabLayout.calculateScrollXForTab in scrollable mode: keeps the moving tab centred. */
    fun scrollXFor(position: Float): Float? {
        val index = floor(position).toInt().coerceIn(0, count - 1)
        if (!isReady(index) || viewportWidth <= 0f) return null
        val fraction = position - index
        val nextWidth = if (index + 1 < count) tabWidth[index + 1] else 0f
        val base = tabLeft[index] + tabWidth[index] / 2f - viewportWidth / 2f
        return base + (tabWidth[index] + nextWidth) * 0.5f * fraction
    }
}

/**
 * Material Components' scrollable TabLayout driven by a pager through TabLayoutMediator:
 *  - while the pager moves, the elastic indicator and the strip's scroll follow it frame by frame and
 *    the tab under `round(position)` is drawn selected;
 *  - a click selects the tab at once and slides indicator and strip there on their own (500 ms,
 *    emphasized), while the pager animates to the page.
 */
@Composable
internal fun MaterialTabStrip(
    titles: List<String>,
    selectedIndex: Int,
    pagePosition: (() -> Float)?,
    onTabClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    indicatorBottomInset: Dp = 0.dp,
    downFocusRequester: FocusRequester? = null,
    badges: List<Int> = emptyList(),
) {
    if (titles.isEmpty()) return
    val lastIndex = titles.lastIndex
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val geometry = remember(titles.size) { TabStripGeometry(titles.size) }
    var layoutVersion by remember { mutableIntStateOf(0) }
    val currentPagePosition by rememberUpdatedState(pagePosition)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    var clickTarget by remember { mutableStateOf<Int?>(null) }
    val clickProgress = remember { Animatable(1f) }
    val clickFrom = remember { FloatArray(2) }
    val densityValue = LocalDensity.current.density
    val primary = MaterialTheme.colorScheme.primary
    val unselected = MaterialTheme.colorScheme.onSurfaceVariant

    fun position(): Float =
        (currentPagePosition?.invoke() ?: currentSelectedIndex.toFloat()).coerceIn(0f, lastIndex.toFloat())

    val shownIndex by remember {
        derivedStateOf { clickTarget ?: selectedTabForPosition(position()) }
    }

    fun minIndicatorPx() = IndicatorMinWidth.value * densityValue

    fun restingRect(index: Int): Pair<Float, Float>? {
        if (!geometry.isReady(index)) return null
        val min = minIndicatorPx()
        return geometry.contentLeft(index, min) to geometry.contentRight(index, min)
    }

    fun indicatorRect(): Pair<Float, Float>? {
        val target = clickTarget
        if (target != null) {
            val end = restingRect(target) ?: return null
            return elasticIndicator(clickFrom[0], clickFrom[1], end.first, end.second, clickProgress.value)
        }
        val position = position()
        val start = floor(position).toInt().coerceIn(0, lastIndex)
        val fraction = position - start
        val from = restingRect(start) ?: return null
        val to = restingRect((start + 1).coerceAtMost(lastIndex)) ?: from
        if (fraction <= 0f) return from
        return elasticIndicator(from.first, from.second, to.first, to.second, fraction)
    }

    // The strip follows the pager (or the selection) the way TabLayout.setScrollPosition does.
    LaunchedEffect(geometry, scrollState) {
        snapshotFlow {
            layoutVersion
            if (clickTarget != null) null else geometry.scrollXFor(position())
        }.filterNotNull().collect { target ->
            val clamped = target.coerceIn(0f, scrollState.maxValue.toFloat())
            scrollState.dispatchRawDelta(clamped - scrollState.value)
        }
    }

    fun onClick(index: Int) {
        if (index != shownIndex || clickTarget != null) {
            val from = indicatorRect() ?: restingRect(index)
            if (from != null) {
                clickFrom[0] = from.first
                clickFrom[1] = from.second
            }
            val startScroll = scrollState.value.toFloat()
            val targetScroll = geometry.scrollXFor(index.toFloat())
                ?.coerceIn(0f, scrollState.maxValue.toFloat()) ?: startScroll
            val startPosition = position().roundToInt()
            clickTarget = index
            scope.launch {
                clickProgress.snapTo(0f)
                clickProgress.animateTo(1f, tween(TabSelectMillis, easing = EmphasizedEasing)) {
                    val wanted = startScroll + (targetScroll - startScroll) * value
                    scrollState.dispatchRawDelta(wanted - scrollState.value)
                }
                // Hand back to the pager once it rests: on the clicked page, or elsewhere if a swipe took over.
                withTimeoutOrNull(2_000L) {
                    snapshotFlow { currentPagePosition?.invoke() }.first { page ->
                        page == null || (abs(page - page.roundToInt()) < 0.001f &&
                            (page.roundToInt() == index || page.roundToInt() != startPosition))
                    }
                }
                if (clickTarget == index) clickTarget = null
            }
        }
        onTabClick(index)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TabHeight)
            .onSizeChanged {
                geometry.viewportWidth = it.width.toFloat()
                layoutVersion++
            },
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .height(TabHeight)
                .drawWithContent {
                    drawContent()
                    val rect = indicatorRect() ?: return@drawWithContent
                    val inset = IndicatorSideInset.toPx()
                    val height = IndicatorHeight.toPx()
                    val bottom = size.height - indicatorBottomInset.toPx()
                    val radius = CornerRadius(height, height)
                    val path = Path().apply {
                        addRoundRect(
                            RoundRect(
                                left = rect.first + inset,
                                top = bottom - height,
                                right = rect.second - inset,
                                bottom = bottom,
                                topLeftCornerRadius = radius,
                                topRightCornerRadius = radius,
                            ),
                        )
                    }
                    drawPath(path, color = primary)
                },
        ) {
            titles.forEachIndexed { index, title ->
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .widthIn(min = TabMinWidth, max = TabMaxWidth)
                        .height(TabHeight)
                        .onPlaced { coordinates ->
                            if (index < geometry.count) {
                                val left = coordinates.positionInParent().x
                                val width = coordinates.size.width.toFloat()
                                if (geometry.tabLeft[index] != left || geometry.tabWidth[index] != width) {
                                    geometry.tabLeft[index] = left
                                    geometry.tabWidth[index] = width
                                    layoutVersion++
                                }
                            }
                        }
                        .tvFocusable(shape = Capsule(), addFocusTarget = false)
                        .tvDownFocusLink(downFocusRequester)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = primary),
                        ) { onClick(index) }
                        .padding(horizontal = TabPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    // A badge sits outside the text's bounds, like TabLayout's BadgeDrawable, so the
                    // indicator still measures the text alone.
                    BadgedBox(
                        badge = {
                            val count = badges.getOrElse(index) { 0 }
                            if (count > 0) Badge { Text(count.toString()) }
                        },
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (index == shownIndex) primary else unselected,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { layout ->
                                if (index < geometry.count) {
                                    val width = layout.size.width.toFloat()
                                    if (geometry.textWidth[index] != width) {
                                        geometry.textWidth[index] = width
                                        layoutVersion++
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Whether this style draws the Favourites tabs on its own strip, so the tabs position setting has no
 * effect (the search strip, unless the iOS style falls back to the expanded search bar).
 */
internal fun TopBarStyle.drawsOwnFavoritesTabs(interfaceStyle: InterfaceStyle): Boolean =
    effectiveTopBarStyle(this, isIosStyle = interfaceStyle == InterfaceStyle.IOS, isTv = false).isSearchStrip()
