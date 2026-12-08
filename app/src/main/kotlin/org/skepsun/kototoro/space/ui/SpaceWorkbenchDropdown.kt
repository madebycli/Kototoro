package org.skepsun.kototoro.space.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import coil3.compose.AsyncImage
import org.skepsun.kototoro.R
import org.skepsun.kototoro.core.ui.glass.GlassComponentRole
import org.skepsun.kototoro.core.ui.glass.GlassDefaults
import org.skepsun.kototoro.core.ui.glass.GlassSurface
import org.skepsun.kototoro.main.ui.compose.SearchBarHeight
import org.skepsun.kototoro.main.ui.compose.SearchBarMarginVertical
import org.skepsun.kototoro.space.domain.SpaceContext
import org.skepsun.kototoro.space.domain.SpaceId

/** Space between the panel and the screen's sides. */
internal val WorkbenchDropdownSideMargin = 16.dp

/** The panel opens just under the search field, so the field and its workbench button stay in view. */
internal val WorkbenchDropdownTopMargin = SearchBarMarginVertical + SearchBarHeight + 8.dp
internal val WorkbenchDropdownBottomMargin = 24.dp

/** The panel grows with the spaces up to this many cards; past that the list scrolls. */
internal const val WorkbenchDropdownGrowCards = 5

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

/**
 * The space workbench as a wide panel that drops from the top, opened by the search strip's workbench button.
 * It takes the place of the side drawer while that button is shown; the cards are the drawer's own.
 */
@Composable
internal fun BoxScope.SpaceWorkbenchDropdown(
    state: SpaceUiState,
    onAction: (SpaceAction) -> Unit,
    resumeItems: Map<SpaceId, SpaceResumeItem>,
    onResume: (SpaceId) -> Unit,
) {
    if (!state.switcherEnabled) return
    val dismiss = { onAction(SpaceAction.DismissSwitcher) }
    Box(modifier = Modifier.matchParentSize().zIndex(20f)) {
        AnimatedVisibility(
            visible = state.switcherVisible,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = dismiss,
                    ),
            )
        }
        AnimatedVisibility(
            visible = state.switcherVisible,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(
                    start = WorkbenchDropdownSideMargin,
                    end = WorkbenchDropdownSideMargin,
                    top = WorkbenchDropdownTopMargin,
                    bottom = WorkbenchDropdownBottomMargin,
                ),
            enter = fadeIn(tween(120)) + scaleIn(
                animationSpec = tween(300, easing = EmphasizedDecelerate),
                initialScale = 0.9f,
                transformOrigin = TransformOrigin(0.5f, 0f),
            ),
            exit = fadeOut(tween(150)) + scaleOut(
                animationSpec = tween(150, easing = EmphasizedAccelerate),
                targetScale = 0.95f,
                transformOrigin = TransformOrigin(0.5f, 0f),
            ),
        ) {
            WorkbenchDropdownPanel(
                state = state,
                onAction = onAction,
                resumeItems = resumeItems,
                onResume = onResume,
            )
        }
    }
    BackHandler(enabled = state.switcherVisible, onBack = dismiss)
}

@Composable
private fun WorkbenchDropdownPanel(
    state: SpaceUiState,
    onAction: (SpaceAction) -> Unit,
    resumeItems: Map<SpaceId, SpaceResumeItem>,
    onResume: (SpaceId) -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        style = GlassDefaults.topBarChromeStyle().copy(containerAlpha = 0.96f, borderAlpha = 0.22f),
        shape = shape,
        pressFeedbackEnabled = false,
        componentRole = GlassComponentRole.PillControl,
    ) {
        val listState = rememberLazyListState()
        val decay = rememberSplineBasedDecay<Float>()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.56f), shape)
                .workbenchListDrag(listState, decay)
                .padding(top = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.space_workbench_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Text(
                text = stringResource(R.string.space_workbench_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 12.dp),
            )
            var listCapPx by remember { mutableStateOf<Int?>(null) }
            LaunchedEffect(listState) {
                // Measured only at the list's top, so the cap does not follow the reader's own scrolling.
                snapshotFlow { listState.layoutInfo }.collect { info ->
                    if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                        listCapPx = workbenchListCapPx(info, state.spaces.size, WorkbenchDropdownGrowCards)
                    }
                }
            }
            val listCap = listCapPx?.let { with(LocalDensity.current) { it.toDp() } }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (listCap != null) Modifier.heightIn(max = listCap) else Modifier)
                    .selectableGroup(),
                // Scrolled by workbenchListDrag instead, see there.
                userScrollEnabled = false,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
            ) {
                state.spaces.forEach { context ->
                    item(key = context.id.value) {
                        WorkbenchDropdownCard(
                            context = context,
                            selected = context.id == state.activeSpaceId,
                            enabled = !state.switchInProgress,
                            resumeItem = resumeItems[context.id],
                            onResume = { onResume(context.id) },
                            onClick = { onAction(SpaceAction.SelectSpace(context.id)) },
                        )
                    }
                }
                if (state.switchInProgress) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Drags on the whole panel scroll its list, and only its list. A lazy list's own scrolling hands every
 * delta to the nested-scroll parents first, and the pop-up sits inside the app's content, so swiping the
 * pop-up moved the top bar and the dock behind it. A plain drag reaches no nested-scroll parent.
 */
@Composable
private fun Modifier.workbenchListDrag(
    listState: LazyListState,
    decay: androidx.compose.animation.core.DecayAnimationSpec<Float>,
): Modifier = draggable(
    state = rememberDraggableState { delta -> listState.dispatchRawDelta(-delta) },
    orientation = Orientation.Vertical,
    onDragStopped = { velocity ->
        var last = 0f
        AnimationState(initialValue = 0f, initialVelocity = -velocity).animateDecay(decay) {
            val step = value - last
            last = value
            if (abs(listState.dispatchRawDelta(step) - step) > 0.5f) cancelAnimation()
        }
    },
)

@Composable
private fun WorkbenchDropdownCard(
    context: SpaceContext,
    selected: Boolean,
    enabled: Boolean,
    resumeItem: SpaceResumeItem?,
    onResume: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val coverRequest = rememberSidekickCoverRequest(resumeItem)
    Surface(
        modifier = Modifier.padding(vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh.copy(alpha = 0.62f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.52f),
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (coverRequest != null) {
                AsyncImage(
                    model = coverRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                0f to colors.surface.copy(alpha = 0.94f),
                                0.62f to colors.surface.copy(alpha = 0.72f),
                                1f to colors.surface.copy(alpha = 0.46f),
                            ),
                        ),
                )
            }
            if (selected) {
                Box(modifier = Modifier.matchParentSize().background(colors.primary.copy(alpha = 0.16f)))
            }
            SpaceSidekickCardContent(
                context = context,
                selected = selected,
                enabled = enabled,
                resumeItem = resumeItem,
                onResume = onResume,
                onClick = onClick,
            )
        }
    }
}

/**
 * The list's height once it holds more than [growCards] cards: up to the middle of the next card, so the
 * cut card shows there is more to scroll. Null while everything fits or the next card is not measured yet.
 */
internal fun workbenchListCapPx(info: LazyListLayoutInfo, cardCount: Int, growCards: Int): Int? {
    if (cardCount <= growCards) return null
    val next = info.visibleItemsInfo.firstOrNull { it.index == growCards } ?: return null
    return next.offset + next.size / 2
}
