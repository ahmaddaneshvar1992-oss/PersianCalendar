package ir.persiancalendar.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.persiancalendar.app.data.prefs.AppSettings
import ir.persiancalendar.app.data.prefs.HomeCardId
import ir.persiancalendar.app.data.prefs.HomeLayoutLogic
import ir.persiancalendar.app.di.AppContainer
import ir.persiancalendar.app.ui.theme.PersianGoldOnPrimary
import ir.persiancalendar.app.ui.theme.persianGoldColor
import kotlinx.coroutines.launch

/**
 * پنل شخصی‌سازی ترتیب و نمایش کارت‌های صفحه اصلی تقویم
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeLayoutSheet(
    settings: AppSettings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = AppContainer.settingsRepo(context)
    val gold = persianGoldColor()

    val order = HomeLayoutLogic.parseOrder(settings.homeCardOrder)
    val hidden = HomeLayoutLogic.parseHidden(settings.homeCardsHidden)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Tune,
                    contentDescription = null,
                    tint = gold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "شخصی‌سازی کارت‌های صفحه اصلی",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "نمایش، پنهان‌سازی و تغییر اولویت کارت‌های صفحه تقویم",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                order.forEachIndexed { idx, cardId ->
                    val visible = HomeLayoutLogic.isCardVisible(cardId, hidden, settings)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (visible) MaterialTheme.colorScheme.surfaceContainerLow
                        else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            1.dp,
                            if (visible) gold.copy(alpha = 0.25f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cardId.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (visible) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = cardId.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch { repo.setHomeCardOrder(HomeLayoutLogic.moveUp(order, cardId)) }
                                },
                                enabled = idx > 0,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("move_up_${cardId.name.lowercase()}")
                            ) {
                                Icon(
                                    Icons.Filled.ArrowUpward,
                                    contentDescription = "انتقال به بالا",
                                    tint = if (idx > 0) gold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch { repo.setHomeCardOrder(HomeLayoutLogic.moveDown(order, cardId)) }
                                },
                                enabled = idx < order.lastIndex,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("move_down_${cardId.name.lowercase()}")
                            ) {
                                Icon(
                                    Icons.Filled.ArrowDownward,
                                    contentDescription = "انتقال به پایین",
                                    tint = if (idx < order.lastIndex) gold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                )
                            }
                            Switch(
                                checked = visible,
                                onCheckedChange = { checked ->
                                    scope.launch { repo.setHomeCardVisible(cardId, checked) }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PersianGoldOnPrimary,
                                    checkedTrackColor = gold
                                ),
                                modifier = Modifier.testTag("toggle_card_${cardId.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            OutlinedButton(
                onClick = { scope.launch { repo.resetHomeLayout() } },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("reset_home_layout_button")
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("بازنشانی به چیدمان پیش‌فرض")
            }
        }
    }
}
