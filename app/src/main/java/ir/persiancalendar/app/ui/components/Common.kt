package ir.persiancalendar.app.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.persiancalendar.app.core.calendar.CalendarConverter
import ir.persiancalendar.app.core.calendar.JalaliDate
import ir.persiancalendar.app.core.calendar.PersianText
import ir.persiancalendar.app.core.prayer.City

/** کارت بخش با گوشه‌های گرد، سلسله‌مراتب تونال و حاشیهٔ ظریف */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        content()
    }
}

/**
 * انتخاب تاریخ شمسی با سه فهرست کشویی (سال/ماه/روز)
 */
@Composable
fun JalaliDatePickerDialog(
    initial: JalaliDate,
    onDismiss: () -> Unit,
    onSelected: (JalaliDate) -> Unit,
    minYear: Int = initial.year - 40,
    maxYear: Int = initial.year + 40,
    title: String = "انتخاب تاریخ شمسی",
    extraContent: (@Composable () -> Unit)? = null
) {
    var year by remember { mutableStateOf(initial.year.coerceIn(minYear, maxYear)) }
    var month by remember { mutableStateOf(initial.month) }
    var day by remember {
        mutableStateOf(
            initial.day.coerceAtMost(CalendarConverter.jalaliMonthLength(initial.year, initial.month))
        )
    }

    val years = minYear..maxYear
    val daysCount = CalendarConverter.jalaliMonthLength(year, month)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        confirmButton = {
            TextButton(onClick = { onSelected(JalaliDate(year, month, day)) }) {
                Text("تأیید", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SimpleDropdown(
                        modifier = Modifier.weight(1.4f),
                        label = "سال",
                        items = years.map { PersianText.toPersianDigits(it.toString()) },
                        selectedIndex = years.indexOf(year).coerceAtLeast(0),
                        onSelected = { idx ->
                            val y = years.toList()[idx]
                            year = y
                            day = day.coerceAtMost(CalendarConverter.jalaliMonthLength(y, month))
                        }
                    )
                    SimpleDropdown(
                        modifier = Modifier.weight(1.5f).padding(start = 6.dp),
                        label = "ماه",
                        items = PersianText.jalaliMonths.toList(),
                        selectedIndex = month - 1,
                        onSelected = { idx ->
                            month = idx + 1
                            day = day.coerceAtMost(CalendarConverter.jalaliMonthLength(year, month))
                        }
                    )
                    SimpleDropdown(
                        modifier = Modifier.weight(0.85f).padding(start = 6.dp),
                        label = "روز",
                        items = (1..daysCount).map { PersianText.toPersianDigits(it.toString()) },
                        selectedIndex = (day - 1).coerceIn(0, daysCount - 1),
                        onSelected = { idx -> day = idx + 1 }
                    )
                }
                if (extraContent != null) {
                    Spacer(Modifier.height(8.dp))
                    extraContent()
                }
            }
        }
    )
}

/**
 * فهرست کشویی سبک و خوانا (DropdownMenu) با آیکون کشویی
 */
@Composable
fun SimpleDropdown(
    modifier: Modifier = Modifier,
    label: String,
    items: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedButton(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            onClick = { expanded = true }
        ) {
            Text(
                text = if (items.isNotEmpty() && selectedIndex in items.indices)
                    items[selectedIndex] else label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }

        androidx.compose.material3.DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            if (items.size <= 10) {
                items.forEachIndexed { idx, item ->
                    val isSelected = idx == selectedIndex
                    androidx.compose.material3.DropdownMenuItem(
                        text = {
                            Text(
                                item,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            expanded = false
                            onSelected(idx)
                        }
                    )
                }
            } else {
                val itemPx = with(LocalDensity.current) { 48.dp.toPx() }
                val scroll = rememberScrollState(
                    initial = (selectedIndex * itemPx).toInt().coerceAtLeast(0)
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(scroll)
                ) {
                    items.forEachIndexed { idx, item ->
                        val isSelected = idx == selectedIndex
                        androidx.compose.material3.DropdownMenuItem(
                            text = {
                                Text(
                                    item,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                expanded = false
                                onSelected(idx)
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * انتخاب شهر با جست‌وجوی زنده — برای فهرست کامل شهرستان‌های ایران
 */
@Composable
fun CityPickerDialog(
    cities: List<City>,
    selectedIndex: Int,
    onDismiss: () -> Unit,
    onSelected: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, selectedIndex) {
        val q = query.trim()
        val all = cities.mapIndexed { i, c -> i to c }
        if (q.isEmpty()) all
        else all.filter {
            it.second.name.contains(q) || it.second.province.contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
        title = { Text("انتخاب شهر") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "پاک کردن جست‌وجو")
                            }
                        }
                    },
                    placeholder = { Text("جست‌وجوی نام شهر یا استان…") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "شهری با این نام پیدا نشد",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(360.dp)) {
                        itemsIndexed(filtered, key = { _, pair -> pair.first }) { _, pair ->
                            val (idx, city) = pair
                            val isSel = idx == selectedIndex
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else androidx.compose.ui.graphics.Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onSelected(idx)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            city.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (city.province.isNotEmpty()) {
                                            Text(
                                                city.province,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (isSel) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = "انتخاب‌شده",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}

/** دیالوگ تأیید ساده */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "تأیید",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
        title = { Text(title) },
        text = { Text(message) }
    )
}

/**
 * راه‌انداز انتخاب فایل برای بکاپ (خروجی/ورودی) — در صفحه تنظیمات استفاده می‌شود.
 */
@Composable
fun rememberFileWriters(
    onExport: (android.net.Uri) -> Unit,
    onImport: (android.net.Uri) -> Unit
): Pair<(String) -> Unit, () -> Unit> {
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExport(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImport(uri) }

    return Pair(
        { suggestedName: String -> exportLauncher.launch(suggestedName) },
        { importLauncher.launch(arrayOf("application/json", "text/*")) }
    )
}
