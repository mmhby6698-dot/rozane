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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.view.WindowCompat
import ir.roozaneh.app.R

/* Brand palette – warmer, softer, more distinctive */
val Violet = Color(0xFF8B7CF6)
val VioletDeep = Color(0xFF6A5AD4)
val VioletSoft = Color(0xFFF3F0FF)
val Mint = Color(0xFF3DDBC0)
val Amber = Color(0xFFF6C15A)
val Coral = Color(0xFFEE7A7A)
val Night = Color(0xFF0E0D15)
val NightSurface = Color(0xFF191724)
val NightElevated = Color(0xFF23212F)
val Fog = Color(0xFFF9F8FD)
val Ink = Color(0xFF191625)

private val LightColors = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = VioletSoft,
    onPrimaryContainer = VioletDeep,
    secondary = Mint,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9F9F3),
    onSecondaryContainer = Color(0xFF004A3C),
    tertiary = Amber,
    onTertiary = Color(0xFF3E2F00),
    background = Fog,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF2F0F9),
    onSurfaceVariant = Color(0xFF5A566C),
    outline = Color(0xFFD2CDE2),
    error = Coral,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC0B4FF),
    onPrimary = Color(0xFF1C1448),
    primaryContainer = Color(0xFF433A8A),
    onPrimaryContainer = Color(0xFFEBE7FF),
    secondary = Color(0xFF6AE8CE),
    onSecondary = Color(0xFF00382E),
    secondaryContainer = Color(0xFF005A48),
    onSecondaryContainer = Color(0xFFC8F9EE),
    tertiary = Color(0xFFFFE08A),
    onTertiary = Color(0xFF3E2F00),
    background = Night,
    onBackground = Color(0xFFF2F0F9),
    surface = NightSurface,
    onSurface = Color(0xFFF2F0F9),
    surfaceVariant = NightElevated,
    onSurfaceVariant = Color(0xFFC0BACC),
    outline = Color(0xFF4E4962),
    error = Color(0xFFFFA8A0),
    onError = Color(0xFF4A0000)
)

val RoozanehFonts = FontFamily(
    Font(R.font.vazirmatn_light, FontWeight.Light),
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_extrabold, FontWeight.ExtraBold),
    Font(R.font.vazirmatn_extrabold, FontWeight.Black)
)

/** Clear hierarchy: ExtraBold display → Bold headline → SemiBold titles → Regular body → Medium labels. */
val RoozanehTypography = Typography(
    displayLarge = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.ExtraBold, fontSize = 44.sp, lineHeight = 56.sp),
    displayMedium = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp, lineHeight = 48.sp),
    displaySmall = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 40.sp),
    headlineLarge = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = RoozanehFonts, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

/** Selectable brand palettes. Each has a light and a dark tone tuned for WCAG AA contrast. */
enum class Accent(
    val key: String,
    val fa: String,
    val en: String,
    val light: Color,
    val deep: Color,
    val dark: Color,
    val second: Color,
    val third: Color
) {
    VIOLET("violet", "بنفش", "Violet", Color(0xFF6C5CE7), Color(0xFF4B3CC4), Color(0xFFC0B4FF), Color(0xFF00B894), Color(0xFFFD79A8)),
    OCEAN("ocean", "اقیانوس", "Ocean", Color(0xFF0984E3), Color(0xFF0652A8), Color(0xFF9CCBFF), Color(0xFF00CEC9), Color(0xFF6C5CE7)),
    EMERALD("emerald", "زمردی", "Emerald", Color(0xFF00A383), Color(0xFF00745D), Color(0xFF6FE3C6), Color(0xFF0984E3), Color(0xFFFDCB6E)),
    SUNSET("sunset", "غروب", "Sunset", Color(0xFFE8590C), Color(0xFFB23E00), Color(0xFFFFB48A), Color(0xFFE84393), Color(0xFFFDCB6E)),
    ROSE("rose", "رز", "Rose", Color(0xFFD63384), Color(0xFFA0195F), Color(0xFFFFA8D2), Color(0xFF6C5CE7), Color(0xFFFF9F43)),
    GRAPHITE("graphite", "گرافیت", "Graphite", Color(0xFF3D4A5C), Color(0xFF232B36), Color(0xFFB8C4D6), Color(0xFF00B894), Color(0xFFE17055));

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key } ?: VIOLET
    }
}

private fun lightScheme(a: Accent) = LightColors.copy(
    primary = a.light,
    onPrimary = Color.White,
    primaryContainer = a.light.copy(alpha = 0.14f).compositeOverWhite(),
    onPrimaryContainer = a.deep,
    secondary = a.second,
    secondaryContainer = a.second.copy(alpha = 0.16f).compositeOverWhite(),
    tertiary = a.third,
    tertiaryContainer = a.third.copy(alpha = 0.18f).compositeOverWhite(),
    surfaceVariant = a.light.copy(alpha = 0.06f).compositeOverWhite(),
    background = a.light.copy(alpha = 0.03f).compositeOverWhite(),
    surfaceContainerLow = a.light.copy(alpha = 0.035f).compositeOverWhite(),
    surfaceContainer = a.light.copy(alpha = 0.05f).compositeOverWhite(),
    surfaceContainerHigh = a.light.copy(alpha = 0.08f).compositeOverWhite()
)

private fun darkScheme(a: Accent) = DarkColors.copy(
    primary = a.dark,
    onPrimary = Color(0xFF14102E),
    primaryContainer = a.deep,
    onPrimaryContainer = Color(0xFFF1EEFF),
    secondary = a.second.copy(alpha = 0.85f).compositeOver(Color.White),
    tertiary = a.third.copy(alpha = 0.85f).compositeOver(Color.White),
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightElevated,
    surfaceContainerHigh = Color(0xFF2B2838)
)

private fun Color.compositeOverWhite() = compositeOver(Color.White)

/** Brand gradient for hero headers and highlights, derived from the active accent. */
data class Brand(val gradient: List<Color>, val accent: Accent)

val LocalBrand = androidx.compose.runtime.staticCompositionLocalOf { Brand(listOf(Accent.VIOLET.light, Accent.VIOLET.deep), Accent.VIOLET) }

/** Colorful palette for projects/charts so lists are not all one hue. */
val ChartPalette = listOf(
    Color(0xFF6C5CE7), Color(0xFF00B894), Color(0xFFFDCB6E), Color(0xFFE17055),
    Color(0xFF0984E3), Color(0xFFE84393), Color(0xFF00CEC9), Color(0xFFA29BFE)
)

val RoozanehShapes = androidx.compose.material3.Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp)
)

@Composable
fun RoozanehTheme(
    darkTheme: Boolean,
    dynamicColor: Boolean,
    rtl: Boolean,
    accent: String = "violet",
    style: String = "colorful",
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val ui = UiStyle.of(style)
    val effectiveDark = ui.forcedDark ?: darkTheme
    val a = Accent.of(accent)
    val allowDynamic = dynamicColor && ui != UiStyle.NIGHT && ui != UiStyle.SHADE
    val colors = when {
        allowDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (effectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        else -> colorsFor(ui, effectiveDark, a)
    }
    val look = lookFor(ui, effectiveDark, a)
    val brand = Brand(
        if (!look.heroGradient) listOf(colors.surface, colors.surface)
        else if (effectiveDark) listOf(colors.primaryContainer, colors.surface, colors.primary.copy(alpha = 0.55f).compositeOver(colors.background))
        else listOf(colors.primary, a.deep, colors.tertiary.copy(alpha = 0.9f).compositeOver(a.deep)),
        a
    )
    val view = LocalContext.current as? Activity
    SideEffect {
        view?.let {
            WindowCompat.getInsetsController(it.window, it.window.decorView).isAppearanceLightStatusBars = !effectiveDark
        }
    }
    CompositionLocalProvider(
        LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalBrand provides brand,
        LocalStyleLook provides look
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = typographyFor(ui),
            shapes = shapesFor(ui),
            content = content
        )
    }
}

/** Gradient hero header used on Today and Reports. */
@Composable
fun heroContentColor(): Color {
    val look = LocalStyleLook.current
    return if (look.heroGradient) Color.White else MaterialTheme.colorScheme.onSurface
}

@Composable
fun HeroHeader(modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val brand = LocalBrand.current
    val look = LocalStyleLook.current
    val shape = MaterialTheme.shapes.large
    val base = modifier.clip(shape)
    val decorated = if (look.heroGradient) {
        base
            .shadow(14.dp, shape, ambientColor = brand.gradient.first(), spotColor = brand.gradient.first())
            .background(androidx.compose.ui.graphics.Brush.linearGradient(brand.gradient))
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.08f), radius = size.minDimension * 0.55f, center = androidx.compose.ui.geometry.Offset(size.width * 0.05f, size.height * 0.1f))
                drawCircle(Color.White.copy(alpha = 0.06f), radius = size.minDimension * 0.4f, center = androidx.compose.ui.geometry.Offset(size.width * 0.95f, size.height))
            }
    } else {
        val border = if (look.hairlineCards) MaterialTheme.colorScheme.outline.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        base
            .background(MaterialTheme.colorScheme.surface)
            .border(if (look.style == UiStyle.SHADE) 2.dp else 1.dp, border, shape)
    }
    androidx.compose.foundation.layout.Column(decorated.padding(20.dp), content = content)
}

@Composable
fun AccentPicker(selected: String, persian: Boolean, enabled: Boolean, onSelect: (String) -> Unit) {
    androidx.compose.foundation.layout.Row(
        androidx.compose.ui.Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
    ) {
        Accent.entries.forEach { a ->
            val isSel = a.key == selected
            androidx.compose.foundation.layout.Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier
                        .size(if (isSel) 44.dp else 38.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(a.light, a.deep)))
                        .then(if (isSel) androidx.compose.ui.Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, androidx.compose.foundation.shape.CircleShape) else androidx.compose.ui.Modifier)
                        .clickable(enabled = enabled) { onSelect(a.key) }
                        .semantics { contentDescription = if (persian) a.fa else a.en }
                )
                androidx.compose.material3.Text(if (persian) a.fa else a.en, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
