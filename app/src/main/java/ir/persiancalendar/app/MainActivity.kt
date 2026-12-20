package ir.persiancalendar.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import android.graphics.Color as AndroidColor
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import ir.persiancalendar.app.data.prefs.ThemeMode
import ir.persiancalendar.app.di.AppContainer
import ir.persiancalendar.app.notifications.NotificationHelper
import ir.persiancalendar.app.notifications.OngoingDateNotifier
import ir.persiancalendar.app.ui.MainScreen
import ir.persiancalendar.app.ui.onboarding.OnboardingScreen
import ir.persiancalendar.app.ui.theme.PersianCalendarTheme
import kotlinx.coroutines.flow.first

/**
 * اکتیویتی اصلی — کل اپلیکیشن با Jetpack Compose و راست‌به‌چپ کامل.
 */
class MainActivity : ComponentActivity() {

    /** تب درخواستی از اعلان (۰=تقویم ۱=اوقات شرعی ۲=قبله ۳=رویدادها ۴=یادآورها ۵=تنظیمات؛ ‎-1‎ = هیچ) */
    private val openTabRequest = mutableIntStateOf(-1)

    /** باز شدن برنامه روی پنل اطلاعیه‌ها — لمس اعلان اطلاعیه (نسخه ۱.۱۱.۱۶) */
    private val openAnnouncements = mutableStateOf(false)

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) Toast.makeText(
            this,
            "اعلان‌ها فعال نیست — یادآورها، اذان و اعلان تاریخ نمی‌رسند؛ " +
                "از تنظیمات ← اعلان‌ها فعالش کنید",
            Toast.LENGTH_LONG
        ).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openTabRequest.intValue = tabFromIntent(intent)
        openAnnouncements.value =
            intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_ANNOUNCEMENTS, false) ?: false

        val settingsRepo = AppContainer.settingsRepo(this)
        val initialSettings = runCatching {
            kotlinx.coroutines.runBlocking { settingsRepo.settings.first() }
        }.getOrDefault(ir.persiancalendar.app.data.prefs.AppSettings())

        if (initialSettings.onboardingDone &&
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) {
            runCatching {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            val settings by settingsRepo.settings.collectAsState(initial = initialSettings)
            val isDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }

            PersianCalendarTheme(themeMode = settings.themeMode, accent = settings.accent) {
                // راست‌به‌چپ برای همه صفحه‌ها
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        if (settings.onboardingDone) {
                            MainScreen(
                                settings = settings,
                                openTabRequest = openTabRequest.intValue,
                                openAnnouncements = openAnnouncements.value,
                                // نسخهٔ ۱.۱۱.۵۳: پاک‌سازی وضعیت درخواست پس از مصرف
                                onTabRequestConsumed = { openTabRequest.intValue = -1 },
                                onAnnouncementsConsumed = { openAnnouncements.value = false }
                            )
                        } else {
                            // ---------- ویزارد راه‌اندازی اولیه (نسخه ۱.۱۱.۴) ----------
                            OnboardingScreen(settings = settings)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // اگر اپ باز باشد و از اعلان دوباره آمده باشد (launchMode=singleTop)
        tabFromIntent(intent).takeIf { it >= 0 }?.let { openTabRequest.intValue = it }
        if (intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_ANNOUNCEMENTS, false) == true) {
            openAnnouncements.value = true
        }
    }

    override fun onResume() {
        super.onResume()
        // نسخهٔ ۱.۱۱.۳۳ (الزام کاربر): باز شدن اپ دیگر اذان را قطع نمی‌کند؛
        // اذان تا پایان خودش یا لمس «توقف» ادامه دارد (تنظیم «توقف اذان با
        // خروج از صفحه» فقط برای خروج از صفحهٔ اذان است، نه کل برنامه)
        // نسخه ۱.۱۱.۱۴: اعلان همیشگی تاریخ با هر باز شدن اپ دوباره راه می‌افتد
        // (سرویس Foreground — مثل برنامه‌های ADM/VPN همیشه در نوار وضعیت می‌ماند)
        runCatching { OngoingDateNotifier.update(this) }
        // به‌روزرسانی ویجت هنگام باز شدن اپ
        ir.persiancalendar.app.widget.CalendarWidgetProvider.updateAll(this)
    }

    private fun tabFromIntent(intent: Intent?): Int = when (intent?.getStringExtra(OngoingDateNotifier.EXTRA_OPEN_TAB)) {
        OngoingDateNotifier.TAB_EVENTS -> 3 // ترتیب تب‌ها از نسخه ۱.۱۱: ۰=تقویم ۱=اوقات ۲=قبله ۳=رویدادها ۴=یادآورها ۵=تنظیمات
        OngoingDateNotifier.TAB_PRAYER -> 1
        OngoingDateNotifier.TAB_REMINDERS -> 4
        OngoingDateNotifier.TAB_QIBLA -> 2
        else -> -1
    }
}
