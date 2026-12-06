package org.skepsun.kototoro.main.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
    if (style == TopBarStyle.SEARCH_STRIP && (isIosStyle || isTv)) TopBarStyle.EXPANDED_SEARCH else style

@Composable
internal fun TopBarStyle.effectiveForChrome(): TopBarStyle = effectiveTopBarStyle(
    style = this,
    isIosStyle = LocalInterfaceStyle.current == InterfaceStyle.IOS,
    isTv = LocalUiPresentationConfig.current.isTv,
)

/** The continuous surface behind the whole header (status bar, field and strip). */
@Composable
internal fun Modifier.searchStripHeaderBackground(enabled: Boolean): Modifier =
    if (enabled) background(MaterialTheme.colorScheme.surface) else this

/** The strip draws its own continuous background, so its rails get no capsule of their own. */
private val StripRailSurface: RailSurface = {}

private val SearchFieldEndPadding = 4.dp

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
    actions: (@Composable RowScope.() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalInterfaceStyleTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(searchStripFieldRowHeight(tokens.mainTopBarHeight, fieldHeight, hasStrip))
            .padding(horizontal = CompactTopBarHorizontalPadding)
            .graphicsLayer { this.alpha = alpha() },
        // In the shorter row the field sits at its bottom, which keeps the same 10 dp to the status
        // bar as the centred field of the full-height row.
        contentAlignment = if (hasStrip) Alignment.BottomCenter else Alignment.Center,
    ) {
        Surface(
            shape = Capsule(),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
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
    alpha: () -> Float,
    modifier: Modifier = Modifier,
) {
    if (switcher == null && tabs == null && filterRail == null) return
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
                surface = StripRailSurface,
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
                surface = StripRailSurface,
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
                surface = StripRailSurface,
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
