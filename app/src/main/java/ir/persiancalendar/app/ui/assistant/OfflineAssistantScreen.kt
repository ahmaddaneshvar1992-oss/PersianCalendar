package ir.persiancalendar.app.ui.assistant

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import ir.persiancalendar.app.core.assistant.OfflineAssistantEngine
import ir.persiancalendar.app.core.azkar.WeekdayAzkar
import ir.persiancalendar.app.core.calendar.JalaliDate
import ir.persiancalendar.app.core.events.HolidayRepository
import ir.persiancalendar.app.data.db.EventEntity
import ir.persiancalendar.app.data.prefs.AppSettings
import ir.persiancalendar.app.di.AppContainer
import ir.persiancalendar.app.notifications.AlarmScheduler
import ir.persiancalendar.app.ui.theme.PersianGoldOnPrimary
import ir.persiancalendar.app.ui.theme.persianGoldColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZonedDateTime

private data class ChatMessage(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
    val highlights: List<Pair<String, String>> = emptyList(),
    val actions: List<OfflineAssistantEngine.AssistantAction> = emptyList(),
    val suggestions: List<String> = emptyList()
)

private val DefaultSuggestions = listOf(
    "امروز چندمه؟",
    "اذان بعدی کی هست؟",
    "امساک و افطار",
    "تعطیلی بعدی کی هست؟",
    "قمر در عقرب بعدی کی هست؟",
    "ایام‌البیض بعدی کی هست؟",
    "ثبت رویداد جلسه کاری فردا ساعت ۱۰",
    "ذکر امروز چیه؟"
)

/**
 * صفحه دستیار هوشمند کاملاً آفلاین «بادخزان».
 * بدون نیاز به اینترنت، بدون کلید API و با دسترسی مستقیم و امن به داده‌های محلی کاربر.
 */
@Composable
fun OfflineAssistantScreen(
    settings: AppSettings,
    holidayRepo: HolidayRepository,
    onBack: () -> Unit,
    onOpenTab: (Int) -> Unit,
    onOpenDay: (JalaliDate) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gold = persianGoldColor()
    val listState = rememberLazyListState()

    val events by AppContainer.eventDao(context).observeAll().collectAsState(initial = emptyList())
    val reminders by AppContainer.reminderDao(context).observeAll().collectAsState(initial = emptyList())

    var input by remember { mutableStateOf("") }
    var convState by remember { mutableStateOf(OfflineAssistantEngine.ConversationState()) }
    var nextId by remember { mutableStateOf(2L) }
    var activeSuggestions by remember { mutableStateOf(DefaultSuggestions) }
    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                id = 1L,
                fromUser = false,
                text = "سلام! من دستیار هوشمند کاملاً آفلاین بادخزان هستم.\nمی‌توانید دربارهٔ تاریخ و تبدیل آن، اوقات شرعی بیش از ۳۵۰ شهر، روزه‌داری، قمر در عقرب، تعطیلات، رویدادها، یادآورها و ثبت سریع رویداد بپرسید."
            )
        )
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun sendQuery(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return
        messages.add(ChatMessage(id = nextId++, fromUser = true, text = trimmed))
        input = ""

        val ctx = OfflineAssistantEngine.AssistantContext(
            now = ZonedDateTime.now(),
            defaultCityIndex = settings.cityIndex,
            prayerMethod = settings.prayerMethod,
            persianDigits = settings.persianDigits,
            profileBirth = settings.profileBirth,
            events = events,
            reminders = reminders,
            occasionsProvider = { j, g -> holidayRepo.occasionsFor(j, g) },
            isHolidayProvider = { j, g -> holidayRepo.isHoliday(j, g) },
            qamarProvider = { j -> holidayRepo.qamarDetails(j) },
            ayyamProvider = { g, p -> holidayRepo.ayyamAlBidhDetails(g, p) },
            azkarProvider = { g -> context.getString(WeekdayAzkar.resOfDay(g)) }
        )

        val reply = OfflineAssistantEngine.respond(trimmed, ctx, convState)
        convState = reply.newState
        if (reply.suggestions.isNotEmpty()) {
            activeSuggestions = reply.suggestions
        }
        messages.add(
            ChatMessage(
                id = nextId++,
                fromUser = false,
                text = reply.text,
                highlights = reply.highlights,
                actions = reply.actions,
                suggestions = reply.suggestions
            )
        )
    }

    fun saveDraftEvent(draft: OfflineAssistantEngine.DraftEvent) {
        scope.launch(Dispatchers.IO) {
            val entity = EventEntity(
                title = draft.title,
                note = "ثبت‌شده توسط دستیار هوشمند آفلاین",
                jy = draft.jalali.year,
                jm = draft.jalali.month,
                jd = draft.jalali.day,
                gy = draft.gregorian.year,
                gm = draft.gregorian.monthValue,
                gd = draft.gregorian.dayOfMonth,
                hour = draft.hour,
                minute = draft.minute,
                reminderMinutesBefore = draft.category.defaultReminder.minutesBefore,
                repeatType = draft.category.defaultRepeat.ordinal,
                colorIndex = draft.category.defaultColorIndex,
                category = draft.category.ordinal,
                isPinned = draft.category.defaultPinned
            )
            val id = AppContainer.eventDao(context).insert(entity)
            if (entity.hour >= 0 && entity.reminderMinutesBefore >= 0) {
                AlarmScheduler.scheduleEventReminder(context, entity.copy(id = id))
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "رویداد «${draft.title}» ثبت شد", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // سربرگ
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("assistant_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "بازگشت",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = gold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, gold.copy(alpha = 0.4f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = gold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "دستیار هوشمند آفلاین",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = gold
                    )
                    Text(
                        text = "بدون اینترنت • حافظه مکالمه • پاسخ لحظه‌ای",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        messages.clear()
                        convState = OfflineAssistantEngine.ConversationState()
                        activeSuggestions = DefaultSuggestions
                        messages.add(
                            ChatMessage(
                                id = nextId++,
                                fromUser = false,
                                text = "گفتگو پاک شد. هر سوالی دربارهٔ تقویم، اوقات شرعی، روزه‌داری یا رویدادها دارید بپرسید."
                            )
                        )
                    },
                    modifier = Modifier.testTag("assistant_clear_button")
                ) {
                    Icon(
                        Icons.Filled.DeleteSweep,
                        contentDescription = "پاک کردن گفتگو",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        HorizontalDivider(color = gold.copy(alpha = 0.18f))

        // فهرست پیام‌ها
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                AssistantBubble(
                    message = msg,
                    gold = gold,
                    onCopy = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("پاسخ دستیار بادخزان", msg.text))
                        Toast.makeText(context, "متن پاسخ کپی شد", Toast.LENGTH_SHORT).show()
                    },
                    onAction = { action ->
                        when (action) {
                            is OfflineAssistantEngine.AssistantAction.OpenTab -> onOpenTab(action.tabIndex)
                            is OfflineAssistantEngine.AssistantAction.OpenDay -> onOpenDay(action.jalali)
                            is OfflineAssistantEngine.AssistantAction.CreateEvent -> saveDraftEvent(action.draft)
                        }
                    }
                )
            }
        }

        // چیپ‌های پیشنهاد سریع / ادامه مکالمه
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            activeSuggestions.forEach { s ->
                AssistChip(
                    onClick = { sendQuery(s) },
                    label = {
                        Text(
                            s,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(1.dp, gold.copy(alpha = 0.28f))
                )
            }
        }

        // نوار ورودی پیام
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, gold.copy(alpha = 0.16f)),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("مثلاً: اذان مغرب شیراز یا تعطیلی بعدی…") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendQuery(input) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = gold,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("assistant_input")
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = if (input.isNotBlank()) gold else gold.copy(alpha = 0.35f),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                ) {
                    IconButton(
                        onClick = { sendQuery(input) },
                        enabled = input.isNotBlank(),
                        modifier = Modifier.testTag("assistant_send_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "ارسال پیام",
                            tint = PersianGoldOnPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantBubble(
    message: ChatMessage,
    gold: androidx.compose.ui.graphics.Color,
    onCopy: () -> Unit,
    onAction: (OfflineAssistantEngine.AssistantAction) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.fromUser) Alignment.Start else Alignment.End
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.fromUser) 4.dp else 18.dp,
                bottomEnd = if (message.fromUser) 18.dp else 4.dp
            ),
            color = if (message.fromUser) {
                gold.copy(alpha = 0.18f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
                1.dp,
                if (message.fromUser) gold.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier.widthIn(max = 330.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (message.highlights.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            message.highlights.forEach { (k, v) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = k,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = gold,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = v,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                if (message.actions.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        message.actions.forEach { action ->
                            val label = when (action) {
                                is OfflineAssistantEngine.AssistantAction.OpenTab -> action.label
                                is OfflineAssistantEngine.AssistantAction.OpenDay -> action.label
                                is OfflineAssistantEngine.AssistantAction.CreateEvent -> action.label
                            }
                            val isCreate = action is OfflineAssistantEngine.AssistantAction.CreateEvent
                            FilledTonalButton(
                                onClick = { onAction(action) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (isCreate) {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                if (!message.fromUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = "کپی پاسخ",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
