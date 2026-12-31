package com.vknxworks.immichctrl.ui.viewer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.RotateLeft
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.data.api.AssetDto
import com.vknxworks.immichctrl.data.api.asset
import com.vknxworks.immichctrl.data.api.edits
import com.vknxworks.immichctrl.data.api.revertEdits
import com.vknxworks.immichctrl.data.api.setEdits
import com.vknxworks.immichctrl.data.timeline.Sources
import com.vknxworks.immichctrl.ui.components.ConfirmDialog
import com.vknxworks.immichctrl.ui.components.ErrorView
import com.vknxworks.immichctrl.ui.components.Load
import com.vknxworks.immichctrl.ui.components.MessageView
import com.vknxworks.immichctrl.ui.components.rememberLoader
import com.vknxworks.immichctrl.ui.components.runTask
import com.vknxworks.immichctrl.ui.nav.LocalNavigator
import kotlinx.coroutines.CancellationException
import kotlin.math.max
import kotlin.math.min
import androidx.compose.ui.res.stringResource
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.R

/**
 * Crop, rotate and mirror. Immich keeps the original and applies the edits when it makes thumbnails
 * and previews, so this can always be undone ("Revert").
 *
 * The edit list matches Immich's own editor: crop first, in the original's (EXIF-rotated) pixels;
 * then mirror ("horizontal" flips left to right); then a clockwise rotation in steps of 90° (see [Look]).
 */
@Composable
fun EditorScreen(assetId: String) {
    val c = LocalContext.current.container
    val data = rememberLoader("editor:$assetId") {
        val asset = c.api.asset(assetId)
        val edits = try {
            c.api.edits(assetId).edits
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        val size = originalSize(asset, edited = edits?.isEmpty() != true)
        Triple(asset, size, edits?.let { Look.read(it, size) })
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when (val s = data.state) {
            is Load.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is Load.Err -> ErrorView(s.message) { data.reload() }
            is Load.Ok -> {
                val (asset, size, start) = s.value
                if (start == null) EditsUnreadable(assetId) { data.reload() } else Editor(asset, size, start)
            }
        }
    }
}

/** Saving replaces all edits, so with ones that can't be read here only taking them all off is offered. */
@Composable
private fun EditsUnreadable(assetId: String, onRetry: () -> Unit) {
    val c = LocalContext.current.container
    val nav = LocalNavigator.current
    var asking by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { nav.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.lock_cancel), tint = Color.White) }
            Text(stringResource(R.string.edit), style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f))
        }
        MessageView(
            Icons.Outlined.ErrorOutline,
            stringResource(R.string.couldn_t_load_this),
            stringResource(R.string.edits_unreadable),
            Modifier.weight(1f),
            actionLabel = stringResource(R.string.retry),
            onAction = onRetry,
            secondaryLabel = stringResource(R.string.edits_undo_all),
            onSecondary = { asking = true },
        )
    }
    if (asking) {
        ConfirmDialog(stringResource(R.string.edits_undo_all), stringResource(R.string.edits_undo_all_body), stringResource(R.string.edits_undo_all), onDismiss = { asking = false }) {
            asking = false
            c.runTask(Strings.str(R.string.back_to_the_original)) {
                c.api.revertEdits(assetId)
                Sources.refreshAll()
                nav.back()
            }
        }
    }
}

@Composable
private fun Editor(asset: AssetDto, size: PhotoSize?, start: Look) {
    val c = LocalContext.current.container
    val nav = LocalNavigator.current

    // Starts from the edits the photo already has.
    var look by remember(start) { mutableStateOf(start) }
    var aspect by remember { mutableStateOf<Float?>(null) }
    // The shape of the picture once it is there. Before that, and when it can't be loaded, nothing can be changed or saved.
    var seen by remember { mutableStateOf<Float?>(null) }
    var failed by remember { mutableStateOf(false) }
    val ready = seen != null

    val turned = look.rotation % 180 != 0
    val ratio = size?.let { it.w / it.h } ?: seen ?: 1f
    val shownRatio = if (turned) 1 / ratio else ratio

    fun rotate(by: Int) {
        // Turn the crop with the picture so it keeps covering the same part.
        val k = look.crop
        look = look.copy(
            rotation = Math.floorMod(look.rotation + by, 360),
            crop = if (by > 0) Crop(1 - k.b, k.l, 1 - k.t, k.r) else Crop(k.t, 1 - k.r, k.b, 1 - k.l),
        )
    }

    fun flip() {
        val k = look.crop
        look = look.mirrored(leftRight = true).copy(crop = Crop(1 - k.r, k.t, 1 - k.l, k.b))
    }

    fun applyAspect(a: Float?) {
        aspect = a
        if (a == null) return
        // Largest centred rectangle with that shape, in the space of the photo as shown.
        val target = a / shownRatio // aspect in normalised units
        var w = 1f
        var h = w / target
        if (h > 1f) {
            h = 1f
            w = target
        }
        look = look.copy(crop = Crop((1 - w) / 2, (1 - h) / 2, (1 + w) / 2, (1 + h) / 2))
    }

    fun save() {
        val list = look.edits(size)
        c.runTask(if (list.isEmpty()) Strings.str(R.string.back_to_the_original) else Strings.str(R.string.saved)) {
            if (list.isEmpty()) c.api.revertEdits(asset.id) else c.api.setEdits(asset.id, list)
            Sources.refreshAll()
            nav.back()
        }
    }

    val large = com.vknxworks.immichctrl.ui.library.largeText()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { nav.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.lock_cancel), tint = Color.White) }
            // At large text the two buttons need the whole line.
            if (large) Spacer(Modifier.weight(1f))
            else Text(stringResource(R.string.edit), style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f))
            TextButton(onClick = {
                look = Look(); aspect = null
            }, enabled = ready) { Text(stringResource(R.string.revert), color = if (ready) Color.White else Color.White.copy(alpha = 0.38f)) }
            TextButton(onClick = ::save, enabled = ready) { Text(stringResource(R.string.save), color = if (ready) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.38f)) }
        }

        if (failed) MessageView(
            Icons.Outlined.ErrorOutline,
            stringResource(R.string.couldn_t_load_this),
            stringResource(R.string.edit_photo_unreadable),
            Modifier.weight(1f),
            actionLabel = stringResource(R.string.retry),
            onAction = { failed = false },
        ) else BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = if (large) 12.dp else 24.dp), contentAlignment = Alignment.Center) {
            val density = LocalDensity.current
            val boxW = with(density) { maxWidth.toPx() }
            val boxH = with(density) { maxHeight.toPx() }
            val area = fitRect(boxW, boxH, shownRatio)
            val wDp = with(density) { area.width.toDp() }
            val hDp = with(density) { area.height.toDp() }
            Box(Modifier.size(wDp, hDp), contentAlignment = Alignment.Center) {
                // The unedited photo, drawn at its own shape, mirrored then turned to match.
                AsyncImage(
                    model = com.vknxworks.immichctrl.ui.components.openedImageModel(c.api.url("/assets/${asset.id}/thumbnail", "size" to "preview", "edited" to false).toString()),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    onSuccess = { if (it.result.image.height > 0) seen = it.result.image.width.toFloat() / it.result.image.height else failed = true },
                    onError = { if (seen == null) failed = true },
                    modifier = Modifier
                        .requiredSize(if (turned) hDp else wDp, if (turned) wDp else hDp)
                        .graphicsLayer {
                            scaleX = if (look.flipX) -1f else 1f
                            scaleY = if (look.flipY) -1f else 1f
                            rotationZ = look.rotation.toFloat()
                        },
                )
                if (size != null && ready) CropFrame(look.crop, aspect, shownRatio) { look = look.copy(crop = it) }
            }
        }

        if (size != null) Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf<Pair<Float?, String>>(null to Strings.str(R.string.free), ratio to Strings.str(R.string.original), 1f to Strings.str(R.string.square), (4f / 3f) to "4:3", (3f / 4f) to "3:4", (16f / 9f) to "16:9", (9f / 16f) to "9:16")
                .forEach { (a, label) -> FilterChip(aspect == a, onClick = { applyAspect(a) }, label = { Text(label) }, enabled = ready) }
        }
        val tools = @Composable {
            ToolButton(Icons.Outlined.RotateLeft, stringResource(R.string.turn_left), ready) { rotate(-90) }
            ToolButton(Icons.Outlined.RotateRight, stringResource(R.string.turn_right), ready) { rotate(90) }
            ToolButton(Icons.Outlined.Flip, stringResource(R.string.mirror), ready) { flip() }
            if (size != null) ToolButton(Icons.Outlined.RestartAlt, stringResource(R.string.reset_crop), ready) { look = look.copy(crop = Crop()); aspect = null }
        }
        val below = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp)
        // Four labels don't fit beside each other at large text: they go on in a second line.
        if (large) FlowRow(below, horizontalArrangement = Arrangement.SpaceEvenly, verticalArrangement = Arrangement.spacedBy(12.dp)) { tools() }
        else Row(below, horizontalArrangement = Arrangement.SpaceEvenly) { tools() }
    }
}

@Composable
private fun ToolButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.background(Color.White.copy(alpha = 0.12f), com.vknxworks.immichctrl.ui.theme.CtrlShapes.Control)) {
            Icon(icon, label, tint = if (enabled) Color.White else Color.White.copy(alpha = 0.38f))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp).widthIn(max = 150.dp))
    }
}

/** The crop rectangle with corner handles; drag a corner to resize, inside to move. */
@Composable
private fun CropFrame(crop: Crop, aspect: Float?, shownRatio: Float, onChange: (Crop) -> Unit) {
    val current by rememberUpdatedState(crop)
    val change by rememberUpdatedState(onChange)
    val keep by rememberUpdatedState(aspect?.let { it / shownRatio })
    Canvas(
        Modifier.fillMaxSize().pointerInput(Unit) {
            var corner = -1 // 0 tl, 1 tr, 2 bl, 3 br, 4 move
            detectDragGestures(
                onDragStart = { p ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val k = current
                    val pts = listOf(Offset(k.l * w, k.t * h), Offset(k.r * w, k.t * h), Offset(k.l * w, k.b * h), Offset(k.r * w, k.b * h))
                    val near = pts.indexOfFirst { (it - p).getDistance() < 64f }
                    corner = if (near >= 0) near else if (p.x in k.l * w..k.r * w && p.y in k.t * h..k.b * h) 4 else -1
                },
                onDrag = { ch, d ->
                    ch.consume()
                    val dx = d.x / size.width
                    val dy = d.y / size.height
                    val k = current
                    val minS = 0.08f
                    var n = when (corner) {
                        0 -> k.copy(l = min(k.l + dx, k.r - minS).coerceAtLeast(0f), t = min(k.t + dy, k.b - minS).coerceAtLeast(0f))
                        1 -> k.copy(r = max(k.r + dx, k.l + minS).coerceAtMost(1f), t = min(k.t + dy, k.b - minS).coerceAtLeast(0f))
                        2 -> k.copy(l = min(k.l + dx, k.r - minS).coerceAtLeast(0f), b = max(k.b + dy, k.t + minS).coerceAtMost(1f))
                        3 -> k.copy(r = max(k.r + dx, k.l + minS).coerceAtMost(1f), b = max(k.b + dy, k.t + minS).coerceAtMost(1f))
                        4 -> {
                            val mx = dx.coerceIn(-k.l, 1 - k.r)
                            val my = dy.coerceIn(-k.t, 1 - k.b)
                            Crop(k.l + mx, k.t + my, k.r + mx, k.b + my)
                        }
                        else -> return@detectDragGestures
                    }
                    // Keep a fixed shape by adjusting the height from the width.
                    val ar = keep
                    if (ar != null && corner in 0..3) {
                        val h = ((n.r - n.l) / ar).coerceAtMost(1f)
                        n = if (corner <= 1) n.copy(t = (n.b - h).coerceAtLeast(0f)) else n.copy(b = (n.t + h).coerceAtMost(1f))
                    }
                    change(n)
                },
                onDragEnd = { corner = -1 },
            )
        },
    ) {
        val w = size.width
        val h = size.height
        val r = Rect(crop.l * w, crop.t * h, crop.r * w, crop.b * h)
        val shade = Color.Black.copy(alpha = 0.55f)
        drawRect(shade, Offset(0f, 0f), Size(w, r.top))
        drawRect(shade, Offset(0f, r.bottom), Size(w, h - r.bottom))
        drawRect(shade, Offset(0f, r.top), Size(r.left, r.height))
        drawRect(shade, Offset(r.right, r.top), Size(w - r.right, r.height))
        drawRect(Color.White, r.topLeft, r.size, style = Stroke(2.dp.toPx()))
        // Rule of thirds.
        val third = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
        for (i in 1..2) {
            val x = r.left + r.width * i / 3
            val y = r.top + r.height * i / 3
            drawLine(Color.White.copy(alpha = 0.5f), Offset(x, r.top), Offset(x, r.bottom), 1.dp.toPx(), pathEffect = third)
            drawLine(Color.White.copy(alpha = 0.5f), Offset(r.left, y), Offset(r.right, y), 1.dp.toPx(), pathEffect = third)
        }
        val handle = 10.dp.toPx()
        listOf(r.topLeft, r.topRight, r.bottomLeft, r.bottomRight).forEach { drawCircle(Color.White, handle / 1.4f, it) }
    }
}
