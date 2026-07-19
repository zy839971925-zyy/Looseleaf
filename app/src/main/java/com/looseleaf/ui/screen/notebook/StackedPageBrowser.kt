package com.looseleaf.ui.screen.notebook

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looseleaf.R
import com.looseleaf.domain.model.Page
import com.looseleaf.ui.theme.ReducedMotionPreference
import com.looseleaf.util.AnimationConstants
import com.looseleaf.util.DateUtils
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class StackedCardTransform(
    val scale: Float,
    val alpha: Float,
    val translationFactor: Float,
    val rotationZ: Float,
    val zIndex: Float
)

internal data class StackedPageSelection(
    val pageId: Long,
    val index: Int
)

internal fun stackedCardTransform(distanceFromCenter: Float): StackedCardTransform {
    val clamped = distanceFromCenter.coerceIn(
        -AnimationConstants.CARD_STACK_MAX_DISTANCE,
        AnimationConstants.CARD_STACK_MAX_DISTANCE
    )
    val a = abs(clamped)
    return StackedCardTransform(
        scale = 1f - AnimationConstants.CARD_STACK_SCALE_FACTOR * a,
        alpha = 1f - AnimationConstants.CARD_STACK_ALPHA_STEP * a,
        translationFactor = -clamped,
        rotationZ = clamped.coerceIn(-1f, 1f) * AnimationConstants.CARD_STACK_ROTATION,
        zIndex = AnimationConstants.CARD_STACK_MAX_DISTANCE - a
    )
}

internal fun resolveStackedPageSelection(
    previousPageIds: List<Long>,
    newPageIds: List<Long>,
    selectedPageId: Long?,
    previousIndex: Int
): StackedPageSelection? {
    if (newPageIds.isEmpty()) return null
    selectedPageId?.let { id ->
        val kept = newPageIds.indexOf(id)
        if (kept >= 0) return StackedPageSelection(id, kept)
    }
    val fallback = previousIndex
        .takeIf { it >= 0 }
        ?.coerceAtMost(newPageIds.lastIndex)
        ?: previousPageIds.indexOf(selectedPageId)
            .takeIf { it >= 0 }
            ?.coerceAtMost(newPageIds.lastIndex)
        ?: 0
    return StackedPageSelection(newPageIds[fallback], fallback)
}

private data class ContinuousPosition(
    val index: Int,
    val position: Float
)

private fun LazyListItemInfo.centerDistance(state: LazyListState): Float {
    val vpCenter = (state.layoutInfo.viewportStartOffset + state.layoutInfo.viewportEndOffset) / 2f
    val itemCenter = offset + size / 2f
    val stride = size.toFloat().coerceAtLeast(1f)
    return (itemCenter - vpCenter) / stride
}

private fun nearestPosition(state: LazyListState): ContinuousPosition? {
    val nearest = state.layoutInfo.visibleItemsInfo.minByOrNull { abs(it.centerDistance(state)) }
        ?: return null
    val d = nearest.centerDistance(state)
    return ContinuousPosition(index = nearest.index, position = nearest.index + d)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun StackedPageBrowser(
    pages: List<Page>,
    pagePreviews: Map<Long, String>,
    onOpenPage: (Long) -> Unit,
    onRequestRename: (Page) -> Unit,
    onRequestDelete: (Page) -> Unit,
    onMovePageUp: (Long) -> Unit,
    onMovePageDown: (Long) -> Unit,
    onMoveToNotebook: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val reducedMotion by ReducedMotionPreference.reducedMotion.collectAsStateWithLifecycle()
    var overflowPageId by remember { mutableStateOf<Long?>(null) }
    var selectedId by remember(pages.firstOrNull()?.id) {
        mutableLongStateOf(pages.firstOrNull()?.id ?: -1L)
    }
    var selectedIndex by remember { mutableIntStateOf(0) }
    var continuous by remember { mutableFloatStateOf(0f) }
    var sliderVal by remember { mutableFloatStateOf(0f) }
    var sliderDrag by remember { mutableStateOf(false) }
    var prevIds by remember { mutableStateOf(pages.map(Page::id)) }

    val pageIds = pages.map(Page::id)
    LaunchedEffect(pageIds) {
        val r = resolveStackedPageSelection(
            previousPageIds = prevIds,
            newPageIds = pageIds,
            selectedPageId = selectedId.takeIf { it >= 0L },
            previousIndex = selectedIndex
        )
        prevIds = pageIds
        if (r != null) {
            selectedId = r.pageId
            selectedIndex = r.index
            if (!listState.isScrollInProgress && listState.firstVisibleItemIndex != r.index) {
                listState.scrollToItem(r.index)
            }
        }
    }

    LaunchedEffect(listState, pageIds) {
        snapshotFlow { nearestPosition(listState) }
            .distinctUntilChanged()
            .collect { cp ->
                if (cp != null && pages.isNotEmpty()) {
                    continuous = cp.position.coerceIn(0f, pages.lastIndex.toFloat())
                    selectedIndex = cp.index.coerceIn(0, pages.lastIndex)
                    selectedId = pages[selectedIndex].id
                    if (!sliderDrag) sliderVal = continuous
                }
            }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val vw = maxWidth
        val cardW = vw * AnimationConstants.CARD_STACK_WIDTH_FRACTION
        val pad = (vw - cardW) / 2f
        val txPx = with(density) { AnimationConstants.CARD_STACK_OFFSET_DP.dp.toPx() }

        Column(modifier = Modifier.fillMaxSize()) {
            LazyRow(
                state = listState,
                flingBehavior = rememberSnapFlingBehavior(listState, SnapPosition.Center),
                contentPadding = PaddingValues(horizontal = pad),
                horizontalArrangement = Arrangement.spacedBy(
                    AnimationConstants.CARD_STACK_ITEM_SPACING_DP.dp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                itemsIndexed(
                    items = pages,
                    key = { _, p -> p.id },
                    contentType = { _, _ -> "page-card" }
                ) { index, page ->
                    val info = listState.layoutInfo.visibleItemsInfo
                        .firstOrNull { it.key == page.id }
                    val d = info?.centerDistance(listState) ?: (index - selectedIndex).toFloat()
                    val t = stackedCardTransform(d)

                    PageCard(
                        page = page,
                        preview = pagePreviews[page.id].orEmpty(),
                        expanded = overflowPageId == page.id,
                        onExpanded = { expanded ->
                            overflowPageId = if (expanded) page.id else null
                        },
                        onOpen = onOpenPage,
                        onRename = onRequestRename,
                        onDelete = onRequestDelete,
                        onUp = onMovePageUp,
                        onDown = onMovePageDown,
                        onMove = onMoveToNotebook,
                        modifier = Modifier
                            .width(cardW)
                            .zIndex(t.zIndex)
                            .graphicsLayer {
                                scaleX = t.scale
                                scaleY = t.scale
                                alpha = t.alpha
                                translationX = t.translationFactor * txPx
                                rotationZ = if (reducedMotion) 0f else t.rotationZ
                            }
                    )
                }
            }

            if (pages.size > 1) {
                Slider(
                    value = if (sliderDrag) sliderVal else continuous,
                    onValueChange = { v ->
                        sliderDrag = true
                        sliderVal = v
                    },
                    onValueChangeFinished = {
                        val target = sliderVal.roundToInt().coerceIn(0, pages.lastIndex)
                        sliderDrag = false
                        scope.launch { listState.animateScrollToItem(target) }
                    },
                    valueRange = 0f..pages.lastIndex.toFloat(),
                    steps = 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }

            Text(
                text = "${selectedIndex + 1} / ${pages.size}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageCard(
    page: Page,
    preview: String,
    expanded: Boolean,
    onExpanded: (Boolean) -> Unit,
    onOpen: (Long) -> Unit,
    onRename: (Page) -> Unit,
    onDelete: (Page) -> Unit,
    onUp: (Long) -> Unit,
    onDown: (Long) -> Unit,
    onMove: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val title = page.title.ifBlank { stringResource(R.string.page_untitled) }
    val updated = DateUtils.formatDateTime(page.updatedAt)
    val meta = stringResource(R.string.page_words, page.wordCount) + " · " + updated
    val body = preview.ifBlank { stringResource(R.string.page_double_tap_edit) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { onOpen(page.id) },
                    onLongClick = { onExpanded(true) }
                ),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box {
                        IconButton(
                            onClick = { onExpanded(!expanded) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = stringResource(R.string.notebook_page_options),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { onExpanded(false) }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notebook_rename_page)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Edit, contentDescription = null)
                                },
                                onClick = {
                                    onExpanded(false)
                                    onRename(page)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(stringResource(R.string.notebook_move_to_notebook))
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.DriveFileMove, contentDescription = null)
                                },
                                onClick = {
                                    onExpanded(false)
                                    onMove(page.id)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.common_delete)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Delete, contentDescription = null)
                                },
                                onClick = {
                                    onExpanded(false)
                                    onDelete(page)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(stringResource(R.string.notebook_move_page_up))
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = null)
                                },
                                onClick = {
                                    onExpanded(false)
                                    onUp(page.id)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(stringResource(R.string.notebook_move_page_down))
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = null)
                                },
                                onClick = {
                                    onExpanded(false)
                                    onDown(page.id)
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    maxLines = 10,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
