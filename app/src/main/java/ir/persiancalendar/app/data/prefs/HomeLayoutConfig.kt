package ir.persiancalendar.app.data.prefs

/**
 * شناسه کارت‌های قابل شخصی‌سازی در صفحه اصلی تقویم
 */
enum class HomeCardId(val title: String, val subtitle: String) {
    WEATHER_TRIO(
        title = "خلاصه روز و آب‌وهوا",
        subtitle = "کارت سه‌گانه تاریخ و وضعیت آب‌وهوای زنده"
    ),
    FASTING(
        title = "حالت روزه‌داری (امساک و افطار)",
        subtitle = "شمارش معکوس امساک، افطار و وضعیت ایام‌البیض"
    ),
    PINNED_EVENTS(
        title = "شمارش معکوس رویدادهای مهم",
        subtitle = "نمایش کارت شمارش معکوس رویدادهای سنجاق‌شده"
    ),
    OCCASIONS(
        title = "مناسبت‌ها و رویدادهای روز",
        subtitle = "مناسبت‌های رسمی و رویدادهای روز انتخاب‌شده"
    ),
    PRAYER(
        title = "اوقات شرعی",
        subtitle = "نوار اوقات شرعی روزانه و جدول ماهانه"
    ),
    AZKAR(
        title = "ذکر امروز",
        subtitle = "ذکر ویژه روزهای هفته"
    ),
    BIRTHDAY(
        title = "روز تولد شما",
        subtitle = "شمارش معکوس تا تولد بعدی"
    ),
    MONTH_OCCASIONS(
        title = "مناسبت‌های این ماه",
        subtitle = "فهرست کامل مناسبت‌ها و تعطیلات ماه"
    )
}

/**
 * منطق خالص مرتب‌سازی و پنهان‌سازی کارت‌های صفحه اصلی
 */
object HomeLayoutLogic {

    val defaultOrder: List<HomeCardId> = listOf(
        HomeCardId.WEATHER_TRIO,
        HomeCardId.FASTING,
        HomeCardId.PINNED_EVENTS,
        HomeCardId.OCCASIONS,
        HomeCardId.PRAYER,
        HomeCardId.AZKAR,
        HomeCardId.BIRTHDAY,
        HomeCardId.MONTH_OCCASIONS
    )

    fun parseOrder(raw: String): List<HomeCardId> {
        if (raw.isBlank()) return defaultOrder
        val seen = LinkedHashSet<HomeCardId>()
        raw.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { token ->
                runCatching { HomeCardId.valueOf(token) }.getOrNull()?.let { seen.add(it) }
            }
        // افزودن کارت‌های جدیدی که در نسخه‌های بعدی اضافه شده‌اند
        defaultOrder.forEach { seen.add(it) }
        return seen.toList()
    }

    fun serializeOrder(order: List<HomeCardId>): String =
        order.distinct().joinToString(",") { it.name }

    fun parseHidden(raw: String): Set<HomeCardId> {
        if (raw.isBlank()) return emptySet()
        return raw.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { token -> runCatching { HomeCardId.valueOf(token) }.getOrNull() }
            .toSet()
    }

    fun serializeHidden(hidden: Set<HomeCardId>): String =
        hidden.joinToString(",") { it.name }

    fun moveUp(order: List<HomeCardId>, id: HomeCardId): List<HomeCardId> {
        val idx = order.indexOf(id)
        if (idx <= 0) return order
        val mutable = order.toMutableList()
        val tmp = mutable[idx - 1]
        mutable[idx - 1] = mutable[idx]
        mutable[idx] = tmp
        return mutable
    }

    fun moveDown(order: List<HomeCardId>, id: HomeCardId): List<HomeCardId> {
        val idx = order.indexOf(id)
        if (idx < 0 || idx >= order.lastIndex) return order
        val mutable = order.toMutableList()
        val tmp = mutable[idx + 1]
        mutable[idx + 1] = mutable[idx]
        mutable[idx] = tmp
        return mutable
    }

    fun isCardVisible(id: HomeCardId, hidden: Set<HomeCardId>, settings: AppSettings): Boolean {
        if (id in hidden) return false
        return when (id) {
            HomeCardId.FASTING -> settings.fastingModeEnabled
            HomeCardId.AZKAR -> settings.showWeekdayAzkar
            HomeCardId.BIRTHDAY -> settings.birthdayCardVisible
            else -> true
        }
    }
}
