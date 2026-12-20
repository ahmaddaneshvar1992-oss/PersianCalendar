package ir.persiancalendar.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ir.persiancalendar.app.core.prayer.Cities
import ir.persiancalendar.app.core.prayer.PrayerMethod
import ir.persiancalendar.app.notifications.StatusBarDayIcon
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// نسخهٔ ۱.۱۱.۳۰: internal تا AdminSecrets فلاور «admin» (رمز پنل + توکن) هم
// از همین DataStore استفاده کند؛ در فلاور عمومی هیچ کلیدی از این دو وجود ندارد
internal val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** حالت نمایش تم */
enum class ThemeMode(val label: String) {
    SYSTEM("هماهنگ با سیستم"),
    LIGHT("روشن"),
    DARK("تاریک");

    companion object {
        fun fromOrdinal(i: Int) = entries.getOrElse(i) { SYSTEM }
    }
}

/** پالت رنگ اپلیکیشن */
enum class AccentPalette(val label: String) {
    GREEN("زمرد و طلا"),
    TEAL("فیروزه‌ای و طلا"),
    BLUE("سرمه‌ای و طلا"),
    PURPLE("لاجوردی و طلا");

    companion object {
        fun fromOrdinal(i: Int) = entries.getOrElse(i) { BLUE }
    }
}

/** داده‌های تنظیمات به‌صورت یکجا برای UI (نسخه ۱.۱۱.۵: فیلدهای تبلیغات حذف شدند) */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accent: AccentPalette = AccentPalette.BLUE,
    val persianDigits: Boolean = true,
    val showHijri: Boolean = true,
    val cityIndex: Int = Cities.DEFAULT_INDEX,
    val prayerMethod: PrayerMethod = PrayerMethod.TEHRAN,
    val prayerNotifications: Set<Int> = setOf(1, 3, 5), // صبح، ظهر، مغرب
    val useCurrentLocation: Boolean = false,
    // ---------- نسخه ۱.۲: اذان دلخواه + پنل مدیریت (۱.۱۱.۸: اذان‌های واقعی) ----------
    /** صدای اذان: moazenzadeh / rezayian / none (کلیدهای قدیمی در AdhanSounds نرمال می‌شوند) */
    val adhanSound: String = "moazenzadeh",
    // ---------- نسخهٔ ۱.۱۱.۳۳: صفحهٔ خودکار اذان ----------
    /** باز شدن خودکار صفحهٔ اوقات شرعی هنگام رسیدن وقت اذان
     *  نسخهٔ ۱.۱۱.۳۴ (نکتهٔ Google Play کاربر): پیش‌فرض «خاموش» شد —
     *  Full-Screen Intent در اندروید ۱۴+ برای اپ‌های غیرتماسی/غیرآلارمی
     *  محدود است؛ فقط با تأیید صریح کاربر روشن می‌شود تا در بازبینی استور
     *  مشکلی پیش نیاید.
     *  نسخهٔ ۱.۱۱.۴۸ (مورد معلق «اعلان تمام‌صفحه اذان»): پیش‌فرض «روشن» شد —
     *  توزیع برنامه از طریق GitHub و نصب مستقیم است نه گوگل‌پلی، پس دغدغهٔ
     *  بازبینی استور منتفی است و درخواست اصلی کاربر (از ۱.۱۱.۳۳) همین بود؛
     *  روی اندروید ۱۴+ اگر کاربر دسترسی را نداده باشد، اعلان اذان خودش
     *  راهنمای روشن‌کردن دسترسی را نشان می‌دهد (shouldShowFullScreenHint). */
    val azanAutoOpenScreen: Boolean = true,
    /** نمایش تمام‌صفحه حتی وقتی گوشی روشن و باز است و اپ دیگری جلوی صفحه است */
    val azanAlwaysFullScreen: Boolean = true,
    /** با خروج از صفحهٔ اذان، پخش هم متوقف شود؟ */
    val azanStopOnExit: Boolean = false,
    /** رمز پنل مدیریت — نسخهٔ ۱.۱۱.۳۰ به AdminSecrets (فلاور admin) منتقل شد */
    /** اعلان همیشگی تاریخ امروز در نوار وضعیت */
    val ongoingDateNotif: Boolean = true,
    // ---------- نسخه ۱.۱۱.۴: ویزارد راه‌اندازی اولیه ----------
    /** آیا ویزارد ۵ گامی قبل از ورود به برنامه تکمیل شده؟ */
    val onboardingDone: Boolean = false,
    // ---------- نسخه ۱.۱۱.۱۶ (درخواست کاربر مطابق عکس): مشخصات کاربر در راه‌اندازی ----------
    /** جنسیت کاربر: "" / "male" / "female" — گام پنجم راه‌اندازی اولیه */
    val profileGender: String = "",
    /** تاریخ تولد شمسی با قالب "jy/jm/jd" — خالی یعنی انتخاب نشده؛
     *  نسخهٔ ۱.۱۱.۳۴: سال ۰ یعنی «بدون سال» (کارت تولد فقط روز/ماه)
     *  حریم خصوصی: فقط محلی — allowBackup=false است و هرگز به شبکه نمی‌رود */
    val profileBirth: String = "",
    // ---------- نسخهٔ ۱.۱۱.۳۵: تبلیغات مدیریت‌شده (بدون کنترل کاربر) + کارت تولد ----------
    // (سوئیچ کاربر adsEnabled حذف شد — تبلیغات فقط با کلید adsEnabled فید امضاشده کنترل می‌شود)
    /** نمایش کارت «روز تولد شما» در صفحه اصلی */
    val birthdayCardVisible: Boolean = true,
    // ---------- نسخهٔ ۱.۱۱.۳۹: نمای ماهانهٔ بهبودیافته (همه پیش‌فرض خاموش) ----------
    /** عدد کوچک میلادی زیر عدد شمسی در خانه‌های نمای ماهانه */
    val showGregorianInCells: Boolean = false,
    /** عدد کوچک قمری زیر عدد شمسی در خانه‌های نمای ماهانه */
    val showHijriInCells: Boolean = false,
    /** ستون باریک شمارهٔ هفتهٔ سال کنار جدول ماهانه */
    val showWeekNumber: Boolean = false,
    // ---------- نسخهٔ ۱.۱۱.۴۰: نمای هفتگی + حالت تراکم ----------
    /** شروع هفته در نمای هفتگی — شنبه (پیش‌فرض) یا یکشنبه */
    val weekStartSaturday: Boolean = true,
    /** حالت تراکم: رنگ پس‌زمینهٔ روزها بر اساس تعداد رویدادها (۴ سطح) */
    val densityMode: Boolean = false,
    // ---------- نسخهٔ ۱.۱۱.۴۱: ذکر روزهای هفته ----------
    /** کارت «ذکر امروز» در صفحه اصلی + بخش «ذکر روز» در پنل جزئیات (پیش‌فرض: روشن) */
    val showWeekdayAzkar: Boolean = true,
    // ---------- ویژگی‌های جدید: روزه‌داری، نشانگرهای قمری و چیدمان کارت‌ها ----------
    /** نمایش کارت حالت روزه‌داری (امساک و افطار) در صفحه اصلی تقویم */
    val fastingModeEnabled: Boolean = true,
    /** نمایش نشانگرهای ظریف قمر در عقرب و ایام‌البیض در تقویم */
    val showLunarCellBadges: Boolean = true,
    /** ترتیب کارت‌های صفحه اصلی (شناسه HomeCardId با ویرگول جدا شده) */
    val homeCardOrder: String = "",
    /** کارت‌های پنهان‌شده صفحه اصلی (شناسه HomeCardId با ویرگول جدا شده) */
    val homeCardsHidden: String = ""
    // نسخهٔ ۱.۱۱.۳۰ (بازرسی امنیتی): adminPin و githubToken به AdminSecrets
    // (فلاور «admin») منتقل شدند — در APK عمومی نه فیلدی هست، نه کلید DataStore،
    // نه کد انتشار؛ پنل مدیریت اصلاً در نسخهٔ عمومی کامپایل نمی‌شود.
)

/** مخزن تنظیمات مبتنی بر DataStore */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = intPreferencesKey("theme_mode")
        val ACCENT = intPreferencesKey("accent_palette")
        val PERSIAN_DIGITS = booleanPreferencesKey("persian_digits")
        val SHOW_HIJRI = booleanPreferencesKey("show_hijri")
        val CITY = intPreferencesKey("city_index")
        val PRAYER_METHOD = intPreferencesKey("prayer_method")
        val PRAYER_NOTIF = intPreferencesKey("prayer_notif_mask")
        val USE_LOCATION = booleanPreferencesKey("use_current_location")
        // ---------- نسخه ۱.۲ ----------
        val ADHAN_SOUND = stringPreferencesKey("adhan_sound")
        // ---------- نسخهٔ ۱.۱۱.۳۳: صفحهٔ خودکار اذان ----------
        val AZAN_AUTO_OPEN = booleanPreferencesKey("azan_auto_open_screen")
        val AZAN_ALWAYS_FULL = booleanPreferencesKey("azan_always_fullscreen")
        val AZAN_STOP_ON_EXIT = booleanPreferencesKey("azan_stop_on_exit")
        // ---------- نسخهٔ ۱.۱۱.۳۵: سبک آیکون نوار وضعیت + کارت تولد ----------
        // (کلید قدیمی ads_enabled در DataStore بی‌اثر مانده — تبلیغات فقط با فید کنترل می‌شود)
        val BIRTHDAY_VISIBLE = booleanPreferencesKey("birthday_card_visible")
        // ---------- نسخهٔ ۱.۱۱.۳۹: نمای ماهانهٔ بهبودیافته ----------
        val SHOW_GREGORIAN_IN_CELLS = booleanPreferencesKey("cell_show_gregorian")
        val SHOW_HIJRI_IN_CELLS = booleanPreferencesKey("cell_show_hijri")
        val SHOW_WEEK_NUMBER = booleanPreferencesKey("cell_show_week_number")
        // ---------- نسخهٔ ۱.۱۱.۴۰: شروع هفته + حالت تراکم ----------
        val WEEK_START_SATURDAY = booleanPreferencesKey("week_start_saturday")
        val DENSITY_MODE = booleanPreferencesKey("cell_density_mode")
        // ---------- نسخهٔ ۱.۱۱.۴۱: ذکر روزهای هفته ----------
        val SHOW_WEEKDAY_AZKAR = booleanPreferencesKey("show_weekday_azkar")
        // ---------- نسخه ۱.۳ ----------
        val ONGOING_DATE = booleanPreferencesKey("ongoing_date_notif")
        // ---------- نسخه ۱.۱۱.۴: ویزارد راه‌اندازی اولیه ----------
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        // ---------- نسخه ۱.۱۱.۱۶: مشخصات کاربر (جنسیت و تاریخ تولد) ----------
        val PROFILE_GENDER = stringPreferencesKey("profile_gender")
        val PROFILE_BIRTH = stringPreferencesKey("profile_birth")
        // ---------- ویژگی‌های جدید: روزه‌داری، نشانگرهای قمری و چیدمان کارت‌ها ----------
        val FASTING_MODE_ENABLED = booleanPreferencesKey("fasting_mode_enabled")
        val SHOW_LUNAR_CELL_BADGES = booleanPreferencesKey("show_lunar_cell_badges")
        val HOME_CARD_ORDER = stringPreferencesKey("home_card_order")
        val HOME_CARDS_HIDDEN = stringPreferencesKey("home_cards_hidden")
        // (کلیدهای تبلیغات نسخه‌های قدیمی در DataStore بی‌اثر مانده‌اند — نسخه ۱.۱۱.۵)
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeMode = ThemeMode.fromOrdinal(p[Keys.THEME] ?: ThemeMode.DARK.ordinal),
            accent = AccentPalette.fromOrdinal(p[Keys.ACCENT] ?: AccentPalette.BLUE.ordinal),
            persianDigits = p[Keys.PERSIAN_DIGITS] ?: true,
            showHijri = p[Keys.SHOW_HIJRI] ?: true,
            cityIndex = p[Keys.CITY] ?: Cities.DEFAULT_INDEX,
            prayerMethod = PrayerMethod.fromOrdinal(p[Keys.PRAYER_METHOD] ?: 0),
            // ماسک بیت‌ها: ۱=صبح ۲=طلوع ۴=ظهر ۸=عصر ۱۶=غروب ۳۲=مغرب ۶۴=عشا
            prayerNotifications = decodeMask(p[Keys.PRAYER_NOTIF] ?: (1 or 4 or 32)),
            useCurrentLocation = p[Keys.USE_LOCATION] ?: false,
            adhanSound = p[Keys.ADHAN_SOUND] ?: "moazenzadeh",
            azanAutoOpenScreen = p[Keys.AZAN_AUTO_OPEN] ?: true,
            azanAlwaysFullScreen = p[Keys.AZAN_ALWAYS_FULL] ?: true,
            azanStopOnExit = p[Keys.AZAN_STOP_ON_EXIT] ?: false,
            ongoingDateNotif = p[Keys.ONGOING_DATE] ?: true,
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            profileGender = p[Keys.PROFILE_GENDER] ?: "",
            profileBirth = p[Keys.PROFILE_BIRTH] ?: "",
            birthdayCardVisible = p[Keys.BIRTHDAY_VISIBLE] ?: true,
            showGregorianInCells = p[Keys.SHOW_GREGORIAN_IN_CELLS] ?: false,
            showHijriInCells = p[Keys.SHOW_HIJRI_IN_CELLS] ?: false,
            showWeekNumber = p[Keys.SHOW_WEEK_NUMBER] ?: false,
            weekStartSaturday = p[Keys.WEEK_START_SATURDAY] ?: true,
            densityMode = p[Keys.DENSITY_MODE] ?: false,
            showWeekdayAzkar = p[Keys.SHOW_WEEKDAY_AZKAR] ?: true,
            fastingModeEnabled = p[Keys.FASTING_MODE_ENABLED] ?: true,
            showLunarCellBadges = p[Keys.SHOW_LUNAR_CELL_BADGES] ?: true,
            homeCardOrder = p[Keys.HOME_CARD_ORDER] ?: "",
            homeCardsHidden = p[Keys.HOME_CARDS_HIDDEN] ?: ""
        )
    }

    /** خواندن همگام تنظیمات — فقط از نخ پس‌زمینه (BroadcastReceiver / coroutine IO) */
    fun settingsBlocking(): AppSettings = kotlinx.coroutines.runBlocking {
        settings.first()
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME] = mode.ordinal }
    suspend fun setAccent(accent: AccentPalette) = context.dataStore.edit { it[Keys.ACCENT] = accent.ordinal }
    suspend fun setPersianDigits(b: Boolean) = context.dataStore.edit { it[Keys.PERSIAN_DIGITS] = b }
    suspend fun setShowHijri(b: Boolean) = context.dataStore.edit { it[Keys.SHOW_HIJRI] = b }
    suspend fun setCityIndex(i: Int) {
        context.dataStore.edit { it[Keys.CITY] = i }
        // ویجت هواشناسی — نسخه ۱.۱۱.۱۳: با تغییر شهر، کش باطل و ویجت تازه شود
        // (هرگز نباید ذخیره‌سازی تنظیمات را مختل کند)
        runCatching { ir.persiancalendar.app.widget.WeatherWidgetProvider.onCityChanged(context) }
        reschedulePrayerAlarms()
    }

    /**
     * زمان‌بندی مجدد اذان‌ها پس از تغییر شهر یا روش محاسبه — نسخهٔ ۱.۱۱.۳۳
     * (الزام: «تغییر شهر یا روش محاسبه، همه alarmها را دوباره برنامه‌ریزی کن»)
     */
    private suspend fun reschedulePrayerAlarms() {
        runCatching {
            val s = settings.first()
            ir.persiancalendar.app.notifications.AlarmScheduler.schedulePrayerAlarms(
                context, s.prayerNotifications, cityIndex = s.cityIndex, method = s.prayerMethod
            )
        }
    }
    suspend fun setPrayerMethod(m: PrayerMethod) {
        context.dataStore.edit { it[Keys.PRAYER_METHOD] = m.ordinal }
        reschedulePrayerAlarms()
    }
    suspend fun setPrayerNotifications(s: Set<Int>) {
        context.dataStore.edit { it[Keys.PRAYER_NOTIF] = encodeMask(s) }
        reschedulePrayerAlarms()
    }
    suspend fun setUseCurrentLocation(b: Boolean) = context.dataStore.edit { it[Keys.USE_LOCATION] = b }

    // ---------- نسخه ۱.۲: اذان دلخواه + پنل مدیریت ----------
    suspend fun setAdhanSound(key: String) = context.dataStore.edit { it[Keys.ADHAN_SOUND] = key }

    // ---------- نسخهٔ ۱.۱۱.۳۳: صفحهٔ خودکار اذان ----------
    suspend fun setAzanAutoOpenScreen(b: Boolean) = context.dataStore.edit { it[Keys.AZAN_AUTO_OPEN] = b }
    suspend fun setAzanAlwaysFullScreen(b: Boolean) = context.dataStore.edit { it[Keys.AZAN_ALWAYS_FULL] = b }
    suspend fun setAzanStopOnExit(b: Boolean) = context.dataStore.edit { it[Keys.AZAN_STOP_ON_EXIT] = b }

    // ---------- نسخه ۱.۳: اعلان همیشگی ----------
    suspend fun setOngoingDateNotif(b: Boolean) =
        context.dataStore.edit { it[Keys.ONGOING_DATE] = b }

    // ---------- نسخه ۱.۱۱.۴: ویزارد راه‌اندازی اولیه ----------
    suspend fun setOnboardingDone(b: Boolean) =
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = b }

    // ---------- نسخه ۱.۱۱.۱۶: مشخصات کاربر (گام پنجم راه‌اندازی — درخواست کاربر) ----------
    suspend fun setProfileGender(g: String) =
        context.dataStore.edit { it[Keys.PROFILE_GENDER] = g }

    suspend fun setProfileBirth(jy: Int, jm: Int, jd: Int) =
        context.dataStore.edit { it[Keys.PROFILE_BIRTH] = "$jy/$jm/$jd" }

    // ---------- نسخهٔ ۱.۱۱.۳۵: سبک آیکون نوار وضعیت + کارت تولد ----------
    suspend fun setBirthdayCardVisible(b: Boolean) = context.dataStore.edit { p ->
        p[Keys.BIRTHDAY_VISIBLE] = b
        val hidden = HomeLayoutLogic.parseHidden(p[Keys.HOME_CARDS_HIDDEN] ?: "").toMutableSet()
        if (b) hidden.remove(HomeCardId.BIRTHDAY) else hidden.add(HomeCardId.BIRTHDAY)
        p[Keys.HOME_CARDS_HIDDEN] = HomeLayoutLogic.serializeHidden(hidden)
    }

    // ---------- نسخهٔ ۱.۱۱.۳۹: نمای ماهانهٔ بهبودیافته — اعمال فوری و ماندگار ----------
    suspend fun setShowGregorianInCells(b: Boolean) =
        context.dataStore.edit { it[Keys.SHOW_GREGORIAN_IN_CELLS] = b }
    suspend fun setShowHijriInCells(b: Boolean) =
        context.dataStore.edit { it[Keys.SHOW_HIJRI_IN_CELLS] = b }
    suspend fun setShowWeekNumber(b: Boolean) =
        context.dataStore.edit { it[Keys.SHOW_WEEK_NUMBER] = b }

    // ---------- نسخهٔ ۱.۱۱.۴۰: شروع هفته + حالت تراکم — اعمال فوری و ماندگار ----------
    suspend fun setWeekStartSaturday(b: Boolean) =
        context.dataStore.edit { it[Keys.WEEK_START_SATURDAY] = b }
    suspend fun setDensityMode(b: Boolean) =
        context.dataStore.edit { it[Keys.DENSITY_MODE] = b }

    // ---------- نسخهٔ ۱.۱۱.۴۱: ذکر روزهای هفته — اعمال فوری و ماندگار ----------
    suspend fun setShowWeekdayAzkar(b: Boolean) = context.dataStore.edit { p ->
        p[Keys.SHOW_WEEKDAY_AZKAR] = b
        val hidden = HomeLayoutLogic.parseHidden(p[Keys.HOME_CARDS_HIDDEN] ?: "").toMutableSet()
        if (b) hidden.remove(HomeCardId.AZKAR) else hidden.add(HomeCardId.AZKAR)
        p[Keys.HOME_CARDS_HIDDEN] = HomeLayoutLogic.serializeHidden(hidden)
    }

    // ---------- روزه‌داری، نشانگرهای قمری و چیدمان صفحه اصلی ----------
    suspend fun setFastingModeEnabled(b: Boolean) = context.dataStore.edit { p ->
        p[Keys.FASTING_MODE_ENABLED] = b
        val hidden = HomeLayoutLogic.parseHidden(p[Keys.HOME_CARDS_HIDDEN] ?: "").toMutableSet()
        if (b) hidden.remove(HomeCardId.FASTING) else hidden.add(HomeCardId.FASTING)
        p[Keys.HOME_CARDS_HIDDEN] = HomeLayoutLogic.serializeHidden(hidden)
    }

    suspend fun setShowLunarCellBadges(b: Boolean) =
        context.dataStore.edit { it[Keys.SHOW_LUNAR_CELL_BADGES] = b }

    suspend fun setHomeCardOrder(order: List<HomeCardId>) =
        context.dataStore.edit { it[Keys.HOME_CARD_ORDER] = HomeLayoutLogic.serializeOrder(order) }

    suspend fun setHomeCardVisible(id: HomeCardId, visible: Boolean) = context.dataStore.edit { p ->
        val hidden = HomeLayoutLogic.parseHidden(p[Keys.HOME_CARDS_HIDDEN] ?: "").toMutableSet()
        if (visible) hidden.remove(id) else hidden.add(id)
        p[Keys.HOME_CARDS_HIDDEN] = HomeLayoutLogic.serializeHidden(hidden)
        when (id) {
            HomeCardId.FASTING -> p[Keys.FASTING_MODE_ENABLED] = visible
            HomeCardId.AZKAR -> p[Keys.SHOW_WEEKDAY_AZKAR] = visible
            HomeCardId.BIRTHDAY -> p[Keys.BIRTHDAY_VISIBLE] = visible
            else -> Unit
        }
    }

    suspend fun resetHomeLayout() = context.dataStore.edit { p ->
        p[Keys.HOME_CARD_ORDER] = ""
        p[Keys.HOME_CARDS_HIDDEN] = ""
        p[Keys.FASTING_MODE_ENABLED] = true
        p[Keys.SHOW_WEEKDAY_AZKAR] = true
        p[Keys.BIRTHDAY_VISIBLE] = true
    }


    companion object {
        fun encodeMask(s: Set<Int>): Int = s.fold(0) { acc, i -> acc or (1 shl i) }
        fun decodeMask(mask: Int): Set<Int> =
            (0..6).filter { mask and (1 shl it) != 0 }.toSet()
    }
}
