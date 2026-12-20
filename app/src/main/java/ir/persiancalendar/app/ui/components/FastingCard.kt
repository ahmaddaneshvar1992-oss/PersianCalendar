package ir.persiancalendar.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness2
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.persiancalendar.app.core.calendar.PersianText
import ir.persiancalendar.app.core.prayer.Cities
import ir.persiancalendar.app.core.prayer.FastingLogic
import ir.persiancalendar.app.core.prayer.PrayerTimesCalculator
import ir.persiancalendar.app.data.prefs.AppSettings
import ir.persiancalendar.app.ui.calendar.formatHour
import ir.persiancalendar.app.ui.theme.PersianGoldOnPrimary
import ir.persiancalendar.app.ui.theme.persianGoldColor
import ir.persiancalendar.app.ui.theme.successEmeraldColor
import kotlinx.coroutines.delay
import java.time.LocalDateTime

/**
 * کارت ویژه روزه‌داری (امساک، اذان صبح، افطار) با شمارش معکوس زنده و نشانگر ایام‌البیض / رمضان
 */
@Composable
fun FastingCard(
    settings: AppSettings,
    persianDigits: Boolean,
    modifier: Modifier = Modifier,
    showPinOnHomeToggle: Boolean = false,
    onTogglePinOnHome: ((Boolean) -> Unit)? = null
) {
    var nowTick by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowTick = LocalDateTime.now()
        }
    }

    val city = Cities.list[settings.cityIndex.coerceIn(0, Cities.list.size - 1)]
    val today = nowTick.toLocalDate()
    val tomorrow = today.plusDays(1)
    val todayTimes = remember(today, city.lat, city.lng, settings.prayerMethod) {
        PrayerTimesCalculator.compute(today, city.lat, city.lng, Cities.IRAN_TZ_HOURS, settings.prayerMethod)
    }
    val tomorrowTimes = remember(tomorrow, city.lat, city.lng, settings.prayerMethod) {
        PrayerTimesCalculator.compute(tomorrow, city.lat, city.lng, Cities.IRAN_TZ_HOURS, settings.prayerMethod)
    }
    val snapshot = remember(nowTick, todayTimes, tomorrowTimes) {
        FastingLogic.compute(nowTick, todayTimes, tomorrowTimes)
    }

    val gold = persianGoldColor()
    val emerald = successEmeraldColor()
    val remText = FastingLogic.formatRemaining(snapshot.remainingMinutes, persianDigits)
    val pct = (snapshot.progress * 100).toInt().coerceIn(0, 100)
    val pctStr = if (persianDigits) PersianText.toPersianDigits(pct.toString()) else pct.toString()

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, gold.copy(alpha = 0.32f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("fasting_mode_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                            MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(gold.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                        .border(1.dp, gold.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (snapshot.phase == FastingLogic.FastingPhase.FASTING_TO_IFTAR) {
                            Icons.Filled.Brightness2
                        } else {
                            Icons.Filled.NightsStay
                        },
                        contentDescription = null,
                        tint = gold,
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
                            text = "حالت روزه‌داری",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = gold
                        )
                        snapshot.specialDayBadge?.let { badge ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = emerald.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, emerald.copy(alpha = 0.42f))
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = emerald,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${snapshot.phase.title} · ${city.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = gold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, gold.copy(alpha = 0.38f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = snapshot.phase.targetLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = remText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = gold
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LinearProgressIndicator(
                    progress = { snapshot.progress },
                    color = gold,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(CircleShape)
                )
                Text(
                    text = "$pctStr٪",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = gold
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FastingTimeTile(
                    icon = Icons.Filled.NightsStay,
                    label = "امساک",
                    timeText = formatHour(snapshot.imsakHour, persianDigits),
                    highlighted = snapshot.phase == FastingLogic.FastingPhase.BEFORE_IMSAK ||
                        snapshot.phase == FastingLogic.FastingPhase.AFTER_IFTAR,
                    gold = gold,
                    modifier = Modifier.weight(1f)
                )
                FastingTimeTile(
                    icon = Icons.Filled.WbTwilight,
                    label = "اذان صبح",
                    timeText = formatHour(snapshot.fajrHour, persianDigits),
                    highlighted = snapshot.phase == FastingLogic.FastingPhase.IMSAK_TO_FAJR,
                    gold = gold,
                    modifier = Modifier.weight(1f)
                )
                FastingTimeTile(
                    icon = Icons.Filled.Restaurant,
                    label = "افطار (مغرب)",
                    timeText = formatHour(snapshot.iftarHour, persianDigits),
                    highlighted = snapshot.phase == FastingLogic.FastingPhase.FASTING_TO_IFTAR,
                    gold = gold,
                    modifier = Modifier.weight(1f)
                )
            }

            if (showPinOnHomeToggle && onTogglePinOnHome != null) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "نمایش کارت روزه‌داری در صفحه تقویم",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.fastingModeEnabled,
                        onCheckedChange = onTogglePinOnHome,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PersianGoldOnPrimary,
                            checkedTrackColor = gold
                        ),
                        modifier = Modifier.testTag("fasting_home_toggle")
                    )
                }
            }
        }
    }
}

@Composable
private fun FastingTimeTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    timeText: String,
    highlighted: Boolean,
    gold: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) gold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
        border = BorderStroke(
            1.dp,
            if (highlighted) gold.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) gold else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) gold else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) gold else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
