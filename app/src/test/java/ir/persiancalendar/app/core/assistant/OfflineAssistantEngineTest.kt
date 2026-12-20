package ir.persiancalendar.app.core.assistant

import ir.persiancalendar.app.core.calendar.JalaliDate
import ir.persiancalendar.app.core.events.Occasion
import ir.persiancalendar.app.core.prayer.Cities
import ir.persiancalendar.app.core.prayer.PrayerMethod
import ir.persiancalendar.app.data.model.EventCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class OfflineAssistantEngineTest {

    private fun baseContext(now: ZonedDateTime = ZonedDateTime.of(2026, 3, 25, 10, 0, 0, 0, ZoneId.of("Asia/Tehran"))) =
        OfflineAssistantEngine.AssistantContext(
            now = now,
            defaultCityIndex = 0, // Tehran
            prayerMethod = PrayerMethod.TEHRAN,
            persianDigits = true,
            occasionsProvider = { j, _ ->
                if (j.month == 1 && j.day == 12) listOf(Occasion("روز جمهوری اسلامی", true))
                else emptyList()
            },
            isHolidayProvider = { j, g -> g.dayOfWeek == DayOfWeek.FRIDAY || (j.month == 1 && j.day == 12) },
            qamarProvider = { j -> if (j.month == 1 && j.day == 8) "ورود ماه به برج عقرب ساعت ۱۲:۳۰" else null },
            ayyamProvider = { _, _ -> null },
            azkarProvider = { "یا قاضی الحاجات" }
        )

    @Test
    fun `normalizes arabic characters and persian digits`() {
        val norm = OfflineAssistantEngine.normalize("يادآورِ كلاسِ ساعت ۱۰:۳۰")
        assertEquals("یاداور کلاس ساعت 10:30", norm)
    }

    @Test
    fun `converts explicit jalali date to gregorian and hijri`() {
        val reply = OfflineAssistantEngine.respond("تبدیل ۱ فروردین ۱۴۰۵ به میلادی", baseContext())
        assertEquals(OfflineAssistantEngine.IntentKind.DATE_CONVERT, reply.intent)
        assertTrue(reply.highlights.any { it.first == "میلادی" && it.second.contains("مارس") })
    }

    @Test
    fun `detects leap year correctly`() {
        val leap = OfflineAssistantEngine.respond("آیا سال ۱۴۰۳ کبیسه است؟", baseContext())
        assertEquals(OfflineAssistantEngine.IntentKind.LEAP_YEAR, leap.intent)
        assertTrue(leap.text.contains("کبیسه است"))

        val nonLeap = OfflineAssistantEngine.respond("سال ۱۴۰۵ کبیسه است؟", baseContext())
        assertTrue(nonLeap.text.contains("کبیسه نیست"))
    }

    @Test
    fun `remembers city across follow up prayer question`() {
        val mashhadIdx = Cities.list.indexOfFirst { it.name == "مشهد" }
        assertTrue(mashhadIdx >= 0)
        val first = OfflineAssistantEngine.respond("اذان ظهر مشهد", baseContext())
        assertEquals(OfflineAssistantEngine.IntentKind.PRAYER, first.intent)
        assertEquals(mashhadIdx, first.newState.lastCityIndex)
        assertTrue(first.text.contains("مشهد"))

        val followUp = OfflineAssistantEngine.respond("مغربش چطور؟", baseContext(), first.newState)
        assertEquals(OfflineAssistantEngine.IntentKind.PRAYER, followUp.intent)
        assertTrue(followUp.text.contains("مشهد"))
        assertTrue(followUp.text.contains("اذان مغرب"))
    }

    @Test
    fun `parses natural language event creation draft`() {
        val reply = OfflineAssistantEngine.respond("ثبت رویداد تولد علی فردا ساعت ۱۸", baseContext())
        assertEquals(OfflineAssistantEngine.IntentKind.CREATE_EVENT, reply.intent)
        val create = reply.actions.filterIsInstance<OfflineAssistantEngine.AssistantAction.CreateEvent>().firstOrNull()
        assertNotNull(create)
        val draft = create!!.draft
        assertEquals(LocalDate.of(2026, 3, 26), draft.gregorian)
        assertEquals(18, draft.hour)
        assertEquals(EventCategory.BIRTHDAY, draft.category)
        assertTrue(draft.title.contains("تولد علی"))
    }

    @Test
    fun `finds next qamar dar aqrab period`() {
        val reply = OfflineAssistantEngine.respond("قمر در عقرب بعدی کی هست؟", baseContext())
        assertEquals(OfflineAssistantEngine.IntentKind.QAMAR, reply.intent)
        assertTrue(reply.text.contains("فروردین"))
    }
}
