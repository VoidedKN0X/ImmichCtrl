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

    @Test fun aPersonSaysWithWhomItIsShared() {
        val p = ApiJson.decodeFromString(PersonDto.serializer(), """{"id":"p","name":"Sam","sharedBy":[],"sharedWith":[{"id":"u","name":null,"email":"alice@example.org","role":"admin","avatarColor":"red"}],"otherPeople":[{"sharedById":"u","name":null,"birthDate":null,"role":"read"}]}""")
        assertEquals("alice@example.org" to "admin", p.sharedWith.single().let { it.shown to it.role })
        // A server before 4 says nothing about it, and one that says null isn't a crash.
        assertEquals(0, ApiJson.decodeFromString(PersonDto.serializer(), """{"id":"p","name":"Sam","sharedBy":null}""").sharedBy.size)
    }

    /** Either the people by name or the word for everybody, never both and never neither. */
    @Test fun sharingNamesThePeopleOrSaysEverybody() {
        assertEquals("""{"personIds":["p"],"sharedWithIds":["u"],"role":"read"}""", shareBody(listOf("p"), "u", "read").toString())
        assertEquals("""{"type":"everyone","sharedWithIds":["u"],"role":"write"}""", shareBody(null, "u", "write").toString())
    }
}
