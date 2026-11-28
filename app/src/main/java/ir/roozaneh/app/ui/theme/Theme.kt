package ir.roozaneh.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import ir.roozaneh.app.R

/* Brand palette – warmer and more distinctive */
val Violet = Color(0xFF7C6BF0)
val VioletDeep = Color(0xFF5A4AD1)
val VioletSoft = Color(0xFFF0EDFF)
val Mint = Color(0xFF2ECCB0)
val Amber = Color(0xFFF4B942)
val Coral = Color(0xFFE86A6A)
val Night = Color(0xFF0F0E17)
val NightSurface = Color(0xFF1A1826)
val NightElevated = Color(0xFF242232)
val Fog = Color(0xFFF8F7FC)
val Ink = Color(0xFF1A1728)

private val LightColors = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = VioletSoft,
    onPrimaryContainer = VioletDeep,
    secondary = Mint,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8F8F1),
    onSecondaryContainer = Color(0xFF004D3F),
    tertiary = Amber,
    onTertiary = Color(0xFF3D2E00),
    background = Fog,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF1EFF8),
    onSurfaceVariant = Color(0xFF5C5870),
    outline = Color(0xFFD0CBE0),
    error = Coral,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB5A8FF),
    onPrimary = Color(0xFF1E1650),
    primaryContainer = Color(0xFF3F3488),
    onPrimaryContainer = Color(0xFFE8E3FF),
    secondary = Color(0xFF5EE0C5),
    onSecondary = Color(0xFF00382E),
    secondaryContainer = Color(0xFF005544),
    onSecondaryContainer = Color(0xFFC0F8EA),
    tertiary = Color(0xFFFFD97A),
    onTertiary = Color(0xFF3D2E00),
    background = Night,
    onBackground = Color(0xFFF0EEF8),
    surface = NightSurface,
    onSurface = Color(0xFFF0EEF8),
    surfaceVariant = NightElevated,
    onSurfaceVariant = Color(0xFFB8B2CC),
    outline = Color(0xFF4A4560),
    error = Color(0xFFFF9A90),
    onError = Color(0xFF4A0000)
)

/** Vazirmatn: high quality Persian/Latin typeface bundled in the app (offline). */
val RoozanehFonts = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_medium, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_bold, FontWeight.Black)
)

val RoozanehTypography = Typography(
    displaySmall = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = RoozanehFonts, fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontFamily = RoozanehFonts, fontSize = 14.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontFamily = RoozanehFonts, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = RoozanehFonts, fontSize = 11.sp, lineHeight = 14.sp)
)

@Composable
fun RoozanehTheme(
    darkTheme: Boolean,
    dynamicColor: Boolean,
    rtl: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }
    val view = LocalContext.current as? Activity
    SideEffect {
        view?.let {
            WindowCompat.getInsetsController(it.window, it.window.decorView).isAppearanceLightStatusBars = !darkTheme
        }
    }
    CompositionLocalProvider(
        LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = RoozanehTypography,
            content = content
        )
    }
}
