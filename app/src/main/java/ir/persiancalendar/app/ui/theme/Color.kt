package ir.persiancalendar.app.ui.theme

import androidx.compose.ui.graphics.Color

// ---------- پالت‌های اصلی (روشن و تاریک لوکس ایرانی) ----------

// سرمه‌ای شب و طلای ایرانی (مطابق طرح مرجع ۱، ۲ و ۳)
val NavyNightBg = Color(0xFF060E1C)
val NavyNightSurface = Color(0xFF0A1526)
val NavyNightCardLowest = Color(0xFF050B16)
val NavyNightCardLow = Color(0xFF0D1B30)
val NavyNightCard = Color(0xFF102038)
val NavyNightCardHigh = Color(0xFF162A46)
val NavyNightCardHighest = Color(0xFF1D3557)
val NavyNightBorder = Color(0xFF223959)

// زمرد شب و طلای شامپاینی (مطابق طرح مرجع ۴)
val EmeraldNightBg = Color(0xFF051513)
val EmeraldNightSurface = Color(0xFF081D1A)
val EmeraldNightCardLowest = Color(0xFF04100E)
val EmeraldNightCardLow = Color(0xFF0B231F)
val EmeraldNightCard = Color(0xFF0F2B26)
val EmeraldNightCardHigh = Color(0xFF153731)
val EmeraldNightCardHighest = Color(0xFF1C433C)
val EmeraldNightBorder = Color(0xFF214B43)

// رنگ‌های طلایی برند (پالت لوکس بادخزان)
val PersianGoldPrimary = Color(0xFFE5BA63)
val PersianGoldBright = Color(0xFFF3CE7A)
val PersianGoldDeep = Color(0xFFC89635)
val PersianGoldOnPrimary = Color(0xFF0B1422)

// رنگ‌های تاکیدی حالت روشن (حفظ نام‌های قبلی برای سازگاری)
val GreenPrimaryLight = Color(0xFF116447)
val GreenOnPrimaryLight = Color(0xFFFFFFFF)
val GreenPrimaryContainerLight = Color(0xFFD6EFE4)
val GreenOnPrimaryContainerLight = Color(0xFF04261B)
val GreenSecondaryLight = Color(0xFF8C661A)
val GreenSecondaryContainerLight = Color(0xFFF6E8C8)
val GreenTertiaryLight = Color(0xFF1B5568)
val GreenTertiaryContainerLight = Color(0xFFC9E7F2)
val GreenBackgroundLight = Color(0xFFF6F5F0)
val GreenSurfaceLight = Color(0xFFF6F5F0)
val GreenSurfaceVariantLight = Color(0xFFE4E2D8)
val GreenOutlineLight = Color(0xFF727065)
val GreenOutlineVariantLight = Color(0xFFD5D1C5)

val GreenPrimaryDark = PersianGoldPrimary
val GreenOnPrimaryDark = PersianGoldOnPrimary
val GreenPrimaryContainerDark = Color(0xFF15362F)
val GreenOnPrimaryContainerDark = PersianGoldBright
val GreenSecondaryDark = Color(0xFF69CEAC)
val GreenSecondaryContainerDark = Color(0xFF11352C)
val GreenTertiaryDark = Color(0xFF9ED0DF)
val GreenTertiaryContainerDark = Color(0xFF123A44)
val GreenBackgroundDark = EmeraldNightBg
val GreenSurfaceDark = EmeraldNightSurface
val GreenSurfaceVariantDark = EmeraldNightCardHigh
val GreenOutlineDark = Color(0xFF63837B)
val GreenOutlineVariantDark = EmeraldNightBorder

// ---------- فیروزه‌ای ----------
val TealPrimaryLight = Color(0xFF0B686D)
val TealPrimaryContainerLight = Color(0xFFC8ECEE)
val TealPrimaryDark = PersianGoldPrimary
val TealPrimaryContainerDark = Color(0xFF12333D)

// ---------- آبی (سرمه‌ای شب و طلا — پیش‌فرض جدید) ----------
val BluePrimaryLight = Color(0xFF163868)
val BluePrimaryContainerLight = Color(0xFFDCE5F5)
val BluePrimaryDark = PersianGoldPrimary
val BluePrimaryContainerDark = Color(0xFF182C4A)

// ---------- بنفش / لاجوردی ----------
val PurplePrimaryLight = Color(0xFF4A3D8F)
val PurplePrimaryContainerLight = Color(0xFFE6E1FA)
val PurplePrimaryDark = PersianGoldPrimary
val PurplePrimaryContainerDark = Color(0xFF212046)

// ---------- رنگ‌های تاکیدی و عمومی ----------
val PersianGoldLight = Color(0xFFB57C14)
val PersianGoldDark = PersianGoldBright
val SuccessEmeraldLight = Color(0xFF1A964B)
val SuccessEmeraldDark = Color(0xFF66D88C)

val HolidayRed = Color(0xFFD12C2C)
val HolidayRedDark = Color(0xFFFF6B6B)

val EventDotColors = listOf(
    Color(0xFFB57C14),
    Color(0xFF1565C0),
    Color(0xFF116447),
    Color(0xFF8E24AA),
    Color(0xFF00897B),
    Color(0xFFD12C2C)
)

/**
 * نسخهٔ روشن‌تر نقطه‌های رویداد برای پس‌زمینهٔ تاریک — حفظ کنتراست WCAG AA
 */
val EventDotColorsDark = listOf(
    Color(0xFFE5BA63), // طلایی
    Color(0xFF64B5F6), // آبی
    Color(0xFF66BB6A), // سبز
    Color(0xFFCE93D8), // بنفش
    Color(0xFF4DB6AC), // فیروزه‌ای
    Color(0xFFFF7B7B)  // مرجانی
)
