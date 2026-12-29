package com.vknxworks.immichctrl.data.backup

import com.vknxworks.immichctrl.data.api.UploadCheckResultDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A photo only leaves the phone when the server has exactly this file, outside its trash. */
class PhoneCopiesTest {
    private fun has(id: String = "a", trashed: Boolean? = false) = UploadCheckResultDto("1", "reject", "duplicate", id, trashed)

    @Test fun onlyTheExactCopyMayGo() {
        assertNull(PhoneCopies.judge(true, "sha", has(), "a"))
        assertNull(PhoneCopies.judge(true, "sha", has(), null))
    }

    @Test fun editedOrRenumberedStaysWhateverTheServerSays() {
        assertEquals(Stays.CHANGED, PhoneCopies.judge(false, "sha", has(), "a"))
        // Backed up as well, but not the photo it was chosen for.
        assertEquals(Stays.CHANGED, PhoneCopies.judge(true, "sha", has("b"), "a"))
    }

    @Test fun everyOtherAnswerKeepsIt() {
        assertEquals(Stays.UNREADABLE, PhoneCopies.judge(true, null, has(), "a"))
        assertEquals(Stays.SERVER_TRASH, PhoneCopies.judge(true, "sha", has(trashed = true), "a"))
        assertEquals(Stays.NOT_ON_SERVER, PhoneCopies.judge(true, "sha", UploadCheckResultDto("1", "accept"), "a"))
        assertEquals(Stays.NOT_ON_SERVER, PhoneCopies.judge(true, "sha", UploadCheckResultDto("1", "reject", "unsupported-format"), "a"))
        assertEquals(Stays.NOT_ON_SERVER, PhoneCopies.judge(true, "sha", null, "a"))
        assertEquals(Stays.NOT_ON_SERVER, PhoneCopies.judge(true, "sha", has(id = ""), "a"))
    }

    /** The note that it is backed up goes when the server says it isn't, and only then: an edited photo's note is needed to stack it. */
    @Test fun onlyTheServersNoTakesTheNoteAway() {
        assertEquals(setOf(Stays.NOT_ON_SERVER, Stays.SERVER_TRASH), Stays.entries.filter { it.notBackedUp }.toSet())
    }

    @Test fun aPhotoOnlyOnThePhoneMustBeTheOneOnScreen() {
        assertTrue(PhoneCopies.sameAsShown("a.jpg", 5, 9, "a.jpg", 5, 9))
        assertFalse(PhoneCopies.sameAsShown("b.jpg", 5, 9, "a.jpg", 5, 9))
        assertFalse(PhoneCopies.sameAsShown("a.jpg", 6, 9, "a.jpg", 5, 9))
        assertFalse(PhoneCopies.sameAsShown("a.jpg", 5, 8, "a.jpg", 5, 9))
        assertFalse(PhoneCopies.sameAsShown("a.jpg", 5, 9, null, null, 9))
    }
}
