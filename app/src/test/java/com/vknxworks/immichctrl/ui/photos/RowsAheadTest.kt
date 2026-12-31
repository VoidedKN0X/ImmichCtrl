package com.vknxworks.immichctrl.ui.photos

import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Test

class RowsAheadTest {
    private val rows = RowsAhead()
    private fun ahead(screen: Int) = with(rows) { Density(1f).calculateAheadWindow(screen) }
    private fun behind(screen: Int) = with(rows) { Density(1f).calculateBehindWindow(screen) }

    @Test fun oneScreenAheadAndAQuarterBehind() {
        rows.soon = true
        assertEquals(2_000 to 500, ahead(2_000) to behind(2_000))
    }

    @Test fun onlyWhatIsInSightWhilePicturesComeSlowly() = assertEquals(0 to 0, ahead(2_000) to behind(2_000))

    @Test fun onlyWhatIsInSightWhenDataIsSaved() {
        rows.soon = true
        rows.saving = true
        assertEquals(0 to 0, ahead(2_000) to behind(2_000))
    }
}
