package com.vknxworks.immichctrl.ui.components
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDataType
import androidx.compose.ui.autofill.ContentDataType

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import com.vknxworks.immichctrl.ui.theme.CtrlShapes
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import coil3.compose.AsyncImage
import coil3.request.transitionFactory
import coil3.network.httpHeaders
import coil3.BitmapImage
import com.vknxworks.immichctrl.AppContainer
import com.vknxworks.immichctrl.container
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import androidx.compose.ui.res.stringResource
import androidx.annotation.PluralsRes
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.R

// ---------- Images ----------

/** A thumbnail with its ThumbHash blur showing until it arrives. */
@Composable
fun AssetThumb(
    assetId: String,
    thumbhash: String?,
    modifier: Modifier = Modifier,
    size: String = "thumbnail",
    contentScale: ContentScale = ContentScale.Crop,
    /** A copy on the phone or saved offline; shown instead of downloading. */
    localUri: String? = null,
    /** Locked-folder photos: kept in memory only, never written to the image cache on disk. */
    isPrivate: Boolean = false,
) {
    val c = LocalContext.current.container
    val url = remember(assetId, size, localUri) { localUri ?: c.api.thumbnailUrl(assetId, size, thumbhash?.take(12)) }
    val blur = rememberBlur(thumbhash)
    val seen = remember(url) { booleanArrayOf(false) }
    val context = coil3.compose.LocalPlatformContext.current
    val model = remember(url, isPrivate) {
        coil3.request.ImageRequest.Builder(context)
            .data(url)
            .apply { if (isPrivate) diskCachePolicy(coil3.request.CachePolicy.DISABLED) }
            // Fades in over the blur only where the blur was seen: a picture that came before its cell did is simply there.
            .transitionFactory { target, result -> (if (seen[0]) FADE else coil3.transition.Transition.Factory.NONE).create(target, result) }
            .build()
    }
    // The small picture is there long before the large one.
    val firstUrl = remember(assetId, size, localUri) { if (size == "preview" && localUri == null) c.api.thumbnailUrl(assetId, "thumbnail", thumbhash?.take(12)) else null }
    val first = firstUrl?.let { privateImageModel(it, isPrivate) }
    val retry = rememberPictureRetry(url)
    val firstRetry = rememberPictureRetry(firstUrl)
    val gate = remember(url) { BlurGate() }
    val scope = rememberCoroutineScope()
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh).drawBehind { seen[0] = true }) {
        if (blur != null) {
            // Not drawn any more once the thumbnail covers it completely (see BlurGate).
            Image(blur, null, Modifier.fillMaxSize().drawWithContent { if (!gate.covered) drawContent() }, contentScale = contentScale)
        }
        if (first != null) key(firstRetry.round) {
            AsyncImage(
                model = first,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().drawWithContent { if (!gate.covered) drawContent() },
                contentScale = contentScale,
                onError = { firstRetry.failed(it.result.throwable) },
            )
        }
        key(retry.round) { AsyncImage(
            model = model,
            contentDescription = null,
            modifier = Modifier.fillMaxSize().drawWithContent {
                drawContent()
                // The fade-in starts with the thumbnail's first drawing, which is this one or an earlier one.
                if (gate.opaque && !gate.timing) {
                    gate.timing = true
                    val load = gate.load
                    scope.launch {
                        delay(BLUR_HOLD_MS)
                        if (gate.load == load) gate.covered = true
                    }
                }
            },
            contentScale = contentScale,
            onLoading = { gate.restart() },
            onSuccess = { state ->
                gate.restart()
                // Only a cropped image without transparency hides every pixel of the blur under it.
                gate.opaque = contentScale == ContentScale.Crop &&
                    (state.result.image as? BitmapImage)?.bitmap?.hasAlpha() == false
            },
            onError = {
                gate.restart()
                retry.failed(it.result.throwable)
            },
        ) }
    }
}

/** The image loader's fade-in for freshly loaded images, in milliseconds. */
const val THUMB_CROSSFADE_MS = 150

private val FADE = coil3.transition.CrossfadeTransition.Factory(THUMB_CROSSFADE_MS)

/** How long the blur stays drawn under a loaded thumbnail: longer than the image loader's fade-in. */
private const val BLUR_HOLD_MS = 2L * THUMB_CROSSFADE_MS

/**
 * Decides when a thumbnail's blur no longer needs drawing: after an image that has no transparency and
 * fills the cell has been on screen for longer than its fade-in. Until then, and for every other image
 * (transparent, animated, failed, still loading), the blur is drawn under it exactly as before.
 */
private class BlurGate {
    /** The image now showing fills the cell and has no transparent pixels. */
    var opaque = false
    /** The wait for the fade-in to end has started. */
    var timing = false
    /** Counts loads, so a wait that belongs to an earlier load changes nothing. */
    var load = 0
    /** Read while drawing: the blur is skipped from the next drawing on. */
    var covered by mutableStateOf(false)

    fun restart() {
        load++
        opaque = false
        timing = false
        covered = false
    }
}

/**
 * The ThumbHash blur for a thumbnail. One that was decoded before is there at once; a new one is decoded
 * off the main thread and appears as soon as that's done (normally the next frame), with the cell's plain
 * background showing until then.
 */
@Composable
private fun rememberBlur(thumbhash: String?): ImageBitmap? {
    val state = remember(thumbhash) { mutableStateOf(ThumbHash.cached(thumbhash)?.asImageBitmap()) }
    LaunchedEffect(thumbhash) {
        if (state.value == null && !thumbhash.isNullOrBlank()) {
            state.value = withContext(Dispatchers.Default) { ThumbHash.bitmap(thumbhash) }?.asImageBitmap()
        }
    }
    return state.value
}

/** Any server image (album cover, person face, avatar) with a quiet placeholder. */
@Composable
fun RemoteImage(
    url: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderIcon: ImageVector = Icons.Outlined.Image,
) {
    val fallback: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            Icon(placeholderIcon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (url == null) {
        Box(modifier) { fallback() }
    } else {
        // What the image is doing, as the loader reports it: the plain colour shows only while it loads and
        // the icon only when it failed, as before, but without composing the cell a second time for it.
        var phase by remember(url) { mutableIntStateOf(IMAGE_IDLE) }
        val retry = rememberPictureRetry(url)
        Box(modifier, propagateMinConstraints = true) {
            if (phase == IMAGE_LOADING) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer))
            key(retry.round) { AsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
                onLoading = { phase = IMAGE_LOADING },
                onSuccess = { phase = IMAGE_SHOWN },
                onError = {
                    phase = IMAGE_FAILED
                    retry.failed(it.result.throwable)
                },
            ) }
            if (phase == IMAGE_FAILED) fallback()
        }
    }
}

private const val IMAGE_IDLE = 0
private const val IMAGE_LOADING = 1
private const val IMAGE_SHOWN = 2
private const val IMAGE_FAILED = 3

@Composable
fun PersonFace(personId: String, updatedAt: String?, modifier: Modifier = Modifier) {
    val c = LocalContext.current.container
    RemoteImage(remember(personId, updatedAt) { c.api.personThumbUrl(personId, updatedAt) }, modifier.clip(AvatarShape), placeholderIcon = Icons.Outlined.Person)
}

/** A user's profile picture, or their initial on their Immich avatar colour. */
@Composable
fun UserAvatar(userId: String, name: String, hasImage: Boolean, changedAt: String?, avatarColor: String?, modifier: Modifier = Modifier) {
    val c = LocalContext.current.container
    Box(modifier.clip(AvatarShape).background(colorForAvatar(avatarColor).copy(alpha = if (com.vknxworks.immichctrl.ui.theme.LocalCtrlColors.current.isDark) 0.22f else 0.55f)), contentAlignment = Alignment.Center) {
        // Immich's avatar colours are pastel: readable on dark, too pale as text on the light palette.
        val light = !com.vknxworks.immichctrl.ui.theme.LocalCtrlColors.current.isDark
        Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = if (light) com.vknxworks.immichctrl.ui.theme.CtrlColors.Text else colorForAvatar(avatarColor))
        if (hasImage) {
            AsyncImage(model = c.api.profileImageUrl(userId, changedAt), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
fun colorForAvatar(name: String?): Color = when (name) {
    "pink" -> Color(0xFFF0A3C6)
    "red" -> Color(0xFFFF8A80)
    "yellow" -> Color(0xFFF2D27B)
    "blue" -> Color(0xFF8DB7FF)
    "green" -> Color(0xFF8BD8A4)
    "purple" -> Color(0xFFC9A6FF)
    "orange" -> Color(0xFFFFB37A)
    "gray" -> Color(0xFFB0B6C0)
    "amber" -> Color(0xFFF2C38B)
    else -> MaterialTheme.colorScheme.primary
}

// ---------- Formatting ----------

fun formatClock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var v = bytes / 1024.0
    var i = 0
    while (v >= 1024 && i < units.lastIndex) {
        v /= 1024
        i++
    }
    return "%.1f %s".format(v, units[i])
}

/** "1 item", "2,345 photos": a count with its noun, from the plurals in strings.xml. */
fun countLabel(n: Int, @PluralsRes noun: Int): String = Strings.plural(noun, n, "%,d".format(n))

private val dayFmt = LocalFormat("EEE d MMM")
private val dayYearFmt = LocalFormat("EEE d MMM yyyy")
private val longFmt = LocalFormat("EEEE d MMMM yyyy")
private val shortDateFmt = LocalFormat("d MMM yyyy")

/** "Today", "Yesterday", "Sat 12 Oct", or with the year when it isn't this year. */
fun dayLabel(date: LocalDate): String {
    val today = LocalDate.now()
    return when {
        date == today -> Strings.str(R.string.today)
        date == today.minusDays(1) -> Strings.str(R.string.yesterday)
        date.year == today.year -> date.format(dayFmt.get())
        else -> date.format(dayYearFmt.get())
    }
}

fun longDate(date: LocalDate): String = date.format(longFmt.get())

fun shortDate(iso: String?): String? = iso?.let { s ->
    runCatching { Instant.parse(s).atZone(ZoneId.systemDefault()).toLocalDate() }.getOrNull()
        ?: runCatching { LocalDate.parse(s.take(10)) }.getOrNull()
}?.format(shortDateFmt.get())

/** "3 years ago" for memories. */
fun yearsAgo(year: Int?): String {
    if (year == null) return Strings.str(R.string.on_this_day)
    val n = LocalDate.now().year - year
    return when {
        n <= 0 -> Strings.str(R.string.this_year)
        n == 1 -> Strings.str(R.string.n_1_year_ago)
        else -> Strings.str(R.string.years_ago, n)
    }
}

fun daysUntil(iso: String?): Long? = iso?.let { runCatching { ChronoUnit.DAYS.between(Instant.now(), Instant.parse(it)) }.getOrNull() }

// ---------- Background work and dialogs ----------

/** Runs a server call that outlives the screen that started it, reporting failures as a toast. */
fun AppContainer.runTask(success: String? = null, block: suspend () -> Unit) {
    appScope.launch(Dispatchers.Main) {
        runCatching { block() }
            .onSuccess { if (success != null) Toast.makeText(context, success, Toast.LENGTH_SHORT).show() }
            .onFailure { Toast.makeText(context, it.friendlyMessage(), Toast.LENGTH_SHORT).show() }
    }
}

fun AppContainer.toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

@Composable
fun ActionItem(icon: ImageVector, label: String, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint)
        Spacer(Modifier.width(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun SheetTitle(title: String, subtitle: String? = null) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun TextInputDialog(
    title: String,
    label: String,
    confirm: String,
    initial: String = "",
    allowEmpty: Boolean = false,
    secret: Boolean = false,
    numeric: Boolean = false,
    singleLine: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    CtrlAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                text, { text = it },
                label = { Text(label) },
                singleLine = singleLine,
                visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.NumberPassword else if (secret) KeyboardType.Password else KeyboardType.Text),
                // PINs are never logins: other apps' autofill services shouldn't offer to save them.
                modifier = Modifier.fillMaxWidth().then(if (numeric) Modifier.semantics { contentDataType = ContentDataType.None } else Modifier),
                shape = CtrlShapes.Field, colors = ctrlFieldColors(),
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text.trim()) }, enabled = allowEmpty || text.isNotBlank()) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.lock_cancel)) } },
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    destructive: Boolean = true,
    // Destructive and security confirmations: other apps' floating windows are hidden while it shows.
    guarded: Boolean = destructive,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    if (guarded) com.vknxworks.immichctrl.data.security.GuardedScreen()
    CtrlAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body, Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirm, color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.lock_cancel)) } },
    )
}

/** Ctrl / Signal avatars and faces: rounded squares, not circles. */
val AvatarShape = androidx.compose.foundation.shape.RoundedCornerShape(percent = 32)

/** Small badge used for counts and durations over thumbnails: 9dp corners, mono digits. */
@Composable
fun Badge(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(
        modifier.clip(com.vknxworks.immichctrl.ui.theme.CtrlShapes.Badge).background(Color.Black.copy(alpha = 0.5f)).padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(12.dp), tint = Color.White)
        if (text.isNotEmpty()) {
            if (icon != null) Spacer(Modifier.width(3.dp))
            Text(text, style = com.vknxworks.immichctrl.ui.theme.CtrlType.Mono.copy(fontSize = 10.sp), color = Color.White)
        }
    }
}

/** The thumbnail for any [com.vknxworks.immichctrl.data.api.Asset], wherever it lives. */
@Composable
fun AssetThumb(asset: com.vknxworks.immichctrl.data.api.Asset, modifier: Modifier = Modifier, size: String = "thumbnail") =
    AssetThumb(
        asset.id, asset.thumbhash, modifier, size,
        localUri = if (asset.isLocalOnly || asset.localUri?.startsWith("file:") == true) asset.localUri else null,
        isPrivate = asset.visibility == "locked",
    )

/** The photo that was opened: it goes before the pictures of the grid behind it. */
@Composable
fun openedImageModel(url: String, isPrivate: Boolean = false): coil3.request.ImageRequest {
    val ctx = coil3.compose.LocalPlatformContext.current
    return remember(url, isPrivate) {
        coil3.request.ImageRequest.Builder(ctx)
            .data(url)
            .httpHeaders(coil3.network.NetworkHeaders.Builder().set(com.vknxworks.immichctrl.data.net.PictureCalls.OPENED, "1").build())
            .apply { if (isPrivate) diskCachePolicy(coil3.request.CachePolicy.DISABLED) }
            .build()
    }
}

/** Image model for Coil: locked-folder images skip the disk cache, so they're never left on storage. */
@Composable
fun privateImageModel(url: String, isPrivate: Boolean): Any {
    if (!isPrivate) return url
    val ctx = coil3.compose.LocalPlatformContext.current
    return remember(url) {
        coil3.request.ImageRequest.Builder(ctx)
            .data(url)
            .diskCachePolicy(coil3.request.CachePolicy.DISABLED)
            .build()
    }
}

/** The activity behind a Compose context (needed for fingerprint prompts). */
fun android.content.Context.findActivity(): androidx.fragment.app.FragmentActivity? {
    var ctx: android.content.Context? = this
    while (ctx is android.content.ContextWrapper) {
        if (ctx is androidx.fragment.app.FragmentActivity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
