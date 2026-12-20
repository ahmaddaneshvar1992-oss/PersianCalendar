package ir.persiancalendar.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.persiancalendar.app.R
import ir.persiancalendar.app.core.azkar.WeekdayAzkar
import ir.persiancalendar.app.core.calendar.CalendarConverter
import ir.persiancalendar.app.core.calendar.JalaliDate
import ir.persiancalendar.app.core.calendar.PersianText
import ir.persiancalendar.app.core.events.HolidayRepository
import ir.persiancalendar.app.core.prayer.Cities
import ir.persiancalendar.app.core.prayer.PrayerMethod
import ir.persiancalendar.app.core.prayer.PrayerTimesCalculator
import ir.persiancalendar.app.data.db.EventEntity
import ir.persiancalendar.app.ui.theme.eventDotColor
import ir.persiancalendar.app.ui.theme.holidayColor

/**
 * پنل جزئیات روز (Bottom Sheet) با کارت‌های تفکیک‌شده و سلسله‌مراتب واضح
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailSheet(
    jalali: JalaliDate,
    events: List<EventEntity>,
    holidayRepo: HolidayRepository,
    persianDigits: Boolean,
    showHijri: Boolean,
    showAzkar: Boolean = true,
    cityIndex: Int,
    prayerMethod: PrayerMethod,
    onDismiss: () -> Unit,
    onAddEvent: (JalaliDate) -> Unit,
    onEditEvent: (EventEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    val g = CalendarConverter.jalaliToGregorian(jalali.year, jalali.month, jalali.day)
    val gDate = java.time.LocalDate.of(g.year, g.month, g.day)
    val h = CalendarConverter.gregorianToHijri(g.year, g.month, g.day)
    val occasions = holidayRepo.occasionsFor(jalali, gDate)
    val isHoliday = holidayRepo.isHoliday(jalali, gDate)
    val qamarText = holidayRepo.qamarDetails(jalali)
    val ayyamText = holidayRepo.ayyamAlBidhDetails(gDate, persianDigits)
    val dayEvents = WeekAgendaLogic.sortForAgenda(events.filter { eventOccursOn(it, gDate) })

    val city = Cities.list[cityIndex.coerceIn(0, Cities.list.size - 1)]
    val times = PrayerTimesCalculator.compute(gDate, city.lat, city.lng, Cities.IRAN_TZ_HOURS, prayerMethod)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            // ---------- سربرگ ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = PersianText.weekDays.getOrElse(PersianText.weekdayIndexSat0(gDate)) { "" },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = PersianText.jalaliDateFull(jalali, persianDigits),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isHoliday) holidayColor() else MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isHoliday) holidayColor().copy(alpha = 0.14f)
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = if (isHoliday) stringResource(R.string.day_sheet_holiday_badge)
                        else stringResource(R.string.day_sheet_workday_badge),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isHoliday) holidayColor() else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (ayyamText != null || qamarText != null) {
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ayyamText?.let { txt ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = txt,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                    qamarText?.let { txt ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = holidayColor().copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, holidayColor().copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = txt,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = holidayColor(),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // ---------- تبدیل تاریخ سه‌گانه ----------
            SheetSectionCard(
                title = stringResource(R.string.day_sheet_dates_title),
                icon = Icons.Filled.CalendarToday
            ) {
                SheetConversionRow(
                    label = stringResource(R.string.day_sheet_cal_jalali),
                    value = "${PersianText.jalaliMonths.getOrElse(jalali.month - 1) { "" }} ${pd(jalali.day, persianDigits)}، ${pd(jalali.year, persianDigits)}"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                SheetConversionRow(
                    label = stringResource(R.string.day_sheet_cal_gregorian),
                    value = "${PersianText.gregorianMonths.getOrElse(g.month - 1) { "" }} ${pd(g.day, persianDigits)}, ${pd(g.year, persianDigits)}"
                )
                if (showHijri) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    SheetConversionRow(
                        label = stringResource(R.string.day_sheet_cal_hijri),
                        value = PersianText.hijriDateFull(h, persianDigits)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---------- مناسبت‌ها ----------
            SheetSectionCard(title = stringResource(R.string.day_sheet_occasions_title)) {
                if (occasions.isEmpty()) {
                    Text(
                        stringResource(R.string.day_sheet_no_occasion),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    occasions.forEach {
                        Row(
                            modifier = Modifier.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(
                                        if (it.isHoliday) holidayColor() else MaterialTheme.colorScheme.primary,
                                        CircleShape
                                    )
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = it.title + if (it.isHoliday) " (" + stringResource(R.string.day_sheet_holiday_badge) + ")" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (it.isHoliday) holidayColor() else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---------- رویدادهای من + افزودن ----------
            SheetSectionCard(title = stringResource(R.string.day_sheet_events_title)) {
                if (dayEvents.isEmpty()) {
                    Text(
                        stringResource(R.string.day_sheet_no_event),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    dayEvents.forEach { e ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .height(34.dp)
                                        .background(
                                            eventDotColor(e.colorIndex),
                                            RoundedCornerShape(3.dp)
                                        )
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(e.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    Text(
                                        if (e.hour >= 0) PersianText.timeHM(e.hour, e.minute, persianDigits)
                                        else stringResource(R.string.day_sheet_all_day),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (e.note.isNotBlank()) {
                                        Text(
                                            e.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(onClick = { onEditEvent(e) }) {
                                    Text(stringResource(R.string.day_sheet_edit))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                val addEventCd = stringResource(R.string.day_sheet_add_event_cd)
                Button(
                    onClick = { onAddEvent(jalali) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("day_sheet_add_event_button")
                        .semantics { contentDescription = addEventCd }
                ) {
                    Icon(
                        Icons.Filled.Event,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.day_sheet_add_event), style = MaterialTheme.typography.titleSmall)
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---------- اوقات شرعی ----------
            SheetSectionCard(
                title = stringResource(R.string.day_sheet_times_title, city.name),
                icon = Icons.Filled.AccessTime
            ) {
                val rows = listOf(
                    "امساک" to times.imsak,
                    stringResource(R.string.day_sheet_fajr) to times.fajr,
                    stringResource(R.string.day_sheet_sunrise) to times.sunrise,
                    stringResource(R.string.day_sheet_dhuhr) to times.dhuhr,
                    stringResource(R.string.day_sheet_asr) to times.asr,
                    stringResource(R.string.day_sheet_sunset) to times.sunset,
                    stringResource(R.string.day_sheet_maghrib) to times.maghrib,
                    stringResource(R.string.day_sheet_isha) to times.isha
                )
                rows.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (label, hourValue) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatHour(hourValue, persianDigits),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // ---------- ذکر روز ----------
            if (showAzkar) {
                Spacer(Modifier.height(12.dp))
                SheetSectionCard(
                    title = stringResource(R.string.azkar_day_title),
                    icon = Icons.Filled.AutoAwesome
                ) {
                    Text(
                        text = stringResource(WeekdayAzkar.resOfDay(gDate)),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun SheetConversionRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(64.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun pd(n: Int, persian: Boolean): String =
    if (persian) PersianText.toPersianDigits(n.toString()) else n.toString()
