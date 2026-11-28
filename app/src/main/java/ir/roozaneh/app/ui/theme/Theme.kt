package ir.roozaneh.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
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

/* Brand palette */
val Violet = Color(0xFF6C5CE7)
val VioletDeep = Color(0xFF4B3FC4)
val VioletSoft = Color(0xFFEDEAFF)
val Mint = Color(0xFF00B894)
val Amber = Color(0xFFF6B93B)
val Coral = Color(0xFFE05C5C)
val Night = Color(0xFF12101C)
val NightSurface = Color(0xFF1C1A2B)
val NightElevated = Color(0xFF262338)
val Fog = Color(0xFFF7F6FC)
val Ink = Color(0xFF1B1830)

private val LightColors = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = VioletSoft,
    onPrimaryContainer = VioletDeep,
    secondary = Mint,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9F7EF),
    onSecondaryContainer = Color(0xFF00513F),
    tertiary = Amber,
    onTertiary = Color(0xFF3B2A00),
    background = Fog,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEFEDF7),
    onSurfaceVariant = Color(0xFF5F5B75),
    outline = Color(0xFFC9C4DC),
    error = Coral,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA79BFF),
    onPrimary = Color(0xFF231A5C),
    primaryContainer = Color(0xFF3A2E8C),
    onPrimaryContainer = Color(0xFFE3DEFF),
    secondary = Color(0xFF55D6BE),
    onSecondary = Color(0xFF00382E),
    secondaryContainer = Color(0xFF005142),
    onSecondaryContainer = Color(0xFFB8F5E3),
    tertiary = Color(0xFFFFD166),
    onTertiary = Color(0xFF3B2A00),
    background = Night,
    onBackground = Color(0xFFEDEAFB),
    surface = NightSurface,
    onSurface = Color(0xFFEDEAFB),
    surfaceVariant = NightElevated,
    onSurfaceVariant = Color(0xFFB0AACB),
    outline = Color(0xFF443F5C),
    error = Color(0xFFFF8A80),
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
    displaySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontSize = 14.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.Default, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Default, fontSize = 11.sp, lineHeight = 14.sp)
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
