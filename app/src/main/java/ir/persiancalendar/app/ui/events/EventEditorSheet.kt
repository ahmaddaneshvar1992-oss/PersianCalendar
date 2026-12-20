package ir.persiancalendar.app.ui.events

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.persiancalendar.app.core.calendar.CalendarConverter
import ir.persiancalendar.app.core.calendar.JalaliDate
import ir.persiancalendar.app.core.calendar.PersianText
import ir.persiancalendar.app.data.db.EventEntity
import ir.persiancalendar.app.data.model.ReminderOption
import ir.persiancalendar.app.data.model.RepeatType
import ir.persiancalendar.app.di.AppContainer
import ir.persiancalendar.app.notifications.AlarmScheduler
import ir.persiancalendar.app.ui.components.JalaliDatePickerDialog
import ir.persiancalendar.app.ui.theme.EventDotColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * ویرایشگر رویداد (Bottom Sheet) با مدیریت صحیح Scope و فاصله‌گذاری نوار سیستم
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventEditorSheet(
    initialDate: JalaliDate,
    existing: EventEntity?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = AppContainer.eventDao(context)

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var category by remember {
        mutableStateOf(ir.persiancalendar.app.data.model.EventCategory.fromOrdinal(existing?.category ?: 0))
    }
    var isPinned by remember { mutableStateOf(existing?.isPinned ?: false) }
    var date by remember {
        mutableStateOf(
            existing?.let { CalendarConverter.gregorianToJalali(it.gy, it.gm, it.gd) } ?: initialDate
        )
    }
    var allDay by remember { mutableStateOf(existing?.let { it.hour < 0 } ?: true) }
    var hour by remember { mutableStateOf(existing?.takeIf { it.hour >= 0 }?.hour ?: 9) }
    var minute by remember { mutableStateOf(existing?.takeIf { it.hour >= 0 }?.minute ?: 0) }
    var reminder by remember {
        mutableStateOf(ReminderOption.fromMinutes(existing?.reminderMinutesBefore ?: 0))
    }
    var repeat by remember { mutableStateOf(RepeatType.fromOrdinal(existing?.repeatType ?: 0)) }
    var colorIndex by remember { mutableStateOf(existing?.colorIndex ?: 0) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                if (existing == null) "رویداد جدید" else "ویرایش رویداد",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))

            Text("الگوی سریع رویداد", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ir.persiancalendar.app.data.model.EventCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            val prevSuggested = category.suggestedTitle
                            category = cat
                            if (existing == null) {
                                repeat = cat.defaultRepeat
                                colorIndex = cat.defaultColorIndex
                                reminder = cat.defaultReminder
                                isPinned = cat.defaultPinned
                                if (title.isBlank() || title == prevSuggested) {
                                    title = cat.suggestedTitle
                                }
                            }
                        },
                        leadingIcon = {
                            Icon(
                                ir.persiancalendar.app.ui.components.categoryIcon(cat),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(cat.label) },
                        modifier = Modifier.testTag("event_preset_${cat.name.lowercase()}")
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; error = false },
                label = { Text("عنوان رویداد *") },
                isError = error,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_title_input")
            )
            if (error) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "عنوان نمی‌تواند خالی باشد",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("یادداشت (اختیاری)") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("تاریخ شمسی", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                FilledTonalButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Icon(
                        Icons.Filled.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(PersianText.jalaliDateShort(date, true))
                }
            }
            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("تمام‌روز", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (allDay) "بدون ساعت مشخص"
                        else "ساعت رویداد: " + PersianText.timeHM(hour, minute, true),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = allDay, onCheckedChange = { allDay = it })
            }
            if (!allDay) {
                FilledTonalButton(
                    onClick = { showTimePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(top = 8.dp)
                ) {
                    Icon(
                        Icons.Filled.AccessTime,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("انتخاب ساعت: " + PersianText.timeHM(hour, minute, true))
                }
            }
            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("نمایش شمارش معکوس در صفحه تقویم", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "نمایش کارت روزشمار این رویداد در بالای صفحه اصلی",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isPinned,
                    onCheckedChange = { isPinned = it },
                    modifier = Modifier.testTag("event_pin_switch")
                )
            }
            Spacer(Modifier.height(12.dp))

            Text("یادآوری", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReminderOption.entries.forEach { opt ->
                    FilterChip(
                        selected = reminder == opt,
                        onClick = { reminder = opt },
                        label = { Text(opt.label) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            Text("تکرار", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RepeatType.entries.forEach { rep ->
                    FilterChip(
                        selected = repeat == rep,
                        onClick = { repeat = rep },
                        label = { Text(rep.label) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            Text("رنگ", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                EventDotColors.forEachIndexed { idx, c ->
                    val selected = colorIndex == idx
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { colorIndex = idx },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(c, CircleShape)
                                .then(
                                    if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "انتخاب‌شده",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    if (title.isBlank()) { error = true; return@Button }
                    val g = CalendarConverter.jalaliToGregorian(date.year, date.month, date.day)
                    val entity = EventEntity(
                        id = existing?.id ?: 0,
                        title = title.trim(),
                        note = note.trim(),
                        jy = date.year, jm = date.month, jd = date.day,
                        gy = g.year, gm = g.month, gd = g.day,
                        hour = if (allDay) -1 else hour,
                        minute = if (allDay) 0 else minute,
                        reminderMinutesBefore = reminder.minutesBefore,
                        repeatType = repeat.ordinal,
                        colorIndex = colorIndex,
                        category = category.ordinal,
                        isPinned = isPinned
                    )
                    scope.launch(Dispatchers.IO) {
                        val id = if (existing == null) dao.insert(entity) else {
                            dao.update(entity); entity.id
                        }
                        AlarmScheduler.scheduleEventReminder(
                            context,
                            entity.copy(id = if (existing == null) id else entity.id)
                        )
                    }
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_event_button")
            ) {
                Text(if (existing == null) "ذخیره رویداد" else "ذخیره تغییرات")
            }
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initial = date,
            onDismiss = { showDatePicker = false },
            onSelected = {
                date = it
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("ساعت رویداد") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    hour = timeState.hour
                    minute = timeState.minute
                    showTimePicker = false
                }) { Text("تأیید") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("انصراف") }
            }
        )
    }
}
