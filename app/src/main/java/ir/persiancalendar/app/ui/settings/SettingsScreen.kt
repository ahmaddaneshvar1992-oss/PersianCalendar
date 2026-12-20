package ir.persiancalendar.app.ui.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.persiancalendar.app.R
import ir.persiancalendar.app.core.calendar.CalendarConverter
import ir.persiancalendar.app.core.calendar.PersianText
import ir.persiancalendar.app.core.prayer.Cities
import ir.persiancalendar.app.core.prayer.PrayerMethod
import ir.persiancalendar.app.core.prayer.PrayerTimesCalculator
import ir.persiancalendar.app.data.backup.BackupManager
import ir.persiancalendar.app.data.prefs.AccentPalette
import ir.persiancalendar.app.data.prefs.AppSettings
import ir.persiancalendar.app.data.prefs.ThemeMode
import ir.persiancalendar.app.di.AppContainer
import ir.persiancalendar.app.notifications.AlarmScheduler
import ir.persiancalendar.app.notifications.OngoingDateNotifier
import ir.persiancalendar.app.ui.calendar.formatHour
import ir.persiancalendar.app.ui.components.MosqueSilhouetteCanvas
import ir.persiancalendar.app.ui.components.RemoveAdsDialog
import ir.persiancalendar.app.ui.components.SectionCard
import ir.persiancalendar.app.ui.components.SimpleDropdown
import ir.persiancalendar.app.ui.components.rememberFileWriters
import ir.persiancalendar.app.ui.dev.DevGate
import ir.persiancalendar.app.ui.shareApp
import ir.persiancalendar.app.ui.theme.EmeraldNightBg
import ir.persiancalendar.app.ui.theme.NavyNightBg
import ir.persiancalendar.app.ui.theme.PersianGoldBright
import ir.persiancalendar.app.ui.theme.PersianGoldOnPrimary
import ir.persiancalendar.app.ui.theme.persianGoldColor
import ir.persiancalendar.app.widget.CalendarWidgetProvider
import ir.persiancalendar.app.widget.WeatherWidgetProvider
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * صفحه تنظیمات مطابق تصویر مرجع ۳:
 * کنترل سه‌حالته تم، پالت شب ایرانی، روش محاسبه اذان، اعلان همیشگی،
 * پیش‌نمایش زنده ویجت‌های صفحه اصلی و امکانات بکاپ و حساب کاربری.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onOpenAccount: () -> Unit,
    onDevPanel: () -> Unit,
    onOpenSupport: () -> Unit = {},
    onOpenAssistant: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = AppContainer.settingsRepo(context)
    var showChangelog by remember { mutableStateOf(false) }
    var showHomeLayoutSheet by remember { mutableStateOf(false) }
    val gold = persianGoldColor()

    val (exportFile, importFile) = rememberFileWriters(
        onExport = { uri ->
            scope.launch {
                val events = AppContainer.eventDao(context).getAll()
                val json = BackupManager.exportToJson(events)
                val ok = BackupManager.writeToFile(context, uri, json)
                Toast.makeText(
                    context,
                    if (ok) "پشتیبان با موفقیت ذخیره شد" else "ذخیره پشتیبان ناموفق بود",
                    Toast.LENGTH_SHORT
                ).show()
            }
        },
        onImport = { uri ->
            scope.launch {
                val json = BackupManager.readFromFile(context, uri)
                if (json == null) {
                    Toast.makeText(context, "خواندن فایل ناموفق بود", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                runCatching {
                    val events = BackupManager.importFromJson(json)
                    val dao = AppContainer.eventDao(context)
                    dao.deleteAll()
                    events.forEach { dao.insert(it) }
                    AlarmScheduler.rescheduleAllEvents(context)
                    Toast.makeText(context, "${events.size} رویداد بازیابی شد", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "فایل پشتیبان معتبر نیست", Toast.LENGTH_SHORT).show()
                }
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ---------- ۱. کارت تنظیمات اصلی (مطابق تصویر مرجع ۳) ----------
        SectionCard {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = null,
                        tint = gold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "تنظیمات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Spacer(Modifier.height(12.dp))

                // انتخاب سه‌گانه تم (تیره / پیش‌فرض سیستم / روشن) مطابق تصویر مرجع ۳
                Text(
                    "تم (ظاهر برنامه)",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ThemePillOption(
                            label = "تیره",
                            icon = Icons.Filled.DarkMode,
                            selected = settings.themeMode == ThemeMode.DARK,
                            modifier = Modifier.weight(1f),
                            onClick = { scope.launch { repo.setThemeMode(ThemeMode.DARK) } }
                        )
                        ThemePillOption(
                            label = "سیستم",
                            icon = Icons.Filled.NightsStay,
                            selected = settings.themeMode == ThemeMode.SYSTEM,
                            modifier = Modifier.weight(1f),
                            onClick = { scope.launch { repo.setThemeMode(ThemeMode.SYSTEM) } }
                        )
                        ThemePillOption(
                            label = "روشن",
                            icon = Icons.Filled.WbSunny,
                            selected = settings.themeMode == ThemeMode.LIGHT,
                            isLightHighlight = true,
                            modifier = Modifier.weight(1f),
                            onClick = { scope.launch { repo.setThemeMode(ThemeMode.LIGHT) } }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(Modifier.height(12.dp))

                // انتخاب پالت رنگی (سرمه‌ای‌طلا / زمرد‌طلا / فیروزه‌ای‌طلا / لاجوردی‌طلا)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Palette,
                        contentDescription = null,
                        tint = gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "پالت رنگ شب",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AccentPalette.entries.forEach { palette ->
                        val baseColor = when (palette) {
                            AccentPalette.BLUE -> NavyNightBg
                            AccentPalette.GREEN -> EmeraldNightBg
                            AccentPalette.TEAL -> Color(0xFF092A33)
                            AccentPalette.PURPLE -> Color(0xFF1A1940)
                        }
                        val selected = settings.accent == palette
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { scope.launch { repo.setAccent(palette) } }
                                .testTag("accent_swatch_${palette.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(baseColor, CircleShape)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.2.dp,
                                        color = if (selected) gold else gold.copy(alpha = 0.45f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = palette.label,
                                        tint = gold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = gold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, gold.copy(alpha = 0.35f))
                    ) {
                        Text(
                            AccentPalette.entries.firstOrNull { it == settings.accent }?.label ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = gold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(Modifier.height(12.dp))

                // روش محاسبه اذان مستقیم داخل تنظیمات (مطابق تصویر مرجع ۳)
                Text(
                    "روش محاسبه اذان",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "برای نمایش دقیق اوقات شرعی و اذان‌ها",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                SimpleDropdown(
                    modifier = Modifier.fillMaxWidth(),
                    label = "روش محاسبه",
                    items = PrayerMethod.entries.map { it.label },
                    selectedIndex = PrayerMethod.entries.indexOf(settings.prayerMethod),
                    onSelected = { idx ->
                        scope.launch { repo.setPrayerMethod(PrayerMethod.entries[idx]) }
                    }
                )

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(Modifier.height(4.dp))

                // اعلان همیشگی تاریخ
                SettingsSwitchRow(
                    title = "اعلان همیشگی تاریخ",
                    subtitle = "نمایش دائمی تاریخ امروز در نوار وضعیت با دکمه‌های سریع",
                    checked = settings.ongoingDateNotif,
                    onCheckedChange = { v ->
                        scope.launch {
                            repo.setOngoingDateNotif(v)
                            if (v) OngoingDateNotifier.update(context)
                            else OngoingDateNotifier.cancel(context)
                        }
                    }
                )
            }
        }

        // ---------- ۲. بخش پیش‌نمایش ویجت‌های صفحه اصلی (مطابق تصویر مرجع ۳) ----------
        WidgetsPreviewSection(
            settings = settings,
            context = context,
            gold = gold
        )

        // ---------- ۳. حساب کاربری، اشتراک‌گذاری و پشتیبانی ----------
        val accountRepo = AppContainer.accountRepo(context)
        val accountUser by accountRepo.sessionUser().collectAsState(initial = null)
        val isPremium by accountRepo.isPremium.collectAsState(initial = false)
        val premiumSource by accountRepo.devicePremiumSource.collectAsState(initial = "")
        var showRemoveAdsDialog by remember { mutableStateOf(false) }

        if (showRemoveAdsDialog) {
            RemoveAdsDialog(
                isPremium = isPremium,
                premiumSource = premiumSource,
                onDismiss = { showRemoveAdsDialog = false }
            )
        }

        SectionCard {
            Column {
                SettingsNavRow(
                    icon = Icons.Filled.WorkspacePremium,
                    title = stringResource(R.string.remove_ads_title),
                    subtitle = if (isPremium) {
                        stringResource(R.string.remove_ads_subtitle_active)
                    } else {
                        stringResource(R.string.remove_ads_subtitle_free)
                    },
                    modifier = Modifier.testTag("settings_remove_ads_row"),
                    onClick = { showRemoveAdsDialog = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                SettingsNavRow(
                    icon = Icons.Filled.Person,
                    title = "حساب کاربری و عضویت ویژه",
                    subtitle = when {
                        isPremium -> "عضو ویژه — سپاس از حمایت شما"
                        accountUser != null -> accountUser?.name ?: ""
                        else -> "ثبت‌نام کاربر جدید / ورود"
                    },
                    modifier = Modifier.testTag("settings_account_row"),
                    onClick = onOpenAccount
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                SettingsNavRow(
                    icon = Icons.Filled.Share,
                    title = "اشتراک‌گذاری برنامه",
                    subtitle = "معرفی بادخزان به دوستان",
                    modifier = Modifier.testTag("settings_share_row"),
                    onClick = { shareApp(context) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                SettingsNavRow(
                    icon = Icons.Filled.SupportAgent,
                    title = "پشتیبانی",
                    subtitle = "ارسال پیام و ایمیل به مدیر",
                    modifier = Modifier.testTag("settings_support_row"),
                    onClick = onOpenSupport
                )
            }
        }

        // ---------- ۴. تنظیمات نمایش تقویم ----------
        SectionCard {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Tune,
                        contentDescription = null,
                        tint = gold,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "نمایش تقویم",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(8.dp))

                SettingsSwitchRow(
                    title = "ارقام فارسی",
                    subtitle = "نمایش اعداد با ارقام فارسی",
                    checked = settings.persianDigits,
                    onCheckedChange = { scope.launch { repo.setPersianDigits(it) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                SettingsSwitchRow(
                    title = "نمایش تاریخ قمری",
                    subtitle = "در سرصفحه و جزئیات روز نشان داده شود",
                    checked = settings.showHijri,
                    onCheckedChange = { scope.launch { repo.setShowHijri(it) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                SettingsSwitchRow(
                    title = stringResource(R.string.month_cell_show_gregorian_title),
                    subtitle = stringResource(R.string.month_cell_show_gregorian_desc),
                    checked = settings.showGregorianInCells,
                    onCheckedChange = { scope.launch { repo.setShowGregorianInCells(it) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                SettingsSwitchRow(
                    title = stringResource(R.string.month_cell_show_hijri_title),
                    subtitle = stringResource(R.string.month_cell_show_hijri_desc),
                    checked = settings.showHijriInCells,
                    onCheckedChange = { scope.launch { repo.setShowHijriInCells(it) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                SettingsSwitchRow(
                    title = stringResource(R.string.month_cell_show_week_number_title),
                    subtitle = stringResource(R.string.month_cell_show_week_number_desc),
                    checked = settings.showWeekNumber,
                    onCheckedChange = { scope.launch { repo.setShowWeekNumber(it) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                SettingsSwitchRow(
                    title = stringResource(R.string.month_density_title),
                    subtitle = stringResource(R.string.month_density_desc),
                    checked = settings.densityMode,
                    onCheckedChange = { scope.launch { repo.setDensityMode(it) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        stringResource(R.string.week_start_title),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.weekStartSaturday,
                            onClick = { scope.launch { repo.setWeekStartSaturday(true) } },
                            label = { Text(stringResource(R.string.week_start_saturday)) }
                        )
                        FilterChip(
                            selected = !settings.weekStartSaturday,
                            onClick = { scope.launch { repo.setWeekStartSaturday(false) } },
                            label = { Text(stringResource(R.string.week_start_sunday)) }
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                SettingsSwitchRow(
                    title = stringResource(R.string.azkar_weekly_title),
                    subtitle = stringResource(R.string.azkar_weekly_desc),
                    checked = settings.showWeekdayAzkar,
                    onCheckedChange = { scope.launch { repo.setShowWeekdayAzkar(it) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                SettingsSwitchRow(
                    title = stringResource(R.string.birthday_visible_title),
                    subtitle = stringResource(R.string.birthday_visible_desc),
                    checked = settings.birthdayCardVisible,
                    onCheckedChange = { scope.launch { repo.setBirthdayCardVisible(it) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                SettingsSwitchRow(
                    title = "حالت ویژه روزه‌داری (امساک و افطار)",
                    subtitle = "نمایش کارت شمارش معکوس امساک، اذان صبح و افطار در تقویم",
                    checked = settings.fastingModeEnabled,
                    onCheckedChange = { scope.launch { repo.setFastingModeEnabled(it) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                SettingsSwitchRow(
                    title = "نشانگر ایام‌البیض و قمر در عقرب",
                    subtitle = "نمایش نقاط ظریف روی روزهای ایام‌البیض و قمر در عقرب در جدول تقویم",
                    checked = settings.showLunarCellBadges,
                    onCheckedChange = { scope.launch { repo.setShowLunarCellBadges(it) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showHomeLayoutSheet = true }
                        .padding(vertical = 10.dp)
                        .testTag("settings_home_layout_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "چیدمان کارت‌های صفحه اصلی",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "تغییر ترتیب و نمایش یا پنهان‌سازی کارت‌های صفحه تقویم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = gold
                    )
                }
            }
        }

        // ---------- ۵. پشتیبان‌گیری محلی ----------
        SectionCard {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Backup,
                        contentDescription = null,
                        tint = gold,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "پشتیبان‌گیری محلی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "رویدادها را در یک فایل ذخیره کنید و هر زمان روی گوشی دیگر بازیابی کنید (بدون نیاز به اینترنت)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            val d = LocalDate.now()
                            exportFile("persian-calendar-backup-${d.year}-${d.monthValue}-${d.dayOfMonth}.json")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                    ) { Text("خروجی پشتیبان") }
                    OutlinedButton(
                        onClick = { importFile() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                    ) { Text("بازیابی از فایل") }
                }
            }
        }

        // ---------- ۵.۵ دستیار هوشمند آفلاین ----------
        SectionCard {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = gold,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "دستیار هوشمند آفلاین",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "پاسخ لحظه‌ای و بدون اینترنت به سوال‌های تبدیل تاریخ، اوقات شرعی، روزه‌داری، قمر در عقرب، تعطیلات، رویدادها و ثبت سریع رویداد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onOpenAssistant,
                    modifier = Modifier.testTag("settings_open_assistant_button")
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("باز کردن دستیار")
                }
            }
        }

        // ---------- ۶. راه‌اندازی اولیه ----------
        SectionCard {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.RestartAlt,
                        contentDescription = null,
                        tint = gold,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "راه‌اندازی اولیه",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "اگر می‌خواهید ۵ گام آغازین (شهر، تاریخ و زمان، اذان‌ها، اعلان‌ها، حساب) دوباره نمایش داده شود، دکمه زیر را بزنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { scope.launch { repo.setOnboardingDone(false) } },
                    modifier = Modifier.heightIn(min = 44.dp)
                ) { Text("اجرای دوباره راه‌اندازی اولیه") }
            }
        }

        // ---------- ۷. راهنمای باتری ----------
        var showBatteryGuide by remember { mutableStateOf(false) }
        SectionCard {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.BatteryChargingFull,
                        contentDescription = null,
                        tint = gold,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "راهنمای باتری",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "اگر یادآورها و اذان سر وقت نمی‌آیند، گوشی‌های شیائومی، هواوی و سامسونگ برنامه را در پس‌زمینه متوقف می‌کنند — راهنمای کوتاه را ببینید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = { showBatteryGuide = true },
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) { Text("راهنمای گوشی‌ها") }
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) { Text("تنظیمات باتری") }
                }
            }
        }

        if (showBatteryGuide) {
            BatteryGuideDialog(onDismiss = { showBatteryGuide = false })
        }

        // ---------- ۸. درباره بادخزان (با حفظ ۵ لمس مخفی پنل مدیر) ----------
        var devTaps by remember { mutableStateOf(0) }
        var devTapsAt by remember { mutableStateOf(0L) }
        SectionCard {
            Column(Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val now = System.currentTimeMillis()
                            devTaps = if (now - devTapsAt < 4_000L) devTaps + 1 else 1
                            devTapsAt = now
                            if (devTaps >= 5 && DevGate.enabled) {
                                devTaps = 0
                                onDevPanel()
                            }
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        tint = gold,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "درباره بادخزان",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            "نسخه ۱.۱۱.۵۳",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "تقویم جامع فارسی با اوقات شرعی شهرهای ایران، قبله‌نما، مدیریت رویدادها و یادآورهای هوشمند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "فونت وزیرمتن (SIL OFL 1.1) • الگوریتم جلالی Borkowski • تقویم قمری جدولی",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { showChangelog = true },
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تاریخچه تغییرات نسخه‌ها")
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }

    if (showChangelog) {
        ChangelogDialog(onDismiss = { showChangelog = false })
    }

    if (showHomeLayoutSheet) {
        ir.persiancalendar.app.ui.components.HomeLayoutSheet(
            settings = settings,
            onDismiss = { showHomeLayoutSheet = false }
        )
    }
}

@Composable
private fun ThemePillOption(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    isLightHighlight: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val gold = persianGoldColor()
    val container = when {
        selected && isLightHighlight -> Color(0xFFF3EFE6)
        selected -> MaterialTheme.colorScheme.surfaceContainerHighest
        else -> Color.Transparent
    }
    val fg = when {
        selected && isLightHighlight -> Color(0xFF131B29)
        selected -> gold
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(container)
            .then(
                if (selected && !isLightHighlight) Modifier.border(
                    1.dp,
                    gold.copy(alpha = 0.55f),
                    RoundedCornerShape(11.dp)
                ) else Modifier
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selected) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(3.dp))
        }
        Icon(
            icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WidgetsPreviewSection(
    settings: AppSettings,
    context: Context,
    gold: Color
) {
    val fa = settings.persianDigits
    val today = remember { LocalDate.now() }
    val todayJ = remember(today) {
        CalendarConverter.gregorianToJalali(today.year, today.monthValue, today.dayOfMonth)
    }
    val city = Cities.list[settings.cityIndex.coerceIn(0, Cities.list.size - 1)]
    val times = remember(today, city.lat, city.lng, settings.prayerMethod) {
        PrayerTimesCalculator.compute(today, city.lat, city.lng, Cities.IRAN_TZ_HOURS, settings.prayerMethod)
    }

    val weekdayName = PersianText.weekDays.getOrElse(PersianText.weekdayIndexSat0(today)) { "" }
    val dayStr = if (fa) PersianText.toPersianDigits(todayJ.day.toString()) else todayJ.day.toString()
    val monthStr = PersianText.jalaliMonths.getOrElse(todayJ.month - 1) { "" }
    val yearStr = if (fa) PersianText.toPersianDigits(todayJ.year.toString()) else todayJ.year.toString()
    val gMonth = PersianText.gregorianMonthsFa.getOrElse(today.monthValue - 1) { "" }
    val gDay = if (fa) PersianText.toPersianDigits(today.dayOfMonth.toString()) else today.dayOfMonth.toString()
    val gYear = if (fa) PersianText.toPersianDigits(today.year.toString()) else today.year.toString()

    fun pinWidget(provider: Class<*>, label: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = AppWidgetManager.getInstance(context)
            val comp = ComponentName(context, provider)
            if (mgr.isRequestPinAppWidgetSupported) {
                mgr.requestPinAppWidget(comp, null, null)
                return
            }
        }
        Toast.makeText(
            context,
            "برای افزودن $label، صفحه اصلی گوشی را لمس طولانی کنید و ویجت بادخزان را انتخاب کنید",
            Toast.LENGTH_LONG
        ).show()
    }

    SectionCard {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.GridView,
                    contentDescription = null,
                    tint = gold,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "ویجت‌ها",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "پیش‌نمایش ویجت‌های صفحه اصلی",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { pinWidget(CalendarWidgetProvider::class.java, "ویجت تقویم") }
                ) {
                    Text("افزودن", color = gold, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(10.dp))

            // پیش‌نمایش دو ستونی مطابق تصویر مرجع ۳: ویجت تاریخ امروز + ویجت اوقات شرعی
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // پیش‌نمایش ۱: ویجت تاریخ امروز
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(0.92f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "ویجت تاریخ امروز",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, gold.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "$weekdayName $dayStr $monthStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    dayStr,
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = gold
                                )
                                Text(
                                    "$monthStr $yearStr",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "$gDay $gMonth $gYear",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // پیش‌نمایش ۲: ویجت اوقات شرعی با گنبد طلایی
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1.18f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "ویجت اوقات شرعی",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, gold.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(9.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "اوقات شرعی",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            "$dayStr $monthStr · ${city.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    MosqueSilhouetteCanvas(
                                        modifier = Modifier.size(width = 36.dp, height = 28.dp),
                                        goldColor = gold
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                val rows = listOf(
                                    "اذان صبح" to times.fajr,
                                    "طلوع آفتاب" to times.sunrise,
                                    "اذان ظهر" to times.dhuhr,
                                    "غروب آفتاب" to times.sunset,
                                    "اذان مغرب" to times.maghrib
                                )
                                rows.forEach { (label, valH) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 1.5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            formatHour(valH, fa),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = gold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // سایر ویجت‌ها: ویجت ماهانه + ویجت آب‌وهوا
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { pinWidget(CalendarWidgetProvider::class.java, "ویجت ماهانه تقویم") }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = gold.copy(alpha = 0.14f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = gold,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "ویجت ماهانه (تقویم کامل ماه)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "نمایش کل روزهای ماه و تعطیلات روی صفحه اصلی",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { pinWidget(WeatherWidgetProvider::class.java, "ویجت آب‌وهوا") }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = gold.copy(alpha = 0.14f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.WbTwilight,
                                contentDescription = null,
                                tint = gold,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "ویجت آب‌وهوای زنده (${city.name})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "دمای فعلی، وضعیت هوا و پیش‌بینی فردا",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val gold = persianGoldColor()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(gold.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = gold,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val gold = persianGoldColor()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PersianGoldOnPrimary,
                checkedTrackColor = gold
            )
        )
    }
}

@Composable
private fun BatteryGuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        confirmButton = { TextButton(onClick = onDismiss) { Text("فهمیدم") } },
        title = { Text("راهنمای باتری گوشی‌ها") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "شیائومی (MIUI):\n" +
                        "تنظیمات ← برنامه‌ها ← مدیریت برنامه‌ها ← بادخزان ← «شروع خودکار» را روشن کنید و «صرفه‌جویی باتری» را روی «بدون محدودیت» بگذارید؛ در صفحهٔ Recent هم برنامه را قفل کنید (لمس طولانی ← قفل).\n\n" +
                        "هواوی / هونر (EMUI):\n" +
                        "تنظیمات ← باتری ← راه‌اندازی برنامه‌ها ← بادخزان ← «مدیریت خودکار» را خاموش و هر سه گزینهٔ اجازه (شروع خودکار، اجرای غیرمستقیم، اجرا در پس‌زمینه) را روشن کنید.\n\n" +
                        "سامسونگ (One UI):\n" +
                        "تنظیمات ← مراقبت از دستگاه ← باتری ← جزئیات استفاده ← بادخزان ← «محتوای بهینه‌نشده» را انتخاب کنید؛ در «حالت خواب» هم برنامه را از فهرست بیرون بکشید.\n\n" +
                        "همهٔ گوشی‌ها: دکمهٔ «تنظیمات باتری» در همین صفحه فهرست بهینه‌سازی سیستم را باز می‌کند و «بادخزان» را از بهینه‌سازی مستثنا کنید.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    )
}

@Composable
private fun ChangelogDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
        title = { Text("تاریخچه تغییرات") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "نسخه ۱.۱۱.۵۳:\n• سازگاری نمایش بنرها در اندروید ۷ و ۸ و بررسی دقیق مجوز اعلان پیش از ارسال.\n• نرمال‌سازی امن محاسبه اوقات شرعی در ساعات نزدیک به نیمه‌شب.\n• اصلاح باز شدن مجدد اعلان‌های ناوبری و رفع دکمه شناور تکراری رویدادها.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "نسخه‌های ۱.۱۱.۴۹ تا ۱.۱۱.۵۲:\n• نوار ناوبری پایین صفحه، کارت ذکر روز هفته زیر تقویم و صفحهٔ تمام‌صفحهٔ اذان.\n• سبک ساده آیکون روز ماه در نوار وضعیت و بهبود دسترسی‌های تمام‌صفحه و نمایش روی برنامه‌ها.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "نسخه‌های ۱.۱۱.۳۹ تا ۱.۱۱.۴۴:\n• انتخابگر سریع سال و ماه، کشیدن افقی روان بین ماه‌ها و هفته‌ها، پنل جزئیات روز و حالت تراکم رویدادها.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    )
}
