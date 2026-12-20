package ir.persiancalendar.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import ir.persiancalendar.app.data.prefs.AccentPalette
import ir.persiancalendar.app.data.prefs.ThemeMode

private fun greenLightScheme() = lightColorScheme(
    primary = GreenPrimaryLight,
    onPrimary = GreenOnPrimaryLight,
    primaryContainer = GreenPrimaryContainerLight,
    onPrimaryContainer = GreenOnPrimaryContainerLight,
    secondary = GreenSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = GreenSecondaryContainerLight,
    onSecondaryContainer = Color(0xFF2D1E00),
    tertiary = GreenTertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = GreenTertiaryContainerLight,
    onTertiaryContainer = Color(0xFF001F27),
    background = GreenBackgroundLight,
    onBackground = Color(0xFF141816),
    surface = GreenSurfaceLight,
    onSurface = Color(0xFF141816),
    surfaceVariant = GreenSurfaceVariantLight,
    onSurfaceVariant = Color(0xFF444841),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCFBF8),
    surfaceContainer = Color(0xFFF0EEE6),
    surfaceContainerHigh = Color(0xFFE8E5DB),
    surfaceContainerHighest = Color(0xFFE0DDD1),
    outline = GreenOutlineLight,
    outlineVariant = GreenOutlineVariantLight,
    error = HolidayRed
)

/** زمرد شب و طلای شامپاینی — مطابق تصویر مرجع ۴ */
private fun greenDarkScheme() = darkColorScheme(
    primary = GreenPrimaryDark,
    onPrimary = GreenOnPrimaryDark,
    primaryContainer = GreenPrimaryContainerDark,
    onPrimaryContainer = GreenOnPrimaryContainerDark,
    secondary = GreenSecondaryDark,
    onSecondary = Color(0xFF04291E),
    secondaryContainer = GreenSecondaryContainerDark,
    onSecondaryContainer = Color(0xFFBDF2DF),
    tertiary = GreenTertiaryDark,
    onTertiary = Color(0xFF003642),
    tertiaryContainer = GreenTertiaryContainerDark,
    onTertiaryContainer = Color(0xFFBBEBF9),
    background = GreenBackgroundDark,
    onBackground = Color(0xFFF0ECE1),
    surface = GreenSurfaceDark,
    onSurface = Color(0xFFF0ECE1),
    surfaceVariant = GreenSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFA2BBB4),
    surfaceContainerLowest = EmeraldNightCardLowest,
    surfaceContainerLow = EmeraldNightCardLow,
    surfaceContainer = EmeraldNightCard,
    surfaceContainerHigh = EmeraldNightCardHigh,
    surfaceContainerHighest = EmeraldNightCardHighest,
    outline = GreenOutlineDark,
    outlineVariant = GreenOutlineVariantDark,
    error = HolidayRedDark
)

private fun tealLightScheme() = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = TealPrimaryContainerLight,
    onPrimaryContainer = Color(0xFF002022),
    secondary = Color(0xFF8C661A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6E8C8),
    onSecondaryContainer = Color(0xFF2D1E00),
    tertiary = Color(0xFF3E6278),
    onTertiary = Color.White,
    background = Color(0xFFF4F8F8),
    onBackground = Color(0xFF121A1B),
    surface = Color(0xFFF4F8F8),
    onSurface = Color(0xFF121A1B),
    surfaceVariant = Color(0xFFDCE7E7),
    onSurfaceVariant = Color(0xFF3F494A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFDFD),
    surfaceContainer = Color(0xFFECF3F3),
    surfaceContainerHigh = Color(0xFFE2ECEC),
    surfaceContainerHighest = Color(0xFFD8E5E5),
    outline = Color(0xFF6D7B7B),
    outlineVariant = Color(0xFFC5D3D3),
    error = HolidayRed
)

/** فیروزه‌ای شب و طلای ایرانی */
private fun tealDarkScheme() = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = PersianGoldOnPrimary,
    primaryContainer = TealPrimaryContainerDark,
    onPrimaryContainer = PersianGoldBright,
    secondary = Color(0xFF67D5CE),
    onSecondary = Color(0xFF003230),
    secondaryContainer = Color(0xFF133A3B),
    onSecondaryContainer = Color(0xFFBDF2EE),
    tertiary = Color(0xFF9AC9E3),
    onTertiary = Color(0xFF082E42),
    tertiaryContainer = Color(0xFF163A4F),
    onTertiaryContainer = Color(0xFFD0EAFA),
    background = Color(0xFF051318),
    onBackground = Color(0xFFEEECE6),
    surface = Color(0xFF081A21),
    onSurface = Color(0xFFEEECE6),
    surfaceVariant = Color(0xFF153440),
    onSurfaceVariant = Color(0xFFA0BAC2),
    surfaceContainerLowest = Color(0xFF040E12),
    surfaceContainerLow = Color(0xFF0B2028),
    surfaceContainer = Color(0xFF0F2831),
    surfaceContainerHigh = Color(0xFF153440),
    surfaceContainerHighest = Color(0xFF1C404F),
    outline = Color(0xFF5D7E8A),
    outlineVariant = Color(0xFF1D4351),
    error = HolidayRedDark
)

private fun blueLightScheme() = lightColorScheme(
    primary = BluePrimaryLight,
    onPrimary = Color.White,
    primaryContainer = BluePrimaryContainerLight,
    onPrimaryContainer = Color(0xFF071E40),
    secondary = Color(0xFF946B16),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF8E8C2),
    onSecondaryContainer = Color(0xFF2D1E00),
    tertiary = Color(0xFF286778),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCDEAF2),
    onTertiaryContainer = Color(0xFF002028),
    background = Color(0xFFF6F6F2),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFF6F6F2),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE1E4EC),
    onSurfaceVariant = Color(0xFF424A59),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBFBF8),
    surfaceContainer = Color(0xFFEEEFEA),
    surfaceContainerHigh = Color(0xFFE5E7E2),
    surfaceContainerHighest = Color(0xFFDBDEDA),
    outline = Color(0xFF6F7685),
    outlineVariant = Color(0xFFCCCFC8),
    error = HolidayRed
)

/** سرمه‌ای شب و طلای ایرانی — طرح اصلی مطابق تصاویر مرجع ۱، ۲ و ۳ */
private fun blueDarkScheme() = darkColorScheme(
    primary = BluePrimaryDark,
    onPrimary = PersianGoldOnPrimary,
    primaryContainer = BluePrimaryContainerDark,
    onPrimaryContainer = PersianGoldBright,
    secondary = Color(0xFF8BB8F0),
    onSecondary = Color(0xFF082447),
    secondaryContainer = Color(0xFF162C4B),
    onSecondaryContainer = Color(0xFFD6E5FA),
    tertiary = Color(0xFF7FD1CC),
    onTertiary = Color(0xFF032D2B),
    tertiaryContainer = Color(0xFF12353E),
    onTertiaryContainer = Color(0xFFC4F1EE),
    background = NavyNightBg,
    onBackground = Color(0xFFF2EDE2),
    surface = NavyNightSurface,
    onSurface = Color(0xFFF2EDE2),
    surfaceVariant = NavyNightCardHigh,
    onSurfaceVariant = Color(0xFF9AA9BF),
    surfaceContainerLowest = NavyNightCardLowest,
    surfaceContainerLow = NavyNightCardLow,
    surfaceContainer = NavyNightCard,
    surfaceContainerHigh = NavyNightCardHigh,
    surfaceContainerHighest = NavyNightCardHighest,
    outline = Color(0xFF5B6E8C),
    outlineVariant = NavyNightBorder,
    error = HolidayRedDark
)

private fun purpleLightScheme() = lightColorScheme(
    primary = PurplePrimaryLight,
    onPrimary = Color.White,
    primaryContainer = PurplePrimaryContainerLight,
    onPrimaryContainer = Color(0xFF180A52),
    secondary = Color(0xFF8C661A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6E8C8),
    onSecondaryContainer = Color(0xFF2D1E00),
    tertiary = Color(0xFF7B5069),
    onTertiary = Color.White,
    background = Color(0xFFF8F6FA),
    onBackground = Color(0xFF181622),
    surface = Color(0xFFF8F6FA),
    onSurface = Color(0xFF181622),
    surfaceVariant = Color(0xFFE6E1EE),
    onSurfaceVariant = Color(0xFF474354),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCFBFD),
    surfaceContainer = Color(0xFFF0EDF6),
    surfaceContainerHigh = Color(0xFFE7E3F0),
    surfaceContainerHighest = Color(0xFFDFDAE9),
    outline = Color(0xFF777185),
    outlineVariant = Color(0xFFCDC7D9),
    error = HolidayRed
)

/** لاجوردی شب و طلای ایرانی */
private fun purpleDarkScheme() = darkColorScheme(
    primary = PurplePrimaryDark,
    onPrimary = PersianGoldOnPrimary,
    primaryContainer = PurplePrimaryContainerDark,
    onPrimaryContainer = PersianGoldBright,
    secondary = Color(0xFFC2B4FA),
    onSecondary = Color(0xFF231854),
    secondaryContainer = Color(0xFF282452),
    onSecondaryContainer = Color(0xFFE8E2FF),
    tertiary = Color(0xFFE5A4C4),
    onTertiary = Color(0xFF3E182B),
    tertiaryContainer = Color(0xFF3D2136),
    onTertiaryContainer = Color(0xFFFADAE9),
    background = Color(0xFF0A0A1A),
    onBackground = Color(0xFFF1ECE8),
    surface = Color(0xFF0F1024),
    onSurface = Color(0xFFF1ECE8),
    surfaceVariant = Color(0xFF202145),
    onSurfaceVariant = Color(0xFFA9A7C4),
    surfaceContainerLowest = Color(0xFF070714),
    surfaceContainerLow = Color(0xFF13142C),
    surfaceContainer = Color(0xFF181936),
    surfaceContainerHigh = Color(0xFF202145),
    surfaceContainerHighest = Color(0xFF292B56),
    outline = Color(0xFF6A688C),
    outlineVariant = Color(0xFF2D2E59),
    error = HolidayRedDark
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/** رنگ اصلی فعلی برای استفاده‌های مستقیم */
@Composable
fun currentPrimary(): Color = MaterialTheme.colorScheme.primary

/** آیا تم فعلی تاریک است؟ */
@Composable
fun isDarkSurface(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * تم اصلی اپلیکیشن — روشن/تاریک با پالت انتخابی کاربر.
 */
@Composable
fun PersianCalendarTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accent: AccentPalette = AccentPalette.BLUE,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val scheme = when (accent) {
        AccentPalette.GREEN -> if (dark) greenDarkScheme() else greenLightScheme()
        AccentPalette.TEAL -> if (dark) tealDarkScheme() else tealLightScheme()
        AccentPalette.BLUE -> if (dark) blueDarkScheme() else blueLightScheme()
        AccentPalette.PURPLE -> if (dark) purpleDarkScheme() else purpleLightScheme()
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

/** رنگ تعطیلات متناسب با روشنایی تم فعلی */
@Composable
fun holidayColor(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) HolidayRedDark else HolidayRed

/** رنگ طلایی تاکیدی متناسب با روشنایی تم */
@Composable
fun persianGoldColor(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) PersianGoldDark else PersianGoldLight

/** رنگ موفقیت متناسب با روشنایی تم */
@Composable
fun successEmeraldColor(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) SuccessEmeraldDark else SuccessEmeraldLight

/**
 * رنگ نقطهٔ رویداد متناسب با روشنایی تم
 */
@Composable
fun eventDotColor(colorIndex: Int): Color {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = if (dark) EventDotColorsDark else EventDotColors
    return palette[colorIndex.coerceIn(0, palette.lastIndex)]
}
