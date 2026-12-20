package ir.persiancalendar.app.ui.prayer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import ir.persiancalendar.app.R
import ir.persiancalendar.app.core.calendar.PersianText
import ir.persiancalendar.app.core.location.LocationHelper
import ir.persiancalendar.app.core.prayer.Cities
import ir.persiancalendar.app.core.prayer.PrayerMethod
import ir.persiancalendar.app.core.prayer.PrayerTimesCalculator
import ir.persiancalendar.app.data.prefs.AppSettings
import ir.persiancalendar.app.di.AppContainer
import ir.persiancalendar.app.notifications.AdhanSounds
import ir.persiancalendar.app.notifications.AlarmScheduler
import ir.persiancalendar.app.notifications.AzanPlaybackService
import ir.persiancalendar.app.notifications.NotificationHelper
import ir.persiancalendar.app.ui.calendar.formatHour
import ir.persiancalendar.app.ui.components.CityPickerDialog
import ir.persiancalendar.app.ui.components.SectionCard
import ir.persiancalendar.app.ui.components.SimpleDropdown
import ir.persiancalendar.app.ui.components.rememberGpsServiceEnabler
import ir.persiancalendar.app.ui.theme.holidayColor
import ir.persiancalendar.app.ui.theme.persianGoldColor
import ir.persiancalendar.app.ui.theme.successEmeraldColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/**
 * صفحه اوقات شرعی: انتخاب شهر و روش محاسبه، نوار گرادیانی نزدیک‌ترین وقت شرعی،
 * اعلان هوشمند با نمایش ساعت هر وقت، تنظیمات اذان و خلاصهٔ قبله.
 */
@Composable
fun PrayerScreen(
    settings: AppSettings,
    persianDigits: Boolean,
    onSettingsChange: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var useLocation by remember { mutableStateOf(false) }
    var lat by remember { mutableStateOf<Double?>(null) }
    var lng by remember { mutableStateOf<Double?>(null) }
    var cityPickerVisible by remember { mutableStateOf(false) }

    // تیکر زنده هر ۳۰ ثانیه برای بروزرسانی خودکار شمارنده و تغییر روز
    var nowTick by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            nowTick = LocalDateTime.now()
        }
    }

    // همگام‌سازی زنده وضعیت پخش اذان با سرویس و پیش‌نمایش
    var azanPlayingLive by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            azanPlayingLive = AzanPlaybackService.isPlaying || AdhanSounds.isPlaying
            delay(500)
        }
    }

    val applyLocatedCity: (Double, Double) -> Unit = { la, lo ->
        val (idx, near) = Cities.nearest(la, lo)
        lat = null; lng = null; useLocation = false
        scope.launch { AppContainer.settingsRepo(context).setCityIndex(idx) }
        onSettingsChange()
        Toast.makeText(
            context,
            "نزدیک‌ترین شهر: ${near.name} — ${near.province}",
            Toast.LENGTH_LONG
        ).show()
    }

    val enableLocationService = rememberGpsServiceEnabler(
        onServiceReady = { locateNearestCity(context, applyLocatedCity) },
        onFailed = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
    )

    fun startGpsFlow() {
        if (LocationHelper.isServiceEnabled(context)) locateNearestCity(context, applyLocatedCity)
        else enableLocationService()
    }

    // رفع باگ اندروید ۱۲+: موقعیت تقریبی هم کافی است (any به جای all)
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            startGpsFlow()
        } else {
            Toast.makeText(context, "دسترسی به موقعیت داده نشد", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        val s = AppContainer.settingsRepo(context).settings.first()
        AlarmScheduler.schedulePrayerAlarms(
            context, s.prayerNotifications, lat, lng, s.cityIndex, s.prayerMethod
        )
    }

    val today = nowTick.toLocalDate()
    val city = Cities.list[settings.cityIndex.coerceIn(0, Cities.list.size - 1)]
    val effLat = lat ?: city.lat
    val effLng = lng ?: city.lng
    val times = remember(today, effLat, effLng, settings.prayerMethod) {
        PrayerTimesCalculator.compute(
            today, effLat, effLng, Cities.IRAN_TZ_HOURS, settings.prayerMethod
        )
    }

    val provinces = Cities.provinces
    val provIdx = provinces.indexOf(city.province).let { if (it < 0) 0 else it }
    val cityChoices = remember(provIdx) { Cities.indexesOfProvince(provinces[provIdx]) }
    val cityChoiceIdx = cityChoices.indexOf(settings.cityIndex)

    fun pickCity(idx: Int) {
        useLocation = false; lat = null; lng = null
        scope.launch { AppContainer.settingsRepo(context).setCityIndex(idx) }
        onSettingsChange()
    }

    val timeLabels = listOf(
        "اذان صبح", "طلوع آفتاب", "اذان ظهر", "اذان عصر",
        "غروب آفتاب", "اذان مغرب", "اذان عشاء", "نیمه‌شب شرعی"
    )
    val timeValues = listOf(
        times.fajr, times.sunrise, times.dhuhr, times.asr,
        times.sunset, times.maghrib, times.isha, times.midnight
    )

    val nowH = nowTick.hour + nowTick.minute / 60.0
    val nextIndex = timeValues.indexOfFirst { it > nowH }

    val nextLabel = if (nextIndex >= 0) timeLabels[nextIndex] else "اذان صبح (فردا)"
    val nextDiffMin = if (nextIndex >= 0) {
        ((timeValues[nextIndex] - nowH) * 60).toInt().coerceAtLeast(0)
    } else {
        (((24.0 - nowH) + times.fajr) * 60).toInt().coerceAtLeast(0)
    }
    val nextDiffText = remember(nextDiffMin, persianDigits) {
        val raw = if (nextDiffMin >= 60) {
            "${nextDiffMin / 60} ساعت و ${nextDiffMin % 60} دقیقه"
        } else {
            "$nextDiffMin دقیقه"
        }
        if (persianDigits) PersianText.toPersianDigits(raw) else raw
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val goldColor = persianGoldColor()
    val emeraldColor = successEmeraldColor()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // ---------- کارت شیشه‌ای نزدیک‌ترین وقت شرعی ----------
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, goldColor.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        )
                    )
                    .drawBehind {
                        drawCircle(
                            color = goldColor.copy(alpha = 0.08f),
                            radius = size.height * 0.9f,
                            center = Offset(size.width * 0.1f, size.height * 0.1f),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                        drawCircle(
                            color = goldColor.copy(alpha = 0.06f),
                            radius = size.height * 0.55f,
                            center = Offset(size.width * 0.92f, size.height * 0.9f)
                        )
                    }
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.WbTwilight,
                                contentDescription = null,
                                tint = goldColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "نزدیک‌ترین وقت شرعی — ${city.name}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            nextLabel,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = goldColor
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = goldColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, goldColor.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                "مانده تا شروع",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                nextDiffText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = goldColor
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // ---------- حالت ویژه روزه‌داری (امساک و افطار) ----------
        ir.persiancalendar.app.ui.components.FastingCard(
            settings = settings,
            persianDigits = persianDigits,
            showPinOnHomeToggle = true,
            onTogglePinOnHome = { enabled ->
                scope.launch { AppContainer.settingsRepo(context).setFastingModeEnabled(enabled) }
                onSettingsChange()
            }
        )

        Spacer(Modifier.height(10.dp))

        // ---------- سرصفحه: شهر و روش ----------
        SectionCard {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "اوقات شرعی ${city.name}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (useLocation) "موقعیت فعلی شما" else "${city.name} — ${city.province}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalIconButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                startGpsFlow()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("prayer_gps_button")
                    ) {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = "مکان‌یاب — نزدیک‌ترین شهر",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                SimpleDropdown(
                    modifier = Modifier.fillMaxWidth(),
                    label = "انتخاب استان",
                    items = provinces,
                    selectedIndex = provIdx,
                    onSelected = { pIdx ->
                        pickCity(Cities.firstIndexOfProvince(provinces[pIdx]))
                    }
                )
                Spacer(Modifier.height(8.dp))
                SimpleDropdown(
                    modifier = Modifier.fillMaxWidth(),
                    label = "انتخاب شهرستان",
                    items = cityChoices.map { Cities.list[it].name },
                    selectedIndex = cityChoiceIdx,
                    onSelected = { cIdx ->
                        if (cIdx in cityChoices.indices) pickCity(cityChoices[cIdx])
                    }
                )
                Spacer(Modifier.height(6.dp))
                TextButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp),
                    onClick = { cityPickerVisible = true }
                ) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("جست‌وجو در میان همه شهرها…", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(4.dp))
                SimpleDropdown(
                    modifier = Modifier.fillMaxWidth(),
                    label = "روش محاسبه",
                    items = PrayerMethod.entries.map { it.label },
                    selectedIndex = PrayerMethod.entries.indexOf(settings.prayerMethod),
                    onSelected = { idx ->
                        val repo = AppContainer.settingsRepo(context)
                        scope.launch { repo.setPrayerMethod(PrayerMethod.entries[idx]) }
                        onSettingsChange()
                    }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // ---------- اعلان اوقات با نمایش زمان هر وقت ----------
        SectionCard {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "اعلان هوشمند اوقات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "اعلان‌های انتخابی هر روز به‌طور خودکار زمان‌بندی می‌شوند",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                timeLabels.forEachIndexed { i, label ->
                    val checked = i in settings.prayerNotifications
                    val isNext = i == nextIndex
                    val toggle: (Boolean) -> Unit = { newChecked ->
                        val newSet = settings.prayerNotifications.toMutableSet()
                        if (newChecked) newSet.add(i) else newSet.remove(i)
                        val repo = AppContainer.settingsRepo(context)
                        scope.launch { repo.setPrayerNotifications(newSet) }
                        AlarmScheduler.schedulePrayerAlarms(
                            context, newSet, lat, lng, settings.cityIndex, settings.prayerMethod
                        )
                        onSettingsChange()
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isNext) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { toggle(!checked) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = toggle
                            )
                            Text(
                                label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isNext) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    formatHour(timeValues[i], persianDigits),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isNext) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // ---------- اذان دلخواه + پلیر همگام ----------
        SectionCard {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "اذان دلخواه",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "وقتی اعلان اوقات فعال است، هنگام اذان این صدا پخش می‌شود",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SimpleDropdown(
                        modifier = Modifier.weight(1f),
                        label = "انتخاب صدای اذان",
                        items = AdhanSounds.LABELS,
                        selectedIndex = AdhanSounds.KEYS
                            .indexOf(settings.adhanSound).let { if (it < 0) 0 else it },
                        onSelected = { idx ->
                            AzanPlaybackService.stop(context)
                            AdhanSounds.release()
                            val key = AdhanSounds.KEYS[idx]
                            scope.launch { AppContainer.settingsRepo(context).setAdhanSound(key) }
                            onSettingsChange()
                        }
                    )
                    FilledTonalIconButton(
                        onClick = {
                            if (azanPlayingLive) {
                                AzanPlaybackService.stop(context)
                                AdhanSounds.release()
                            } else {
                                val ok = AdhanSounds.play(context, settings.adhanSound)
                                if (!ok) {
                                    Toast.makeText(
                                        context,
                                        "برای آزمایش، یکی از اذان‌ها را انتخاب کنید",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (azanPlayingLive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (azanPlayingLive) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("prayer_azan_preview_button")
                    ) {
                        Icon(
                            if (azanPlayingLive) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = if (azanPlayingLive) "توقف پخش اذان" else "پخش نمونه اذان"
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = {
                        val playing = AzanPlaybackService.isPlaying || AdhanSounds.isPlaying
                        if (playing) {
                            AzanPlaybackService.stop(context)
                            AdhanSounds.release()
                            Toast.makeText(context, "پخش اذان متوقف شد", Toast.LENGTH_SHORT).show()
                            return@FilledTonalButton
                        }
                        NotificationHelper.notifyPrayer(
                            context,
                            "اذان (نمونه)",
                            "پیش‌نمایش اعلان اذان — هنگام وقت واقعی، اعلان دقیق با AlarmManager می‌آید",
                            fullScreen = false
                        )
                        AzanPlaybackService.start(context, settings.adhanSound)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                ) {
                    Text(if (azanPlayingLive) "توقف پخش آزمایشی" else "آزمایش اعلان اذان")
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "دو اذان کامل و واقعی (مؤذن‌زاده اردبیلی و حسن رضائیان) داخل برنامه موجود است؛ با دکمه پخش همین‌جا بشنوید",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // ---------- صفحهٔ اذان ----------
        SectionCard {
            Column(Modifier.padding(14.dp)) {
                Text(
                    "صفحهٔ اذان",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.azan_screen_auto_open_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                AzanSettingRow(
                    title = stringResource(R.string.azan_screen_auto_open_title),
                    checked = settings.azanAutoOpenScreen
                ) { on ->
                    scope.launch { AppContainer.settingsRepo(context).setAzanAutoOpenScreen(on) }
                    onSettingsChange()
                }
                AzanSettingRow(
                    title = stringResource(R.string.azan_screen_always_full_title),
                    subtitle = stringResource(R.string.azan_screen_always_full_desc),
                    checked = settings.azanAlwaysFullScreen
                ) { on ->
                    scope.launch { AppContainer.settingsRepo(context).setAzanAlwaysFullScreen(on) }
                    onSettingsChange()
                }
                AzanSettingRow(
                    title = stringResource(R.string.azan_screen_stop_on_exit_title),
                    subtitle = stringResource(R.string.azan_screen_stop_on_exit_desc),
                    checked = settings.azanStopOnExit
                ) { on ->
                    scope.launch { AppContainer.settingsRepo(context).setAzanStopOnExit(on) }
                    onSettingsChange()
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.azan_volume_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                var fsiDenied by remember {
                    mutableStateOf(!NotificationHelper.canUseFullScreenIntent(context))
                }
                DisposableEffect(context) {
                    val act = context as? ComponentActivity
                    val obs = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME)
                            fsiDenied = !NotificationHelper.canUseFullScreenIntent(context)
                    }
                    act?.lifecycle?.addObserver(obs)
                    onDispose { act?.lifecycle?.removeObserver(obs) }
                }
                if (fsiDenied) {
                    Spacer(Modifier.height(10.dp))
                    PermissionStatusBanner(
                        text = stringResource(R.string.azan_screen_fsi_denied),
                        granted = false,
                        actionLabel = stringResource(R.string.azan_screen_open_fsi_settings),
                        accent = holidayColor(),
                        onAction = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                )
                            }.recoverCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                )
                            }
                        }
                    )
                }

                var overlayAllowed by remember {
                    mutableStateOf(Settings.canDrawOverlays(context))
                }
                DisposableEffect(context) {
                    val act = context as? ComponentActivity
                    val obs = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME)
                            overlayAllowed = Settings.canDrawOverlays(context)
                    }
                    act?.lifecycle?.addObserver(obs)
                    onDispose { act?.lifecycle?.removeObserver(obs) }
                }
                Spacer(Modifier.height(10.dp))
                PermissionStatusBanner(
                    text = if (overlayAllowed) stringResource(R.string.azan_overlay_granted)
                    else stringResource(R.string.azan_overlay_denied),
                    granted = overlayAllowed,
                    actionLabel = if (overlayAllowed) null else stringResource(R.string.azan_overlay_open_settings),
                    accent = if (overlayAllowed) emeraldColor else holidayColor(),
                    onAction = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // ---------- قبله ----------
        SectionCard {
            Column(Modifier.padding(14.dp)) {
                val qibla = PrayerTimesCalculator.qiblaDirection(effLat, effLng)
                val qiblaDegTxt = if (persianDigits) PersianText.toPersianDigits(String.format("%.1f", qibla))
                else String.format("%.1f", qibla)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(goldColor.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Explore,
                            contentDescription = null,
                            tint = goldColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "جهت قبله — ${city.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "$qiblaDegTxt درجه ساعتگرد (${qiblaLabel(qibla)})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(Modifier.height(6.dp))
                Text(
                    "برای قبله‌یابی زنده با حسگر قطب‌نما، از تب «قبله‌نما» استفاده کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }

    if (cityPickerVisible) {
        CityPickerDialog(
            cities = Cities.list,
            selectedIndex = settings.cityIndex,
            onDismiss = { cityPickerVisible = false },
            onSelected = { idx ->
                useLocation = false; lat = null; lng = null
                val repo = AppContainer.settingsRepo(context)
                scope.launch { repo.setCityIndex(idx) }
                onSettingsChange()
            }
        )
    }
}

@Composable
private fun PermissionStatusBanner(
    text: String,
    granted: Boolean,
    actionLabel: String?,
    accent: Color,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    if (granted) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
            if (actionLabel != null) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = 40.dp)
                ) {
                    Text(actionLabel, color = accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun qiblaLabel(deg: Double): String = when {
    deg < 22.5 || deg >= 337.5 -> "شمال"
    deg < 67.5 -> "شمال‌شرقی"
    deg < 112.5 -> "شرق"
    deg < 157.5 -> "جنوب‌شرقی"
    deg < 202.5 -> "جنوب"
    deg < 247.5 -> "جنوب‌غربی"
    deg < 292.5 -> "غرب"
    else -> "شمال‌غربی"
}

private fun locateNearestCity(context: Context, onResult: (Double, Double) -> Unit) {
    LocationHelper.fetchOnce(
        context,
        onResult = { la, lo -> onResult(la, lo) },
        onError = { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    )
}

@Composable
private fun AzanSettingRow(
    title: String,
    subtitle: String = "",
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
