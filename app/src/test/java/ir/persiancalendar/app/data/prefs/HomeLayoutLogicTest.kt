package ir.persiancalendar.app.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutLogicTest {

    @Test
    fun `parseOrder returns default order when blank`() {
        assertEquals(HomeLayoutLogic.defaultOrder, HomeLayoutLogic.parseOrder(""))
        assertEquals(HomeLayoutLogic.defaultOrder, HomeLayoutLogic.parseOrder("   "))
    }

    @Test
    fun `parseOrder preserves valid tokens, deduplicates, and appends missing defaults`() {
        val parsed = HomeLayoutLogic.parseOrder("PRAYER, INVALID, PRAYER, OCCASIONS")
        assertEquals(HomeCardId.PRAYER, parsed[0])
        assertEquals(HomeCardId.OCCASIONS, parsed[1])
        assertEquals(HomeLayoutLogic.defaultOrder.size, parsed.size)
        assertTrue(parsed.containsAll(HomeLayoutLogic.defaultOrder))
    }

    @Test
    fun `moveUp and moveDown respect boundaries`() {
        val order = HomeLayoutLogic.defaultOrder
        assertEquals(order, HomeLayoutLogic.moveUp(order, order.first()))
        assertEquals(order, HomeLayoutLogic.moveDown(order, order.last()))

        val movedUp = HomeLayoutLogic.moveUp(order, order[2])
        assertEquals(order[2], movedUp[1])
        assertEquals(order[1], movedUp[2])

        val movedDown = HomeLayoutLogic.moveDown(order, order[1])
        assertEquals(order[1], movedDown[2])
        assertEquals(order[2], movedDown[1])
    }

    @Test
    fun `parseHidden and serializeHidden roundtrip cleanly`() {
        val raw = "AZKAR, UNKNOWN, BIRTHDAY"
        val hidden = HomeLayoutLogic.parseHidden(raw)
        assertEquals(setOf(HomeCardId.AZKAR, HomeCardId.BIRTHDAY), hidden)
        val roundtrip = HomeLayoutLogic.parseHidden(HomeLayoutLogic.serializeHidden(hidden))
        assertEquals(hidden, roundtrip)
    }

    @Test
    fun `isCardVisible respects both hidden set and feature toggles`() {
        val defaults = AppSettings()
        assertTrue(HomeLayoutLogic.isCardVisible(HomeCardId.FASTING, emptySet(), defaults))
        assertFalse(HomeLayoutLogic.isCardVisible(HomeCardId.FASTING, setOf(HomeCardId.FASTING), defaults))

        val fastingOff = AppSettings(fastingModeEnabled = false, showWeekdayAzkar = false, birthdayCardVisible = false)
        assertFalse(HomeLayoutLogic.isCardVisible(HomeCardId.FASTING, emptySet(), fastingOff))
        assertFalse(HomeLayoutLogic.isCardVisible(HomeCardId.AZKAR, emptySet(), fastingOff))
        assertFalse(HomeLayoutLogic.isCardVisible(HomeCardId.BIRTHDAY, emptySet(), fastingOff))
        assertTrue(HomeLayoutLogic.isCardVisible(HomeCardId.PRAYER, emptySet(), fastingOff))
    }
}
