package ir.persiancalendar.app.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.persiancalendar.app.R
import ir.persiancalendar.app.core.azkar.WeekdayAzkar
import ir.persiancalendar.app.core.calendar.CalendarConverter
import ir.persiancalendar.app.core.calendar.JalaliDate
import ir.persiancalendar.app.core.calendar.PersianText
import ir.persiancalendar.app.core.events.HolidayRepository
import ir.persiancalendar.app.core.prayer.Cities
import ir.persiancalendar.app.data.db.EventEntity
import ir.persiancalendar.app.data.model.EventRepetition
import ir.persiancalendar.app.data.model.RepeatType
import ir.persiancalendar.app.data.prefs.AppSettings
import ir.persiancalendar.app.data.prefs.HomeCardId
import ir.persiancalendar.app.data.prefs.HomeLayoutLogic
import ir.persiancalendar.app.di.AppContainer
import ir.persiancalendar.app.ui.components.AdsFeedSection
import ir.persiancalendar.app.ui.components.BirthdayCard
import ir.persiancalendar.app.ui.components.CityPickerDialog
import ir.persiancalendar.app.ui.components.EventCountdownsCard
import ir.persiancalendar.app.ui.components.FastingCard
import ir.persiancalendar.app.ui.components.GoldOrnamentDividerLabel
import ir.persiancalendar.app.ui.components.HomeLayoutSheet
import ir.persiancalendar.app.ui.components.MosqueSilhouetteCanvas
import ir.persiancalendar.app.ui.components.SectionCard
import ir.persiancalendar.app.ui.components.ShamsehStarIcon
import ir.persiancalendar.app.ui.components.drawShamsehLatticeWatermark
import ir.persiancalendar.app.ui.prayer.PrayerTimesCard
import ir.persiancalendar.app.ui.theme.PersianGoldBright
import ir.persiancalendar.app.ui.theme.PersianGoldDeep
import ir.persiancalendar.app.ui.theme.PersianGoldOnPrimary
import ir.persiancalendar.app.ui.theme.eventDotColor
import ir.persiancalendar.app.ui.theme.holidayColor
import ir.persiancalendar.app.ui.theme.persianGoldColor
import ir.persiancalendar.app.ui.theme.successEmeraldColor
import ir.persiancalendar.app.weather.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * صفحه تقویم لوکس سرمه‌ای‌طلایی مطابق تصاویر مرجع:
 * هدر شمسه‌دار گرادیانی، جدول ماهانه با هاله طلایی امروز، نوار سه‌گانه و کارت آب‌وهوا،
 * مناسبت‌ها با برچسب و نوار اوقات شرعی.
 */
@Composable
fun CalendarScreen(
    events: List<EventEntity>,
    holidayRepo: HolidayRepository,
    settings: AppSettings,
    persianDigits: Boolean,
    showHijri: Boolean,
    onOpenPrayer: () -> Unit = {},
    adsRefresh: Int = 0,
    onOpenInternal: (String) -> Unit = {},
    onAddEvent: (JalaliDate) -> Unit = {},
    onEditEvent: (EventEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val todayG = LocalDate.now()
    val todayJ = CalendarConverter.gregorianToJalali(todayG.year, todayG.monthValue, todayG.dayOfMonth)

    var viewJy by remember { mutableStateOf(todayJ.year) }
    var viewJm by remember { mutableStateOf(todayJ.month) }
    var mode by remember { mutableStateOf("ماه") }
    var showMonthPicker by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showHomeLayoutSheet by remember { mutableStateOf(false) }
    var selectedJalali by remember { mutableStateOf(todayJ) }
    var daySheetFor by remember { mutableStateOf<JalaliDate?>(null) }

    // هواشناسی واقعی Open-Meteo با کش فوری
    var weatherData by remember(settings.cityIndex) {
        mutableStateOf(
            WeatherRepository.cached(context)?.takeIf { it.cityIndex == settings.cityIndex }
        )
    }
    var weatherRefreshTick by remember { mutableIntStateOf(0) }
    var weatherLoading by remember { mutableStateOf(false) }
    LaunchedEffect(settings.cityIndex, weatherRefreshTick) {
        weatherLoading = true
        val fetched = WeatherRepository.current(
            context,
            settings.cityIndex,
            force = weatherRefreshTick > 0
        )
        if (fetched != null) weatherData = fetched
        weatherLoading = false
    }

    val pagerState = rememberPagerState(
        initialPage = MonthYearPickerLogic.pageOf(todayJ.year, todayJ.month)
    ) { MonthYearPickerLogic.PAGE_COUNT }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            viewJy = MonthYearPickerLogic.yearOfPage(page)
            viewJm = MonthYearPickerLogic.monthOfPage(page)
        }
    }

    val headerJy = if (mode == "هفته") selectedJalali.year else viewJy
    val headerJm = if (mode == "هفته") selectedJalali.month else viewJm

    fun goToMonth(jy: Int, jm: Int) {
        val target = MonthYearPickerLogic.pageOf(jy, jm)
        if (mode == "هفته") {
            selectedJalali = JalaliDate(jy, jm, 1)
        }
        scope.launch {
            runCatching {
                if (kotlin.math.abs(target - pagerState.currentPage) > 3) {
                    pagerState.scrollToPage(target)
                } else {
                    pagerState.animateScrollToPage(target)
                }
            }
        }
    }

    fun goToPrevMonth() {
        val basePage = if (mode == "هفته") {
            MonthYearPickerLogic.pageOf(headerJy, headerJm)
        } else {
            pagerState.targetPage
        }
        val page = (basePage - 1).coerceAtLeast(0)
        goToMonth(MonthYearPickerLogic.yearOfPage(page), MonthYearPickerLogic.monthOfPage(page))
    }

    fun goToNextMonth() {
        val basePage = if (mode == "هفته") {
            MonthYearPickerLogic.pageOf(headerJy, headerJm)
        } else {
            pagerState.targetPage
        }
        val page = (basePage + 1).coerceAtMost(MonthYearPickerLogic.PAGE_COUNT - 1)
        goToMonth(MonthYearPickerLogic.yearOfPage(page), MonthYearPickerLogic.monthOfPage(page))
    }

    val selG = remember(selectedJalali) {
        CalendarConverter.jalaliToGregorian(selectedJalali.year, selectedJalali.month, selectedJalali.day)
    }
    val selGDate = remember(selG) { LocalDate.of(selG.year, selG.month, selG.day) }
    val selHijri = remember(selectedJalali) {
        CalendarConverter.hijriFromJalali(selectedJalali.year, selectedJalali.month, selectedJalali.day)
    }

    val weekdayName = PersianText.weekDays.getOrElse(PersianText.weekdayIndexSat0(selGDate)) { "" }
    val selDayStr = if (persianDigits) PersianText.toPersianDigits(selectedJalali.day.toString())
    else selectedJalali.day.toString()
    val selYearStr = if (persianDigits) PersianText.toPersianDigits(selectedJalali.year.toString())
    else selectedJalali.year.toString()
    val selMonthName = PersianText.jalaliMonths.getOrElse(selectedJalali.month - 1) { "" }

    val hijriLine = remember(selHijri, persianDigits) {
        val d = if (persianDigits) PersianText.toPersianDigits(selHijri.day.toString()) else selHijri.day.toString()
        val y = if (persianDigits) PersianText.toPersianDigits(selHijri.year.toString()) else selHijri.year.toString()
        val m = PersianText.hijriMonths.getOrElse(selHijri.month - 1) { "" }
        "$d $m $y هجری قمری"
    }
    val gregorianLine = remember(selG, persianDigits) {
        val d = if (persianDigits) PersianText.toPersianDigits(selG.day.toString()) else selG.day.toString()
        val y = if (persianDigits) PersianText.toPersianDigits(selG.year.toString()) else selG.year.toString()
        val m = PersianText.gregorianMonthsFa.getOrElse(selG.month - 1) { "" }
        "$d $m $y"
    }

    val gold = persianGoldColor()
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val surfaceMid = MaterialTheme.colorScheme.surfaceContainer
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val city = Cities.list[settings.cityIndex.coerceIn(0, Cities.list.size - 1)]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        // ---------- ۱. هدر شمسه‌دار ماه و سال مطابق تصاویر مرجع ۱ و ۴ ----------
        Surface(
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, gold.copy(alpha = 0.28f)),
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                primaryContainer.copy(alpha = 0.85f),
                                surfaceLow
                            )
                        )
                    )
                    .drawBehind {
                        drawShamsehLatticeWatermark(
                            color = gold,
                            centerOffset = Offset(size.width * 0.08f, size.height * 0.24f),
                            radius = size.minDimension * 0.48f
                        )
                        drawShamsehLatticeWatermark(
                            color = gold,
                            centerOffset = Offset(size.width * 0.92f, size.height * 0.24f),
                            radius = size.minDimension * 0.48f
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ShamsehStarIcon(color = gold, size = 24.dp, strokeWidth = 1.6.dp)
                Spacer(Modifier.height(4.dp))

                // ردیف عنوان ماه/سال + دکمه‌های گرد راست و چپ
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { goToPrevMonth() },
                        enabled = MonthYearPickerLogic.canGoToPrevMonth(headerJy, headerJm),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(surfaceMid.copy(alpha = 0.72f))
                            .border(1.dp, gold.copy(alpha = 0.28f), CircleShape)
                            .testTag("prev_month_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.picker_prev_month),
                            tint = gold
                        )
                    }

                    val openPickerLabel = stringResource(R.string.header_open_picker_hint)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                onClickLabel = openPickerLabel,
                                role = Role.Button
                            ) { showMonthPicker = true }
                            .padding(vertical = 2.dp, horizontal = 6.dp)
                            .testTag("month_year_header"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = PersianText.monthYear(headerJy, headerJm, persianDigits),
                                style = MaterialTheme.typography.headlineLarge,
                                fontSize = 29.sp,
                                fontWeight = FontWeight.Bold,
                                color = gold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = gold.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { goToNextMonth() },
                        enabled = MonthYearPickerLogic.canGoToNextMonth(headerJy, headerJm),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(surfaceMid.copy(alpha = 0.72f))
                            .border(1.dp, gold.copy(alpha = 0.28f), CircleShape)
                            .testTag("next_month_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.picker_next_month),
                            tint = gold
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // جداکننده طلایی ستاره‌دار با تاریخ کامل روز انتخاب‌شده (مطابق تصویر مرجع ۱)
                GoldOrnamentDividerLabel(
                    text = "$weekdayName $selDayStr $selMonthName $selYearStr",
                    goldColor = gold,
                    textColor = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(8.dp))

                // کپسول شفاف شمسی + قمری / میلادی (مطابق تصویر مرجع ۱)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(0.92f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "$selDayStr $selMonthName  •  $selYearStr هجری شمسی",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (showHijri) "$hijriLine  •  $gregorianLine" else gregorianLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // ---------- ۲. نوار حالت نمایش + دکمهٔ «امروز» ----------
        val showTodayAction = if (mode == "ماه") {
            MonthGridLogic.isAwayFromCurrentMonth(viewJy, viewJm, todayJ.year, todayJ.month) ||
                selectedJalali != todayJ
        } else {
            selectedJalali != todayJ
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ModeSegmentButton(
                        label = "ماهانه",
                        selected = mode == "ماه",
                        modifier = Modifier.testTag("mode_month_chip"),
                        onClick = {
                            mode = "ماه"
                            val target = MonthYearPickerLogic.pageOf(selectedJalali.year, selectedJalali.month)
                            scope.launch {
                                runCatching { pagerState.scrollToPage(target) }
                            }
                        }
                    )
                    ModeSegmentButton(
                        label = "هفتگی",
                        selected = mode == "هفته",
                        modifier = Modifier.testTag("mode_week_chip"),
                        onClick = { mode = "هفته" }
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            val todayFabCd = stringResource(R.string.today_fab_cd)
            AnimatedVisibility(
                visible = showTodayAction,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut() + scaleOut(targetScale = 0.92f)
            ) {
                FilledTonalButton(
                    onClick = {
                        selectedJalali = todayJ
                        goToMonth(todayJ.year, todayJ.month)
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("today_jump_button")
                        .semantics { contentDescription = todayFabCd }
                ) {
                    Icon(
                        Icons.Filled.Today,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        stringResource(R.string.today_fab),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, gold.copy(alpha = 0.35f)),
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showHomeLayoutSheet = true }
                    .testTag("customize_home_layout_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.Tune,
                        contentDescription = "شخصی‌سازی کارت‌های صفحه اصلی",
                        tint = gold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // ---------- ۳. جدول تقویم ماهانه / هفتگی با هاله طلایی ----------
        if (mode == "ماه") {
            MonthPagerGrid(
                pagerState = pagerState,
                todayJ = todayJ,
                events = events,
                holidayRepo = holidayRepo,
                settings = settings,
                persianDigits = persianDigits,
                selected = selectedJalali,
                onDayClick = {
                    selectedJalali = it
                },
                onDayLongClick = {
                    selectedJalali = it
                    onAddEvent(it)
                }
            )
        } else {
            WeekAgendaView(
                todayJ = todayJ,
                events = events,
                holidayRepo = holidayRepo,
                settings = settings,
                persianDigits = persianDigits,
                selected = selectedJalali,
                onDaySelect = { selectedJalali = it },
                onDayTap = {
                    selectedJalali = it
                },
                onDayLongClick = {
                    selectedJalali = it
                    onAddEvent(it)
                },
                onEditEvent = onEditEvent
            )
        }

        Spacer(Modifier.height(10.dp))

        // ---------- ۴ تا ۸: کارت‌های صفحه اصلی با ترتیب و نمایش قابل شخصی‌سازی ----------
        val orderedCardIds = remember(settings.homeCardOrder) {
            HomeLayoutLogic.parseOrder(settings.homeCardOrder)
        }
        val hiddenCardIds = remember(settings.homeCardsHidden) {
            HomeLayoutLogic.parseHidden(settings.homeCardsHidden)
        }
        val visibleCards = remember(orderedCardIds, hiddenCardIds, settings) {
            orderedCardIds.filter { HomeLayoutLogic.isCardVisible(it, hiddenCardIds, settings) }
        }
        val isAdFree by remember(context) {
            AppContainer.accountRepo(context).isPremium
        }.collectAsState(initial = false)
        val monthCardRenderedInLoop = HomeCardId.MONTH_OCCASIONS in visibleCards

        visibleCards.forEach { cardId ->
            if (cardId == HomeCardId.MONTH_OCCASIONS) {
                Spacer(Modifier.height(10.dp))
                AdsFeedSection(
                    refreshKey = adsRefresh,
                    isAdFree = isAdFree,
                    onOpenInternal = onOpenInternal
                )
            }

            when (cardId) {
                HomeCardId.WEATHER_TRIO -> {
                    Spacer(Modifier.height(10.dp))
                    val dayOcc = remember(selectedJalali, selGDate, holidayRepo) {
                        holidayRepo.occasionsFor(selectedJalali, selGDate)
                    }
                    val isSelHoliday = remember(selectedJalali, selGDate, holidayRepo) {
                        holidayRepo.isHoliday(selectedJalali, selGDate)
                    }
                    TrioDayGlanceCard(
                        cityName = city.name,
                        provinceName = city.province,
                        gregorianLine = gregorianLine,
                        hijriTitle = if (showHijri) {
                            val d = if (persianDigits) PersianText.toPersianDigits(selHijri.day.toString()) else selHijri.day.toString()
                            val m = PersianText.hijriMonths.getOrElse(selHijri.month - 1) { "" }
                            "$d $m"
                        } else "ذکر امروز",
                        hijriSub = dayOcc.firstOrNull { !it.isHoliday }?.title
                            ?: stringResource(WeekdayAzkar.resOfDay(selGDate)),
                        isHoliday = isSelHoliday,
                        holidaySub = dayOcc.firstOrNull { it.isHoliday }?.title
                            ?: dayOcc.firstOrNull()?.title
                            ?: if (PersianText.weekdayIndexSat0(selGDate) == 6) "جمعه (تعطیل هفتگی)" else "روز عادی",
                        onCityClick = { showCityPicker = true }
                    )
                    Spacer(Modifier.height(10.dp))
                    LiveWeatherCard(
                        cityName = city.name,
                        weather = weatherData,
                        loading = weatherLoading,
                        persianDigits = persianDigits,
                        onRefresh = { weatherRefreshTick++ }
                    )
                }

                HomeCardId.FASTING -> {
                    Spacer(Modifier.height(10.dp))
                    FastingCard(
                        settings = settings,
                        persianDigits = persianDigits
                    )
                }

                HomeCardId.PINNED_EVENTS -> {
                    val hasPinned = remember(events) { events.any { it.isPinned } }
                    if (hasPinned) {
                        Spacer(Modifier.height(10.dp))
                        EventCountdownsCard(
                            events = events,
                            persianDigits = persianDigits,
                            onEditEvent = onEditEvent,
                            onUnpinEvent = { e ->
                                scope.launch(Dispatchers.IO) {
                                    AppContainer.eventDao(context).update(e.copy(isPinned = false))
                                }
                            }
                        )
                    }
                }

                HomeCardId.OCCASIONS -> {
                    Spacer(Modifier.height(12.dp))
                    SelectedDayOccasions(
                        selected = selectedJalali,
                        events = events,
                        holidayRepo = holidayRepo,
                        persianDigits = persianDigits,
                        onOpenDetails = { daySheetFor = selectedJalali }
                    )
                }

                HomeCardId.PRAYER -> {
                    Spacer(Modifier.height(12.dp))
                    PrayerTimesCard(
                        settings = settings,
                        persianDigits = persianDigits,
                        selectedDate = selGDate,
                        onOpenPrayer = onOpenPrayer
                    )
                }

                HomeCardId.AZKAR -> {
                    Spacer(Modifier.height(10.dp))
                    TodayAzkarCard(todayG = todayG)
                }

                HomeCardId.BIRTHDAY -> {
                    Spacer(Modifier.height(10.dp))
                    BirthdayCard(settings = settings)
                }

                HomeCardId.MONTH_OCCASIONS -> {
                    Spacer(Modifier.height(10.dp))
                    MonthOccasions(
                        jy = headerJy,
                        jm = headerJm,
                        holidayRepo = holidayRepo,
                        persianDigits = persianDigits
                    )
                }
            }
        }

        if (!monthCardRenderedInLoop) {
            Spacer(Modifier.height(10.dp))
            AdsFeedSection(
                refreshKey = adsRefresh,
                isAdFree = isAdFree,
                onOpenInternal = onOpenInternal
            )
        }

        Spacer(Modifier.height(18.dp))
    }

    if (showMonthPicker) {
        MonthYearPickerSheet(
            viewJy = headerJy,
            viewJm = headerJm,
            todayJy = todayJ.year,
            todayJm = todayJ.month,
            persianDigits = persianDigits,
            onDismiss = { showMonthPicker = false },
            onPick = { jy, jm ->
                showMonthPicker = false
                goToMonth(jy, jm)
            }
        )
    }

    if (showCityPicker) {
        CityPickerDialog(
            cities = Cities.list,
            selectedIndex = settings.cityIndex,
            onDismiss = { showCityPicker = false },
            onSelected = { idx ->
                showCityPicker = false
                scope.launch { AppContainer.settingsRepo(context).setCityIndex(idx) }
            }
        )
    }

    if (showHomeLayoutSheet) {
        HomeLayoutSheet(
            settings = settings,
            onDismiss = { showHomeLayoutSheet = false }
        )
    }

    daySheetFor?.let { sheetDate ->
        DayDetailSheet(
            jalali = sheetDate,
            events = events,
            holidayRepo = holidayRepo,
            persianDigits = persianDigits,
            showHijri = settings.showHijri,
            showAzkar = settings.showWeekdayAzkar,
            cityIndex = settings.cityIndex,
            prayerMethod = settings.prayerMethod,
            onDismiss = { daySheetFor = null },
            onAddEvent = { d ->
                daySheetFor = null
                onAddEvent(d)
            },
            onEditEvent = { e ->
                daySheetFor = null
                onEditEvent(e)
            }
        )
    }
}

@Composable
private fun TrioDayGlanceCard(
    cityName: String,
    provinceName: String,
    gregorianLine: String,
    hijriTitle: String,
    hijriSub: String,
    isHoliday: Boolean,
    holidaySub: String,
    onCityClick: () -> Unit
) {
    val gold = persianGoldColor()
    val emerald = successEmeraldColor()
    val holiday = holidayColor()
    SectionCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = 10.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ستون اول: شهر و میلادی
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCityClick)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = gold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        cityName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    gregorianLine,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            )

            // ستون دوم: قمری / مناسبت
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = gold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        hijriTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    hijriSub,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            )

            // ستون سوم: وضعیت تعطیل / کاری
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Eco,
                        contentDescription = null,
                        tint = if (isHoliday) holiday else emerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        if (isHoliday) "تعطیل رسمی" else "روز کاری",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isHoliday) holiday else emerald,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    holidaySub,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LiveWeatherCard(
    cityName: String,
    weather: WeatherRepository.WeatherData?,
    loading: Boolean,
    persianDigits: Boolean,
    onRefresh: () -> Unit
) {
    val gold = persianGoldColor()
    SectionCard(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onRefresh)
    ) {
        if (weather == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Air,
                    contentDescription = null,
                    tint = gold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (loading) "در حال دریافت آب‌وهوای $cityName…" else "آب‌وهوای زنده $cityName — لمس برای دریافت",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = "بروزرسانی هوا",
                    tint = gold,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            val tempStr = if (persianDigits) PersianText.toPersianDigits(weather.temperature.toString())
            else weather.temperature.toString()
            val windStr = if (persianDigits) PersianText.toPersianDigits(weather.windKmh.toString())
            else weather.windKmh.toString()
            val updatedStr = WeatherRepository.updatedTimeText(weather)
            val condLabel = WeatherRepository.labelOf(weather.code, weather.isDay)
            val emoji = WeatherRepository.emojiOf(weather.code, weather.isDay)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1.25f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = emoji, fontSize = 24.sp)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "$tempStr°",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = condLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$cityName · $updatedStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Air,
                        contentDescription = null,
                        tint = gold,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "$windStr کیلومتر/ساعت",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "وزش باد",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeSegmentButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else Color.Transparent,
        label = "modeBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "modeFg"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .heightIn(min = 36.dp)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg
        )
    }
}

/**
 * کارت «ذکر امروز»
 */
@Composable
private fun TodayAzkarCard(todayG: LocalDate) {
    val azkarText = stringResource(WeekdayAzkar.resOfDay(todayG))
    val azkarCd = stringResource(R.string.azkar_today_cd, azkarText)
    val gold = persianGoldColor()
    SectionCard(
        modifier = Modifier.semantics { contentDescription = azkarCd }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(gold.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = gold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.azkar_today_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = gold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = azkarText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/** مشترک: آیا رویداد در این روز رخ می‌دهد؟ */
internal fun eventOccursOn(event: EventEntity, g: LocalDate): Boolean {
    val anchorJ = CalendarConverter.gregorianToJalali(event.gy, event.gm, event.gd)
    return EventRepetition.occursOn(
        LocalDate.of(event.gy, event.gm, event.gd),
        anchorJ,
        RepeatType.fromOrdinal(event.repeatType),
        g
    )
}

// ---------------- نمایش ماهانه بهبودیافته ----------------

internal data class MonthCellData(
    val jalali: JalaliDate,
    val gDate: LocalDate,
    val isToday: Boolean,
    val isSelected: Boolean,
    val isHoliday: Boolean,
    val isFriday: Boolean,
    val isQamarDarAqrab: Boolean = false,
    val isAyyamAlBidh: Boolean = false,
    val eventColorIndices: List<Int>,
    val dotPlan: MonthGridLogic.EventDotPlan,
    val eventCount: Int,
    val densityLevel: Int,
    val gregorianDayText: String?,
    val gregorianA11y: String?,
    val hijriDayText: String?,
    val hijriA11y: String?
)

internal fun buildMonthCells(
    jy: Int,
    jm: Int,
    monthLen: Int,
    firstDate: LocalDate,
    todayJ: JalaliDate,
    selected: JalaliDate,
    events: List<EventEntity>,
    holidayRepo: HolidayRepository,
    showGregorian: Boolean,
    showHijri: Boolean
): List<MonthCellData> {
    val out = ArrayList<MonthCellData>(monthLen)
    for (dayOffset in 0 until monthLen) {
        val dayNum = dayOffset + 1
        val j = JalaliDate(jy, jm, dayNum)
        val g = firstDate.plusDays(dayOffset.toLong())
        val dayEvents = events.filter { eventOccursOn(it, g) }
        val distinctColors = dayEvents.map { it.colorIndex }.distinct()
        val gregorianDayText: String?
        val gregorianA11y: String?
        if (showGregorian) {
            gregorianDayText = g.dayOfMonth.toString()
            gregorianA11y = "${g.dayOfMonth} ${PersianText.gregorianMonthsFa.getOrElse(g.monthValue - 1) { "" }}"
        } else {
            gregorianDayText = null
            gregorianA11y = null
        }
        val hijriDayText: String?
        val hijriA11y: String?
        if (showHijri) {
            val h = CalendarConverter.hijriFromJalali(jy, jm, dayNum)
            hijriDayText = h.day.toString()
            hijriA11y = "${h.day} ${PersianText.hijriMonths.getOrElse(h.month - 1) { "" }}"
        } else {
            hijriDayText = null
            hijriA11y = null
        }
        out.add(
            MonthCellData(
                jalali = j,
                gDate = g,
                isToday = j == todayJ,
                isSelected = j == selected,
                isHoliday = holidayRepo.isHoliday(j, g),
                isFriday = PersianText.weekdayIndexSat0(g) == 6,
                isQamarDarAqrab = holidayRepo.isQamarDarAqrab(j),
                isAyyamAlBidh = holidayRepo.isAyyamAlBidh(g),
                eventColorIndices = distinctColors.take(MonthGridLogic.MAX_EVENT_DOTS),
                dotPlan = MonthGridLogic.eventDotPlan(distinctColors.size),
                eventCount = dayEvents.size,
                densityLevel = MonthGridLogic.densityLevel(dayEvents.size),
                gregorianDayText = gregorianDayText,
                gregorianA11y = gregorianA11y,
                hijriDayText = hijriDayText,
                hijriA11y = hijriA11y
            )
        )
    }
    return out
}

@Composable
private fun MonthPagerGrid(
    pagerState: PagerState,
    todayJ: JalaliDate,
    events: List<EventEntity>,
    holidayRepo: HolidayRepository,
    settings: AppSettings,
    persianDigits: Boolean,
    selected: JalaliDate,
    onDayClick: (JalaliDate) -> Unit,
    onDayLongClick: (JalaliDate) -> Unit
) {
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxWidth(),
        beyondViewportPageCount = 1
    ) { page ->
        val jy = MonthYearPickerLogic.yearOfPage(page)
        val jm = MonthYearPickerLogic.monthOfPage(page)
        MonthPage(
            jy = jy,
            jm = jm,
            todayJ = todayJ,
            events = events,
            holidayRepo = holidayRepo,
            settings = settings,
            persianDigits = persianDigits,
            selected = selected,
            onDayClick = onDayClick,
            onDayLongClick = onDayLongClick
        )
    }
}

@Composable
private fun MonthPage(
    jy: Int,
    jm: Int,
    todayJ: JalaliDate,
    events: List<EventEntity>,
    holidayRepo: HolidayRepository,
    settings: AppSettings,
    persianDigits: Boolean,
    selected: JalaliDate,
    onDayClick: (JalaliDate) -> Unit,
    onDayLongClick: (JalaliDate) -> Unit
) {
    val showGregorian = settings.showGregorianInCells
    val showHijri = settings.showHijriInCells
    val showWeekNumber = settings.showWeekNumber

    val monthLen = remember(jy, jm) { CalendarConverter.jalaliMonthLength(jy, jm) }
    val firstG = remember(jy, jm) { CalendarConverter.jalaliToGregorian(jy, jm, 1) }
    val firstDate = remember(firstG) { LocalDate.of(firstG.year, firstG.month, firstG.day) }
    val firstIndex = remember(firstDate) { PersianText.weekdayIndexSat0(firstDate) }

    val cells = remember(
        jy, jm, events, holidayRepo, selected, todayJ, showGregorian, showHijri
    ) {
        buildMonthCells(
            jy, jm, monthLen, firstDate, todayJ, selected, events, holidayRepo,
            showGregorian, showHijri
        )
    }

    val gold = persianGoldColor()

    SectionCard {
        Column(modifier = Modifier.padding(10.dp)) {
            // نوار روزهای هفته با رنگ طلایی (مطابق تصویر مرجع ۱)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showWeekNumber) {
                    Spacer(Modifier.width(24.dp))
                }
                PersianText.weekDays.forEachIndexed { i, wd ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = wd,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            color = if (i == 6) holidayColor() else gold
                        )
                    }
                }
            }

            HorizontalDivider(color = gold.copy(alpha = 0.22f))
            Spacer(Modifier.height(4.dp))

            // شش ردیف ثابت تقویم با خطوط جداکننده ظریف (مطابق تصاویر مرجع ۱ و ۴)
            repeat(MonthGridLogic.FIXED_ROW_COUNT) { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    if (showWeekNumber) {
                        val weekNo = MonthGridLogic.weekNumber(jy, jm, firstIndex, row)
                        Text(
                            text = if (persianDigits) PersianText.toPersianDigits(weekNo.toString())
                            else weekNo.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier
                                .width(24.dp)
                                .align(Alignment.CenterVertically)
                        )
                    }
                    repeat(7) { col ->
                        val idx = row * 7 + col
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            val offset = MonthGridLogic.dayOffsetForCellIndex(idx, firstIndex, monthLen)
                            val cell = offset?.let { cells.getOrNull(it) }
                            if (cell != null) {
                                DayCell(
                                    data = cell,
                                    persianDigits = persianDigits,
                                    densityEnabled = settings.densityMode,
                                    showLunarBadges = settings.showLunarCellBadges,
                                    onClick = { onDayClick(cell.jalali) },
                                    onLongClick = { onDayLongClick(cell.jalali) }
                                )
                            } else {
                                Spacer(
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = MonthGridLogic.MIN_CELL_HEIGHT_DP.dp)
                                )
                            }
                        }
                    }
                }
                if (row < MonthGridLogic.FIXED_ROW_COUNT - 1) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            Spacer(Modifier.height(6.dp))

            // راهنمای پایین تقویم: امروز، تعطیلات و نشانگرهای قمری
            MonthLegendRow(
                gold = gold,
                holiday = holidayColor(),
                showLunarBadges = settings.showLunarCellBadges
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthLegendRow(
    gold: Color,
    holiday: Color,
    showLunarBadges: Boolean
) {
    val ayyamColor = MaterialTheme.colorScheme.tertiary
    val qamarColor = Color(0xFFFF9F43)
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        LegendChip(color = gold, label = "امروز")
        LegendChip(color = holiday, label = "تعطیلات")
        if (showLunarBadges) {
            LegendChip(color = ayyamColor, label = "ایام‌البیض")
            LegendChip(color = qamarColor, label = "قمر در عقرب")
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DayCell(
    data: MonthCellData,
    persianDigits: Boolean,
    densityEnabled: Boolean,
    showLunarBadges: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val holiday = holidayColor()
    val gold = persianGoldColor()
    val ayyamColor = MaterialTheme.colorScheme.tertiary
    val qamarColor = Color(0xFFFF9F43)
    val numText = if (persianDigits) PersianText.toPersianDigits(data.jalali.day.toString())
    else data.jalali.day.toString()

    val cd = MonthGridLogic.dayContentDescription(
        monthName = PersianText.jalaliMonths.getOrElse(data.jalali.month - 1) { "" },
        day = data.jalali.day,
        weekdayName = PersianText.weekDays.getOrElse(PersianText.weekdayIndexSat0(data.gDate)) { "" },
        isHoliday = data.isHoliday,
        isFriday = data.isFriday,
        isToday = data.isToday,
        isSelected = data.isSelected,
        eventCount = data.eventCount,
        gregorianLabel = data.gregorianA11y,
        hijriLabel = data.hijriA11y,
        isQamarDarAqrab = showLunarBadges && data.isQamarDarAqrab,
        isAyyamAlBidh = showLunarBadges && data.isAyyamAlBidh
    )

    val densityAlpha = if (densityEnabled && !data.isSelected && !data.isToday)
        MonthGridLogic.densityAlpha(data.densityLevel) else 0f

    val numColor = when {
        data.isSelected -> gold
        data.isToday -> gold
        data.isHoliday || data.isFriday -> holiday
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MonthGridLogic.MIN_CELL_HEIGHT_DP.dp)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .semantics { contentDescription = cd }
            .padding(vertical = 3.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .defaultMinSize(minWidth = 39.dp, minHeight = 39.dp)
                .then(
                    when {
                        data.isSelected -> Modifier
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        gold.copy(alpha = 0.42f),
                                        gold.copy(alpha = 0.14f)
                                    )
                                ),
                                CircleShape
                            )
                            .border(1.8.dp, gold, CircleShape)
                        data.isToday -> Modifier
                            .background(gold.copy(alpha = 0.12f), CircleShape)
                            .border(1.4.dp, gold.copy(alpha = 0.78f), CircleShape)
                        densityAlpha > 0f -> Modifier
                            .background(gold.copy(alpha = densityAlpha), CircleShape)
                        else -> Modifier
                    }
                )
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            if (showLunarBadges && data.isAyyamAlBidh) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 1.dp, end = 1.dp)
                        .size(5.dp)
                        .background(ayyamColor, CircleShape)
                )
            }
            if (showLunarBadges && data.isQamarDarAqrab) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 1.dp, start = 1.dp)
                        .size(5.dp)
                        .background(qamarColor, CircleShape)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = numText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (data.isSelected || data.isToday) FontWeight.Bold else FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    color = numColor
                )
                Row(
                    modifier = Modifier.height(7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val plan = data.dotPlan
                    data.eventColorIndices.forEachIndexed { i, colorIndex ->
                        val dim = plan.lastDotDimmed && i == plan.dotCount - 1
                        val dotTint = if (data.isSelected) gold else eventDotColor(colorIndex)
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 1.dp)
                                .size(4.5.dp)
                                .background(
                                    dotTint.copy(alpha = if (dim) 0.45f else 1f),
                                    CircleShape
                                )
                        )
                    }
                    if (data.isHoliday && data.eventColorIndices.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .background(holiday, CircleShape)
                        )
                    }
                }
            }
        }
        if (data.gregorianDayText != null || data.hijriDayText != null) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(13.dp)
            ) {
                data.gregorianDayText?.let { gTxt ->
                    Text(
                        text = if (persianDigits) PersianText.toPersianDigits(gTxt) else gTxt,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 8.5.sp,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
                data.hijriDayText?.let { hTxt ->
                    Text(
                        text = if (persianDigits) PersianText.toPersianDigits(hTxt)
                        else PersianText.toArabicDigits(hTxt),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 8.5.sp,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
            }
        }
    }
}

// ---------------- نمای هفتگی ----------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeekAgendaView(
    todayJ: JalaliDate,
    events: List<EventEntity>,
    holidayRepo: HolidayRepository,
    settings: AppSettings,
    persianDigits: Boolean,
    selected: JalaliDate,
    onDaySelect: (JalaliDate) -> Unit,
    onDayTap: (JalaliDate) -> Unit,
    onDayLongClick: (JalaliDate) -> Unit,
    onEditEvent: (EventEntity) -> Unit
) {
    val startSaturday = settings.weekStartSaturday
    var agendaWholeWeek by remember { mutableStateOf(false) }
    val weekPagerState = remember(startSaturday) {
        PagerState(
            currentPage = WeekAgendaLogic.pageOf(
                selected.year, selected.month, selected.day, startSaturday
            ).coerceIn(0, WeekAgendaLogic.pageCount(startSaturday) - 1)
        ) { WeekAgendaLogic.pageCount(startSaturday) }
    }

    LaunchedEffect(weekPagerState) {
        snapshotFlow { weekPagerState.settledPage }.collect { page ->
            val days = WeekAgendaLogic.daysOfPage(page, startSaturday)
            val selG = CalendarConverter.jalaliToGregorian(
                selected.year, selected.month, selected.day
            )
            val selDate = LocalDate.of(selG.year, selG.month, selG.day)
            val selJdn = WeekAgendaLogic.jdnOf(selected.year, selected.month, selected.day)
            if (!WeekAgendaLogic.isJdnInPage(selJdn, page, startSaturday)) {
                val sameWeekday = days
                    .getOrElse(PersianText.weekdayIndexSat0(selDate)) { days.first() }
                val j = CalendarConverter.gregorianToJalali(
                    sameWeekday.year, sameWeekday.monthValue, sameWeekday.dayOfMonth
                )
                onDaySelect(j)
            }
        }
    }

    LaunchedEffect(selected) {
        val target = WeekAgendaLogic.pageOf(
            selected.year, selected.month, selected.day, startSaturday
        )
        if (!weekPagerState.isScrollInProgress &&
            weekPagerState.settledPage != target &&
            target in 0 until WeekAgendaLogic.pageCount(startSaturday)
        ) {
            runCatching { weekPagerState.animateScrollToPage(target) }
        }
    }

    Column {
        SectionCard {
            Box(modifier = Modifier.padding(10.dp)) {
                HorizontalPager(
                    state = weekPagerState,
                    modifier = Modifier.fillMaxWidth(),
                    beyondViewportPageCount = 1
                ) { page ->
                    val days = WeekAgendaLogic.daysOfPage(page, startSaturday)
                    WeekStripRow(
                        days = days,
                        todayJ = todayJ,
                        holidayRepo = holidayRepo,
                        events = events,
                        persianDigits = persianDigits,
                        selected = selected,
                        densityEnabled = settings.densityMode,
                        showLunarBadges = settings.showLunarCellBadges,
                        onDayTap = onDayTap,
                        onDayLongClick = onDayLongClick
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeSegmentButton(
                label = stringResource(R.string.week_agenda_scope_day),
                selected = !agendaWholeWeek,
                onClick = { agendaWholeWeek = false }
            )
            ModeSegmentButton(
                label = stringResource(R.string.week_agenda_scope_week),
                selected = agendaWholeWeek,
                onClick = { agendaWholeWeek = true }
            )
        }

        Spacer(Modifier.height(8.dp))

        if (agendaWholeWeek) {
            WeekAgendaList(
                days = WeekAgendaLogic.daysOfPage(weekPagerState.currentPage, startSaturday),
                events = events,
                holidayRepo = holidayRepo,
                persianDigits = persianDigits,
                onEditEvent = onEditEvent
            )
        } else {
            val selG = CalendarConverter.jalaliToGregorian(
                selected.year, selected.month, selected.day
            )
            WeekAgendaList(
                days = listOf(LocalDate.of(selG.year, selG.month, selG.day)),
                events = events,
                holidayRepo = holidayRepo,
                persianDigits = persianDigits,
                onEditEvent = onEditEvent
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeekStripRow(
    days: List<LocalDate>,
    todayJ: JalaliDate,
    holidayRepo: HolidayRepository,
    events: List<EventEntity>,
    persianDigits: Boolean,
    selected: JalaliDate,
    densityEnabled: Boolean,
    showLunarBadges: Boolean,
    onDayTap: (JalaliDate) -> Unit,
    onDayLongClick: (JalaliDate) -> Unit
) {
    val gold = persianGoldColor()
    val ayyamColor = MaterialTheme.colorScheme.tertiary
    val qamarColor = Color(0xFFFF9F43)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        days.forEach { g ->
            val j = CalendarConverter.gregorianToJalali(g.year, g.monthValue, g.dayOfMonth)
            val isSel = j == selected
            val isToday = j == todayJ
            val isFriday = PersianText.weekdayIndexSat0(g) == 6
            val isQamar = showLunarBadges && holidayRepo.isQamarDarAqrab(j)
            val isAyyam = showLunarBadges && holidayRepo.isAyyamAlBidh(g)
            val dayEvents = events.filter { eventOccursOn(it, g) }
            val densityAlpha = if (densityEnabled && !isSel)
                MonthGridLogic.densityAlpha(MonthGridLogic.densityLevel(dayEvents.size)) else 0f
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = MonthGridLogic.MIN_CELL_HEIGHT_DP.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        when {
                            isSel -> gold.copy(alpha = 0.22f)
                            isToday -> gold.copy(alpha = 0.08f)
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        }
                    )
                    .background(
                        if (densityAlpha > 0f && !isSel)
                            gold.copy(alpha = densityAlpha)
                        else Color.Transparent
                    )
                    .border(
                        width = if (isSel || isToday) 1.5.dp else 0.dp,
                        color = if (isSel || isToday) gold else Color.Transparent,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .combinedClickable(
                        onClick = { onDayTap(j) },
                        onLongClick = { onDayLongClick(j) }
                    )
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = PersianText.weekDays[PersianText.weekdayIndexSat0(g)],
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    color = when {
                        isSel -> gold
                        isFriday -> holidayColor()
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (persianDigits) PersianText.toPersianDigits(j.day.toString())
                    else j.day.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.SemiBold,
                    color = when {
                        isSel || isToday -> gold
                        holidayRepo.isHoliday(j, g) -> holidayColor()
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.height(7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val plan = MonthGridLogic.eventDotPlan(
                        dayEvents.map { it.colorIndex }.distinct().size
                    )
                    dayEvents.map { it.colorIndex }.distinct()
                        .take(MonthGridLogic.MAX_EVENT_DOTS)
                        .forEachIndexed { i, colorIndex ->
                            val dim = plan.lastDotDimmed && i == plan.dotCount - 1
                            val dotColor = if (isSel) gold else eventDotColor(colorIndex)
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 1.dp)
                                    .size(4.5.dp)
                                    .background(
                                        dotColor.copy(alpha = if (dim) 0.45f else 1f),
                                        CircleShape
                                    )
                            )
                        }
                    if (isAyyam) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 1.dp)
                                .size(4.dp)
                                .background(ayyamColor, CircleShape)
                        )
                    }
                    if (isQamar) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 1.dp)
                                .size(4.dp)
                                .background(qamarColor, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekAgendaList(
    days: List<LocalDate>,
    events: List<EventEntity>,
    holidayRepo: HolidayRepository,
    persianDigits: Boolean,
    onEditEvent: (EventEntity) -> Unit
) {
    val anyEvent = days.any { g ->
        val j = CalendarConverter.gregorianToJalali(g.year, g.monthValue, g.dayOfMonth)
        holidayRepo.occasionsFor(j, g).isNotEmpty() ||
            events.any { eventOccursOn(it, g) }
    }
    if (!anyEvent) {
        SectionCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.EventAvailable,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(
                        if (days.size > 1) R.string.week_agenda_empty_week
                        else R.string.week_agenda_empty_day
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }
    SectionCard {
        Column(modifier = Modifier.padding(14.dp)) {
            days.forEach { g ->
                val j = CalendarConverter.gregorianToJalali(g.year, g.monthValue, g.dayOfMonth)
                val occ = holidayRepo.occasionsFor(j, g)
                val dayEvents = WeekAgendaLogic.sortForAgenda(events.filter { eventOccursOn(it, g) })
                if (occ.isEmpty() && dayEvents.isEmpty()) return@forEach
                Text(
                    text = PersianText.weekDays.getOrElse(PersianText.weekdayIndexSat0(g)) { "" } + " " +
                        (if (persianDigits) PersianText.toPersianDigits(j.day.toString())
                        else j.day.toString()) + " " +
                        PersianText.jalaliMonths.getOrElse(j.month - 1) { "" },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = persianGoldColor(),
                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                )
                occ.forEach { o ->
                    Text(
                        text = if (o.isHoliday) "• ${o.title} (تعطیل)" else "• ${o.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (o.isHoliday) holidayColor() else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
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
                                    .height(30.dp)
                                    .background(
                                        eventDotColor(e.colorIndex),
                                        RoundedCornerShape(3.dp)
                                    )
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(e.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    text = if (e.hour >= 0)
                                        PersianText.timeHM(e.hour, e.minute, persianDigits)
                                    else stringResource(R.string.day_sheet_all_day),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onEditEvent(e) }) {
                                Text(stringResource(R.string.day_sheet_edit))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * کارت‌های رویدادها و مناسبت‌های روز انتخاب‌شده مطابق تصاویر مرجع ۲ و ۴
 * با مدال شمسه طلایی، زیرنویس تاریخ و برچسب نوع مناسبت
 */
@Composable
private fun SelectedDayOccasions(
    selected: JalaliDate,
    events: List<EventEntity>,
    holidayRepo: HolidayRepository,
    persianDigits: Boolean,
    onOpenDetails: () -> Unit
) {
    val g = remember(selected) {
        CalendarConverter.jalaliToGregorian(selected.year, selected.month, selected.day)
    }
    val gDate = remember(g) { LocalDate.of(g.year, g.month, g.day) }
    val occ = remember(selected, gDate, holidayRepo) { holidayRepo.occasionsFor(selected, gDate) }
    val dayEvents = remember(selected, gDate, events) { events.filter { eventOccursOn(it, gDate) } }

    val dayText = if (persianDigits) PersianText.toPersianDigits(selected.day.toString())
    else selected.day.toString()
    val yearText = if (persianDigits) PersianText.toPersianDigits(selected.year.toString())
    else selected.year.toString()
    val monthName = PersianText.jalaliMonths.getOrElse(selected.month - 1) { "" }
    val shortDateLabel = "$dayText $monthName $yearText"
    val gold = persianGoldColor()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.CalendarMonth,
            contentDescription = null,
            tint = gold,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "رویدادها و مناسبت‌ها",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = gold,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onOpenDetails) {
            Text(
                "جزئیات روز",
                style = MaterialTheme.typography.labelMedium,
                color = gold
            )
        }
    }

    Spacer(Modifier.height(4.dp))

    if (occ.isEmpty() && dayEvents.isEmpty()) {
        SectionCard(
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onOpenDetails)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = gold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, gold.copy(alpha = 0.35f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ShamsehStarIcon(color = gold, size = 22.dp)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shortDateLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "مناسبت یا رویدادی برای این روز ثبت نشده است",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            occ.forEach { o ->
                SectionCard(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenDetails)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (o.isHoliday) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(PersianGoldBright, PersianGoldDeep)
                                        ),
                                        RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                ShamsehStarIcon(
                                    color = PersianGoldOnPrimary,
                                    size = 24.dp,
                                    filledCenter = true
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, gold.copy(alpha = 0.28f)),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    MosqueSilhouetteCanvas(
                                        modifier = Modifier.size(26.dp),
                                        goldColor = gold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = o.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = shortDateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (o.isHoliday) gold.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(
                                1.dp,
                                if (o.isHoliday) gold.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        ) {
                            Text(
                                text = if (o.isHoliday) "تعطیل رسمی" else "مناسبت",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (o.isHoliday) gold else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            dayEvents.forEach { e ->
                val accent = eventDotColor(e.colorIndex)
                SectionCard(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenDetails)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(accent, CircleShape)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = e.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (e.hour >= 0) "$shortDateLabel · ${PersianText.timeHM(e.hour, e.minute, persianDigits)}"
                                else shortDateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "رویداد من",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** فهرست مناسبت‌های ماه جاری */
@Composable
private fun MonthOccasions(
    jy: Int,
    jm: Int,
    holidayRepo: HolidayRepository,
    persianDigits: Boolean
) {
    val gold = persianGoldColor()
    val items = remember(jy, jm, holidayRepo) {
        val len = CalendarConverter.jalaliMonthLength(jy, jm)
        val out = mutableListOf<Triple<Int, Boolean, List<String>>>()
        for (d in 1..len) {
            val j = JalaliDate(jy, jm, d)
            val g = CalendarConverter.jalaliToGregorian(jy, jm, d)
            val gDate = LocalDate.of(g.year, g.month, g.day)
            val occ = holidayRepo.occasionsFor(j, gDate)
            if (occ.isNotEmpty()) {
                val hasHoliday = occ.any { it.isHoliday }
                out.add(Triple(d, hasHoliday, occ.map { o -> if (o.isHoliday) "${o.title} (تعطیل)" else o.title }))
            }
        }
        out
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.CalendarMonth,
            contentDescription = null,
            tint = gold,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "مناسبت‌های این ماه",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = gold,
            modifier = Modifier.weight(1f)
        )
        if (items.isNotEmpty()) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                val countTxt = if (persianDigits) PersianText.toPersianDigits(items.size.toString())
                else items.size.toString()
                Text(
                    text = "$countTxt روز",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }

    Spacer(Modifier.height(8.dp))

    SectionCard {
        Column(modifier = Modifier.padding(14.dp)) {
            if (items.isEmpty()) {
                Text(
                    "مناسبتی در این ماه ثبت نشده است",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.forEachIndexed { index, (day, hasHoliday, titles) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (hasHoliday) holidayColor().copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.width(34.dp)
                        ) {
                            Text(
                                text = if (persianDigits) PersianText.toPersianDigits(day.toString()) else day.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (hasHoliday) holidayColor() else gold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            titles.forEach { t ->
                                Text(
                                    t,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasHoliday && t.contains("تعطیل")) holidayColor()
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
