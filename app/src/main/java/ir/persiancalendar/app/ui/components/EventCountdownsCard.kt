package ir.persiancalendar.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.persiancalendar.app.core.calendar.PersianText
import ir.persiancalendar.app.data.db.EventEntity
import ir.persiancalendar.app.data.model.EventCategory
import ir.persiancalendar.app.data.model.EventCountdownCalculator
import ir.persiancalendar.app.ui.theme.eventDotColor
import ir.persiancalendar.app.ui.theme.persianGoldColor
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

fun categoryIcon(cat: EventCategory): ImageVector = when (cat) {
    EventCategory.GENERAL -> Icons.Filled.Event
    EventCategory.BIRTHDAY -> Icons.Filled.Cake
    EventCategory.ANNIVERSARY -> Icons.Filled.Favorite
    EventCategory.BILL_MEETING -> Icons.AutoMirrored.Filled.ReceiptLong
    EventCategory.TRAVEL -> Icons.Filled.FlightTakeoff
}

/**
 * کارت‌های شمارش معکوس رویدادهای مهم سنجاق‌شده (شبیه کارت تولد)
 */
@Composable
fun EventCountdownsCard(
    events: List<EventEntity>,
    persianDigits: Boolean,
    onEditEvent: (EventEntity) -> Unit,
    onUnpinEvent: (EventEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            now = ZonedDateTime.now()
        }
    }

    val states = remember(events, now) {
        events.asSequence()
            .filter { it.isPinned }
            .mapNotNull { EventCountdownCalculator.compute(now, it) }
            .sortedBy { it.remainingMillis }
            .toList()
    }

    if (states.isEmpty()) return

    val gold = persianGoldColor()
    val pagerState = rememberPagerState(pageCount = { states.size })

    Column(modifier = modifier.fillMaxWidth().testTag("pinned_events_countdown_section")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.PushPin,
                contentDescription = null,
                tint = gold,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "شمارش معکوس رویدادهای مهم",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = gold,
                modifier = Modifier.weight(1f)
            )
            if (states.size > 1) {
                val countTxt = if (persianDigits) PersianText.toPersianDigits(states.size.toString())
                else states.size.toString()
                Surface(
                    shape = CircleShape,
                    color = gold.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$countTxt رویداد",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = gold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            pageSpacing = 8.dp
        ) { page ->
            val st = states[page]
            SingleEventCountdownCard(
                state = st,
                persianDigits = persianDigits,
                onEdit = { onEditEvent(st.event) },
                onUnpin = { onUnpinEvent(st.event) }
            )
        }

        if (states.size > 1) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(states.size) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (active) 8.dp else 6.dp)
                            .background(
                                if (active) gold else gold.copy(alpha = 0.3f),
                                CircleShape
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun SingleEventCountdownCard(
    state: EventCountdownCalculator.CountdownState,
    persianDigits: Boolean,
    onEdit: () -> Unit,
    onUnpin: () -> Unit
) {
    val event = state.event
    val cat = EventCategory.fromOrdinal(event.category)
    val accent = eventDotColor(event.colorIndex)
    val gold = persianGoldColor()
    var menuOpen by remember { mutableStateOf(false) }

    SectionCard(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onEdit)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(cat),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    val targetLine = buildString {
                        append(PersianText.jalaliDateShort(state.targetJalali, persianDigits))
                        if (event.hour >= 0) {
                            append(" · ")
                            append(PersianText.timeHM(event.hour, event.minute, persianDigits))
                        }
                    }
                    Text(
                        text = targetLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "گزینه‌های شمارش معکوس")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("ویرایش رویداد") },
                            onClick = { menuOpen = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text("برداشتن از شمارش معکوس") },
                            onClick = { menuOpen = false; onUnpin() }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (state.isToday && state.remainingMillis == 0L) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = gold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, gold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "امروز موعد این رویداد است",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = gold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EventCountdownTile(
                        value = fmtNum(state.days, persianDigits),
                        label = "روز",
                        accent = accent,
                        modifier = Modifier.weight(1f)
                    )
                    EventCountdownTile(
                        value = fmtNum(state.hours, persianDigits),
                        label = "ساعت",
                        accent = accent,
                        modifier = Modifier.weight(1f)
                    )
                    EventCountdownTile(
                        value = fmtNum(state.minutes, persianDigits),
                        label = "دقیقه",
                        accent = accent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { state.progress.coerceIn(0f, 1f) },
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun EventCountdownTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.16f),
                            accent.copy(alpha = 0.06f)
                        )
                    )
                )
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun fmtNum(v: Long, persianDigits: Boolean): String =
    if (persianDigits) PersianText.toPersianDigits(v.toString()) else v.toString()
