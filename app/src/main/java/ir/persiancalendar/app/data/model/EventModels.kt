package ir.persiancalendar.app.data.model

import ir.persiancalendar.app.core.calendar.CalendarConverter
import ir.persiancalendar.app.core.calendar.JalaliDate
import ir.persiancalendar.app.data.db.EventEntity
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

/** دسته‌بندی رویدادها با الگوهای آماده */
enum class EventCategory(
    val label: String,
    val suggestedTitle: String,
    val defaultRepeat: RepeatType,
    val defaultColorIndex: Int,
    val defaultReminder: ReminderOption,
    val defaultPinned: Boolean
) {
    GENERAL(
        label = "شخصی",
        suggestedTitle = "",
        defaultRepeat = RepeatType.NONE,
        defaultColorIndex = 0,
        defaultReminder = ReminderOption.MIN_10,
        defaultPinned = false
    ),
    BIRTHDAY(
        label = "تولد",
        suggestedTitle = "تولد ",
        defaultRepeat = RepeatType.YEARLY,
        defaultColorIndex = 5,
        defaultReminder = ReminderOption.DAY_1,
        defaultPinned = true
    ),
    ANNIVERSARY(
        label = "سالگرد",
        suggestedTitle = "سالگرد ",
        defaultRepeat = RepeatType.YEARLY,
        defaultColorIndex = 3,
        defaultReminder = ReminderOption.DAY_1,
        defaultPinned = true
    ),
    BILL_MEETING(
        label = "قسط / قرار",
        suggestedTitle = "پرداخت قسط ",
        defaultRepeat = RepeatType.MONTHLY,
        defaultColorIndex = 1,
        defaultReminder = ReminderOption.HOUR_1,
        defaultPinned = true
    ),
    TRAVEL(
        label = "سفر",
        suggestedTitle = "سفر به ",
        defaultRepeat = RepeatType.NONE,
        defaultColorIndex = 2,
        defaultReminder = ReminderOption.DAY_1,
        defaultPinned = true
    );

    companion object {
        fun fromOrdinal(i: Int) = entries.getOrElse(i) { GENERAL }
    }
}

/** نوع تکرار رویداد */
enum class RepeatType(val label: String) {
    NONE("بدون تکرار"),
    DAILY("هر روز"),
    WEEKLY("هر هفته"),
    MONTHLY("هر ماه (میلادی)"),
    YEARLY("هر سال (شمسی)");

    companion object {
        fun fromOrdinal(i: Int) = entries.getOrElse(i) { NONE }
    }
}

/** فاصله یادآوری قبل از زمان رویداد (دقیقه)؛ null = بدون یادآوری */
enum class ReminderOption(val label: String, val minutesBefore: Int) {
    NONE("بدون یادآوری", -1),
    AT_TIME("به‌موقع", 0),
    MIN_10("۱۰ دقیقه قبل", 10),
    MIN_30("۳۰ دقیقه قبل", 30),
    HOUR_1("۱ ساعت قبل", 60),
    DAY_1("۱ روز قبل", 24 * 60);

    companion object {
        fun fromMinutes(m: Int) = entries.firstOrNull { it.minutesBefore == m } ?: NONE
    }
}

/**
 * محاسبه زمان بعدی وقوع یک رویداد (بر اساس تاریخ میلادی لنگرگاه و نوع تکرار).
 */
object EventRepetition {

    /** آیا رویداد در تاریخ میلادی داده‌شده رخ می‌دهد؟ */
    fun occursOn(
        anchorGregorian: LocalDate,
        anchorJalali: JalaliDate,
        repeat: RepeatType,
        target: LocalDate
    ): Boolean {
        if (target.isBefore(anchorGregorian)) return false
        return when (repeat) {
            RepeatType.NONE -> target == anchorGregorian
            RepeatType.DAILY -> true
            RepeatType.WEEKLY -> target.dayOfWeek == anchorGregorian.dayOfWeek
            RepeatType.MONTHLY -> target.dayOfMonth == anchorGregorian.dayOfMonth
            RepeatType.YEARLY -> {
                val tj = CalendarConverter
                    .gregorianToJalali(target.year, target.monthValue, target.dayOfMonth)
                tj.month == anchorJalali.month && tj.day == anchorJalali.day
            }
        }
    }
}

/**
 * محاسبه‌گر شمارش معکوس برای رویدادهای سنجاق‌شده (تولد، سالگرد، سفر، قسط و غیره).
 */
object EventCountdownCalculator {

    data class CountdownState(
        val event: EventEntity,
        val targetDate: LocalDate,
        val targetJalali: JalaliDate,
        val isToday: Boolean,
        val days: Long,
        val hours: Long,
        val minutes: Long,
        val remainingMillis: Long,
        val progress: Float
    )

    fun compute(now: ZonedDateTime, event: EventEntity): CountdownState? {
        val anchorG = runCatching { LocalDate.of(event.gy, event.gm, event.gd) }.getOrNull() ?: return null
        val anchorJ = CalendarConverter.gregorianToJalali(anchorG.year, anchorG.monthValue, anchorG.dayOfMonth)
        val repeat = RepeatType.fromOrdinal(event.repeatType)
        val today = now.toLocalDate()
        val zone = now.zone

        val nextDate: LocalDate = when (repeat) {
            RepeatType.NONE -> {
                if (anchorG.isBefore(today)) return null
                anchorG
            }
            RepeatType.DAILY -> {
                val base = if (today.isBefore(anchorG)) anchorG else today
                if (event.hour >= 0 && base == today) {
                    val targetAt = base.atTime(event.hour.coerceIn(0, 23), event.minute.coerceIn(0, 59)).atZone(zone)
                    if (targetAt.isBefore(now)) base.plusDays(1) else base
                } else base
            }
            RepeatType.WEEKLY -> {
                var cand = if (today.isBefore(anchorG)) anchorG else today
                while (cand.dayOfWeek != anchorG.dayOfWeek) {
                    cand = cand.plusDays(1)
                }
                if (event.hour >= 0 && cand == today) {
                    val targetAt = cand.atTime(event.hour.coerceIn(0, 23), event.minute.coerceIn(0, 59)).atZone(zone)
                    if (targetAt.isBefore(now)) cand = cand.plusWeeks(1)
                }
                cand
            }
            RepeatType.MONTHLY -> {
                var ym = java.time.YearMonth.from(if (today.isBefore(anchorG)) anchorG else today)
                fun dateInYm(m: java.time.YearMonth): LocalDate =
                    m.atDay(anchorG.dayOfMonth.coerceAtMost(m.lengthOfMonth()))
                var cand = dateInYm(ym)
                if (cand.isBefore(today) || cand.isBefore(anchorG)) {
                    ym = ym.plusMonths(1)
                    cand = dateInYm(ym)
                }
                if (event.hour >= 0 && cand == today) {
                    val targetAt = cand.atTime(event.hour.coerceIn(0, 23), event.minute.coerceIn(0, 59)).atZone(zone)
                    if (targetAt.isBefore(now)) {
                        ym = ym.plusMonths(1)
                        cand = dateInYm(ym)
                    }
                }
                cand
            }
            RepeatType.YEARLY -> {
                val baseDate = if (today.isBefore(anchorG)) anchorG else today
                val baseJ = CalendarConverter.gregorianToJalali(baseDate.year, baseDate.monthValue, baseDate.dayOfMonth)
                var jYear = baseJ.year
                fun dateInJalaliYear(jy: Int): LocalDate {
                    val d = anchorJ.day.coerceAtMost(CalendarConverter.jalaliMonthLength(jy, anchorJ.month))
                    val g = CalendarConverter.jalaliToGregorian(jy, anchorJ.month, d)
                    return LocalDate.of(g.year, g.month, g.day)
                }
                var cand = dateInJalaliYear(jYear)
                if (cand.isBefore(today) || cand.isBefore(anchorG)) {
                    jYear += 1
                    cand = dateInJalaliYear(jYear)
                }
                if (event.hour >= 0 && cand == today) {
                    val targetAt = cand.atTime(event.hour.coerceIn(0, 23), event.minute.coerceIn(0, 59)).atZone(zone)
                    if (targetAt.isBefore(now)) {
                        jYear += 1
                        cand = dateInJalaliYear(jYear)
                    }
                }
                cand
            }
        }

        val targetJ = CalendarConverter.gregorianToJalali(nextDate.year, nextDate.monthValue, nextDate.dayOfMonth)
        val isToday = nextDate == today
        val targetZdt = if (event.hour >= 0) {
            nextDate.atTime(event.hour.coerceIn(0, 23), event.minute.coerceIn(0, 59)).atZone(zone)
        } else {
            nextDate.atStartOfDay(zone)
        }

        val remaining = Duration.between(now, targetZdt)
        val remMs = if (remaining.isNegative) 0L else remaining.toMillis()
        val days = remMs / 86_400_000L
        val hours = (remMs % 86_400_000L) / 3_600_000L
        val minutes = (remMs % 3_600_000L) / 60_000L

        val progress = when {
            isToday && (event.hour < 0 || remaining.isNegative) -> 1f
            else -> {
                val totalSpanDays = when (repeat) {
                    RepeatType.DAILY -> 1L
                    RepeatType.WEEKLY -> 7L
                    RepeatType.MONTHLY -> 30L
                    RepeatType.YEARLY -> 365L
                    RepeatType.NONE -> Duration.between(anchorG.atStartOfDay(zone), targetZdt).toDays().coerceAtLeast(30L)
                }
                val startZdt = targetZdt.minusDays(totalSpanDays)
                val totalMs = Duration.between(startZdt, targetZdt).toMillis().coerceAtLeast(1L)
                val elapsedMs = Duration.between(startZdt, now).toMillis().coerceIn(0L, totalMs)
                (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
            }
        }

        return CountdownState(
            event = event,
            targetDate = nextDate,
            targetJalali = targetJ,
            isToday = isToday,
            days = days,
            hours = hours,
            minutes = minutes,
            remainingMillis = remMs,
            progress = progress
        )
    }
}
