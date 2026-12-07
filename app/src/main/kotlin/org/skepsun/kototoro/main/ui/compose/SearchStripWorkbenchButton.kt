package org.skepsun.kototoro.main.ui.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.skepsun.kototoro.R
import org.skepsun.kototoro.core.ui.buttons.IconButton
import org.skepsun.kototoro.space.ui.SpaceSwitcherIcon
import org.skepsun.kototoro.space.ui.SpaceUiState
import org.skepsun.kototoro.space.ui.spaceDisplayLabel

/**
 * The space workbench button at the start of the search strip's actions. With the search strip it takes
 * the place of the edge handle: [onShownChange] reports while the button is on screen, so the handle can
 * step aside, and comes back when the field row has gone (another route, a selection bar, the tablet bar).
 */
@Composable
internal fun SearchStripWorkbenchButton(
    state: SpaceUiState,
    onOpen: () -> Unit,
    onShownChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestOnShownChange by rememberUpdatedState(onShownChange)
    DisposableEffect(Unit) {
        latestOnShownChange(true)
        onDispose { latestOnShownChange(false) }
    }
    val activeSpace = state.spaces.firstOrNull { it.id == state.activeSpaceId }
    val description = stringResource(
        R.string.space_switcher_content_description,
        spaceDisplayLabel(state.activeSpaceId, activeSpace),
    )
    IconButton(
        onClick = onOpen,
        modifier = modifier.semantics { contentDescription = description },
    ) {
        SpaceSwitcherIcon(activeSpaceId = state.activeSpaceId, activeSpace = activeSpace)
    }
}
