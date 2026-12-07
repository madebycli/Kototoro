package org.skepsun.kototoro.main.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import org.skepsun.kototoro.R
import org.skepsun.kototoro.core.prefs.InterfaceStyle
import org.skepsun.kototoro.core.prefs.TopBarStyle
import org.skepsun.kototoro.core.ui.adaptive.LocalUiPresentationConfig
import org.skepsun.kototoro.core.ui.adaptive.tvDownFocusLink
import org.skepsun.kototoro.core.ui.adaptive.tvFocusable
import org.skepsun.kototoro.core.ui.compose.CompactTopBarHorizontalPadding
import org.skepsun.kototoro.core.ui.compose.ContentSourceIcon
import org.skepsun.kototoro.core.ui.theme.LocalInterfaceStyle
import org.skepsun.kototoro.core.ui.theme.LocalInterfaceStyleTokens
import org.skepsun.kototoro.core.ui.topbar.RailSurface
import org.skepsun.kototoro.core.ui.topbar.TopBarFilterRail
import org.skepsun.kototoro.core.ui.topbar.TopBarSearchPillContent
import org.skepsun.kototoro.core.ui.topbar.TopBarTabItem
import org.skepsun.kototoro.core.ui.topbar.TopBarTabsRail

/*
 * TopBarStyle.SEARCH_STRIP: one wide search field that holds the page's buttons, with the tabs,
 * page switcher and quick filters on a full-width strip right under it. Header and strip share one
 * continuous surface, so the field is the only rounded shape in the chrome. The whole header still
 * moves as one block with ChromeOffsetScrollConnection: it hides together and comes back together.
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
 * The surface behind the header below the status bar (field and strip). The status bar area is
 * [SearchStripStatusBand]'s, so the two never stack their (possibly translucent) colours.
 */
@Composable
internal fun Modifier.searchStripHeaderBackground(enabled: Boolean): Modifier =
    if (enabled) background(MaterialTheme.colorScheme.surface) else this

/**
 * True when the top chrome ends in a hard edge: the classic search strip draws a solid header and a
 * fixed status bar band, so the soft top immersive edge (blur and gradient) would only blur the
 * content right under that edge. The floating variant keeps the soft edge like the other styles.
 */
internal fun TopBarStyle.hasSolidTopEdge(): Boolean = this == TopBarStyle.SEARCH_STRIP

/**
 * A fixed band over the status bar and the camera cutout in the header's colour. It does not move
 * with the bar: the header and the content slide up under it, so nothing scrolls into the notch and
 * the band's bottom is a hard edge.
 */
@Composable
internal fun SearchStripStatusBand(alpha: () -> Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            .graphicsLayer { this.alpha = alpha() }
            .background(MaterialTheme.colorScheme.surface),
    )
}

/** The classic strip draws its own continuous background, so its rails get no capsule of their own. */
private val StripRailSurface: RailSurface = {}

/** Floating, each rail is a capsule of its own, like the field above it. */
private val FloatingRailSurface: RailSurface = { capsuleModifier ->
    Surface(
        shape = Capsule(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = FloatingShadowElevation,
        modifier = capsuleModifier,
    ) {}
}

private val SearchFieldEndPadding = 4.dp
private val FloatingShadowElevation = 3.dp

/**
 * Height of the field row. On its own it is the regular bar height with the field centred. With a
 * strip under it the row ends at the field: the strip's own touch area already holds the tabs 14 dp
 * under the field, where the tab capsule of the other styles starts, so the bar's bottom margin
 * would only double that gap.
 */
internal fun searchStripFieldRowHeight(barHeight: Dp, fieldHeight: Dp, hasStrip: Boolean): Dp =
    if (hasStrip) (barHeight + fieldHeight) / 2 else barHeight

/**
 * The search field row: a full-width tonal capsule with the search icon and query (or the
 * placeholder) on the start side and [actions] (filters, ⋮) inside the field on the end side.
 */
@Composable
internal fun SearchStripFieldRow(
    query: String,
    onSearchClick: () -> Unit,
    fieldHeight: Dp,
    iconSize: Dp,
    alpha: () -> Float,
    downFocus: FocusRequester?,
    hasStrip: Boolean,
    floating: Boolean,
    actions: (@Composable RowScope.() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalInterfaceStyleTokens.current
    // Floating, the rails below are capsules of their own and keep the bar's margin between them.
    val isTight = hasStrip && !floating
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(searchStripFieldRowHeight(tokens.mainTopBarHeight, fieldHeight, isTight))
            .padding(horizontal = CompactTopBarHorizontalPadding)
            .graphicsLayer { this.alpha = alpha() },
        // In the shorter row the field sits at its bottom, which keeps the same 10 dp to the status
        // bar as the centred field of the full-height row.
        contentAlignment = if (isTight) Alignment.BottomCenter else Alignment.Center,
    ) {
        Surface(
            shape = Capsule(),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            shadowElevation = if (floating) FloatingShadowElevation else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(fieldHeight),
        ) {
            Row(
                modifier = Modifier.padding(end = if (actions != null) SearchFieldEndPadding else 0.dp),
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
 * The full-width strip under the field: the page switcher, category tabs and quick filters, each on
 * its own row, all on the header's continuous surface. Draws nothing when the page has none of them.
 */
@Composable
internal fun SearchStripRails(
    switcher: TopBarSegmentedSwitcherState?,
    tabs: CompactTabsTopBarOverrideState?,
    filterRail: CompactFilterRailOverrideState?,
    floating: Boolean,
    alpha: () -> Float,
    modifier: Modifier = Modifier,
) {
    if (switcher == null && tabs == null && filterRail == null) return
    val railSurface = if (floating) FloatingRailSurface else StripRailSurface
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { this.alpha = alpha() },
    ) {
        if (switcher != null) {
            val items = remember(switcher.items) {
                switcher.items.mapIndexed { index, item -> TopBarTabItem(id = index.toLong(), title = item.title) }
            }
            val selectedIndex = switcher.items.indexOfFirst { it.id == switcher.selectedItemId }
            TopBarTabsRail(
                items = items,
                selectedItemId = selectedIndex.toLong(),
                onItemSelected = { index -> switcher.items.getOrNull(index.toInt())?.let { switcher.onItemSelected(it.id) } },
                surface = railSurface,
                modifier = Modifier.fillMaxWidth(),
                horizontalPadding = CompactTopBarHorizontalPadding,
                pagePosition = switcher.selectionPosition,
            )
        }
        if (tabs != null) {
            TopBarTabsRail(
                items = tabs.items,
                selectedItemId = tabs.selectedItemId,
                onItemSelected = tabs.onItemSelected,
                surface = railSurface,
                modifier = Modifier.fillMaxWidth(),
                horizontalPadding = CompactTopBarHorizontalPadding,
                pagePosition = tabs.pagePosition,
                downFocusRequester = tabs.downFocusRequester,
            )
        }
        if (filterRail != null) {
            TopBarFilterRail(
                items = filterRail.items,
                key = { it.id },
                title = { it.title },
                isSelected = { it.isSelected },
                onClick = { it.onClick() },
                surface = railSurface,
                modifier = Modifier.fillMaxWidth(),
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
