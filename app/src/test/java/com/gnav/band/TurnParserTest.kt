package com.gnav.band

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TurnParserTest {

    @Test
    fun parsesEnglishRightTurn() {
        val turn = TurnParser.parse(
            title = "150 m – Turn right onto Main St",
            text = "Main St",
            subText = "6 min (1.8 km) · 14:25 ETA",
            bigText = null
        )
        assertNotNull(turn)
        assertEquals("→", turn!!.arrow)
        assertEquals("150 m", turn.distanceText)
        assertEquals(150, turn.distanceMeters)
        assertEquals("→ 150 m", turn.formatTitle())
        assertEquals("6 min (1.8 km) · 14:25 ETA", turn.etaText)
    }

    @Test
    fun parsesIndonesianLeftTurnWithCommaKm() {
        val turn = TurnParser.parse(
            title = "1,2 km",
            text = "Belok kiri ke Jl. Sudirman",
            subText = "5 mnt · 14:30",
            bigText = null
        )
        assertNotNull(turn)
        assertEquals("←", turn!!.arrow)
        assertEquals("1,2 km", turn.distanceText)
        assertEquals(1200, turn.distanceMeters)
        assertEquals("Belok kiri ke Jl. Sudirman", turn.instruction)
    }

    @Test
    fun detectsRoundaboutAndUTurn() {
        assertEquals("◎", TurnParser.detectArrow("At the roundabout, take 2nd exit"))
        assertEquals("◎", TurnParser.detectArrow("Di bundaran, ambil jalan keluar ke-2"))
        assertEquals("↓", TurnParser.detectArrow("Make a U-turn"))
        assertEquals("↓", TurnParser.detectArrow("Putar balik di persimpangan"))
    }

    @Test
    fun buildsProgressBarAndTripleArrowStyles() {
        val turn = TurnInfo("→", "RIGHT", "200 m", 200, "Jl. Sudirman", "ETA 14:25")
        assertEquals("→→→ 200 m", turn.formatTitle(BandVisualStyle.TRIPLE_ARROW))
        assertEquals("●●●●●●○\nJl. Sudirman\nETA 14:25", turn.formatBody(BandVisualStyle.PROGRESS_BAR))
        assertEquals("KANAN · Jl. Sudirman\nTiba 14:25", turn.formatBody(BandVisualStyle.TRIPLE_ARROW, AppLanguage.INDONESIAN))
    }

    @Test
    fun translatesEnglishMapsToIndonesianWithoutDuplicateLabel() {
        val turn = TurnParser.parse("Head east", "Arrive 8:04 AM", null, null)!!
        assertEquals("↑↑↑ LURUS", turn.formatTitle(BandVisualStyle.TRIPLE_ARROW, AppLanguage.INDONESIAN))
        assertEquals("Arah timur\nTiba 8:04 AM", turn.formatBody(BandVisualStyle.TRIPLE_ARROW, AppLanguage.INDONESIAN))
    }

    @Test
    fun translatesIndonesianMapsToEnglish() {
        val turn = TurnParser.parse("150 m", "Belok kiri ke Jl. Sudirman", "5 mnt · Tiba 14:30", null)!!
        assertEquals("Turn left onto Jl. Sudirman\n5 min · Arrive 14:30", turn.formatBody(BandVisualStyle.MINIMAL, AppLanguage.ENGLISH))
    }

    @Test
    fun returnsNullWhenAllEmpty() {
        assertNull(TurnParser.parse(null, "  ", null, null))
    }
}
