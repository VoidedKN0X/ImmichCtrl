package com.vknxworks.immichctrl.data.api

import kotlinx.serialization.json.JsonNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Answers of Immich 4: fields that are gone, null or new, and values this app doesn't know. */
class Immich4AnswersTest {
    @Test fun aSearchAnswerWithoutAlbumsFacetsAndTotal() {
        val r = ApiJson.decodeFromString(
            SearchResponseDto.serializer(),
            """{"assets":{"count":1,"items":[{"id":"a","type":"IMAGE","duration":null,"width":null,"stack":null,"libraryId":null,"people":[{"id":"p","name":null,"thumbnailPath":null}]}],"nextCursor":"c","nextPage":"2"}}""",
        )
        assertEquals(listOf("a"), r.assets.items.map { it.id })
        assertEquals("2", r.assets.nextPage)
        assertEquals("", r.assets.items[0].people!![0].name)
    }

    @Test fun textsThatAreNullNow() {
        val a = ApiJson.decodeFromString(AlbumDto.serializer(), """{"id":"a","albumName":"Trip","description":null,"albumThumbnailAssetId":null,"isPinned":true,"albumUsers":[{"role":"steward","user":{"id":"u","name":null,"email":null,"profileImagePath":null}}]}""")
        assertEquals("", a.description)
        assertEquals("steward", a.albumUsers[0].role)
        assertEquals("", ApiJson.decodeFromString(UserMeDto.serializer(), """{"id":"u","name":null,"email":null,"profileImagePath":null}""").name)
        assertEquals("", ApiJson.decodeFromString(PartnerDto.serializer(), """{"id":"u","name":null,"email":null,"profileImagePath":null,"inTimeline":true}""").email)
        assertEquals("", ApiJson.decodeFromString(LoginResponse.serializer(), """{"accessToken":"t","userId":"u","userEmail":null,"name":null}""").name)
    }

    @Test fun aNewKindOfVisibilityOrFieldIsNoCrash() {
        val b = ApiJson.decodeFromString(TimeBucketAssetsDto.serializer(), """{"id":["a"],"isImage":[true],"visibility":["shelved"],"duration":[null],"ratio":[1.5],"somethingNew":[{"x":1}],"fileCreatedAt":["2026-12-25T10:00:00.000Z"]}""")
        assertEquals("shelved", b.toAssets().single().visibility)
        assertEquals("v5.1.0", ApiJson.decodeFromString(ServerVersionDto.serializer(), """{"major":5,"minor":1,"patch":0,"prerelease":"rc.1"}""").toString())
    }

    @Test fun anEmptiedTextIsNullFrom4On() {
        assertEquals("", textOrNull("", 3))
        assertEquals(JsonNull, textOrNull("", 4))
        assertEquals("x", textOrNull("x", 5))
        assertNull(obj("description" to null)["description"])
        assertEquals(JsonNull, obj("description" to textOrNull("", 4))["description"])
    }
}
