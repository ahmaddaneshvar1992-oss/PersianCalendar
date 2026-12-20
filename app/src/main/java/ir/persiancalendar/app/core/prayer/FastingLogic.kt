package ir.persiancalendar.app.core.prayer

import ir.persiancalendar.app.core.calendar.CalendarConverter
import ir.persiancalendar.app.core.calendar.PersianText
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * منطق محض حالت روزه‌داری: محاسبه زمان امساک، افطار، شمارش معکوس و وضعیت معنوی روز.
 */
object FastingLogic {

    enum class FastingPhase(val title: String, val targetLabel: String) {
        BEFORE_IMSAK("پیش از امساک", "مانده تا امساک"),
        IMSAK_TO_FAJR("وقت امساک (نزدیک اذان صبح)", "مانده تا اذان صبح"),
        FASTING_TO_IFTAR("در حال روزه‌داری", "مانده تا افطار (مغرب)"),
        AFTER_IFTAR("پس از افطار", "مانده تا امساک فردا")
    }

    data class FastingSnapshot(
        val phase: FastingPhase,
        val imsakHour: Double,
        val fajrHour: Double,
        val iftarHour: Double,
        val remainingMinutes: Int,
        val progress: Float,
        val specialDayBadge: String?
    )

    fun compute(
        now: LocalDateTime,
        todayTimes: PrayerTimes,
        tomorrowTimes: PrayerTimes
    ): FastingSnapshot {
        val nowH = now.hour + now.minute / 60.0 + now.second / 3600.0
        val imsak = todayTimes.imsak
        val fajr = todayTimes.fajr
        val maghrib = todayTimes.maghrib

        val phase: FastingPhase
        val remHours: Double
        val progress: Float

        when {
            nowH < imsak -> {
                phase = FastingPhase.BEFORE_IMSAK
                remHours = (imsak - nowH).coerceAtLeast(0.0)
                val nightSpan = imsak.coerceAtLeast(0.5)
                progress = (nowH / nightSpan).toFloat().coerceIn(0f, 1f)
            }
            nowH < fajr -> {
                phase = FastingPhase.IMSAK_TO_FAJR
                remHours = (fajr - nowH).coerceAtLeast(0.0)
                val span = (fajr - imsak).coerceAtLeast(0.05)
                progress = ((nowH - imsak) / span).toFloat().coerceIn(0f, 1f)
            }
            nowH < maghrib -> {
                phase = FastingPhase.FASTING_TO_IFTAR
                remHours = (maghrib - nowH).coerceAtLeast(0.0)
                val span = (maghrib - fajr).coerceAtLeast(1.0)
                progress = ((nowH - fajr) / span).toFloat().coerceIn(0f, 1f)
            }
            else -> {
                phase = FastingPhase.AFTER_IFTAR
                val tomorrowImsak = tomorrowTimes.imsak
                remHours = ((24.0 - nowH) + tomorrowImsak).coerceAtLeast(0.0)
                val totalNight = ((24.0 - maghrib) + tomorrowImsak).coerceAtLeast(1.0)
                progress = ((nowH - maghrib) / totalNight).toFloat().coerceIn(0f, 1f)
            }
        }

        val remMinutes = kotlin.math.ceil(remHours * 60.0 - 1e-6).toInt().coerceAtLeast(0)
        return FastingSnapshot(
            phase = phase,
            imsakHour = imsak,
            fajrHour = fajr,
            iftarHour = maghrib,
            remainingMinutes = remMinutes,
            progress = progress,
            specialDayBadge = specialFastingDayLabel(now.toLocalDate())
        )
    }

    /** تشخیص مناسبت مستحب/واجب روزه‌داری در روز جاری */
    fun specialFastingDayLabel(date: LocalDate): String? {
        val h = CalendarConverter.gregorianToHijri(date.year, date.monthValue, date.dayOfMonth)
        return when {
            h.month == 9 -> "ماه مبارک رمضان"
            h.month in 1..12 && h.day in 13..15 -> "ایام‌البیض (${PersianText.toPersianDigits(h.day.toString())} ${PersianText.hijriMonths.getOrElse(h.month - 1) { "" }})"
            date.dayOfWeek == DayOfWeek.MONDAY -> "دوشنبه (روزه مستحب)"
            date.dayOfWeek == DayOfWeek.THURSDAY -> "پنجشنبه (روزه مستحب)"
            else -> null
        }
    }

    fun formatRemaining(minutes: Int, persianDigits: Boolean): String {
        val h = minutes / 60
        val m = minutes % 60
        val raw = when {
            h > 0 && m > 0 -> "$h ساعت و $m دقیقه"
            h > 0 -> "$h ساعت"
            else -> "$m دقیقه"
        }
        return if (persianDigits) PersianText.toPersianDigits(raw) else raw
    }
}
