package ir.persiancalendar.app.core.assistant

import ir.persiancalendar.app.core.birthday.BirthdayCalculator
import ir.persiancalendar.app.core.birthday.BirthdayProfile
import ir.persiancalendar.app.core.calendar.CalendarConverter
import ir.persiancalendar.app.core.calendar.JalaliDate
import ir.persiancalendar.app.core.calendar.PersianText
import ir.persiancalendar.app.core.events.Occasion
import ir.persiancalendar.app.core.prayer.Cities
import ir.persiancalendar.app.core.prayer.FastingLogic
import ir.persiancalendar.app.core.prayer.PrayerMethod
import ir.persiancalendar.app.core.prayer.PrayerTimesCalculator
import ir.persiancalendar.app.data.db.EventEntity
import ir.persiancalendar.app.data.db.ReminderEntity
import ir.persiancalendar.app.data.model.EventCategory
import ir.persiancalendar.app.data.model.EventCountdownCalculator
import ir.persiancalendar.app.data.model.EventRepetition
import ir.persiancalendar.app.data.model.RepeatType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.floor

/**
 * موتور هوش مصنوعی کاملاً آفلاین «بادخزان» — بدون اینترنت، بدون مدل سنگین و با سرعت لحظه‌ای.
 *
 * قابلیت‌ها:
 *  - نرمال‌سازی فارسی (حروف عربی/فارسی، نیم‌فاصله، اعراب، ارقام فارسی/عربی/لاتین)
 *  - حافظهٔ مکالمه (به‌خاطر سپردن شهر و تاریخ قبلی برای پرسش‌های پی‌درپی)
 *  - تبدیل هوشمند تاریخ شمسی / میلادی / قمری و تشخیص سال کبیسه
 *  - اوقات شرعی بیش از ۳۵۰ شهر، شمارش معکوس نماز بعدی، امساک و افطار
 *  - بررسی مناسبت‌ها، تعطیلی بعدی، قمر در عقرب بعدی و ایام‌البیض بعدی
 *  - جست‌وجوی رویدادهای شخصی و یادآورها + ثبت سریع رویداد با فهم زبان طبیعی
 *  - ذکر روز هفته و شمارش معکوس تولد کاربر
 */
object OfflineAssistantEngine {

    enum class IntentKind {
        GREETING,
        HELP,
        CREATE_EVENT,
        DATE_CONVERT,
        COUNTDOWN,
        PRAYER,
        FASTING,
        QAMAR,
        AYYAM,
        HOLIDAY,
        OCCASIONS,
        EVENTS,
        REMINDERS,
        AZKAR,
        BIRTHDAY,
        LEAP_YEAR,
        TODAY_DATE,
        UNKNOWN
    }

    data class DraftEvent(
        val title: String,
        val jalali: JalaliDate,
        val gregorian: LocalDate,
        val hour: Int,
        val minute: Int,
        val category: EventCategory
    )

    sealed class AssistantAction {
        data class OpenTab(val tabIndex: Int, val label: String) : AssistantAction()
        data class CreateEvent(val draft: DraftEvent, val label: String) : AssistantAction()
        data class OpenDay(val jalali: JalaliDate, val label: String) : AssistantAction()
    }

    data class ConversationState(
        val lastCityIndex: Int? = null,
        val lastDate: LocalDate? = null,
        val lastIntent: IntentKind? = null
    )

    data class AssistantContext(
        val now: ZonedDateTime,
        val defaultCityIndex: Int,
        val prayerMethod: PrayerMethod,
        val persianDigits: Boolean = true,
        val profileBirth: String = "",
        val events: List<EventEntity> = emptyList(),
        val reminders: List<ReminderEntity> = emptyList(),
        val occasionsProvider: (JalaliDate, LocalDate) -> List<Occasion>,
        val isHolidayProvider: (JalaliDate, LocalDate) -> Boolean,
        val qamarProvider: (JalaliDate) -> String? = { null },
        val ayyamProvider: (LocalDate, Boolean) -> String? = { _, _ -> null },
        val azkarProvider: (LocalDate) -> String = { "" }
    )

    data class AssistantReply(
        val text: String,
        val intent: IntentKind,
        val highlights: List<Pair<String, String>> = emptyList(),
        val actions: List<AssistantAction> = emptyList(),
        val suggestions: List<String> = emptyList(),
        val newState: ConversationState
    )

    private val jalaliMonthAliases = listOf(
        1 to listOf("فروردین"),
        2 to listOf("اردیبهشت"),
        3 to listOf("خرداد"),
        4 to listOf("تیر"),
        5 to listOf("مرداد", "امرداد"),
        6 to listOf("شهریور"),
        7 to listOf("مهر"),
        8 to listOf("آبان", "ابان"),
        9 to listOf("آذر", "اذر"),
        10 to listOf("دی"),
        11 to listOf("بهمن"),
        12 to listOf("اسفند")
    )

    private val cityLookup: List<Pair<Int, String>> by lazy {
        Cities.list.mapIndexed { idx, city ->
            idx to normalize(city.name.substringBefore(" ("))
        }.sortedByDescending { it.second.length }
    }

    // ---------- نرمال‌سازی متن فارسی ----------

    fun normalize(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val mapped = when (ch) {
                'ي', 'ى', 'ئ' -> 'ی'
                'ك' -> 'ک'
                'ة' -> 'ه'
                'أ', 'إ', 'آ' -> 'ا'
                'ؤ' -> 'و'
                '\u200C', '\u200B', '\u200E', '\u200F' -> ' '
                '\u0640' -> continue // tatweel
                in '\u064B'..'\u065F', '\u0670' -> continue // اعراب
                in '۰'..'۹' -> ('0' + (ch - '۰'))
                in '٠'..'٩' -> ('0' + (ch - '٠'))
                else -> ch.lowercaseChar()
            }
            sb.append(mapped)
        }
        return sb.toString()
            .replace(Regex("[^\\p{L}\\p{N}:/\\-\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun digits(s: String, persian: Boolean): String =
        if (persian) PersianText.toPersianDigits(s) else s

    private fun formatHour(hourDecimal: Double, persian: Boolean): String {
        val normalized = ((hourDecimal % 24.0) + 24.0) % 24.0
        val totalMin = floor(normalized * 60.0 + 0.5).toInt() % (24 * 60)
        val h = totalMin / 60
        val m = totalMin % 60
        val raw = String.format("%02d:%02d", h, m)
        return digits(raw, persian)
    }

    private fun hasAny(q: String, vararg keys: String): Boolean =
        keys.any { k -> q.contains(normalize(k)) }

    private fun hasWord(q: String, vararg words: String): Boolean {
        val tokens = q.split(' ').filter { it.isNotBlank() }.toSet()
        return words.any { normalize(it) in tokens }
    }

    private fun detectCity(q: String): Int? {
        val padded = " $q "
        for ((idx, normCity) in cityLookup) {
            if (normCity.length < 2) continue
            // جلوگیری از تطبیق تصادفی شهرهای کوتاه داخل کلمات دیگر
            if (normCity == "نور" && !hasWord(q, "نور") && padded.contains("نوروز")) continue
            if (padded.contains(" $normCity ") || padded.contains(" ${normCity}ش ") || padded.contains(" $normCity،")) {
                return idx
            }
        }
        return null
    }

    private fun detectExplicitGregorian(q: String): LocalDate? {
        val m = Regex("\\b(19\\d{2}|20\\d{2}|21\\d{2})[/\\-](\\d{1,2})[/\\-](\\d{1,2})\\b").find(q) ?: return null
        val y = m.groupValues[1].toIntOrNull() ?: return null
        val mo = m.groupValues[2].toIntOrNull() ?: return null
        val d = m.groupValues[3].toIntOrNull() ?: return null
        return runCatching { LocalDate.of(y, mo, d) }.getOrNull()
    }

    private fun detectExplicitJalali(q: String, defaultYear: Int): JalaliDate? {
        // ۱) قالب عددی مثل 1405/01/15 یا 1405-1-15
        val num = Regex("\\b(1[234]\\d{2})[/\\-](\\d{1,2})[/\\-](\\d{1,2})\\b").find(q)
        if (num != null) {
            val y = num.groupValues[1].toIntOrNull()
            val mo = num.groupValues[2].toIntOrNull()
            val d = num.groupValues[3].toIntOrNull()
            if (y != null && mo != null && d != null &&
                y in CalendarConverter.MIN_SUPPORTED_JALALI_YEAR..CalendarConverter.MAX_SUPPORTED_JALALI_YEAR &&
                mo in 1..12 && d in 1..CalendarConverter.jalaliMonthLength(y, mo)
            ) {
                return JalaliDate(y, mo, d)
            }
        }
        // ۲) قالب فارسی مثل «25 اسفند» یا «1 فروردین 1405»
        for ((monthNum, aliases) in jalaliMonthAliases) {
            for (alias in aliases) {
                val normAlias = normalize(alias)
                val rx = Regex("\\b(\\d{1,2})\\s+$normAlias(?:\\s+(1[234]\\d{2}))?\\b")
                val m = rx.find(q)
                if (m != null) {
                    val d = m.groupValues[1].toIntOrNull() ?: continue
                    val y = m.groupValues[2].toIntOrNull() ?: defaultYear
                    if (y in CalendarConverter.MIN_SUPPORTED_JALALI_YEAR..CalendarConverter.MAX_SUPPORTED_JALALI_YEAR &&
                        d in 1..CalendarConverter.jalaliMonthLength(y, monthNum)
                    ) {
                        return JalaliDate(y, monthNum, d)
                    }
                }
            }
        }
        return null
    }

    private fun detectRelativeDate(q: String, today: LocalDate): Pair<LocalDate, Boolean>? {
        val todayJ = CalendarConverter.gregorianToJalali(today.year, today.monthValue, today.dayOfMonth)
        // اول تاریخ صریح
        detectExplicitGregorian(q)?.let { return it to true }
        detectExplicitJalali(q, todayJ.year)?.let { j ->
            val g = CalendarConverter.jalaliToGregorian(j.year, j.month, j.day)
            return LocalDate.of(g.year, g.month, g.day) to true
        }
        // سپس کلیدواژه‌های نسبی
        return when {
            hasAny(q, "پس فردا", "پسفردا") -> today.plusDays(2) to true
            hasAny(q, "پریروز") -> today.minusDays(2) to true
            hasAny(q, "فردا", "فرداش") -> today.plusDays(1) to true
            hasAny(q, "دیروز") -> today.minusDays(1) to true
            hasAny(q, "امروز") -> today to true
            else -> {
                // «3 روز دیگه» یا «۵ روز بعد»
                val inDays = Regex("\\b(\\d{1,3})\\s+روز\\s+(دیگه|دیگر|بعد|اینده)\\b").find(q)
                if (inDays != null) {
                    val n = inDays.groupValues[1].toLongOrNull() ?: return null
                    if (n in 1..365) return today.plusDays(n) to true
                }
                null
            }
        }
    }

    private fun detectTime(q: String): Pair<Int, Int>? {
        val hhmm = Regex("\\b([01]?\\d|2[0-3]):([0-5]\\d)\\b").find(q)
        if (hhmm != null) {
            return hhmm.groupValues[1].toInt() to hhmm.groupValues[2].toInt()
        }
        val saat = Regex("ساعت\\s+([01]?\\d|2[0-3])(?:\\s*و\\s*(\\d{1,2})|\\s*ونیم|\\s*و\\s*نیم)?(?:\\s+(صبح|ظهر|عصر|شب))?").find(q)
        if (saat != null) {
            var h = saat.groupValues[1].toInt()
            val min = when {
                saat.value.contains("نیم") -> 30
                saat.groupValues[2].isNotBlank() -> saat.groupValues[2].toInt().coerceIn(0, 59)
                else -> 0
            }
            val period = saat.groupValues[3]
            if ((period == "عصر" || period == "شب") && h in 1..11) h += 12
            return h.coerceIn(0, 23) to min
        }
        return null
    }

    private fun detectCategory(normTitle: String): EventCategory = when {
        hasAny(normTitle, "تولد") -> EventCategory.BIRTHDAY
        hasAny(normTitle, "سالگرد", "ازدواج") -> EventCategory.ANNIVERSARY
        hasAny(normTitle, "قسط", "چک", "قبض", "جلسه", "قرار", "دکتر", "وام", "اجاره") -> EventCategory.BILL_MEETING
        hasAny(normTitle, "سفر", "مسافرت", "پرواز", "بلیط") -> EventCategory.TRAVEL
        else -> EventCategory.GENERAL
    }

    private fun extractEventDraft(rawInput: String, q: String, today: LocalDate): DraftEvent? {
        val date = detectRelativeDate(q, today)?.first ?: today
        val time = detectTime(q)
        val j = CalendarConverter.gregorianToJalali(date.year, date.monthValue, date.dayOfMonth)

        var title = rawInput
            .replace(Regex("^(لطفا|میشه|می شه|برام)\\s+"), "")
            .replace(Regex("^(ثبت|اضافه|ایجاد|ذخیره|بساز)\\s*(کن|کردن)?\\s*(یک|یه)?\\s*(رویداد|یاداور|برنامه|قرار)?\\s*"), "")
            .replace(Regex("^یادم\\s+بنداز\\s*"), "")
            .replace(Regex("\\b(فردا|پس[\\s\\u200C]?فردا|امروز|ساعت\\s+[۰-۹٠-٩0-9:]+(\\s+(صبح|ظهر|عصر|شب|و\\s*نیم))?)\\b"), " ")
            .replace(Regex("\\b[۰-۹٠-٩0-9]{1,2}\\s+(فروردین|اردیبهشت|خرداد|تیر|مرداد|امرداد|شهریور|مهر|آبان|آذر|دی|بهمن|اسفند)(\\s+[۰-۹٠-٩0-9]{4})?\\b"), " ")
            .replace(Regex("\\b[۰-۹٠-٩0-9]{4}[/\\-][۰-۹٠-٩0-9]{1,2}[/\\-][۰-۹٠-٩0-9]{1,2}\\b"), " ")
            .replace(Regex("\\s+"), " ")
            .trim(' ', '،', '.', ':')

        if (title.length < 2) title = "رویداد جدید"
        val category = detectCategory(normalize(title))
        return DraftEvent(
            title = title,
            jalali = j,
            gregorian = date,
            hour = time?.first ?: -1,
            minute = time?.second ?: 0,
            category = category
        )
    }

    // ---------- نقطهٔ ورود اصلی ----------

    fun respond(
        rawInput: String,
        ctx: AssistantContext,
        state: ConversationState = ConversationState()
    ): AssistantReply {
        val trimmed = rawInput.trim()
        val q = normalize(trimmed)
        val today = ctx.now.toLocalDate()
        val todayJ = CalendarConverter.gregorianToJalali(today.year, today.monthValue, today.dayOfMonth)
        val pDigits = ctx.persianDigits

        if (q.isBlank()) {
            return helpReply(ctx, state)
        }

        val detectedCity = detectCity(q)
        val cityIdx = detectedCity ?: state.lastCityIndex ?: ctx.defaultCityIndex
        val relDate = detectRelativeDate(q, today)
        val isFollowUp = hasAny(q, "فرداش", "مغربش", "ظهرش", "صبحش", "عصرش", "عشاش", "چطور", "چیه", "چی") &&
            relDate == null && detectedCity == null
        val targetDate = relDate?.first ?: if (isFollowUp && state.lastDate != null) state.lastDate else today
        val targetJ = CalendarConverter.gregorianToJalali(targetDate.year, targetDate.monthValue, targetDate.dayOfMonth)

        // ۱) سلام و راهنما
        if (q.length <= 18 && hasAny(q, "سلام", "درود", "خوبی", "چطوری", "سلام علیکم")) {
            return AssistantReply(
                text = "سلام! من دستیار هوشمند آفلاین بادخزان هستم و بدون نیاز به اینترنت می‌توانم به سوال‌های تقویم، اوقات شرعی، روزه‌داری، مناسبت‌ها، قمر در عقرب و ثبت سریع رویداد پاسخ بدهم.",
                intent = IntentKind.GREETING,
                suggestions = listOf("اذان بعدی کی هست؟", "تعطیلی بعدی کی هست؟", "امروز چندمه؟", "ثبت رویداد جلسه کاری فردا ساعت ۱۰"),
                newState = state
            )
        }
        if (hasAny(q, "راهنما", "چه کارهایی", "کمک", "چی بلدی", "قابلیت")) {
            return helpReply(ctx, state)
        }

        // ۲) ثبت سریع رویداد با زبان طبیعی
        val wantsCreate = hasAny(q, "ثبت رویداد", "اضافه کن", "یادم بنداز", "رویداد جدید", "بساز", "ذخیره کن")
        if (wantsCreate) {
            val draft = extractEventDraft(trimmed, q, today)
            if (draft != null) {
                val dateText = PersianText.jalaliDateFull(draft.jalali, pDigits)
                val timeText = if (draft.hour >= 0) {
                    digits(String.format("%02d:%02d", draft.hour, draft.minute), pDigits)
                } else {
                    "تمام‌روز"
                }
                return AssistantReply(
                    text = "پیشنهاد ثبت رویداد آماده شد. اگر اطلاعات درست است روی دکمهٔ «ثبت در تقویم» بزنید:",
                    intent = IntentKind.CREATE_EVENT,
                    highlights = listOf(
                        "عنوان" to draft.title,
                        "تاریخ" to dateText,
                        "ساعت" to timeText,
                        "دسته‌بندی" to draft.category.label
                    ),
                    actions = listOf(
                        AssistantAction.CreateEvent(draft, "ثبت در تقویم"),
                        AssistantAction.OpenTab(3, "مشاهده رویدادها")
                    ),
                    suggestions = listOf("رویدادهای من", "امروز چه مناسبتیه؟"),
                    newState = state.copy(lastDate = draft.gregorian, lastIntent = IntentKind.CREATE_EVENT)
                )
            }
        }

        // ۳) شمارش معکوس مناسبت‌های محبوب / تولد
        if (hasAny(q, "چند روز تا", "فاصله تا", "مونده تا", "باقی مانده تا")) {
            if (hasAny(q, "تولد")) return birthdayReply(ctx, state)
            return countdownReply(q, ctx, state)
        }

        // ۴) تولد کاربر
        if (hasAny(q, "تولدم", "تولد من", "سنم", "کی به دنیا")) {
            return birthdayReply(ctx, state)
        }

        // ۵) تبدیل تاریخ
        val hasExplicitDate = detectExplicitGregorian(q) != null || detectExplicitJalali(q, todayJ.year) != null
        if (hasAny(q, "تبدیل") || (hasExplicitDate && hasAny(q, "به میلادی", "به شمسی", "به قمری", "چه روزی", "معادل"))) {
            return dateSummaryReply(targetDate, targetJ, ctx, state, IntentKind.DATE_CONVERT, "نتیجهٔ تبدیل تاریخ:")
        }

        // ۶) سال کبیسه
        if (hasAny(q, "کبیسه")) {
            val yearMatch = Regex("\\b(1[234]\\d{2})\\b").find(q)?.groupValues?.get(1)?.toIntOrNull() ?: targetJ.year
            val validYear = yearMatch.coerceIn(CalendarConverter.MIN_SUPPORTED_JALALI_YEAR, CalendarConverter.MAX_SUPPORTED_JALALI_YEAR)
            val isLeap = CalendarConverter.isLeapJalaliYear(validYear)
            val esfandLen = CalendarConverter.jalaliMonthLength(validYear, 12)
            return AssistantReply(
                text = if (isLeap) {
                    "سال ${digits(validYear.toString(), pDigits)} کبیسه است و اسفند آن ${digits(esfandLen.toString(), pDigits)} روز دارد."
                } else {
                    "سال ${digits(validYear.toString(), pDigits)} کبیسه نیست و اسفند آن ${digits(esfandLen.toString(), pDigits)} روز دارد."
                },
                intent = IntentKind.LEAP_YEAR,
                highlights = listOf(
                    "سال" to digits(validYear.toString(), pDigits),
                    "وضعیت" to if (isLeap) "کبیسه (۳۶۶ روز)" else "عادی (۳۶۵ روز)"
                ),
                suggestions = listOf("چند روز تا نوروز؟", "امروز چندمه؟"),
                newState = state.copy(lastIntent = IntentKind.LEAP_YEAR)
            )
        }

        // ۷) حالت روزه‌داری (امساک و افطار)
        if (hasAny(q, "افطار", "امساک", "سحر", "روزه")) {
            return fastingReply(cityIdx, targetDate, ctx, state)
        }

        // ۸) اوقات شرعی و اذان (همراه حافظهٔ شهر)
        if (hasAny(q, "اذان", "نماز", "اوقات", "طلوع", "غروب", "ظهر", "عصر", "مغرب", "عشا", "نیمه شب") ||
            (detectedCity != null && !hasAny(q, "سفر", "رویداد")) ||
            (state.lastIntent == IntentKind.PRAYER && isFollowUp)
        ) {
            return prayerReply(q, cityIdx, targetDate, targetJ, ctx, state)
        }

        // ۹) قمر در عقرب
        if (hasAny(q, "قمر در عقرب", "قمر", "عقرب")) {
            return qamarReply(targetDate, targetJ, ctx, state)
        }

        // ۱۰) ایام‌البیض
        if (hasAny(q, "ایام البیض", "ایام بیض", "روزهای سفید")) {
            return ayyamReply(targetDate, ctx, state)
        }

        // ۱۱) تعطیلی بعدی یا وضعیت تعطیل بودن یک روز
        if (hasAny(q, "تعطیل", "تعطیلی")) {
            return holidayReply(q, targetDate, targetJ, relDate != null, ctx, state)
        }

        // ۱۲) ذکر روز هفته
        if (hasAny(q, "ذکر")) {
            val zekr = ctx.azkarProvider(targetDate)
            val wd = PersianText.weekDays[PersianText.weekdayIndexSat0(targetDate)]
            return AssistantReply(
                text = if (zekr.isNotBlank()) "ذکر روز $wd:\n$zekr" else "ذکر روز $wd آماده نمایش نیست.",
                intent = IntentKind.AZKAR,
                highlights = listOf("روز هفته" to wd),
                actions = listOf(AssistantAction.OpenDay(targetJ, "جزئیات روز")),
                suggestions = listOf("مناسبت امروز", "اذان بعدی کی هست؟"),
                newState = state.copy(lastDate = targetDate, lastIntent = IntentKind.AZKAR)
            )
        }

        // ۱۳) یادآورها (آب، دارو، ورزش، شخصی)
        if (hasAny(q, "یاداور", "دارو", "قرص", "ورزش", "لیوان اب")) {
            return remindersReply(ctx, state)
        }

        // ۱۴) رویدادهای شخصی کاربر
        if (hasAny(q, "رویداد", "برنامه", "قرارهام", "کارهام", "جلسه")) {
            return eventsReply(q, targetDate, targetJ, relDate != null, ctx, state)
        }

        // ۱۵) مناسبت‌ها
        if (hasAny(q, "مناسبت")) {
            return occasionsReply(targetDate, targetJ, ctx, state)
        }

        // ۱۶) تاریخ امروز / فردا / دیروز یا تاریخ صریح
        if (hasAny(q, "چندمه", "تاریخ", "امروز", "فردا", "دیروز", "پس فردا", "هفته", "قمری", "میلادی") || hasExplicitDate) {
            return dateSummaryReply(targetDate, targetJ, ctx, state, IntentKind.TODAY_DATE, "خلاصهٔ تاریخ:")
        }

        // ۱۷) جست‌وجوی هوشمند در رویدادهای شخصی کاربر پیش از پاسخ پیش‌فرض
        val matchedEvents = ctx.events.filter { e ->
            val normTitle = normalize(e.title)
            normTitle.length >= 2 && (q.contains(normTitle) || normTitle.contains(q))
        }
        if (matchedEvents.isNotEmpty()) {
            val lines = matchedEvents.take(5).map { e ->
                val dateTxt = PersianText.jalaliDateFull(JalaliDate(e.jy, e.jm, e.jd), pDigits)
                "• ${e.title} — $dateTxt"
            }
            return AssistantReply(
                text = "این موارد در رویدادهای شما پیدا شد:\n" + lines.joinToString("\n"),
                intent = IntentKind.EVENTS,
                actions = listOf(AssistantAction.OpenTab(3, "باز کردن رویدادها")),
                suggestions = listOf("ثبت رویداد جدید", "مناسبت امروز"),
                newState = state.copy(lastIntent = IntentKind.EVENTS)
            )
        }

        return AssistantReply(
            text = "متوجه منظور دقیق نشدم، اما می‌توانم دربارهٔ تاریخ، تبدیل تاریخ، اوقات شرعی شهرها، روزه‌داری، قمر در عقرب، تعطیلات، مناسبت‌ها، یادآورها و ثبت سریع رویداد کمکتان کنم.",
            intent = IntentKind.UNKNOWN,
            suggestions = listOf(
                "امروز چندمه؟",
                "اذان مغرب تهران",
                "تعطیلی بعدی کی هست؟",
                "ثبت رویداد قرار مهم فردا ساعت ۱۷"
            ),
            newState = state
        )
    }

    // ---------- سازنده‌های پاسخ ----------

    private fun helpReply(ctx: AssistantContext, state: ConversationState) = AssistantReply(
        text = "من دستیار کاملاً آفلاین بادخزان هستم (بدون اینترنت و با حجم ناچیز). می‌توانید مثلاً بپرسید:",
        intent = IntentKind.HELP,
        highlights = listOf(
            "تقویم و تبدیل" to "تبدیل ۱ فروردین ۱۴۰۵ به میلادی",
            "اوقات و روزه" to "اذان مغرب مشهد / مانده تا افطار",
            "قمری و مناسبت" to "قمر در عقرب بعدی / تعطیلی بعدی",
            "ثبت هوشمند" to "ثبت رویداد تولد علی فردا"
        ),
        suggestions = listOf(
            "امروز چندمه؟",
            "اذان بعدی کی هست؟",
            "قمر در عقرب بعدی کی هست؟",
            "چند روز تا نوروز؟"
        ),
        newState = state
    )

    private fun dateSummaryReply(
        date: LocalDate,
        jalali: JalaliDate,
        ctx: AssistantContext,
        state: ConversationState,
        intent: IntentKind,
        header: String
    ): AssistantReply {
        val pDigits = ctx.persianDigits
        val h = CalendarConverter.gregorianToHijri(date.year, date.monthValue, date.dayOfMonth)
        val g = CalendarConverter.jalaliToGregorian(jalali.year, jalali.month, jalali.day)
        val wd = PersianText.weekDays[PersianText.weekdayIndexSat0(date)]
        val occasions = ctx.occasionsProvider(jalali, date)
        val isHol = ctx.isHolidayProvider(jalali, date)
        val hijriStr = "${PersianText.hijriMonths.getOrElse(h.month - 1) { "" }} ${digits(h.day.toString(), pDigits)}، ${digits(h.year.toString(), pDigits)}"
        val gregStr = "${PersianText.gregorianMonthsFa.getOrElse(g.month - 1) { "" }} ${digits(g.day.toString(), pDigits)}، ${digits(g.year.toString(), pDigits)}"
        val occLine = if (occasions.isEmpty()) "مناسبت خاصی ثبت نشده" else occasions.take(3).joinToString(" · ") { it.title }
        return AssistantReply(
            text = "$header $wd، ${PersianText.jalaliDateFull(jalali, pDigits)}" +
                if (isHol) " (تعطیل رسمی)" else "",
            intent = intent,
            highlights = listOf(
                "شمسی" to PersianText.jalaliDateFull(jalali, pDigits),
                "میلادی" to gregStr,
                "قمری" to hijriStr,
                "مناسبت‌ها" to occLine
            ),
            actions = listOf(
                AssistantAction.OpenDay(jalali, "باز کردن روز در تقویم"),
                AssistantAction.OpenTab(0, "نمایش تقویم")
            ),
            suggestions = listOf("اذان‌های این روز", "ذکر امروز چیه؟", "قمر در عقرب کی هست؟"),
            newState = state.copy(lastDate = date, lastIntent = intent)
        )
    }

    private fun prayerReply(
        q: String,
        cityIdx: Int,
        date: LocalDate,
        jalali: JalaliDate,
        ctx: AssistantContext,
        state: ConversationState
    ): AssistantReply {
        val pDigits = ctx.persianDigits
        val safeCityIdx = cityIdx.coerceIn(0, Cities.list.lastIndex)
        val city = Cities.list[safeCityIdx]
        val times = PrayerTimesCalculator.compute(date, city.lat, city.lng, Cities.IRAN_TZ_HOURS, ctx.prayerMethod)
        val isToday = date == ctx.now.toLocalDate()

        val focusLabel: String? = when {
            hasAny(q, "صبح", "فجر") -> "اذان صبح" to times.fajr
            hasAny(q, "طلوع") -> "طلوع آفتاب" to times.sunrise
            hasAny(q, "ظهر") -> "اذان ظهر" to times.dhuhr
            hasAny(q, "عصر") -> "اذان عصر" to times.asr
            hasAny(q, "غروب") -> "غروب آفتاب" to times.sunset
            hasAny(q, "مغرب") -> "اذان مغرب" to times.maghrib
            hasAny(q, "عشا") -> "اذان عشاء" to times.isha
            hasAny(q, "نیمه شب") -> "نیمه‌شب شرعی" to times.midnight
            else -> null
        }?.let { (label, h) ->
            val extra = if (isToday) {
                val nowH = ctx.now.hour + ctx.now.minute / 60.0 + ctx.now.second / 3600.0
                val diffMin = kotlin.math.ceil(((h - nowH) * 60.0) - 1e-6).toInt()
                if (diffMin > 0) " (${FastingLogic.formatRemaining(diffMin, pDigits)} مانده)" else " (گذشته)"
            } else ""
            "$label در ${city.name}: ${formatHour(h, pDigits)}$extra"
        }

        val summary = if (focusLabel != null) {
            focusLabel
        } else {
            val dateLabel = if (isToday) "امروز" else PersianText.jalaliDateFull(jalali, pDigits)
            "اوقات شرعی ${city.name} ($dateLabel):"
        }

        val nextLine = if (isToday) {
            val nowH = ctx.now.hour + ctx.now.minute / 60.0
            val candidates = listOf(
                "اذان صبح" to times.fajr,
                "طلوع آفتاب" to times.sunrise,
                "اذان ظهر" to times.dhuhr,
                "اذان عصر" to times.asr,
                "اذان مغرب" to times.maghrib,
                "اذان عشاء" to times.isha
            )
            candidates.firstOrNull { it.second > nowH }?.let { (name, h) ->
                val rem = kotlin.math.ceil((h - nowH) * 60.0 - 1e-6).toInt()
                "$name (${formatHour(h, pDigits)} — ${FastingLogic.formatRemaining(rem, pDigits)} دیگر)"
            }
        } else null

        val highlights = buildList {
            if (nextLine != null && focusLabel == null) add("نوبت بعدی" to nextLine)
            add("اذان صبح" to formatHour(times.fajr, pDigits))
            add("طلوع آفتاب" to formatHour(times.sunrise, pDigits))
            add("اذان ظهر" to formatHour(times.dhuhr, pDigits))
            add("اذان مغرب" to formatHour(times.maghrib, pDigits))
            add("نیمه‌شب شرعی" to formatHour(times.midnight, pDigits))
        }

        return AssistantReply(
            text = summary,
            intent = IntentKind.PRAYER,
            highlights = highlights,
            actions = listOf(
                AssistantAction.OpenTab(1, "صفحه اوقات شرعی"),
                AssistantAction.OpenTab(2, "قبله‌نما")
            ),
            suggestions = listOf("مغربش چطور؟", "فرداش چطور؟", "امساک و افطار ${city.name}"),
            newState = state.copy(lastCityIndex = safeCityIdx, lastDate = date, lastIntent = IntentKind.PRAYER)
        )
    }

    private fun fastingReply(
        cityIdx: Int,
        date: LocalDate,
        ctx: AssistantContext,
        state: ConversationState
    ): AssistantReply {
        val pDigits = ctx.persianDigits
        val safeCityIdx = cityIdx.coerceIn(0, Cities.list.lastIndex)
        val city = Cities.list[safeCityIdx]
        val todayTimes = PrayerTimesCalculator.compute(date, city.lat, city.lng, Cities.IRAN_TZ_HOURS, ctx.prayerMethod)
        val tomorrowTimes = PrayerTimesCalculator.compute(date.plusDays(1), city.lat, city.lng, Cities.IRAN_TZ_HOURS, ctx.prayerMethod)
        val snap = FastingLogic.compute(ctx.now.toLocalDateTime(), todayTimes, tomorrowTimes)
        val badge = snap.specialDayBadge?.let { "\nنشان روز: $it" } ?: ""
        return AssistantReply(
            text = "وضعیت روزه‌داری (${city.name}) — ${snap.phase.title}:\n${snap.phase.targetLabel}: ${FastingLogic.formatRemaining(snap.remainingMinutes, pDigits)}$badge",
            intent = IntentKind.FASTING,
            highlights = listOf(
                "امساک" to formatHour(todayTimes.imsak, pDigits),
                "اذان صبح" to formatHour(todayTimes.fajr, pDigits),
                "افطار (مغرب)" to formatHour(todayTimes.maghrib, pDigits)
            ),
            actions = listOf(AssistantAction.OpenTab(1, "صفحه اذان و اوقات")),
            suggestions = listOf("ایام البیض بعدی کی هست؟", "قمر در عقرب کی هست؟"),
            newState = state.copy(lastCityIndex = safeCityIdx, lastDate = date, lastIntent = IntentKind.FASTING)
        )
    }

    private fun qamarReply(date: LocalDate, jalali: JalaliDate, ctx: AssistantContext, state: ConversationState): AssistantReply {
        val pDigits = ctx.persianDigits
        val current = ctx.qamarProvider(jalali)
        if (current != null) {
            return AssistantReply(
                text = "در ${PersianText.jalaliDateFull(jalali, pDigits)}:\n$current",
                intent = IntentKind.QAMAR,
                actions = listOf(AssistantAction.OpenDay(jalali, "جزئیات این روز")),
                suggestions = listOf("ایام البیض بعدی کی هست؟", "مناسبت امروز"),
                newState = state.copy(lastDate = date, lastIntent = IntentKind.QAMAR)
            )
        }
        // جست‌وجوی نزدیک‌ترین قمر در عقرب آینده تا ۶۰ روز
        for (i in 1..60) {
            val d = date.plusDays(i.toLong())
            val j = CalendarConverter.gregorianToJalali(d.year, d.monthValue, d.dayOfMonth)
            val qm = ctx.qamarProvider(j)
            if (qm != null) {
                return AssistantReply(
                    text = "در ${PersianText.jalaliDateFull(jalali, pDigits)} قمر در عقرب نیست.\nنزدیک‌ترین مورد بعدی: ${PersianText.jalaliDateFull(j, pDigits)} (${digits(i.toString(), pDigits)} روز دیگر)\n$qm",
                    intent = IntentKind.QAMAR,
                    actions = listOf(AssistantAction.OpenDay(j, "مشاهده در تقویم")),
                    suggestions = listOf("ایام البیض بعدی کی هست؟", "تعطیلی بعدی کی هست؟"),
                    newState = state.copy(lastDate = d, lastIntent = IntentKind.QAMAR)
                )
            }
        }
        return AssistantReply(
            text = "در ${PersianText.jalaliDateFull(jalali, pDigits)} و ۶۰ روز آینده قمر در عقربی در جدول ثبت نشده است.",
            intent = IntentKind.QAMAR,
            newState = state.copy(lastDate = date, lastIntent = IntentKind.QAMAR)
        )
    }

    private fun ayyamReply(date: LocalDate, ctx: AssistantContext, state: ConversationState): AssistantReply {
        val pDigits = ctx.persianDigits
        val current = ctx.ayyamProvider(date, pDigits)
        if (current != null) {
            val j = CalendarConverter.gregorianToJalali(date.year, date.monthValue, date.dayOfMonth)
            return AssistantReply(
                text = "بله! $current",
                intent = IntentKind.AYYAM,
                actions = listOf(AssistantAction.OpenDay(j, "مشاهده روز")),
                suggestions = listOf("امساک و افطار امروز", "قمر در عقرب کی هست؟"),
                newState = state.copy(lastDate = date, lastIntent = IntentKind.AYYAM)
            )
        }
        for (i in 1..40) {
            val d = date.plusDays(i.toLong())
            val info = ctx.ayyamProvider(d, pDigits)
            if (info != null) {
                val j = CalendarConverter.gregorianToJalali(d.year, d.monthValue, d.dayOfMonth)
                return AssistantReply(
                    text = "امروز جزو ایام‌البیض نیست.\nنزدیک‌ترین ایام‌البیض بعدی: ${PersianText.jalaliDateFull(j, pDigits)} (${digits(i.toString(), pDigits)} روز دیگر)\n$info",
                    intent = IntentKind.AYYAM,
                    actions = listOf(AssistantAction.OpenDay(j, "مشاهده در تقویم")),
                    suggestions = listOf("امساک و افطار", "قمر در عقرب بعدی کی هست؟"),
                    newState = state.copy(lastDate = d, lastIntent = IntentKind.AYYAM)
                )
            }
        }
        return AssistantReply(
            text = "اطلاعات ایام‌البیض در بازهٔ نزدیک یافت نشد.",
            intent = IntentKind.AYYAM,
            newState = state
        )
    }

    private fun holidayReply(
        q: String,
        date: LocalDate,
        jalali: JalaliDate,
        explicitDateRequested: Boolean,
        ctx: AssistantContext,
        state: ConversationState
    ): AssistantReply {
        val pDigits = ctx.persianDigits
        val includeFriday = !hasAny(q, "غیر از جمعه", "به جز جمعه", "رسمی")
        if (explicitDateRequested && !hasAny(q, "بعدی")) {
            val isHol = ctx.isHolidayProvider(jalali, date)
            val occs = ctx.occasionsProvider(jalali, date).filter { it.isHoliday }.map { it.title }
            val text = if (isHol) {
                val reason = when {
                    occs.isNotEmpty() -> occs.joinToString(" · ")
                    date.dayOfWeek == DayOfWeek.FRIDAY -> "جمعه"
                    else -> "تعطیل رسمی"
                }
                "بله، ${PersianText.jalaliDateFull(jalali, pDigits)} تعطیل است ($reason)."
            } else {
                "خیر، ${PersianText.jalaliDateFull(jalali, pDigits)} روز کاری است."
            }
            return AssistantReply(
                text = text,
                intent = IntentKind.HOLIDAY,
                actions = listOf(AssistantAction.OpenDay(jalali, "جزئیات روز")),
                suggestions = listOf("تعطیلی بعدی کی هست؟", "مناسبت امروز"),
                newState = state.copy(lastDate = date, lastIntent = IntentKind.HOLIDAY)
            )
        }

        // یافتن نزدیک‌ترین تعطیلی آینده (تا ۱۲۰ روز)
        for (i in 1..120) {
            val d = date.plusDays(i.toLong())
            val j = CalendarConverter.gregorianToJalali(d.year, d.monthValue, d.dayOfMonth)
            val holOccs = ctx.occasionsProvider(j, d).filter { it.isHoliday }
            val match = if (includeFriday) (d.dayOfWeek == DayOfWeek.FRIDAY || holOccs.isNotEmpty()) else holOccs.isNotEmpty()
            if (match) {
                val wd = PersianText.weekDays[PersianText.weekdayIndexSat0(d)]
                val reason = when {
                    holOccs.isNotEmpty() -> holOccs.joinToString(" · ") { it.title }
                    else -> "تعطیلی آخر هفته (جمعه)"
                }
                return AssistantReply(
                    text = "نزدیک‌ترین تعطیلی بعدی: $wd، ${PersianText.jalaliDateFull(j, pDigits)} (${digits(i.toString(), pDigits)} روز دیگر)",
                    intent = IntentKind.HOLIDAY,
                    highlights = listOf("مناسبت" to reason),
                    actions = listOf(AssistantAction.OpenDay(j, "باز کردن روز")),
                    suggestions = listOf("تعطیلی رسمی بعدی غیر از جمعه", "چند روز تا نوروز؟"),
                    newState = state.copy(lastDate = d, lastIntent = IntentKind.HOLIDAY)
                )
            }
        }
        return AssistantReply(
            text = "در ۱۲۰ روز آینده تعطیلی رسمی ثبت نشده است.",
            intent = IntentKind.HOLIDAY,
            newState = state
        )
    }

    private fun occasionsReply(date: LocalDate, jalali: JalaliDate, ctx: AssistantContext, state: ConversationState): AssistantReply {
        val pDigits = ctx.persianDigits
        val occs = ctx.occasionsProvider(jalali, date)
        val text = if (occs.isEmpty()) {
            "برای ${PersianText.jalaliDateFull(jalali, pDigits)} مناسبتی ثبت نشده است."
        } else {
            "مناسبت‌های ${PersianText.jalaliDateFull(jalali, pDigits)}:\n" +
                occs.joinToString("\n") { (if (it.isHoliday) "🔴 " else "• ") + it.title }
        }
        return AssistantReply(
            text = text,
            intent = IntentKind.OCCASIONS,
            actions = listOf(AssistantAction.OpenDay(jalali, "باز کردن جزئیات روز")),
            suggestions = listOf("تعطیلی بعدی کی هست؟", "ذکر امروز چیه؟"),
            newState = state.copy(lastDate = date, lastIntent = IntentKind.OCCASIONS)
        )
    }

    private fun eventsReply(
        q: String,
        date: LocalDate,
        jalali: JalaliDate,
        explicitDateRequested: Boolean,
        ctx: AssistantContext,
        state: ConversationState
    ): AssistantReply {
        val pDigits = ctx.persianDigits
        val filtered = if (explicitDateRequested) {
            ctx.events.filter { e ->
                val anchorG = runCatching { LocalDate.of(e.gy, e.gm, e.gd) }.getOrNull() ?: return@filter false
                EventRepetition.occursOn(anchorG, JalaliDate(e.jy, e.jm, e.jd), RepeatType.fromOrdinal(e.repeatType), date)
            }
        } else if (hasAny(q, "هفته")) {
            val end = date.plusDays(6)
            ctx.events.filter { e ->
                val anchorG = runCatching { LocalDate.of(e.gy, e.gm, e.gd) }.getOrNull() ?: return@filter false
                (0..6).any { off ->
                    val d = date.plusDays(off.toLong())
                    EventRepetition.occursOn(anchorG, JalaliDate(e.jy, e.jm, e.jd), RepeatType.fromOrdinal(e.repeatType), d) && !d.isAfter(end)
                }
            }
        } else {
            ctx.events.mapNotNull { e ->
                val c = EventCountdownCalculator.compute(ctx.now, e)
                if (c != null) e to c.days else null
            }.sortedBy { it.second }.map { it.first }
        }

        val header = when {
            explicitDateRequested -> "رویدادهای ${PersianText.jalaliDateFull(jalali, pDigits)}:"
            hasAny(q, "هفته") -> "رویدادهای ۷ روز پیش رو:"
            else -> "نزدیک‌ترین رویدادهای شما:"
        }

        val text = if (filtered.isEmpty()) {
            "$header\nموردی ثبت نشده است. می‌توانید همین الان بگویید: «ثبت رویداد جلسه کاری فردا ساعت ۱۰»."
        } else {
            header + "\n" + filtered.take(6).joinToString("\n") { e ->
                val timePart = if (e.hour >= 0) " (${digits(String.format("%02d:%02d", e.hour, e.minute), pDigits)})" else ""
                "• ${e.title} — ${PersianText.jalaliDateFull(JalaliDate(e.jy, e.jm, e.jd), pDigits)}$timePart"
            }
        }

        return AssistantReply(
            text = text,
            intent = IntentKind.EVENTS,
            actions = listOf(AssistantAction.OpenTab(3, "مدیریت رویدادها")),
            suggestions = listOf("ثبت رویداد تولد فردا", "یادآورهای من"),
            newState = state.copy(lastDate = date, lastIntent = IntentKind.EVENTS)
        )
    }

    private fun remindersReply(ctx: AssistantContext, state: ConversationState): AssistantReply {
        val pDigits = ctx.persianDigits
        val active = ctx.reminders.filter { it.enabled }
        val text = if (active.isEmpty()) {
            "در حال حاضر یادآور فعالی (آب، دارو، ورزش یا شخصی) ثبت نشده است."
        } else {
            "یادآورهای فعال شما (${digits(active.size.toString(), pDigits)} مورد):\n" +
                active.take(6).joinToString("\n") { r ->
                    val typeName = ReminderEntity.typeLabels.getOrElse(r.type) { "شخصی" }
                    val times = r.timesList.take(3).joinToString("، ") { m ->
                        digits(String.format("%02d:%02d", m / 60, m % 60), pDigits)
                    }
                    "• ${r.title} ($typeName)" + if (times.isNotBlank()) " — $times" else ""
                }
        }
        return AssistantReply(
            text = text,
            intent = IntentKind.REMINDERS,
            actions = listOf(AssistantAction.OpenTab(4, "مدیریت یادآورها")),
            suggestions = listOf("رویدادهای من", "اذان بعدی کی هست؟"),
            newState = state.copy(lastIntent = IntentKind.REMINDERS)
        )
    }

    private fun birthdayReply(ctx: AssistantContext, state: ConversationState): AssistantReply {
        val pDigits = ctx.persianDigits
        val profile = BirthdayProfile.parse(ctx.profileBirth)
        if (profile == null) {
            return AssistantReply(
                text = "هنوز تاریخ تولدتان را در برنامه ثبت نکرده‌اید. می‌توانید از کارت تولد در صفحه اصلی تقویم آن را تنظیم کنید تا شمارش معکوس دقیق را ببینید.",
                intent = IntentKind.BIRTHDAY,
                actions = listOf(AssistantAction.OpenTab(0, "رفتن به تقویم")),
                suggestions = listOf("چند روز تا نوروز؟", "امروز چندمه؟"),
                newState = state.copy(lastIntent = IntentKind.BIRTHDAY)
            )
        }
        val b = BirthdayCalculator.compute(ctx.now, profile.month, profile.day, profile.year)
            ?: return AssistantReply(
                text = "تاریخ تولد ثبت‌شده قابل محاسبه نیست.",
                intent = IntentKind.BIRTHDAY,
                newState = state
            )
        val text = if (b.isToday) {
            "تولدتان مبارک! 🎉 امروز روز تولد شماست."
        } else {
            val agePart = b.turningAge?.let { " (ورود به ${digits(it.toString(), pDigits)} سالگی)" } ?: ""
            "تا تولد بعدی شما ${digits(b.days.toString(), pDigits)} روز، ${digits(b.hours.toString(), pDigits)} ساعت و ${digits(b.minutes.toString(), pDigits)} دقیقه باقی مانده$agePart."
        }
        return AssistantReply(
            text = text,
            intent = IntentKind.BIRTHDAY,
            highlights = listOf("تولد بعدی" to PersianText.jalaliDateFull(JalaliDate(b.nextYear, b.nextMonth, b.nextDay), pDigits)),
            suggestions = listOf("چند روز تا نوروز؟", "مناسبت امروز"),
            newState = state.copy(lastIntent = IntentKind.BIRTHDAY)
        )
    }

    private fun countdownReply(q: String, ctx: AssistantContext, state: ConversationState): AssistantReply {
        val today = ctx.now.toLocalDate()
        val todayJ = CalendarConverter.gregorianToJalali(today.year, today.monthValue, today.dayOfMonth)
        val pDigits = ctx.persianDigits

        val target: Pair<String, LocalDate>? = when {
            hasAny(q, "نوروز", "عید", "سال نو", "سال تحویل") -> {
                val y = if (todayJ.month == 1 && todayJ.day == 1) todayJ.year else todayJ.year + 1
                val g = CalendarConverter.jalaliToGregorian(y, 1, 1)
                "عید نوروز ${digits(y.toString(), pDigits)}" to LocalDate.of(g.year, g.month, g.day)
            }
            hasAny(q, "یلدا", "شب چله") -> {
                val y = if (todayJ.month < 9 || (todayJ.month == 9 && todayJ.day <= 30)) todayJ.year else todayJ.year + 1
                val g = CalendarConverter.jalaliToGregorian(y, 9, 30)
                "شب یلدا ${digits(y.toString(), pDigits)}" to LocalDate.of(g.year, g.month, g.day)
            }
            hasAny(q, "سیزده بدر", "روز طبیعت") -> {
                val y = if (todayJ.month == 1 && todayJ.day <= 13) todayJ.year else todayJ.year + 1
                val g = CalendarConverter.jalaliToGregorian(y, 1, 13)
                "سیزده‌بدر ${digits(y.toString(), pDigits)}" to LocalDate.of(g.year, g.month, g.day)
            }
            else -> {
                val keywords = mapOf(
                    "رمضان" to "رمضان",
                    "فطر" to "فطر",
                    "قربان" to "قربان",
                    "غدیر" to "غدیر",
                    "عاشورا" to "عاشورا",
                    "تاسوعا" to "تاسوعا",
                    "اربعین" to "اربعین",
                    "نیمه شعبان" to "نیمه شعبان"
                )
                val matchKey = keywords.entries.firstOrNull { q.contains(it.key) }?.value
                if (matchKey != null) {
                    var found: Pair<String, LocalDate>? = null
                    for (i in 0..370) {
                        val d = today.plusDays(i.toLong())
                        val j = CalendarConverter.gregorianToJalali(d.year, d.monthValue, d.dayOfMonth)
                        val occ = ctx.occasionsProvider(j, d).firstOrNull { normalize(it.title).contains(normalize(matchKey)) }
                        if (occ != null) {
                            found = occ.title to d
                            break
                        }
                    }
                    found
                } else {
                    detectRelativeDate(q, today)?.first?.let { d ->
                        val j = CalendarConverter.gregorianToJalali(d.year, d.monthValue, d.dayOfMonth)
                        PersianText.jalaliDateFull(j, pDigits) to d
                    }
                }
            }
        }

        if (target == null) {
            return AssistantReply(
                text = "کدام مناسبت یا تاریخ را می‌خواهید بشمارم؟ مثلاً بپرسید: «چند روز تا نوروز؟»، «چند روز تا یلدا؟» یا «چند روز تا رمضان؟».",
                intent = IntentKind.COUNTDOWN,
                suggestions = listOf("چند روز تا نوروز؟", "چند روز تا یلدا؟", "چند روز تا تولدم؟"),
                newState = state
            )
        }

        val days = ChronoUnit.DAYS.between(today, target.second)
        val tj = CalendarConverter.gregorianToJalali(target.second.year, target.second.monthValue, target.second.dayOfMonth)
        val text = when {
            days == 0L -> "امروز روز ${target.first} است! ✨"
            days > 0L -> "تا ${target.first} دقیقاً ${digits(days.toString(), pDigits)} روز باقی مانده است."
            else -> "از ${target.first} دقیقاً ${digits((-days).toString(), pDigits)} روز گذشته است."
        }
        return AssistantReply(
            text = text,
            intent = IntentKind.COUNTDOWN,
            highlights = listOf("تاریخ" to PersianText.jalaliDateFull(tj, pDigits)),
            actions = listOf(AssistantAction.OpenDay(tj, "مشاهده در تقویم")),
            suggestions = listOf("تعطیلی بعدی کی هست؟", "چند روز تا تولدم؟"),
            newState = state.copy(lastDate = target.second, lastIntent = IntentKind.COUNTDOWN)
        )
    }
}
