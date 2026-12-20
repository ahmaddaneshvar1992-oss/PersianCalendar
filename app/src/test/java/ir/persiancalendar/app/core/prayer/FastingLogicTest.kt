package ir.persiancalendar.app.core.prayer

import ir.persiancalendar.app.core.calendar.CalendarConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class FastingLogicTest {

    private val sampleToday = PrayerTimes(
        imsak = 4.5,      // 04:30
        fajr = 4.75,      // 04:45
        sunrise = 6.1,
        dhuhr = 12.2,
        asr = 15.6,
        sunset = 18.25,
        maghrib = 18.5,   // 18:30
        isha = 19.6,
        midnight = 23.6
    )

    private val sampleTomorrow = sampleToday.copy(imsak = 4.5)

    @Test
    fun `before imsak phase computes remaining minutes and progress`() {
        val snap = FastingLogic.compute(
            now = LocalDateTime.of(2025, 4, 7, 3, 30),
            todayTimes = sampleToday,
            tomorrowTimes = sampleTomorrow
        )
        assertEquals(FastingLogic.FastingPhase.BEFORE_IMSAK, snap.phase)
        assertEquals(60, snap.remainingMinutes)
        assertTrue(snap.progress in 0f..1f)
    }

    @Test
    fun `imsak to fajr phase triggers between imsak and fajr`() {
        val snap = FastingLogic.compute(
            now = LocalDateTime.of(2025, 4, 7, 4, 35),
            todayTimes = sampleToday,
            tomorrowTimes = sampleTomorrow
        )
        assertEquals(FastingLogic.FastingPhase.IMSAK_TO_FAJR, snap.phase)
        assertEquals(10, snap.remainingMinutes)
        assertTrue(snap.progress in 0f..1f)
    }

    @Test
    fun `fasting to iftar phase runs during daytime`() {
        val snap = FastingLogic.compute(
            now = LocalDateTime.of(2025, 4, 7, 12, 0),
            todayTimes = sampleToday,
            tomorrowTimes = sampleTomorrow
        )
        assertEquals(FastingLogic.FastingPhase.FASTING_TO_IFTAR, snap.phase)
        assertEquals(390, snap.remainingMinutes)
        assertTrue(snap.progress > 0.4f && snap.progress < 0.7f)
    }

    @Test
    fun `after iftar phase counts to tomorrow imsak`() {
        val snap = FastingLogic.compute(
            now = LocalDateTime.of(2025, 4, 7, 20, 0),
            todayTimes = sampleToday,
            tomorrowTimes = sampleTomorrow
        )
        assertEquals(FastingLogic.FastingPhase.AFTER_IFTAR, snap.phase)
        // 4h to midnight + 4.5h to imsak = 8.5h = 510 minutes
        assertEquals(510, snap.remainingMinutes)
        assertTrue(snap.progress in 0f..1f)
    }

    @Test
    fun `special fasting day label detects ramadan, ayyam al bidh, and monday or thursday`() {
        // Find a Ramadan date, an Ayyam al-Bidh date outside Ramadan, and a Monday/Thursday outside both
        val ramadanDay = (0..400).asSequence()
            .map { LocalDate.of(2025, 1, 1).plusDays(it.toLong()) }
            .first { CalendarConverter.gregorianToHijri(it.year, it.monthValue, it.dayOfMonth).month == 9 }
        assertTrue(FastingLogic.specialFastingDayLabel(ramadanDay)!!.contains("رمضان"))

        val bidhDay = (0..400).asSequence()
            .map { LocalDate.of(2025, 4, 1).plusDays(it.toLong()) }
            .first {
                val h = CalendarConverter.gregorianToHijri(it.year, it.monthValue, it.dayOfMonth)
                h.month != 9 && h.day in 13..15
            }
        assertTrue(FastingLogic.specialFastingDayLabel(bidhDay)!!.contains("ایام‌البیض"))

        val mondayNormal = (0..400).asSequence()
            .map { LocalDate.of(2025, 4, 1).plusDays(it.toLong()) }
            .first {
                val h = CalendarConverter.gregorianToHijri(it.year, it.monthValue, it.dayOfMonth)
                h.month != 9 && h.day !in 13..15 && it.dayOfWeek == java.time.DayOfWeek.MONDAY
            }
        assertNotNull(FastingLogic.specialFastingDayLabel(mondayNormal))

        val wednesdayNormal = (0..400).asSequence()
            .map { LocalDate.of(2025, 4, 1).plusDays(it.toLong()) }
            .first {
                val h = CalendarConverter.gregorianToHijri(it.year, it.monthValue, it.dayOfMonth)
                h.month != 9 && h.day !in 13..15 && it.dayOfWeek == java.time.DayOfWeek.WEDNESDAY
            }
        assertNull(FastingLogic.specialFastingDayLabel(wednesdayNormal))
    }

    @Test
    fun `format remaining formats hours and minutes in persian digits`() {
        val text = FastingLogic.formatRemaining(135, persianDigits = true)
        assertTrue(text.contains("۲"))
        assertTrue(text.contains("۱۵"))
    }
}
