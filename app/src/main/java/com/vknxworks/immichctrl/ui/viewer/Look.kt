package com.vknxworks.immichctrl.ui.viewer

import com.vknxworks.immichctrl.data.api.AssetDto
import com.vknxworks.immichctrl.data.api.EditDto
import com.vknxworks.immichctrl.data.api.obj
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Normalised crop rectangle (0..1) in the space the user sees (after mirror and rotation). */
internal data class Crop(val l: Float = 0f, val t: Float = 0f, val r: Float = 1f, val b: Float = 1f)

/** The original's size in pixels, turned like the photo is shown: what Immich's crops go by. */
internal data class PhotoSize(val w: Float, val h: Float)

/** The edits of a photo as Immich applies them: crop, then mirror, then rotate. */
internal data class Look(val rotation: Int = 0, val flipX: Boolean = false, val flipY: Boolean = false, val crop: Crop = Crop()) {

    /** Mirrored as you see it: on a photo on its side that is the original's other axis. */
    fun mirrored(leftRight: Boolean): Look = if (leftRight == (rotation % 180 == 0)) copy(flipX = !flipX) else copy(flipY = !flipY)

    /** The list for the server. Without the original's [size] nothing is cropped. */
    fun edits(size: PhotoSize?): List<JsonObject> = buildList {
        size?.let { cropPixels(it) }?.let { (x, y, w, h) ->
            add(obj("action" to "crop", "parameters" to mapOf("x" to x, "y" to y, "width" to w, "height" to h)))
        }
        if (flipX) add(obj("action" to "mirror", "parameters" to mapOf("axis" to "horizontal")))
        if (flipY) add(obj("action" to "mirror", "parameters" to mapOf("axis" to "vertical")))
        if (rotation != 0) add(obj("action" to "rotate", "parameters" to mapOf("angle" to rotation)))
    }

    /** x, y, width and height in the original's pixels; null when it is the whole photo. */
    private fun cropPixels(size: PhotoSize): List<Int>? {
        val w = size.w.toInt()
        val h = size.h.toInt()
        val a = backward(crop.l, crop.t)
        val b = backward(crop.r, crop.b)
        val x = (min(a.first, b.first) * size.w).roundToInt().coerceIn(0, w - 1)
        val y = (min(a.second, b.second) * size.h).roundToInt().coerceIn(0, h - 1)
        val cw = (abs(a.first - b.first) * size.w).roundToInt().coerceIn(1, w - x)
        val ch = (abs(a.second - b.second) * size.h).roundToInt().coerceIn(1, h - y)
        return listOf(x, y, cw, ch).takeUnless { x == 0 && y == 0 && cw == w && ch == h }
    }

    /** A point (fractions) in the original, through mirror then rotation, to where it shows on screen. */
    private fun forward(x: Float, y: Float): Pair<Float, Float> {
        val mx = if (flipX) 1 - x else x
        val my = if (flipY) 1 - y else y
        return when (rotation) {
            90 -> (1 - my) to mx
            180 -> (1 - mx) to (1 - my)
            270 -> my to (1 - mx)
            else -> mx to my
        }
    }

    /** The reverse of [forward]: from screen fractions back to the original's fractions. */
    private fun backward(u: Float, v: Float): Pair<Float, Float> {
        val (mx, my) = when (rotation) {
            90 -> v to (1 - u)
            180 -> (1 - u) to (1 - v)
            270 -> (1 - v) to u
            else -> u to v
        }
        return (if (flipX) 1 - mx else mx) to (if (flipY) 1 - my else my)
    }

    companion object {
        /**
         * What the photo already has. Null when there is something in it that this editor doesn't know: saving replaces
         * all edits, so what can't be shown here would be lost.
         */
        fun read(edits: List<EditDto>, size: PhotoSize?): Look? {
            var look = Look()
            var px: List<Double>? = null
            edits.forEachIndexed { i, e ->
                val p = e.parameters as? JsonObject ?: return null
                fun num(k: String) = (p[k] as? JsonPrimitive)?.takeUnless { it.isString }?.doubleOrNull
                when (e.action) {
                    "crop" -> {
                        if (i != 0 || size == null) return null
                        val c = listOf("x", "y", "width", "height").map { num(it) ?: return null }
                        val (x, y, w, h) = c
                        if (x < 0 || y < 0 || w < 1 || h < 1 || x + w > size.w + 2 || y + h > size.h + 2) return null
                        px = c
                    }
                    "mirror" -> look = look.mirrored(
                        when ((p["axis"] as? JsonPrimitive)?.contentOrNull) {
                            "horizontal" -> true
                            "vertical" -> false
                            else -> return null
                        },
                    )
                    "rotate" -> {
                        val angle = num("angle") ?: return null
                        if (angle % 90.0 != 0.0) return null
                        look = look.copy(rotation = Math.floorMod(look.rotation + angle.toInt(), 360))
                    }
                    else -> return null
                }
            }
            val (x, y, w, h) = px ?: return look
            size ?: return null
            val a = look.forward((x / size.w).toFloat(), (y / size.h).toFloat())
            val b = look.forward(((x + w) / size.w).toFloat(), ((y + h) / size.h).toFloat())
            fun edge(f: Float) = f.coerceIn(0f, 1f)
            return look.copy(crop = Crop(edge(min(a.first, b.first)), edge(min(a.second, b.second)), edge(max(a.first, b.first)), edge(max(a.second, b.second))))
        }
    }
}

/**
 * The original's size, which crops go by: the camera's, turned like the photo is shown. The photo's own size is that
 * of the edited one, so it only counts while there are no edits. Null: not known, and then nothing can be cropped.
 */
internal fun originalSize(asset: AssetDto, edited: Boolean): PhotoSize? {
    fun size(w: Float?, h: Float?) = if (w != null && h != null && w >= 1 && h >= 1) PhotoSize(w, h) else null
    val exif = asset.exifInfo
    val sideways = exif?.orientation?.trim()?.toIntOrNull() in 5..8
    return size(exif?.exifImageWidth?.toFloat(), exif?.exifImageHeight?.toFloat())?.let { if (sideways) PhotoSize(it.h, it.w) else it }
        ?: if (edited) null else size(asset.width?.toFloat(), asset.height?.toFloat())
}
