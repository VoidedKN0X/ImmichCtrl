// media3 marks what the quality choice and the seek steps need as "may change": looked at again with each new version of it.
@file:OptIn(markerClass = [UnstableApi::class])

package com.vknxworks.immichctrl.ui.viewer

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.launch
import androidx.media3.exoplayer.hls.HlsManifest
import androidx.media3.exoplayer.hls.playlist.HlsPlaylistTracker
import androidx.media3.common.PlaybackException
import androidx.media3.common.MimeTypes
import com.vknxworks.immichctrl.ui.components.toast
import com.vknxworks.immichctrl.data.settings.VideoQuality
import com.vknxworks.immichctrl.data.api.endStream
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.ui.components.WhileOnScreen
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.vknxworks.immichctrl.container
import androidx.compose.ui.res.stringResource
import com.vknxworks.immichctrl.R

/** The long side of the biggest picture in this quality; null for no limit. A wide or a tall video alike. */
internal fun longSide(q: VideoQuality): Int? = q.lines.takeIf { it > 0 }?.let { (it * 16 + 8) / 9 }

/** The number the server gave to this watching, out of the address of a part. */
internal fun streamSession(url: String?): String? = url?.let { Regex("/video/stream/([0-9a-fA-F-]{36})/").find(it)?.groupValues?.get(1) }

/**
 * Whether the smaller version ended because the server can't give it. A connection that was lost isn't that: who chose a
 * smaller version to save data must not get the whole original for it.
 */
internal fun serverCant(code: Int, cause: Throwable?): Boolean = when (code) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT, PlaybackException.ERROR_CODE_TIMEOUT -> false
    // Any other trouble with reading. The list that doesn't grow any more, or starts anew, did come from the server.
    PlaybackException.ERROR_CODE_IO_UNSPECIFIED -> cause is HlsPlaylistTracker.PlaylistStuckException || cause is HlsPlaylistTracker.PlaylistResetException
    else -> true
}

/** Plays, also after an error had stopped it: from the same place. */
private fun Player.goOn() {
    if (playbackState == Player.STATE_IDLE) prepare()
    play()
}

/**
 * Plays an asset's video (or a live photo's motion part) through the app's HTTP client, so the
 * account's credentials go along. Only the page on screen plays; the player is released when it leaves.
 */
@Composable
fun VideoPlayer(
    /** Server asset id of the video, or a content:// / file:// address when [isUri]. */
    videoAssetId: String,
    active: Boolean,
    autoPlay: Boolean,
    loop: Boolean,
    showControls: Boolean,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
    isUri: Boolean = false,
    /** Play it in the quality chosen in Settings, when the server can. Otherwise the original. */
    inChosenQuality: Boolean = false,
    onTap: (() -> Unit)? = null,
    onEnded: (() -> Unit)? = null,
    /**
     * When set, the viewer draws its own controls (VideoControls) instead of the player's built-in
     * ones: called with (player, true) while this page is the one on screen, (player, false) when not.
     */
    onPlayer: ((Player, Boolean) -> Unit)? = null,
) {
    val context = LocalContext.current
    val c = context.container
    val client = remember(videoAssetId) { c.api }
    val quality = remember(videoAssetId) {
        if (inChosenQuality && !isUri && c.features.value.streaming) c.settings.settings.value.videoQuality else VideoQuality.ORIGINAL
    }
    /** The smaller version is on, and not the original. */
    var streaming by remember(videoAssetId) { mutableStateOf(quality != VideoQuality.ORIGINAL) }
    val player = remember(videoAssetId) {
        ExoPlayer.Builder(context)
            // Server videos go through the app's HTTP client (credentials); phone and offline files are read directly.
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, OkHttpDataSource.Factory(c.http))))
            // Don't hand playback details to Android's media diagnostics service.
            .setUsePlatformDiagnostics(false)
            .build()
            .apply {
                if (quality == VideoQuality.ORIGINAL) {
                    setMediaItem(MediaItem.fromUri(if (isUri) videoAssetId else client.videoUrl(videoAssetId)))
                    prepare()
                } else {
                    // Asking for it makes the server start working, so not before it is on screen (see below).
                    longSide(quality)?.let { trackSelectionParameters = trackSelectionParameters.buildUpon().setMaxVideoSize(it, it).build() }
                    setMediaItem(MediaItem.Builder().setUri(client.streamUrl(videoAssetId)).setMimeType(MimeTypes.APPLICATION_M3U8).build())
                }
            }
    }
    fun endStream() {
        val session = streamSession((player.currentManifest as? HlsManifest)?.multivariantPlaylist?.variants?.firstOrNull()?.url?.toString()) ?: return
        c.appScope.launch {
            try {
                client.endStream(videoAssetId, session)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // The server ends it by itself after a while.
            }
        }
    }
    val ended by rememberUpdatedState(onEnded)
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) ended?.invoke()
            }

            override fun onPlayerError(error: PlaybackException) {
                if (!streaming || !serverCant(error.errorCode, error.cause)) return
                // The server can't make a smaller version of this one, or stopped: the original, from the same place.
                streaming = false
                val place = player.currentPosition
                endStream()
                player.setMediaItem(MediaItem.fromUri(client.videoUrl(videoAssetId)), place)
                player.prepare()
                c.toast(Strings.str(R.string.video_original_instead))
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    DisposableEffect(player) {
        onDispose {
            if (streaming) endStream()
            player.release()
        }
    }
    // Nothing plays while the app is off the screen: there are no controls for it there. Coming back goes on from the
    // same place, if it was playing.
    var goOn by remember(player) { mutableStateOf(false) }
    LifecycleStartEffect(player) {
        if (goOn) player.goOn()
        goOn = false
        onStopOrDispose {
            goOn = player.playWhenReady
            player.pause()
        }
    }
    val register by rememberUpdatedState(onPlayer)
    DisposableEffect(player, active) {
        if (active) register?.invoke(player, true)
        onDispose { register?.invoke(player, false) }
    }
    LaunchedEffect(loop) { player.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF }
    LaunchedEffect(muted) { player.volume = if (muted) 0f else 1f }
    LaunchedEffect(active) {
        if (active) {
            // The smaller version hasn't been asked for yet, or an error had stopped it.
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            if (autoPlay) player.play()
        } else {
            player.pause()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                this.player = player
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                if (onTap != null) setOnClickListener { onTap() }
            }
        },
        update = { view ->
            view.player = player
            val builtIn = showControls && onPlayer == null
            view.useController = builtIn
            if (builtIn) view.showController() else view.hideController()
        },
        modifier = modifier.fillMaxSize(),
    )
}

/**
 * Play/pause, position and a seekbar for the video on screen. Sits above the viewer's island so
 * the two never overlap.
 */
@Composable
fun VideoControls(player: Player, modifier: Modifier = Modifier) {
    var playing by remember(player) { mutableStateOf(player.isPlaying) }
    var position by remember(player) { mutableLongStateOf(player.currentPosition) }
    var duration by remember(player) { mutableLongStateOf(player.duration.coerceAtLeast(0L)) }
    var dragging by remember(player) { mutableStateOf<Float?>(null) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlaybackStateChanged(state: Int) { duration = player.duration.coerceAtLeast(0L) }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    // Only while the app is on screen.
    WhileOnScreen(player) {
        while (true) {
            position = player.currentPosition
            if (duration <= 0L) duration = player.duration.coerceAtLeast(0L)
            delay(250)
        }
    }
    val fraction = dragging ?: if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = {
            if (player.isPlaying) player.pause()
            else {
                if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
                player.goOn()
            }
        }) {
            Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (playing) stringResource(R.string.pause) else stringResource(R.string.play))
        }
        Text(clock(if (dragging != null) (fraction * duration).toLong() else position), style = MaterialTheme.typography.labelMedium)
        Slider(
            value = fraction,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { player.seekTo((it * duration).toLong()) }
                dragging = null
            },
            enabled = duration > 0,
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
        )
        Text(clock(duration), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(end = 8.dp))
    }
}

private fun clock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val sec = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}
