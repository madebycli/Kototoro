package org.skepsun.kototoro.settings.sources.unified

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.skepsun.kototoro.R
import org.skepsun.kototoro.core.model.titleResId
import org.skepsun.kototoro.core.prefs.AppSettings
import org.skepsun.kototoro.core.prefs.observeAsState
import org.skepsun.kototoro.core.ui.chips.CompactChoicePill
import org.skepsun.kototoro.core.prefs.rememberAppSettings
import org.skepsun.kototoro.core.ui.compose.rememberSafePainter
import org.skepsun.kototoro.main.ui.compose.MaterialTabStrip
import org.skepsun.kototoro.main.ui.compose.effectiveForChrome
import org.skepsun.kototoro.main.ui.compose.isSearchStrip
import org.skepsun.kototoro.parsers.model.ContentType
import org.skepsun.kototoro.settings.compose.SettingsContentHorizontalPadding

/**
 * Whether the extension management screen uses the search strip's look: Material tabs under the toolbar
 * instead of the segmented capsule in the title, and one dropdown per filter group instead of chip rows.
 * Only in the search-strip top bar styles; every other style keeps Kototoro's own header.
 */
@Composable
internal fun unifiedSourcesUseStripHeader(): Boolean =
    rememberAppSettings().observeAsState(AppSettings.KEY_TOP_BAR_STYLE) { topBarStyle }
        .value.effectiveForChrome().isSearchStrip()

/** Tabs and filter dropdowns of the extension management screen in the search-strip style. */
@Composable
internal fun UnifiedSourcesStripHeader(
    pagerState: PagerState,
    state: UnifiedSourcesUiState.Ready?,
    onTabReselect: suspend (Int) -> Unit,
    onContentTypeClick: (ContentType?) -> Unit,
    onKindClick: (UnifiedSourceKind?) -> Unit,
    onRepositoryFilterClick: (String?) -> Unit,
    onPackageStatusClick: (UnifiedPackageStatusFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val selectedTab = pagerState.currentPage.coerceIn(0, UNIFIED_SOURCES_TAB_COUNT - 1)
    val titles = listOf(
        stringResource(R.string.sources_tab_title, state?.sources?.size ?: 0),
        stringResource(R.string.repositories_tab_title, state?.repositories?.size ?: 0),
        stringResource(R.string.packages_tab_title, state?.packages?.size ?: 0),
    )
    Column(modifier = modifier.fillMaxWidth()) {
        MaterialTabStrip(
            titles = titles,
            selectedIndex = selectedTab,
            pagePosition = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
            onTabClick = { index ->
                if (index == pagerState.currentPage) {
                    scope.launch { onTabReselect(index) }
                } else {
                    scope.launch { pagerState.animateScrollToPage(index) }
                }
            },
            badges = listOf(0, 0, state?.packageUpdateCount ?: 0),
        )
        if (state != null) {
            UnifiedSourcesFilterMenus(
                tab = selectedTab,
                state = state,
                onContentTypeClick = onContentTypeClick,
                onKindClick = onKindClick,
                onRepositoryFilterClick = onRepositoryFilterClick,
                onPackageStatusClick = onPackageStatusClick,
            )
        }
    }
}

@Composable
private fun UnifiedSourcesFilterMenus(
    tab: Int,
    state: UnifiedSourcesUiState.Ready,
    onContentTypeClick: (ContentType?) -> Unit,
    onKindClick: (UnifiedSourceKind?) -> Unit,
    onRepositoryFilterClick: (String?) -> Unit,
    onPackageStatusClick: (UnifiedPackageStatusFilter) -> Unit,
) {
    val packagesById = remember(state.allPackages) { state.allPackages.associateBy { it.id } }
    val repositories = remember(tab, state.allRepositories, state.allPackages, state.allSources, state.filters.repositoryId) {
        val referenced = when (tab) {
            UNIFIED_SOURCES_TAB_SOURCES -> state.allSources.mapNotNullTo(HashSet()) { it.effectiveRepositoryId(packagesById) }
            UNIFIED_SOURCES_TAB_PACKAGES -> state.allPackages.mapNotNullTo(HashSet()) { it.repositoryId }
            else -> emptySet()
        }
        state.allRepositories
            .filter { it.id in referenced || it.id == state.filters.repositoryId }
            .sortedWith(compareBy({ it.name.lowercase() }, { it.id }))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = SettingsContentHorizontalPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (tab != UNIFIED_SOURCES_TAB_REPOSITORIES && repositories.isNotEmpty()) {
            RepositoryMenu(repositories, state.filters.repositoryId, onRepositoryFilterClick)
        }
        if (tab == UNIFIED_SOURCES_TAB_SOURCES) {
            FilterMenu(
                label = stringResource(R.string.content_types),
                allLabel = stringResource(R.string.all_content),
                icon = rememberSafePainter(R.drawable.ic_filter_content_type),
                options = state.availableContentTypes.map { type ->
                    FilterMenuOption(
                        label = stringResource(type.titleResId),
                        icon = rememberSafePainter(type.contentIconRes()),
                        selected = type in state.filters.contentTypes,
                        onClick = { onContentTypeClick(type) },
                    )
                },
                multiple = true,
                onAllClick = { onContentTypeClick(null) },
            )
        }
        if (tab == UNIFIED_SOURCES_TAB_PACKAGES) {
            PackageStatusMenu(state, onPackageStatusClick)
        }
        FilterMenu(
            label = stringResource(R.string.source_type),
            allLabel = stringResource(R.string.all_sources),
            icon = rememberSafePainter(R.drawable.ic_extension),
            options = state.availableKinds.map { kind ->
                FilterMenuOption(
                    label = kind.displayLabel(),
                    icon = rememberSafePainter(kind.packageIconRes()),
                    selected = kind in state.filters.kinds,
                    onClick = { onKindClick(kind) },
                )
            },
            multiple = true,
            onAllClick = { onKindClick(null) },
        )
    }
}

@Composable
private fun RepositoryMenu(
    repositories: List<UnifiedSourceRepositoryItem>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
) {
    val icon = rememberSafePainter(R.drawable.ic_storage)
    FilterMenu(
        label = stringResource(R.string.repositories),
        allLabel = stringResource(R.string.all),
        icon = icon,
        options = repositories.map { repository ->
            FilterMenuOption(
                label = repository.name,
                icon = icon,
                selected = repository.id == selectedId,
                onClick = { onSelect(repository.id) },
            )
        },
        multiple = false,
        onAllClick = { onSelect(null) },
    )
}

@Composable
private fun PackageStatusMenu(
    state: UnifiedSourcesUiState.Ready,
    onSelect: (UnifiedPackageStatusFilter) -> Unit,
) {
    val current = state.filters.packageStatusFilter
    val updates = state.packageUpdateCount
    val updatesLabel = stringResource(R.string.package_filter_updates)
    FilterMenu(
        label = stringResource(R.string.status),
        allLabel = stringResource(R.string.all),
        icon = rememberSafePainter(R.drawable.ic_extension),
        options = listOf(
            FilterMenuOption(
                label = if (updates > 0) "$updatesLabel ($updates)" else updatesLabel,
                icon = rememberVectorPainter(Icons.Filled.AutoAwesome),
                selected = current == UnifiedPackageStatusFilter.UPDATE_AVAILABLE,
                onClick = { onSelect(UnifiedPackageStatusFilter.UPDATE_AVAILABLE) },
            ),
            FilterMenuOption(
                label = stringResource(R.string.package_filter_installed),
                icon = rememberSafePainter(R.drawable.ic_check),
                selected = current == UnifiedPackageStatusFilter.INSTALLED,
                onClick = { onSelect(UnifiedPackageStatusFilter.INSTALLED) },
            ),
            FilterMenuOption(
                label = stringResource(R.string.package_filter_available),
                icon = rememberSafePainter(R.drawable.ic_cloud_download),
                selected = current == UnifiedPackageStatusFilter.NOT_INSTALLED,
                onClick = { onSelect(UnifiedPackageStatusFilter.NOT_INSTALLED) },
            ),
        ),
        multiple = false,
        onAllClick = { onSelect(UnifiedPackageStatusFilter.ALL) },
    )
}

private class FilterMenuOption(
    val label: String,
    val icon: Painter,
    val selected: Boolean,
    val onClick: () -> Unit,
)

/** The pill's text: the group's name while nothing is picked, else the first pick and how many follow. */
internal fun filterMenuLabel(groupLabel: String, picked: List<String>): String = when (picked.size) {
    0 -> groupLabel
    1 -> picked.first()
    else -> "${picked.first()} +${picked.size - 1}"
}

/**
 * One filter group as a pill that opens a menu. With [multiple] every option toggles and the menu stays
 * open; otherwise picking an option closes it. The first entry clears the group.
 */
@Composable
private fun FilterMenu(
    label: String,
    allLabel: String,
    icon: Painter,
    options: List<FilterMenuOption>,
    multiple: Boolean,
    onAllClick: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val picked = options.filter { it.selected }
    Box {
        CompactChoicePill(
            selected = picked.isNotEmpty(),
            onClick = { expanded = true },
            label = filterMenuLabel(label, picked.map { it.label }),
            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp)) },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            FilterMenuRow(
                text = allLabel,
                icon = icon,
                selected = picked.isEmpty(),
                multiple = multiple,
                onClick = {
                    onAllClick()
                    if (!multiple) expanded = false
                },
            )
            if (options.isNotEmpty()) HorizontalDivider()
            options.forEach { option ->
                FilterMenuRow(
                    text = option.label,
                    icon = option.icon,
                    selected = option.selected,
                    multiple = multiple,
                    onClick = {
                        option.onClick()
                        if (!multiple) expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun FilterMenuRow(
    text: String,
    icon: Painter,
    selected: Boolean,
    multiple: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        onClick = onClick,
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
        trailingIcon = {
            if (multiple) {
                Checkbox(checked = selected, onCheckedChange = null)
            } else {
                RadioButton(selected = selected, onClick = null)
            }
        },
    )
}
