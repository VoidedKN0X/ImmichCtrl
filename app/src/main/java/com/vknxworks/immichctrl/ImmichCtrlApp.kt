package com.vknxworks.immichctrl

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.gif.AnimatedImageDecoder
import coil3.video.VideoFrameDecoder
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.vknxworks.immichctrl.ui.components.THUMB_CROSSFADE_MS
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toOkioPath
import java.io.File

class ImmichCtrlApp : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    /** "Forgot PIN?" is finished here, before Android starts anything else of the app. */
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(base)
        com.vknxworks.immichctrl.data.lock.LockReset.finish(this)
    }

    override fun onCreate() {
        super.onCreate()
        Strings.init(this)
        container = AppContainer(this)
        com.vknxworks.immichctrl.data.lock.LockReset.tellIfFailed(this)
        language = resources.configuration.locales[0]
    }

    private var language: java.util.Locale? = null

    /** Android renames nothing by itself: when the phone's language changes, name the notification channels again. */
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        val now = newConfig.locales[0]
        if (language != null && language != now && ::container.isInitialized) container.languageChanged()
        language = now
    }

    /** Thumbnails and previews come through the app's HTTP client, which adds the account's credentials. */
    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { container.pictures }))
                add(AnimatedImageDecoder.Factory())
                // Thumbnails for videos stored on the phone or saved offline.
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
            // Built lazily, on Coil's background threads the first time an image is fetched: reading the cache
            // size setting from disk never blocks the first frame on the main thread.
            .diskCache {
                val cacheMb = runBlocking { container.settings.current().cacheMb }.coerceAtLeast(64)
                DiskCache.Builder()
                    .directory(File(cacheDir, "images").toOkioPath())
                    .maxSizeBytes(cacheMb * 1024L * 1024L)
                    .build()
            }
            .crossfade(THUMB_CROSSFADE_MS)
            .build()
    }
}
