package ir.persiancalendar.app.data.model

import ir.persiancalendar.app.core.calendar.CalendarConverter
import ir.persiancalendar.app.data.db.EventEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class EventCountdownCalculatorTest {

    private val tehran: ZoneId = ZoneId.of("Asia/Tehran")

    private fun eventOn(
        jy: Int,
        jm: Int,
        jd: Int,
        hour: Int = -1,
        minute: Int = 0,
        repeat: RepeatType = RepeatType.NONE,
        category: EventCategory = EventCategory.GENERAL
    ): EventEntity {
        val g = CalendarConverter.jalaliToGregorian(jy, jm, jd)
        return EventEntity(
            id = 1L,
            title = "رویداد آزمایشی",
            jy = jy,
            jm = jm,
            jd = jd,
            gy = g.year,
            gm = g.month,
            gd = g.day,
            hour = hour,
            minute = minute,
            repeatType = repeat.ordinal,
            category = category.ordinal,
            isPinned = true
        )
    }

    private fun zdt(jy: Int, jm: Int, jd: Int, hour: Int = 10, minute: Int = 0): ZonedDateTime {
        val g = CalendarConverter.jalaliToGregorian(jy, jm, jd)
        return ZonedDateTime.of(g.year, g.month, g.day, hour, minute, 0, 0, tehran)
    }

    @Test
    fun `one-time event in past returns null`() {
        val ev = eventOn(1404, 1, 10)
        val now = zdt(1404, 1, 15)
        assertNull(EventCountdownCalculator.compute(now, ev))
    }

    @Test
    fun `one-time future event decomposes days hours minutes`() {
        val ev = eventOn(1404, 2, 10, hour = 14, minute = 30)
        val now = zdt(1404, 2, 8, hour = 12, minute = 0)
        val c = EventCountdownCalculator.compute(now, ev)
        assertNotNull(c)
        assertFalse(c!!.isToday)
        assertEquals(2L, c.days)
        assertEquals(2L, c.hours)
        assertEquals(30L, c.minutes)
        assertTrue(c.progress in 0f..1f)
    }

    @Test
    fun `yearly event clamps esfand 30 to 29 in non-leap year`() {
        // 1403 کبیسه است؛ 1404 غیرکبیسه
        val ev = eventOn(1403, 12, 30, repeat = RepeatType.YEARLY, category = EventCategory.BIRTHDAY)
        val now = zdt(1404, 11, 1, hour = 8, minute = 0)
        val c = EventCountdownCalculator.compute(now, ev)
        assertNotNull(c)
        assertEquals(1404, c!!.targetJalali.year)
        assertEquals(12, c.targetJalali.month)
        assertEquals(29, c.targetJalali.day)
    }

    @Test
    fun `monthly event rolls to next month when day passed and clamps short months`() {
        val anchor = LocalDate.of(2025, 1, 31)
        val j = CalendarConverter.gregorianToJalali(anchor.year, anchor.monthValue, anchor.dayOfMonth)
        val ev = EventEntity(
            id = 2L,
            title = "قسط ماهانه",
            jy = j.year,
            jm = j.month,
            jd = j.day,
            gy = anchor.year,
            gm = anchor.monthValue,
            gd = anchor.dayOfMonth,
            repeatType = RepeatType.MONTHLY.ordinal,
            category = EventCategory.BILL_MEETING.ordinal,
            isPinned = true
        )
        val now = ZonedDateTime.of(2025, 2, 10, 9, 0, 0, 0, tehran)
        val c = EventCountdownCalculator.compute(now, ev)
        assertNotNull(c)
        assertEquals(LocalDate.of(2025, 2, 28), c!!.targetDate)
    }

    @Test
    fun `daily and weekly events advance to next occurrence after event hour`() {
        val dailyEv = eventOn(1404, 1, 1, hour = 9, minute = 0, repeat = RepeatType.DAILY)
        val afterHour = zdt(1404, 1, 5, hour = 10, minute = 0)
        val dailyState = EventCountdownCalculator.compute(afterHour, dailyEv)
        assertNotNull(dailyState)
        assertFalse(dailyState!!.isToday)
        assertEquals(23L, dailyState.hours)

        val weeklyEv = eventOn(1404, 1, 1, hour = 9, minute = 0, repeat = RepeatType.WEEKLY)
        val weeklyState = EventCountdownCalculator.compute(zdt(1404, 1, 2, hour = 9, minute = 0), weeklyEv)
        assertNotNull(weeklyState)
        assertEquals(6L, weeklyState!!.days)
    }

    @Test
    fun `event category presets map from ordinal safely`() {
        assertEquals(EventCategory.BIRTHDAY, EventCategory.fromOrdinal(EventCategory.BIRTHDAY.ordinal))
        assertEquals(RepeatType.YEARLY, EventCategory.BIRTHDAY.defaultRepeat)
        assertTrue(EventCategory.BILL_MEETING.defaultPinned)
        assertEquals(EventCategory.GENERAL, EventCategory.fromOrdinal(999))
    }
}
