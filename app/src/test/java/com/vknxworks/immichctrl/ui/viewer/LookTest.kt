package com.vknxworks.immichctrl.ui.viewer

import com.vknxworks.immichctrl.data.api.ApiJson
import com.vknxworks.immichctrl.data.api.AssetDto
import com.vknxworks.immichctrl.data.api.EditDto
import com.vknxworks.immichctrl.data.api.EditsDto
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** The photo editor starts from the edits a photo has, and never takes ones it can't read for none: saving replaces them all. */
class LookTest {
    private val size = PhotoSize(4000f, 3000f)
    private fun edits(json: String): List<EditDto> = ApiJson.decodeFromString(json)
    private val crop = """{"action":"crop","parameters":{"x":100,"y":51,"width":1201,"height":777}}"""

    private fun mirror(axis: String) = """{"action":"mirror","parameters":{"axis":"$axis"}}"""
    private fun rotate(angle: Any) = """{"action":"rotate","parameters":{"angle":$angle}}"""

    @Test fun whatIsThereComesBackTheSame() {
        assertEquals(Look(), Look.read(emptyList(), size))
        assertTrue(Look().edits(size).isEmpty())
        for (angle in listOf(0, 90, 180, 270)) for (h in listOf(true, false)) for (v in listOf(true, false)) {
            val parts = listOfNotNull(crop, mirror("horizontal").takeIf { h }, mirror("vertical").takeIf { v }, rotate(angle).takeIf { angle != 0 })
            val json = parts.joinToString(",", "[", "]")
            assertEquals(json, ApiJson.parseToJsonElement(json), JsonArray(Look.read(edits(json), size)!!.edits(size)))
        }
    }

    @Test fun aMirrorAfterATurnGoesByTheOtherAxis() {
        val side = Look.read(edits("[${rotate(90)},${mirror("horizontal")}]"), size)!!
        assertEquals(Look(rotation = 90, flipY = true), side)
        val over = Look.read(edits("[${rotate(180)},${mirror("horizontal")}]"), size)!!
        assertEquals(Look(rotation = 180, flipX = true), over)
        // Mirrored left to right twice: as it was.
        assertEquals(Look(rotation = 270), Look(rotation = 270).mirrored(true).mirrored(true))
    }

    @Test fun aSmallCropIsntLost() {
        val json = """[{"action":"crop","parameters":{"x":3,"y":0,"width":3997,"height":3000}}]"""
        assertEquals(ApiJson.parseToJsonElement(json), JsonArray(Look.read(edits(json), size)!!.edits(size)))
    }

    @Test fun whatItDoesntKnowIsntNoEdits() {
        listOf(
            """[{"action":"filter","parameters":{}}]""",
            "[${rotate(45)}]",
            """[{"action":"rotate","parameters":{}}]""",
            """[{"action":"rotate","parameters":[]}]""",
            "[${mirror("both")}]",
            """[{"action":"crop","parameters":{"x":1,"y":1,"width":10}}]""",
            """[{"action":"crop","parameters":{"x":3000,"y":0,"width":1200,"height":10}}]""",
            "[${mirror("vertical")},$crop]",
        ).forEach { assertNull(it, Look.read(edits(it), size)) }
        assertNull(Look.read(edits("[$crop]"), null))
        // Turned and mirrored can be read without the size.
        assertEquals(Look(rotation = 90), Look.read(edits("[${rotate(90)}]"), null))
        assertThrows(SerializationException::class.java) { ApiJson.decodeFromString<EditsDto>("""{"assetId":"a"}""") }
    }

    @Test fun withoutTheSizeNothingIsCropped() {
        assertEquals(1, Look(rotation = 90, crop = Crop(0.1f, 0.1f, 0.5f, 0.5f)).edits(null).size)
    }

    @Test fun aCropGoesByTheOriginal() {
        fun asset(extra: String) = ApiJson.decodeFromString<AssetDto>("""{"id":"a","type":"IMAGE"$extra}""")
        val exif = asset(""","width":10,"height":20,"exifInfo":{"exifImageWidth":4000,"exifImageHeight":3000,"orientation":"6"}""")
        assertEquals(PhotoSize(3000f, 4000f), originalSize(exif, edited = true))
        val own = asset(""","width":10,"height":20""")
        assertEquals(PhotoSize(10f, 20f), originalSize(own, edited = false))
        // Its own size is that of the edited photo.
        assertNull(originalSize(own, edited = true))
        assertNull(originalSize(asset(""), edited = false))
    }
}
