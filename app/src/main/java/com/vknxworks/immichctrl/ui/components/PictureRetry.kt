package com.vknxworks.immichctrl.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.network.HttpException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Asks again for a picture that didn't come, while it is on the screen: after 2, 5 and 15 seconds, then every 30.
 * Only when the reason can pass (no connection, no answer in time, a busy server), never when the server has no such picture.
 */
class PictureRetry {
    /** The picture is loaded anew with every round: `key(round) { AsyncImage(…) }`. */
    var round by mutableIntStateOf(0)
        internal set
    internal var failures by mutableIntStateOf(0)
    internal var unreadable = false

    fun failed(why: Throwable) {
        // What was kept on the phone is no picture (an answer from something in between): it goes, and is asked again once.
        if (why !is HttpException && why !is IOException && !unreadable) {
            unreadable = true
            failures++
        } else if (canPass(why)) {
            failures++
        }
    }
}

@Composable
fun rememberPictureRetry(picture: String?): PictureRetry {
    val retry = remember(picture) { PictureRetry() }
    val context = LocalPlatformContext.current
    LaunchedEffect(retry, retry.failures) {
        if (retry.failures > 0) {
            if (retry.unreadable && picture is String) withContext(Dispatchers.IO) {
                runCatching { SingletonImageLoader.get(context).diskCache?.remove(picture) }
            }
            delay(waitBeforeRound(retry.failures))
            retry.round++
        }
    }
    return retry
}

internal fun waitBeforeRound(failures: Int): Long = when (failures) {
    1 -> 2_000L
    2 -> 5_000L
    3 -> 15_000L
    else -> 30_000L
}

internal fun canPass(why: Throwable): Boolean =
    if (why is HttpException) why.response.code.let { it == 408 || it == 425 || it == 429 || it >= 500 } else why is IOException
