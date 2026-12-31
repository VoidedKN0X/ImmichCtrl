package com.vknxworks.immichctrl.ui.photos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Check
import com.vknxworks.immichctrl.ui.theme.CtrlColors
import com.vknxworks.immichctrl.ui.theme.CtrlShapes
import com.vknxworks.immichctrl.ui.theme.CtrlType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.MotionPhotosOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.vknxworks.immichctrl.data.api.Asset
import com.vknxworks.immichctrl.data.settings.GroupBy
import com.vknxworks.immichctrl.data.timeline.AssetSource
import com.vknxworks.immichctrl.data.timeline.TimelineSource
import com.vknxworks.immichctrl.data.timeline.PagedSource
import com.vknxworks.immichctrl.data.timeline.SourceState
import com.vknxworks.immichctrl.ui.components.AssetThumb
import com.vknxworks.immichctrl.ui.components.Badge
import com.vknxworks.immichctrl.ui.components.ErrorView
import com.vknxworks.immichctrl.ui.components.LoadingView
import com.vknxworks.immichctrl.ui.components.LocalBottomClearance
import com.vknxworks.immichctrl.ui.components.MessageView
import com.vknxworks.immichctrl.ui.components.dayLabel
import com.vknxworks.immichctrl.ui.components.formatClock
import com.vknxworks.immichctrl.ui.theme.Gutter
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import com.vknxworks.immichctrl.R

// ---------------------------------------------------------------------------------------------
// Selection
// ---------------------------------------------------------------------------------------------

/** Selected assets, by id. Survives scrolling; cleared by the screen. */
class Selection {
    val items = mutableStateMapOf<String, Asset>()
    val active: Boolean get() = items.isNotEmpty()
    val size: Int get() = items.size
    val ids: Set<String> get() = items.keys.toSet()
    val assets: List<Asset> get() = items.values.toList()

    operator fun contains(id: String) = items.containsKey(id)
    fun toggle(a: Asset) {
        if (items.containsKey(a.id)) items.remove(a.id) else items[a.id] = a
    }
    fun set(a: Asset, selected: Boolean) {
        if (selected) items[a.id] = a else items.remove(a.id)
    }
    fun clear() = items.clear()
}

// ---------------------------------------------------------------------------------------------
// Layout
// ---------------------------------------------------------------------------------------------

// The rows themselves, and how they are worked out from the buckets, are in GridModel.kt.

// ---------------------------------------------------------------------------------------------
// The grid
// ---------------------------------------------------------------------------------------------

/**
 * Photo grid for any [AssetSource]. Tap opens, long-press starts selecting (keep dragging to select
 * a run), pinch changes the number of columns, the right edge has a fast scroller.
 */
@Composable
fun AssetGrid(
    source: AssetSource,
    selection: Selection,
    columns: Int,
    onColumnsChange: (Int) -> Unit,
    onOpen: (index: Int, asset: Asset) -> Unit,
    modifier: Modifier = Modifier,
    groupBy: GroupBy = GroupBy.DAY,
    state: LazyListState = rememberListWithRowsAhead(),
    topPadding: androidx.compose.ui.unit.Dp = 0.dp,
    /** Keeps the fast scroller's touch strip clear of buttons in a title row above the grid. */
    scrollerTopInset: androidx.compose.ui.unit.Dp = 0.dp,
    selectable: Boolean = true,
    /** Cloud icons for photos only on this phone, or backed up from it. */
    indicator: Boolean = false,
    empty: @Composable () -> Unit = { MessageView(Icons.Outlined.PhotoLibrary, stringResource(R.string.nothing_here_yet)) },
    header: (LazyListScope.() -> Unit)? = null,
) {
    val cols = columns.coerceIn(2, 7)
    // Only the months that changed are worked out again (see GridBuilder); the list is the same as a full rebuild.
    val gridBuilder = remember(source) { GridBuilder() }
    val gridItems = remember(gridBuilder, source.buckets, cols, groupBy) { gridBuilder.build(source.buckets, cols, groupBy) }
    val byKey = remember(gridItems) { gridItems.associateBy { it.key } }
    val headerCount = if (header != null) 1 else 0
    val clearance = LocalBottomClearance.current
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottom = (if (clearance > 0.dp) clearance else navBar) + 24.dp
    val haptics = LocalHapticFeedback.current

    // Load month buckets as they come near the screen.
    // One that didn't come is asked again while its grey tiles are on the screen, also when nobody scrolls. Not from the background.
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(source, gridItems) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) {
                delay(MONTH_AGAIN_MS)
                state.layoutInfo.visibleItemsInfo.mapNotNullTo(HashSet()) { (gridItems.getOrNull(it.index - headerCount) as? PlaceholderRow)?.bucket }.forEach { source.ensureLoaded(it) }
            }
        }
    }
    LaunchedEffect(source, gridItems) {
        snapshotFlow {
            val vis = state.layoutInfo.visibleItemsInfo
            if (vis.isEmpty()) null else (vis.first().index to vis.last().index)
        }.distinctUntilChanged().collect { range ->
            range ?: return@collect
            val from = (range.first - headerCount - 30).coerceAtLeast(0)
            val to = (range.second - headerCount + 30).coerceAtMost(gridItems.lastIndex)
            if (from > to) return@collect
            val wanted = (from..to).mapNotNullTo(HashSet()) { gridItems.getOrNull(it)?.takeIf { g -> g is PlaceholderRow }?.bucket }
            wanted.forEach { source.ensureLoaded(it) }
            if (source.canLoadMore && range.second >= headerCount + gridItems.size - 8) source.loadMore()
        }
    }

    // ---- drag-to-select state ----
    var gridWidth by remember { mutableIntStateOf(1) }
    var dragAnchor by remember { mutableStateOf<Int?>(null) }
    var dragBase by remember { mutableStateOf<Map<String, Asset>>(emptyMap()) }
    var dragPos by remember { mutableStateOf<Offset?>(null) }
    var autoScroll by remember { mutableFloatStateOf(0f) }
    val currentItems by rememberUpdatedState(gridItems)
    val currentByKey by rememberUpdatedState(byKey)
    val currentCols by rememberUpdatedState(cols)
    val currentSelection by rememberUpdatedState(selection)
    val currentOnOpen by rememberUpdatedState(onOpen)
    val currentOnColumns by rememberUpdatedState(onColumnsChange)
    val density = LocalDensity.current
    val edgePx = with(density) { 72.dp.toPx() }

    /** Which asset (global index) is under a point in the list. */
    fun hit(pos: Offset): Pair<Int, Asset>? {
        val info = state.layoutInfo
        val y = pos.y.toInt() + info.viewportStartOffset
        val item = info.visibleItemsInfo.firstOrNull { y >= it.offset && y < it.offset + it.size } ?: return null
        val row = (item.key as? String)?.let { currentByKey[it] } as? AssetRow ?: return null
        val col = (pos.x / (gridWidth.toFloat() / currentCols)).toInt().coerceIn(0, currentCols - 1)
        val a = row.assets.getOrNull(col) ?: return null
        return (row.start + col) to a
    }

    fun applyDrag(pos: Offset) {
        val anchor = dragAnchor ?: return
        val (idx, _) = hit(pos) ?: return
        val lo = minOf(anchor, idx)
        val hi = maxOf(anchor, idx)
        val sel = currentSelection
        val wanted = HashMap(dragBase)
        for (i in lo..hi) source.assetAt(i)?.let { wanted[it.id] = it }
        sel.items.keys.filterNot { it in wanted }.forEach { sel.items.remove(it) }
        wanted.forEach { (k, v) -> if (!sel.items.containsKey(k)) sel.items[k] = v }
    }

    // While dragging a selection near the top or bottom edge, keep scrolling.
    val scrollingAtEdge = autoScroll != 0f
    LaunchedEffect(scrollingAtEdge) {
        if (!scrollingAtEdge) return@LaunchedEffect
        while (isActive && autoScroll != 0f) {
            state.scrollBy(autoScroll)
            dragPos?.let { applyDrag(it) }
            delay(16)
        }
    }

    val touchSlop = LocalViewConfiguration.current.touchSlop
    val longPressMs = LocalViewConfiguration.current.longPressTimeoutMillis

    val fastScroll = remember { FastScroll() }

    // A loaded month has other rows than its grey ones, and more of them. The list by itself then keeps the number of the row
    // when its first row is gone, or has moved by more than about a hundred rows (it looks no further), and that number is
    // months away: what is shown stays where it was, and under a held handle its share of the grid.
    val lastItems = remember(source, state) { arrayOf(emptyList<GridItem>()) }

    // A timeline that starts anew (Android ended the app, a new sign-in) has only grey months, and the number the list kept
    // is a row years away. So the place is kept by month too, and the list stands there until the user moves it.
    var place by rememberSaveable(stateSaver = GridPlace.Saver) { mutableStateOf(null) }
    val moved = remember(source, state) { booleanArrayOf(false) }
    LaunchedEffect(source, state) {
        snapshotFlow { Triple(state.firstVisibleItemIndex, state.isScrollInProgress || fastScroll.dragging || dragAnchor != null, currentItems) }
            .collect { (index, moving, items) ->
                if (items.isEmpty()) return@collect
                // At the very top there is no place to keep; the tab "Photos" goes there without scrolling.
                if (moving || index == 0) moved[0] = true
                if (moved[0]) place = source.shows?.let { placeOf(it, items, index - headerCount) }
            }
    }

    SideEffect {
        val old = lastItems[0]
        if (old === gridItems) return@SideEffect
        lastItems[0] = gridItems
        val first = state.firstVisibleItemIndex - headerCount
        val row = when {
            fastScroll.dragging -> fastScroll.row(gridItems.size)
            // Nothing moves on purpose under a finger that is selecting.
            dragAnchor != null -> null
            !moved[0] && !state.isScrollInProgress ->
                place?.takeIf { it.shows == source.shows }?.let { placeRow(gridItems, it) }?.takeIf { it != first }
            else -> heldRow(old, gridItems, first)
        }
        row ?: return@SideEffect
        val same = gridItems.getOrNull(row)?.key == old.getOrNull(first)?.key
        // Setting the place ends a fling, so a moving list is only helped where it would go on months away. A finger that
        // scrolls keeps its hold: its drag goes before the stop (MutatePriority), and goes on from the new place.
        if (state.isScrollInProgress && !fastScroll.dragging && listFinds(first, row)) return@SideEffect
        state.requestScrollToItem(headerCount + row, if (same) state.firstVisibleItemScrollOffset else 0)
    }

    val content: @Composable () -> Unit = {
        when (val s = source.state) {
            is SourceState.Loading -> if (source.buckets.isEmpty()) LoadingView() else Unit
            is SourceState.Failed -> if (source.buckets.isEmpty()) ErrorView(s.message) { source.refresh() } else Unit
            else -> Unit
        }
        val showList = source.buckets.isNotEmpty() || (source.state is SourceState.Ready)
        if (showList) {
            Box(Modifier.fillMaxSize().fastScrollDrag(fastScroll, currentItems.size, headerCount, state)) {
                val nothing = source.state is SourceState.Ready && source.total == 0
                LazyColumn(
                    state = state,
                    contentPadding = PaddingValues(top = topPadding, bottom = bottom),
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { gridWidth = it.width.coerceAtLeast(1) }
                        // Pinch: two fingers change the column count (consumed before the list can scroll).
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                var zoom = 1f
                                do {
                                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                                    if (ev.changes.count { it.pressed } >= 2) {
                                        zoom *= ev.calculateZoom()
                                        if (zoom > 1.3f) {
                                            currentOnColumns(currentCols - 1)
                                            zoom = 1f
                                        } else if (zoom < 0.77f) {
                                            currentOnColumns(currentCols + 1)
                                            zoom = 1f
                                        }
                                        ev.changes.forEach { it.consume() }
                                    }
                                } while (ev.changes.any { it.pressed })
                            }
                        }
                        // Tap to open (or toggle while selecting); long-press and drag to select a run.
                        .pointerInput(selectable) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var cancelled = false
                                var tapped = false
                                val result = withTimeoutOrNull(longPressMs) {
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id }
                                        if (ch == null || ev.changes.size > 1) {
                                            cancelled = true
                                            break
                                        }
                                        if (ch.changedToUp()) {
                                            tapped = !ch.isConsumed
                                            break
                                        }
                                        if (ch.isConsumed || (ch.position - down.position).getDistance() > touchSlop) {
                                            cancelled = true
                                            break
                                        }
                                    }
                                }
                                if (cancelled) return@awaitEachGesture
                                if (result != null || tapped) {
                                    if (!tapped) return@awaitEachGesture
                                    val (idx, a) = hit(down.position) ?: return@awaitEachGesture
                                    if (currentSelection.active) currentSelection.toggle(a) else currentOnOpen(idx, a)
                                    return@awaitEachGesture
                                }
                                // Long press.
                                if (!selectable) return@awaitEachGesture
                                val (idx, a) = hit(down.position) ?: return@awaitEachGesture
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentSelection.set(a, true)
                                dragBase = currentSelection.items.toMap()
                                dragAnchor = idx
                                dragPos = down.position
                                try {
                                    while (true) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) break
                                        ch.consume()
                                        dragPos = ch.position
                                        applyDrag(ch.position)
                                        val h = size.height
                                        autoScroll = when {
                                            ch.position.y < edgePx -> -((edgePx - ch.position.y) / edgePx * 30f)
                                            ch.position.y > h - edgePx -> ((ch.position.y - (h - edgePx)) / edgePx * 30f)
                                            else -> 0f
                                        }
                                    }
                                } finally {
                                    autoScroll = 0f
                                    dragAnchor = null
                                    dragPos = null
                                }
                            }
                        },
                ) {
                    if (header != null) header()
                    // Under the header, not over it: a message over the whole page takes the taps meant for the header's buttons.
                    if (header != null && nothing) item(key = "empty") { empty() }
                    items(gridItems, key = { it.key }, contentType = { it.javaClass }) { item ->
                        when (item) {
                            is MonthHeader -> MonthHeaderRow(item.label)
                            is DayHeader -> DayHeaderRow(item, selection)
                            is AssetRow -> AssetRowView(item, cols, selection, indicator)
                            is PlaceholderRow -> PlaceholderRowView(item.cells, cols)
                        }
                    }
                    if (source is PagedSource && source.loadingMore) {
                        item(key = "more") { Box(Modifier.fillMaxWidth().height(64.dp)) }
                    }
                    source.moreFailed?.let { why ->
                        item(key = "more-failed") {
                            androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.more_failed), style = MaterialTheme.typography.bodyLarge)
                                Text(why, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                androidx.compose.material3.TextButton(onClick = { source.retryMore() }) { Text(stringResource(R.string.retry)) }
                            }
                        }
                    }
                }
                if (nothing && header == null) {
                    Box(Modifier.fillMaxSize().padding(top = topPadding)) { empty() }
                }
                GridFastScroller(
                    fast = fastScroll,
                    state = state,
                    total = gridItems.size,
                    headerItems = headerCount,
                    label = { i ->
                        val g = currentItems.getOrNull(i) ?: return@GridFastScroller null
                        source.buckets.getOrNull(g.bucket)?.label
                    },
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = topPadding + scrollerTopInset, bottom = bottom),
                )
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = source.refreshing,
        onRefresh = { source.pullRefresh() },
        modifier = modifier.fillMaxSize(),
    ) {
        content()
    }
}

@Composable
private fun MonthHeaderRow(label: String) {
    Text(
        label,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.fillMaxWidth().padding(start = Gutter, end = Gutter, top = 22.dp, bottom = 4.dp),
    )
}

@Composable
private fun DayHeaderRow(item: DayHeader, selection: Selection) {
    val allSelected = item.assets.all { it.id in selection }
    Row(
        Modifier.fillMaxWidth().padding(start = Gutter, end = 8.dp, top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            dayLabel(item.date).uppercase(),
            style = CtrlType.Label,
            color = CtrlColors.Muted,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selection.active) {
            // Select or clear the whole day.
            Box(
                Modifier.size(32.dp).clip(CircleShape).clickable {
                    item.assets.forEach { selection.set(it, !allSelected) }
                },
                contentAlignment = Alignment.Center,
            ) { SelectMark(allSelected) }
        }
    }
}

@Composable
private fun AssetRowView(row: AssetRow, cols: Int, selection: Selection, indicator: Boolean) {
    Row(Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 0 until cols) {
            val a = row.assets.getOrNull(i)
            Box(Modifier.weight(1f).aspectRatio(1f)) {
                if (a != null) AssetCell(a, a.id in selection, selection.active, cols, indicator)
            }
        }
    }
}

@Composable
private fun PlaceholderRowView(cells: Int, cols: Int) {
    Row(Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 0 until cols) {
            Box(
                Modifier.weight(1f).aspectRatio(1f)
                    .then(if (i < cells) Modifier.clip(CtrlShapes.Tile).background(CtrlColors.Surface) else Modifier),
            )
        }
    }
}

@Composable
private fun AssetCell(a: Asset, selected: Boolean, selecting: Boolean, cols: Int, indicator: Boolean) {
    val scale by animateFloatAsState(if (selected) 0.86f else 1f, label = "sel-scale")
    Box(Modifier.fillMaxSize().clip(CtrlShapes.Tile)) {
        AssetThumb(
            a,
            Modifier.fillMaxSize().scale(scale).clip(if (selected) RoundedCornerShape(10.dp) else CtrlShapes.Tile)
                .then(if (selected) Modifier.border(2.dp, CtrlColors.Accent, RoundedCornerShape(10.dp)) else Modifier),
            size = if (cols <= 2) "preview" else "thumbnail",
        )
        if (indicator && !selecting && cols <= 5 && (a.isLocalOnly || a.onDevice)) {
            Icon(
                if (a.isLocalOnly) Icons.Outlined.CloudOff else Icons.Outlined.CloudDone,
                if (a.isLocalOnly) stringResource(R.string.only_on_this_phone) else stringResource(R.string.backed_up_from_this_phone),
                Modifier.align(Alignment.TopStart).padding(5.dp).size(15.dp),
                tint = Color.White,
            )
        }
        if (a.isVideo) {
            Badge(a.durationMs?.let { formatClock(it) } ?: "", Modifier.align(Alignment.TopEnd).padding(5.dp), icon = Icons.Filled.PlayArrow)
        } else if (a.livePhotoVideoId != null && cols <= 4) {
            Icon(Icons.Outlined.MotionPhotosOn, stringResource(R.string.live_photo), Modifier.align(Alignment.TopEnd).padding(5.dp).size(16.dp), tint = Color.White)
        }
        if (a.stackCount > 1 && cols <= 5) {
            Badge(a.stackCount.toString(), Modifier.align(Alignment.BottomEnd).padding(5.dp), icon = Icons.Outlined.Collections)
        }
        if (a.isFavorite && cols <= 5) {
            Icon(Icons.Filled.Favorite, stringResource(R.string.favourite), Modifier.align(Alignment.BottomStart).padding(5.dp).size(16.dp), tint = Color.White)
        }
        if (selecting) {
            Box(Modifier.align(Alignment.TopStart).padding(6.dp)) { SelectMark(selected) }
        }
    }
}

@Composable
fun SelectMark(selected: Boolean) {
    if (selected) {
        Box(Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(CtrlColors.Accent), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Check, stringResource(R.string.selected), Modifier.size(16.dp), tint = CtrlColors.OnAccent)
        }
    } else {
        Box(Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(Color.Black.copy(alpha = 0.25f)).border(2.dp, Color.White, RoundedCornerShape(7.dp)))
    }
}

/** Longer than a month that didn't come is left alone ([AssetSource.ensureLoaded]). */
private const val MONTH_AGAIN_MS = 6_000L

/** Fewer rows than this and the grid has no handle to jump with. */
private const val FAST_SCROLL_MIN = 40

/** Where the handle at the right edge is, shared by what draws it and what listens for a drag on it. */
private class FastScroll {
    var shown by mutableStateOf(false)

    /** While the grid moves and a moment after: long enough to let go of it and take hold of the handle. */
    var grabbable = false
    var dragging by mutableStateOf(false)
    var fraction by mutableFloatStateOf(0f)
    var trackTop = 0f
    var trackPx by mutableIntStateOf(0)

    /** The row the handle stands for while it is dragged. */
    fun row(total: Int): Int = (fraction * (total - 1)).roundToInt().coerceAtLeast(0)

    /** The top of the handle on its track. Read while placing it, not while composing: it changes with every row. */
    fun thumbTop(state: LazyListState, total: Int, headerItems: Int, thumbPx: Float): Float {
        val at = if (dragging) fraction else (state.firstVisibleItemIndex - headerItems).coerceAtLeast(0) / (total - 1).coerceAtLeast(1).toFloat()
        return ((trackPx - thumbPx) * at.coerceIn(0f, 1f)).coerceAtLeast(0f)
    }
}

/**
 * Drags the handle. It listens around the grid instead of lying over it: a touch only becomes a drag here when it
 * starts on the handle while the grid moves (or just did) and then goes up or down. Every tap and long press goes to the photos.
 */
@Composable
private fun Modifier.fastScrollDrag(fast: FastScroll, total: Int, headerItems: Int, state: LazyListState): Modifier {
    if (total < FAST_SCROLL_MIN) return this
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    // Read anew with each move: were they keys, the drag would end when a month loads.
    val rows by rememberUpdatedState(total)
    val headers by rememberUpdatedState(headerItems)
    return pointerInput(state) {
        val thumbPx = with(density) { FastThumbHeight.toPx() }
        val reachX = with(density) { 40.dp.toPx() }
        val reachY = with(density) { 8.dp.toPx() }
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val top = fast.trackTop + fast.thumbTop(state, rows, headers, thumbPx)
            if (!fast.grabbable || !onHandle(down.position, size.width, top, thumbPx, reachX, reachY)) return@awaitEachGesture
            val grab = down.position.y - top
            var last = -1
            try {
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!fast.dragging) {
                        // Let go, held still or a second finger: that was a tap, a selection or a pinch.
                        if (!ch.pressed || ev.changes.size > 1 || ch.uptimeMillis - down.uptimeMillis > viewConfiguration.longPressTimeoutMillis) break
                        val moved = ch.position - down.position
                        if (abs(moved.y) <= viewConfiguration.touchSlop || abs(moved.y) < abs(moved.x)) continue
                        fast.dragging = true
                    }
                    ch.consume()
                    if (!ch.pressed) break
                    fast.fraction = handleFraction(ch.position.y - fast.trackTop - grab, fast.trackPx, thumbPx)
                    val target = headers + fast.row(rows)
                    if (target != last) {
                        last = target
                        scope.launch { state.scrollToItem(target) }
                    }
                }
            } finally {
                fast.dragging = false
            }
        }
    }
}

/**
 * How far a lazy list surely looks for its first row when rows were added or taken away: LazyListScrollPosition (Compose
 * foundation) searches the block of 30 rows around the old place and 100 more on each side.
 */
private const val LIST_LOOKS = 100

/**
 * Whether the list by itself ends up at [row], where its first row [first] belongs now, or near enough: when that was a grey
 * row that is gone, the list keeps the number, which this close is much the same month.
 */
internal fun listFinds(first: Int, row: Int): Boolean = abs(row - first) <= LIST_LOOKS

/**
 * Where a grid goes in [new] that stood at row [first] of [old]: to the same row, or, when that was a grey one and its month
 * has loaded, as far into the same month. Null when there is nothing to do or nothing to go by.
 */
internal fun heldRow(old: List<GridItem>, new: List<GridItem>, first: Int): Int? {
    val was = old.getOrNull(first) ?: return null
    val same = new.indexOfFirst { it.key == was.key }
    if (same >= 0) return same.takeIf { it != first }
    if (was !is PlaceholderRow) return null
    val top = (first downTo 0).firstOrNull { old[it] is MonthHeader } ?: return null
    val now = new.indexOfFirst { it.key == old[top].key }
    if (now < 0) return null
    return now + (first - top) * monthRows(new, now) / monthRows(old, top)
}

/** How many rows the month has whose header is at [top]. */
private fun monthRows(items: List<GridItem>, top: Int): Int {
    var n = top + 1
    while (n < items.size && items[n] !is MonthHeader) n++
    return n - top
}

/** Where a timeline stands: in which month ("2025-05"), and how far into its rows (0 to 1). [shows]: see [AssetSource.shows]. */
internal data class GridPlace(val shows: Int, val month: String, val part: Float) {
    companion object {
        val Saver = listSaver<GridPlace?, Any>(
            save = { p -> if (p == null) emptyList() else listOf(p.shows, p.month, p.part) },
            restore = { l -> if (l.size == 3) GridPlace(l[0] as Int, l[1] as String, l[2] as Float) else null },
        )
    }
}

/** "2025-05", whether the month comes from the server, its copy or this phone. */
private fun monthOf(header: MonthHeader): String? =
    TimelineSource.monthOf(header.key.removePrefix("m:").removePrefix("local-"))?.toString()

/** The place of row [first], or null above the first month. */
internal fun placeOf(shows: Int, items: List<GridItem>, first: Int): GridPlace? {
    if (first !in items.indices) return null
    val top = (first downTo 0).firstOrNull { items[it] is MonthHeader } ?: return null
    val month = monthOf(items[top] as MonthHeader) ?: return null
    return GridPlace(shows, month, (first - top) / monthRows(items, top).toFloat())
}

/** The row at [place]. When its month is gone: the start of the nearest older one; null when there is none. */
internal fun placeRow(items: List<GridItem>, place: GridPlace): Int? {
    var older: Int? = null
    var olderMonth = ""
    items.forEachIndexed { i, item ->
        if (item !is MonthHeader) return@forEachIndexed
        val month = monthOf(item) ?: return@forEachIndexed
        if (month == place.month) return i + (place.part * monthRows(items, i)).roundToInt().coerceAtMost(monthRows(items, i) - 1)
        if (month < place.month && month > olderMonth) {
            older = i
            olderMonth = month
        }
    }
    return older
}

private val FastThumbHeight = 48.dp

/** [pos] is on the handle at the right edge, or so close to it that it was meant. */
internal fun onHandle(pos: Offset, width: Int, thumbTop: Float, thumbPx: Float, reachX: Float, reachY: Float): Boolean =
    pos.x >= width - reachX && pos.y >= thumbTop - reachY && pos.y <= thumbTop + thumbPx + reachY

/** How far down the grid a handle with its top at [top] on a track of [trackPx] stands: 0 to 1. */
internal fun handleFraction(top: Float, trackPx: Int, thumbPx: Float): Float =
    (top / (trackPx - thumbPx).coerceAtLeast(1f)).coerceIn(0f, 1f)

/**
 * The handle on the right edge for jumping through years of photos, there while the grid scrolls.
 * Dragging it ([fastScrollDrag]) shows the month there. Drawing only: it takes no touches itself.
 */
@Composable
private fun GridFastScroller(
    fast: FastScroll,
    state: LazyListState,
    total: Int,
    headerItems: Int,
    label: (Int) -> String?,
    modifier: Modifier = Modifier,
) {
    if (total < FAST_SCROLL_MIN) return
    val density = LocalDensity.current
    val dragging = fast.dragging
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress || fast.dragging }.collectLatest { moving ->
            // It fades out at once: keeping it on screen between two swipes cost slow frames (measured).
            fast.shown = moving
            if (!moving) delay(1_200)
            fast.grabbable = moving
        }
    }
    val thumbPx = with(density) { FastThumbHeight.toPx() }

    Box(
        modifier
            .fillMaxHeight()
            .width(40.dp)
            .padding(vertical = 8.dp)
            .onSizeChanged { fast.trackPx = it.height }
            .onPlaced { fast.trackTop = it.positionInParent().y },
    ) {
        AnimatedVisibility(fast.shown || dragging, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.offset { IntOffset(0, fast.thumbTop(state, total, headerItems, thumbPx).roundToInt()) }.align(Alignment.TopEnd)) {
            Box(
                Modifier
                    .padding(end = 4.dp)
                    .size(width = 6.dp, height = FastThumbHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (dragging) CtrlColors.Accent else CtrlColors.Muted.copy(alpha = 0.6f)),
            )
        }
    }
    if (dragging) {
        Box(Modifier.fillMaxSize()) {
            val text = label(fast.row(total)) ?: "…"
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(-with(density) { 52.dp.roundToPx() }, (fast.trackTop + fast.thumbTop(state, total, headerItems, thumbPx)).roundToInt() + with(density) { 8.dp.roundToPx() }) }
                    .clip(CtrlShapes.Button)
                    .background(CtrlColors.Accent)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text.uppercase(), style = CtrlType.Label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = CtrlColors.OnAccent)
            }
        }
    }
}
