package ir.persiancalendar.app.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.persiancalendar.app.core.calendar.CalendarConverter
import ir.persiancalendar.app.core.calendar.JalaliDate
import ir.persiancalendar.app.data.db.EventEntity
import ir.persiancalendar.app.data.prefs.AppSettings
import ir.persiancalendar.app.data.support.AnnouncementBox
import ir.persiancalendar.app.di.AppContainer
import ir.persiancalendar.app.ui.account.AccountScreen
import ir.persiancalendar.app.ui.assistant.OfflineAssistantScreen
import ir.persiancalendar.app.ui.calendar.CalendarScreen
import ir.persiancalendar.app.ui.calendar.DayDetailScreen
import ir.persiancalendar.app.ui.components.AdImage
import ir.persiancalendar.app.ui.dev.DevPanel
import ir.persiancalendar.app.ui.events.EventEditorSheet
import ir.persiancalendar.app.ui.events.EventsScreen
import ir.persiancalendar.app.ui.prayer.PrayerScreen
import ir.persiancalendar.app.ui.qibla.QiblaScreen
import ir.persiancalendar.app.ui.reminder.ReminderEditorSheet
import ir.persiancalendar.app.ui.reminder.RemindersScreen
import ir.persiancalendar.app.ui.settings.SettingsScreen
import ir.persiancalendar.app.ui.support.SupportScreen
import ir.persiancalendar.app.ui.theme.PersianGoldBright
import ir.persiancalendar.app.ui.theme.PersianGoldDeep
import ir.persiancalendar.app.ui.theme.PersianGoldOnPrimary
import ir.persiancalendar.app.ui.theme.persianGoldColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * بدنه اصلی اپلیکیشن با سربرگ و نوار پایین سرمه‌ای‌طلایی مطابق تصاویر مرجع
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    settings: AppSettings,
    openTabRequest: Int = -1,
    openAnnouncements: Boolean = false,
    onTabRequestConsumed: () -> Unit = {},
    onAnnouncementsConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(0) }
    var dayDetail by remember { mutableStateOf<JalaliDate?>(null) }
    var accountVisible by remember { mutableStateOf(false) }
    var devPanelVisible by remember { mutableStateOf(false) }
    var assistantVisible by remember { mutableStateOf(false) }
    var adsVersion by remember { mutableStateOf(0) }
    var supportVisible by remember { mutableStateOf(false) }
    var annSheetVisible by remember { mutableStateOf(false) }
    var annList by remember { mutableStateOf(AnnouncementBox.active(context)) }
    var annUnseen by remember { mutableStateOf(AnnouncementBox.unseenCount(context)) }
    fun refreshAnnouncements() {
        annList = AnnouncementBox.active(context)
        annUnseen = AnnouncementBox.unseenCount(context)
    }
    var editorDate by remember { mutableStateOf<JalaliDate?>(null) }
    var editorExisting by remember { mutableStateOf<EventEntity?>(null) }
    var editorVisible by remember { mutableStateOf(false) }
    var remEditorVisible by remember { mutableStateOf(false) }
    var remEditing by remember { mutableStateOf<ir.persiancalendar.app.data.db.ReminderEntity?>(null) }

    val screenTitles = listOf("بادخزان", "اذان و اوقات", "قبله‌نما", "رویدادها", "یادآورها", "تنظیمات")

    val events by AppContainer.eventDao(context).observeAll().collectAsState(initial = emptyList())
    val holidayRepo = remember { AppContainer.holidayRepo(context) }

    LaunchedEffect(openTabRequest) {
        if (openTabRequest in 0..5) {
            dayDetail = null
            accountVisible = false
            devPanelVisible = false
            supportVisible = false
            assistantVisible = false
            selectedTab = openTabRequest
            onTabRequestConsumed()
        }
    }

    LaunchedEffect(openAnnouncements) {
        if (openAnnouncements) {
            annSheetVisible = true
            AnnouncementBox.markSeen(context)
            annUnseen = 0
            onAnnouncementsConsumed()
        }
    }

    var lastFeedSyncAt by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        lastFeedSyncAt = System.currentTimeMillis()
        val (annChanges, adChanges) = kotlinx.coroutines.withContext(Dispatchers.IO) {
            val a = ir.persiancalendar.app.data.support.AnnouncementFeed.sync(context)
            val b = ir.persiancalendar.app.data.support.AdsFeed.sync(context)
            a to b
        }
        if (annChanges > 0) refreshAnnouncements()
        if (adChanges) adsVersion++
    }

    val hostActivity = context as? androidx.activity.ComponentActivity
    DisposableEffect(hostActivity) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val now = System.currentTimeMillis()
                if (now - lastFeedSyncAt > 10 * 60_000L) {
                    lastFeedSyncAt = now
                    scope.launch(Dispatchers.IO) {
                        val a = ir.persiancalendar.app.data.support.AnnouncementFeed.sync(context)
                        val b = ir.persiancalendar.app.data.support.AdsFeed.sync(context)
                        kotlinx.coroutines.withContext(Dispatchers.Main) {
                            if (a > 0) refreshAnnouncements()
                            if (b) adsVersion++
                        }
                    }
                }
            }
        }
        hostActivity?.lifecycle?.addObserver(obs)
        onDispose { hostActivity?.lifecycle?.removeObserver(obs) }
    }

    var wasDevPanelOpen by remember { mutableStateOf(false) }
    var adsSyncJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    LaunchedEffect(devPanelVisible, annSheetVisible, supportVisible) {
        refreshAnnouncements()
        val panelJustClosed = wasDevPanelOpen && !devPanelVisible
        wasDevPanelOpen = devPanelVisible
        if (panelJustClosed) {
            adsSyncJob?.cancel()
            adsSyncJob = scope.launch {
                var attempts = 0
                while (attempts < 12) {
                    attempts++
                    val b = kotlinx.coroutines.withContext(Dispatchers.IO) {
                        ir.persiancalendar.app.data.support.AdsFeed.sync(context)
                    }
                    if (b) {
                        adsVersion++
                        break
                    }
                    kotlinx.coroutines.delay(40_000L)
                }
            }
        } else {
            adsSyncJob?.cancel()
            adsVersion++
        }
    }

    BackHandler(
        enabled = selectedTab != 0 || dayDetail != null ||
            accountVisible || devPanelVisible || supportVisible || assistantVisible
    ) {
        when {
            dayDetail != null -> dayDetail = null
            assistantVisible -> assistantVisible = false
            accountVisible -> accountVisible = false
            devPanelVisible -> devPanelVisible = false
            supportVisible -> supportVisible = false
            else -> selectedTab = 0
        }
    }

    val showChrome = !accountVisible && !devPanelVisible && !supportVisible && !assistantVisible && dayDetail == null
    val gold = persianGoldColor()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (showChrome) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = gold.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, gold.copy(alpha = 0.35f)),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = gold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = screenTitles.getOrElse(selectedTab) { "بادخزان" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = gold
                            )
                            if (selectedTab == 0 || selectedTab == 5) {
                                Text(
                                    text = "گاه‌شماری پیشرفته فارسی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // میان‌برهای نوار بالا با قاب سرمه‌ای طلایی
                        TopBarShortcutBox(
                            selected = assistantVisible,
                            icon = Icons.Filled.AutoAwesome,
                            contentDescription = "دستیار هوشمند آفلاین",
                            testTag = "topbar_assistant_button",
                            onClick = { assistantVisible = true }
                        )
                        Spacer(Modifier.width(8.dp))
                        TopBarShortcutBox(
                            selected = selectedTab == 2,
                            icon = if (selectedTab == 2) Icons.Filled.Explore else Icons.Outlined.Explore,
                            contentDescription = "قبله‌نما",
                            testTag = "topbar_qibla_button",
                            onClick = { selectedTab = 2 }
                        )
                        Spacer(Modifier.width(8.dp))
                        TopBarShortcutBox(
                            selected = selectedTab == 4,
                            icon = if (selectedTab == 4) Icons.Filled.Alarm else Icons.Outlined.Alarm,
                            contentDescription = "یادآورها",
                            testTag = "topbar_reminders_button",
                            onClick = { selectedTab = 4 }
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (annUnseen > 0) gold.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    annSheetVisible = true
                                    AnnouncementBox.markSeen(context)
                                    annUnseen = 0
                                }
                                .testTag("topbar_announcements_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                BadgedBox(
                                    badge = {
                                        if (annUnseen > 0) {
                                            Badge(containerColor = MaterialTheme.colorScheme.error) {
                                                Text(
                                                    if (settings.persianDigits)
                                                        ir.persiancalendar.app.core.calendar.PersianText.toPersianDigits(annUnseen.toString())
                                                    else annUnseen.toString(),
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        if (annUnseen > 0) Icons.Filled.Notifications
                                        else Icons.Outlined.Notifications,
                                        contentDescription = "اطلاعیه‌ها — خبر و تبلیغ",
                                        tint = if (annUnseen > 0) gold
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (showChrome) {
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, gold.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GoldDockNavItem(
                            selected = selectedTab == 0,
                            icon = if (selectedTab == 0) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth,
                            label = "تقویم",
                            gold = gold,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("nav_calendar"),
                            onClick = {
                                selectedTab = 0
                                dayDetail = null
                            }
                        )
                        val eventsSelected = selectedTab == 3 || selectedTab == 4
                        GoldDockNavItem(
                            selected = eventsSelected,
                            icon = if (eventsSelected) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            label = "رویدادها",
                            gold = gold,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("nav_reminders_events"),
                            onClick = {
                                dayDetail = null
                                selectedTab = if (selectedTab == 3) 4 else 3
                            }
                        )
                        val prayerOrQibla = selectedTab == 1 || selectedTab == 2
                        GoldDockNavItem(
                            selected = prayerOrQibla,
                            icon = if (prayerOrQibla) Icons.Filled.WbTwilight else Icons.Outlined.WbTwilight,
                            label = "اذان و اوقات",
                            gold = gold,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("nav_qibla"),
                            onClick = {
                                dayDetail = null
                                selectedTab = if (selectedTab == 1) 2 else 1
                            }
                        )
                        GoldDockNavItem(
                            selected = selectedTab == 5,
                            icon = if (selectedTab == 5) Icons.Filled.Settings else Icons.Outlined.Settings,
                            label = "تنظیمات",
                            gold = gold,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("nav_settings"),
                            onClick = {
                                selectedTab = 5
                                dayDetail = null
                            }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (showChrome && (selectedTab == 0 || selectedTab == 3 || selectedTab == 4)) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 4) {
                            remEditing = null
                            remEditorVisible = true
                        } else {
                            editorExisting = null
                            editorDate = null
                            editorVisible = true
                        }
                    },
                    shape = CircleShape,
                    containerColor = Color.Transparent,
                    contentColor = PersianGoldOnPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                    modifier = Modifier
                        .size(58.dp)
                        .shadow(10.dp, CircleShape, ambientColor = gold, spotColor = gold)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(PersianGoldBright, PersianGoldDeep)
                            ),
                            CircleShape
                        )
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        .testTag("main_fab_add")
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = if (selectedTab == 4) "یادآور جدید" else "ثبت رویداد جدید",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (!devPanelVisible && !accountVisible && !supportVisible && !assistantVisible && dayDetail == null &&
                (selectedTab == 1 || selectedTab == 2 || selectedTab == 3 || selectedTab == 4)
            ) {
                SubTabSegmentedHeader(
                    selectedTab = selectedTab,
                    gold = gold,
                    onSelect = { selectedTab = it }
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (devPanelVisible) {
                DevPanel(onBack = { devPanelVisible = false })
            } else if (assistantVisible) {
                OfflineAssistantScreen(
                    settings = settings,
                    holidayRepo = holidayRepo,
                    onBack = { assistantVisible = false },
                    onOpenTab = { tabIdx ->
                        assistantVisible = false
                        dayDetail = null
                        selectedTab = tabIdx.coerceIn(0, 5)
                    },
                    onOpenDay = { d ->
                        assistantVisible = false
                        dayDetail = d
                    }
                )
            } else if (accountVisible) {
                AccountScreen(onBack = { accountVisible = false })
            } else if (supportVisible) {
                SupportScreen(onBack = { supportVisible = false })
            } else if (dayDetail != null) {
                DayDetailScreen(
                    jalali = dayDetail!!,
                    events = events,
                    holidayRepo = holidayRepo,
                    persianDigits = settings.persianDigits,
                    showHijri = settings.showHijri,
                    cityIndex = settings.cityIndex,
                    prayerMethod = settings.prayerMethod,
                    onBack = { dayDetail = null },
                    onAddEvent = { d ->
                        editorDate = d
                        editorExisting = null
                        editorVisible = true
                    },
                    onEditEvent = { e ->
                        editorDate = null
                        editorExisting = e
                        editorVisible = true
                    }
                )
            } else {
                Crossfade(
                    targetState = selectedTab,
                    animationSpec = tween(durationMillis = 180),
                    label = "tabCrossfade"
                ) { tab ->
                    when (tab) {
                        0 -> CalendarScreen(
                            events = events,
                            holidayRepo = holidayRepo,
                            settings = settings,
                            persianDigits = settings.persianDigits,
                            showHijri = settings.showHijri,
                            onOpenPrayer = { selectedTab = 1 },
                            adsRefresh = adsVersion,
                            onAddEvent = { d ->
                                editorDate = d
                                editorExisting = null
                                editorVisible = true
                            },
                            onEditEvent = { e ->
                                editorDate = null
                                editorExisting = e
                                editorVisible = true
                            },
                            onOpenInternal = { key ->
                                dayDetail = null
                                when (key) {
                                    "calendar" -> selectedTab = 0
                                    "prayer" -> selectedTab = 1
                                    "qibla" -> selectedTab = 2
                                    "events" -> selectedTab = 3
                                    "reminders" -> selectedTab = 4
                                    "announcements" -> {
                                        annSheetVisible = true
                                        AnnouncementBox.markSeen(context)
                                        annUnseen = 0
                                    }
                                    "support" -> supportVisible = true
                                    "account" -> accountVisible = true
                                }
                            }
                        )

                        1 -> PrayerScreen(
                            settings = settings,
                            persianDigits = settings.persianDigits,
                            onSettingsChange = { }
                        )

                        2 -> QiblaScreen(settings = settings)

                        3 -> EventsScreen(
                            events = events,
                            persianDigits = settings.persianDigits,
                            onEdit = { e ->
                                editorExisting = e
                                editorDate = null
                                editorVisible = true
                            },
                            onDelete = { e ->
                                scope.launch(Dispatchers.IO) {
                                    AppContainer.eventDao(context).delete(e)
                                    ir.persiancalendar.app.notifications.AlarmScheduler
                                        .cancelEventReminder(context, e.id)
                                }
                            },
                            onTogglePin = { e ->
                                val nextPinned = !e.isPinned
                                scope.launch(Dispatchers.IO) {
                                    AppContainer.eventDao(context).update(e.copy(isPinned = nextPinned))
                                }
                                Toast.makeText(
                                    context,
                                    if (nextPinned) "شمارش معکوس در تقویم سنجاق شد" else "از شمارش معکوس تقویم برداشته شد",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )

                        4 -> RemindersScreen(persianDigits = settings.persianDigits)

                        5 -> SettingsScreen(
                            settings = settings,
                            onOpenAccount = { accountVisible = true },
                            onDevPanel = { devPanelVisible = true },
                            onOpenSupport = { supportVisible = true },
                            onOpenAssistant = { assistantVisible = true }
                        )
                    }
                }
            }
            }
        }
    }

    // ---------- شیت اطلاعیه‌ها ----------
    if (annSheetVisible) {
        ModalBottomSheet(onDismissRequest = { annSheetVisible = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("اطلاعیه‌ها", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(12.dp))
                if (annList.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Filled.NotificationsNone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "اطلاعیه‌ای فعال نیست",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "خبرها و اطلاعیه‌های تازهٔ بادخزان این‌جا نمایش داده می‌شوند",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                annList.asReversed().forEach { a ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (a.type == "ad") persianGoldColor().copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    a.typeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (a.type == "ad") persianGoldColor()
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(a.title, style = MaterialTheme.typography.titleMedium)
                            if (a.image.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                AdImage(
                                    source = a.image,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .then(
                                            if (a.link.isNotBlank()) Modifier.clickable {
                                                ir.persiancalendar.app.ui.components.LinkOpener
                                                    .openOrToast(context, a.link)
                                            } else Modifier
                                        )
                                )
                            }
                            if (a.body.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    a.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (a.link.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                TextButton(
                                    onClick = {
                                        ir.persiancalendar.app.ui.components.LinkOpener
                                            .openOrToast(context, a.link)
                                    }
                                ) { Text("مشاهده") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (remEditorVisible || remEditing != null) {
        ReminderEditorSheet(
            existing = remEditing,
            onDismiss = {
                remEditorVisible = false
                remEditing = null
            }
        )
    }

    if (editorVisible) {
        EventEditorSheet(
            initialDate = editorDate
                ?: editorExisting?.let {
                    CalendarConverter.gregorianToJalali(it.gy, it.gm, it.gd)
                }
                ?: CalendarConverter.let { cc ->
                    val now = LocalDate.now()
                    cc.gregorianToJalali(now.year, now.monthValue, now.dayOfMonth)
                },
            existing = editorExisting,
            onDismiss = {
                editorVisible = false
                editorExisting = null
                editorDate = null
            }
        )
    }
}

@Composable
private fun SubTabSegmentedHeader(
    selectedTab: Int,
    gold: Color,
    onSelect: (Int) -> Unit
) {
    val pair = if (selectedTab == 1 || selectedTab == 2) {
        (1 to "اوقات شرعی") to (2 to "قبله‌نما")
    } else {
        (3 to "رویدادها") to (4 to "یادآورها")
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(pair.first, pair.second).forEach { (tabIndex, label) ->
                val active = selectedTab == tabIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (active) gold.copy(alpha = 0.18f) else Color.Transparent
                        )
                        .then(
                            if (active) Modifier.border(
                                1.dp,
                                gold.copy(alpha = 0.55f),
                                RoundedCornerShape(12.dp)
                            ) else Modifier
                        )
                        .clickable(role = Role.Tab) { onSelect(tabIndex) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) gold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBarShortcutBox(
    selected: Boolean,
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    val gold = persianGoldColor()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) gold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) gold.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = if (selected) gold else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun GoldDockNavItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    gold: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(3.dp)
                .background(
                    color = if (selected) gold else Color.Transparent,
                    shape = CircleShape
                )
        )
        Spacer(Modifier.height(6.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) gold else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) gold else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** اشتراک‌گذاری برنامه — با لانچر امن */
fun shareApp(context: android.content.Context) {
    val ok = runCatching {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "بادخزان (تقویم فارسی) — تقویم کامل شمسی با اوقات شرعی، قبله‌نما و یادآور\n" +
                    "https://github.com/ahmaddaneshvar1992-oss/PersianCalendar/releases"
            )
        }
        context.startActivity(Intent.createChooser(send, "اشتراک‌گذاری برنامه"))
    }.isSuccess
    if (!ok) {
        Toast.makeText(context, "برنامه‌ای برای اشتراک‌گذاری پیدا نشد", Toast.LENGTH_SHORT).show()
    }
}
