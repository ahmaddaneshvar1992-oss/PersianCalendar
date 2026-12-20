package ir.persiancalendar.app.ui.prayer

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Brightness3
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.persiancalendar.app.core.calendar.CalendarConverter
import ir.persiancalendar.app.core.calendar.JalaliDate
import ir.persiancalendar.app.core.calendar.PersianText
import ir.persiancalendar.app.core.events.HolidayRepository
import ir.persiancalendar.app.core.prayer.Cities
import ir.persiancalendar.app.core.prayer.PrayerTimesCalculator
import ir.persiancalendar.app.data.prefs.AppSettings
import ir.persiancalendar.app.di.AppContainer
import ir.persiancalendar.app.notifications.AdhanSounds
import ir.persiancalendar.app.notifications.AzanPlaybackService
import ir.persiancalendar.app.ui.calendar.formatHour
import ir.persiancalendar.app.ui.components.CityPickerDialog
import ir.persiancalendar.app.ui.components.MosqueSilhouetteCanvas
import ir.persiancalendar.app.ui.components.SectionCard
import ir.persiancalendar.app.ui.theme.holidayColor
import ir.persiancalendar.app.ui.theme.persianGoldColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * کارت اوقات شرعی مطابق تصویر مرجع ۲: نوار افقی با آیکون‌های طلایی،
 * شمارش معکوس زنده و تقویم اوقات روزهای ماه
 */
@Composable
fun PrayerTimesCard(
    settings: AppSettings,
    persianDigits: Boolean,
    modifier: Modifier = Modifier,
    selectedDate: LocalDate? = null,
    onOpenPrayer: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cityPickerVisible by remember { mutableStateOf(false) }
    var monthTableVisible by remember { mutableStateOf(false) }
    var cardMenuOpen by remember { mutableStateOf(false) }

    var nowTick by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            nowTick = LocalDateTime.now()
        }
    }

    var azanPlayingLive by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            azanPlayingLive = AzanPlaybackService.isPlaying || AdhanSounds.isPlaying
            delay(500)
        }
    }

    val city = Cities.list[settings.cityIndex.coerceIn(0, Cities.list.size - 1)]
    val today = nowTick.toLocalDate()
    val todayJ = CalendarConverter.gregorianToJalali(today.year, today.monthValue, today.dayOfMonth)
    val target = selectedDate ?: today
    val targetJ = CalendarConverter.gregorianToJalali(target.year, target.monthValue, target.dayOfMonth)
    val isTodayView = target == today
    val holidayRepo = remember { AppContainer.holidayRepo(context) }

    var selectedDay by remember(targetJ.year, targetJ.month, targetJ.day) {
        mutableStateOf(targetJ.day)
    }

    val times = remember(target, city.lat, city.lng, settings.prayerMethod) {
        PrayerTimesCalculator.compute(
            target, city.lat, city.lng, Cities.IRAN_TZ_HOURS, settings.prayerMethod
        )
    }

    val timeLabels = listOf(
        "اذان صبح", "طلوع آفتاب", "اذان ظهر", "اذان عصر",
        "غروب آفتاب", "اذان مغرب", "اذان عشاء", "نیمه‌شب شرعی"
    )
    val timeValues = listOf(
        times.fajr, times.sunrise, times.dhuhr, times.asr,
        times.sunset, times.maghrib, times.isha, times.midnight
    )
    val shortLabels = listOf("صبح", "طلوع", "ظهر", "عصر", "غروب", "مغرب", "عشا", "نیمه‌شب")

    // ۵ وقت اصلی برای نوار شیشه‌ای مطابق تصویر مرجع ۲ + امکان مشاهده ۸ وقت کامل
    val mainIndices = listOf(0, 2, 3, 5, 6)
    val mainLabels = listOf("فجر", "ظهر", "عصر", "مغرب", "عشا")
    val mainIcons: List<ImageVector> = listOf(
        Icons.Filled.WbSunny,
        Icons.Filled.WbTwilight,
        Icons.Filled.StarOutline,
        Icons.Filled.Air,
        Icons.Filled.Brightness3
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

    val gold = persianGoldColor()
    val dayShortTxt = if (persianDigits) PersianText.toPersianDigits(targetJ.day.toString()) else targetJ.day.toString()
    val monthNameTxt = PersianText.jalaliMonths.getOrElse(targetJ.month - 1) { "" }

    Column(modifier = modifier.fillMaxWidth()) {
        // سرصفحهٔ بیرون کارت مطابق تصویر مرجع ۲: «اوقات شرعی (۲۳ خرداد)» + «مبدا: تهران»
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MosqueSilhouetteCanvas(
                modifier = Modifier.size(width = 24.dp, height = 20.dp),
                goldColor = gold
            )
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenPrayer)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "اوقات شرعی ($dayShortTxt $monthNameTxt)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = gold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(3.dp))
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "صفحه اوقات شرعی",
                    tint = gold.copy(alpha = 0.8f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "مبدا: ${city.name}",
                style = MaterialTheme.typography.labelMedium,
                color = gold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { cityPickerVisible = true }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
            IconButton(
                onClick = {
                    val anyPlaying = AzanPlaybackService.isPlaying || AdhanSounds.isPlaying
                    if (anyPlaying) {
                        AzanPlaybackService.stop(context)
                        AdhanSounds.release()
                        Toast.makeText(context, "پخش اذان متوقف شد", Toast.LENGTH_SHORT).show()
                    } else {
                        val ok = AdhanSounds.play(context, settings.adhanSound)
                        if (ok) {
                            Toast.makeText(context, "پخش اذان — ${city.name}", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                context,
                                "برای پخش، از تنظیمات اوقات شرعی یکی از اذان‌ها را انتخاب کنید",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                modifier = Modifier
                    .size(40.dp)
                    .testTag("prayer_card_azan_toggle")
            ) {
                Icon(
                    if (azanPlayingLive) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (azanPlayingLive) "توقف پخش اذان" else "پخش اذان",
                    tint = if (azanPlayingLive) gold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            Box {
                IconButton(
                    onClick = { cardMenuOpen = true },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "گزینه‌های اوقات شرعی",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
                DropdownMenu(expanded = cardMenuOpen, onDismissRequest = { cardMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("تغییر شهرستان") },
                        onClick = { cardMenuOpen = false; cityPickerVisible = true }
                    )
                    DropdownMenuItem(
                        text = { Text(if (monthTableVisible) "بستن روزهای ماه" else "روزهای ماه") },
                        onClick = { cardMenuOpen = false; monthTableVisible = !monthTableVisible }
                    )
                    DropdownMenuItem(
                        text = { Text("اشتراک‌گذاری اوقات") },
                        onClick = {
                            cardMenuOpen = false
                            val txt = buildString {
                                append("اوقات شرعی ${city.name} — ")
                                shortLabels.forEachIndexed { i, s ->
                                    append(s); append(' '); append(formatHour(timeValues[i], persianDigits)); append("  ")
                                }
                            }
                            val send = Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, txt)
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(send, "اشتراک‌گذاری اوقات شرعی")
                                )
                            }
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        SectionCard {
            Column(Modifier.fillMaxWidth()) {
                // نوار ۵ وقت اصلی با آیکون‌های طلایی مطابق تصویر مرجع ۲
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    mainIndices.forEachIndexed { pos, idx ->
                        if (pos > 0) {
                            Box(
                                Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .padding(vertical = 6.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            )
                        }
                        val isNext = isTodayView && idx == nextIndex
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = 2.dp)
                                .background(
                                    if (isNext) gold.copy(alpha = 0.14f) else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                )
                                .then(
                                    if (isNext) Modifier.border(
                                        width = 1.dp,
                                        color = gold.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) else Modifier
                                )
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = mainIcons[pos],
                                contentDescription = null,
                                tint = if (isNext) gold else gold.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                mainLabels[pos],
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                color = if (isNext) gold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                shortHour(timeValues[idx], persianDigits),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                color = if (isNext) gold else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // ردیف تکمیلی طلوع / غروب / نیمه‌شب + شمارش معکوس + باز/بستن ماه
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { monthTableVisible = !monthTableVisible }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTodayView) {
                            "طلوع ${shortHour(times.sunrise, persianDigits)} · نزدیک‌ترین: $nextLabel ($nextDiffText)"
                        } else {
                            "طلوع ${shortHour(times.sunrise, persianDigits)} · غروب ${shortHour(times.sunset, persianDigits)} · نیمه‌شب ${shortHour(times.midnight, persianDigits)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (monthTableVisible) "بستن ماه" else "ماهانه",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = gold
                    )
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "روزهای ماه و اوقات شرعی",
                        tint = gold,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = if (monthTableVisible) 180f else 0f }
                    )
                }
            }
        }

        // ---------- روزهای ماه + اوقات روز انتخابی ----------
        AnimatedVisibility(
            visible = monthTableVisible,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column {
                Spacer(Modifier.height(10.dp))
                SectionCard {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "اوقات شرعی ${city.name} — ${PersianText.monthYear(targetJ.year, targetJ.month, persianDigits)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = gold
                        )
                        Spacer(Modifier.height(8.dp))
                        PrayerMonthGrid(
                            jy = targetJ.year,
                            jm = targetJ.month,
                            todayJ = todayJ,
                            selectedDay = selectedDay,
                            holidayRepo = holidayRepo,
                            persianDigits = persianDigits,
                            onSelect = { selectedDay = it }
                        )
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        Spacer(Modifier.height(8.dp))
                        val safeDay = selectedDay.coerceIn(
                            1,
                            CalendarConverter.jalaliMonthLength(targetJ.year, targetJ.month)
                        )
                        val selG = CalendarConverter.jalaliToGregorian(targetJ.year, targetJ.month, safeDay)
                        val selDate = LocalDate.of(selG.year, selG.month, selG.day)
                        val selTimes = PrayerTimesCalculator.compute(
                            selDate, city.lat, city.lng, Cities.IRAN_TZ_HOURS, settings.prayerMethod
                        )
                        val selValues = listOf(
                            selTimes.fajr, selTimes.sunrise, selTimes.dhuhr, selTimes.asr,
                            selTimes.sunset, selTimes.maghrib, selTimes.isha, selTimes.midnight
                        )
                        val wdIdx = PersianText.weekdayIndexSat0(selDate)
                        val selDayText = if (persianDigits) PersianText.toPersianDigits(safeDay.toString())
                        else safeDay.toString()
                        Text(
                            text = "${PersianText.weekDays[wdIdx]} $selDayText " +
                                "${PersianText.jalaliMonths[targetJ.month - 1]} — اوقات شرعی ${city.name}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = gold,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(vertical = 4.dp)
                        ) {
                            shortLabels.forEachIndexed { i, lbl ->
                                if (i > 0) {
                                    Box(
                                        Modifier
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .padding(vertical = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        shortHour(selValues[i], persianDigits),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "هر روز را لمس کنید تا اوقات شرعی همان روز نمایش داده شود",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    if (cityPickerVisible) {
        CityPickerDialog(
            cities = Cities.list,
            selectedIndex = settings.cityIndex,
            onDismiss = { cityPickerVisible = false },
            onSelected = { idx ->
                cityPickerVisible = false
                scope.launch { AppContainer.settingsRepo(context).setCityIndex(idx) }
            }
        )
    }
}

private fun shortHour(hourValue: Double, persianDigits: Boolean): String {
    var h = hourValue.toInt()
    var m = Math.round((hourValue - h) * 60)
    if (m >= 60) { h += 1; m = 0 }
    val text = "${h % 24}:${m.toString().padStart(2, '0')}"
    return if (persianDigits) PersianText.toPersianDigits(text) else text
}

@Composable
private fun PrayerMonthGrid(
    jy: Int,
    jm: Int,
    todayJ: JalaliDate,
    selectedDay: Int,
    holidayRepo: HolidayRepository,
    persianDigits: Boolean,
    onSelect: (Int) -> Unit
) {
    val gold = persianGoldColor()
    val monthLen = remember(jy, jm) { CalendarConverter.jalaliMonthLength(jy, jm) }
    val firstG = remember(jy, jm) { CalendarConverter.jalaliToGregorian(jy, jm, 1) }
    val firstDate = remember(firstG) { LocalDate.of(firstG.year, firstG.month, firstG.day) }
    val firstIndex = remember(firstDate) { PersianText.weekdayIndexSat0(firstDate) }

    Column(Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            PersianText.weekDays.forEachIndexed { i, wd ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = wd,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        color = if (i == 6) holidayColor() else gold.copy(alpha = 0.85f)
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        var cellIndex = 0
        repeat(6) {
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(7) {
                    val dayOffset = cellIndex - firstIndex
                    cellIndex++
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (dayOffset in 0 until monthLen) {
                            val dayNum = dayOffset + 1
                            val g = firstDate.plusDays(dayOffset.toLong())
                            val j = JalaliDate(jy, jm, dayNum)
                            val isToday = j == todayJ
                            val isSelected = dayNum == selectedDay
                            val isHoliday = holidayRepo.isHoliday(j, g)
                            val numText = if (persianDigits) PersianText.toPersianDigits(dayNum.toString())
                            else dayNum.toString()
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> gold.copy(alpha = 0.25f)
                                            isToday -> gold.copy(alpha = 0.12f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .then(
                                        if (isSelected || isToday) Modifier.border(
                                            width = 1.5.dp,
                                            color = gold,
                                            shape = CircleShape
                                        ) else Modifier
                                    )
                                    .clickable { onSelect(dayNum) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = numText,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isSelected || isToday -> gold
                                        isHoliday -> holidayColor()
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        } else {
                            Spacer(Modifier.aspectRatio(1f))
                        }
                    }
                }
            }
        }
    }
}
