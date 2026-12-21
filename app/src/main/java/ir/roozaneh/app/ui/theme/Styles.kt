package ir.roozaneh.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.roozaneh.app.ui.components.t

/** Named visual styles: typography, shapes, surfaces and headers — not just a seed color. */
enum class UiStyle(
    val key: String,
    val fa: String,
    val en: String,
    val hintFa: String,
    val hintEn: String,
    /** If non-null, the style locks light/dark regardless of the theme setting. */
    val forcedDark: Boolean? = null
) {
    MINIMAL("minimal", "مینیمال", "Minimal", "آرام، خلوت و کم‌رنگ", "Calm, uncluttered, muted"),
    COLORFUL("colorful", "رنگی", "Colorful", "شاد، گرد و پررنگ", "Vivid, rounded, rich color"),
    NIGHT("night", "شب", "Night", "تیره، آرام و ظریف", "Refined, quiet dark", forcedDark = true),
    SHADE("shade", "سایه", "Shade", "کنتراست بالا و خوانا", "High contrast, highly readable");

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key } ?: COLORFUL
    }
}

data class StyleLook(
    val style: UiStyle,
    val heroGradient: Boolean,
    val cardElevation: androidx.compose.ui.unit.Dp,
    val hairlineCards: Boolean,
    val swatches: List<Color>
)

val LocalStyleLook = staticCompositionLocalOf {
    StyleLook(UiStyle.COLORFUL, true, 2.dp, false, listOf(Violet, Mint, Amber))
}

fun lookFor(style: UiStyle, dark: Boolean, accent: Accent): StyleLook = when (style) {
    UiStyle.MINIMAL -> StyleLook(style, heroGradient = false, cardElevation = 0.dp, hairlineCards = true, swatches = listOf(Color(0xFF2F5D50), Color(0xFFF7F5F2), Color(0xFFC4A574)))
    UiStyle.COLORFUL -> StyleLook(style, heroGradient = true, cardElevation = 3.dp, hairlineCards = false, swatches = listOf(accent.light, accent.second, accent.third))
    UiStyle.NIGHT -> StyleLook(style, heroGradient = true, cardElevation = 0.dp, hairlineCards = false, swatches = listOf(Color(0xFFE2C48A), Color(0xFF14161F), Color(0xFF8BA4D4)))
    UiStyle.SHADE -> StyleLook(style, heroGradient = false, cardElevation = 0.dp, hairlineCards = true, swatches = if (dark) listOf(Color.White, Color.Black, Color(0xFFFFE08A)) else listOf(Color.Black, Color.White, Color(0xFF111111)))
}

fun shapesFor(style: UiStyle) = when (style) {
    UiStyle.MINIMAL -> androidx.compose.material3.Shapes(
        extraSmall = RoundedCornerShape(6.dp), small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(16.dp), extraLarge = RoundedCornerShape(20.dp)
    )
    UiStyle.COLORFUL -> RoozanehShapes
    UiStyle.NIGHT -> androidx.compose.material3.Shapes(
        extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(36.dp)
    )
    UiStyle.SHADE -> androidx.compose.material3.Shapes(
        extraSmall = RoundedCornerShape(4.dp), small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(8.dp), large = RoundedCornerShape(10.dp), extraLarge = RoundedCornerShape(12.dp)
    )
}

fun typographyFor(style: UiStyle): Typography = when (style) {
    UiStyle.SHADE -> RoozanehTypography.copy(
        displaySmall = RoozanehTypography.displaySmall.copy(fontWeight = FontWeight.Black),
        headlineSmall = RoozanehTypography.headlineSmall.copy(fontWeight = FontWeight.Black),
        titleLarge = RoozanehTypography.titleLarge.copy(fontWeight = FontWeight.Black),
        titleMedium = RoozanehTypography.titleMedium.copy(fontWeight = FontWeight.Bold)
    )
    UiStyle.MINIMAL -> RoozanehTypography.copy(
        displaySmall = RoozanehTypography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
        headlineSmall = RoozanehTypography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = RoozanehTypography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
    )
    UiStyle.NIGHT -> RoozanehTypography.copy(
        titleLarge = RoozanehTypography.titleLarge.copy(fontWeight = FontWeight.Medium),
        headlineSmall = RoozanehTypography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)
    )
    UiStyle.COLORFUL -> RoozanehTypography
}

fun colorsFor(style: UiStyle, dark: Boolean, accent: Accent) = when (style) {
    UiStyle.MINIMAL -> if (!dark) lightColorScheme(
        primary = Color(0xFF2F5D50), onPrimary = Color.White,
        primaryContainer = Color(0xFFE4EDE9), onPrimaryContainer = Color(0xFF16352E),
        secondary = Color(0xFF6B6258), secondaryContainer = Color(0xFFEDE7DC),
        tertiary = Color(0xFF8A6A3B), tertiaryContainer = Color(0xFFF3E6D0),
        background = Color(0xFFF7F5F2), onBackground = Color(0xFF1A1916),
        surface = Color(0xFFFFFDFB), onSurface = Color(0xFF1A1916),
        surfaceVariant = Color(0xFFEEEAE4), onSurfaceVariant = Color(0xFF5C574F),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF3F0EB),
        surfaceContainer = Color(0xFFEDEAE4),
        surfaceContainerHigh = Color(0xFFE7E3DC),
        outline = Color(0xFFD5D0C8), error = Color(0xFFB42318), onError = Color.White
    ) else darkColorScheme(
        primary = Color(0xFF8FBFB0), onPrimary = Color(0xFF0E241F),
        primaryContainer = Color(0xFF1E3C35), onPrimaryContainer = Color(0xFFD5EBE4),
        secondary = Color(0xFFC9C0B3), background = Color(0xFF141311), onBackground = Color(0xFFF3F0EB),
        surface = Color(0xFF1C1B18), onSurface = Color(0xFFF3F0EB),
        surfaceVariant = Color(0xFF2A2824), onSurfaceVariant = Color(0xFFC9C3B8),
        surfaceContainerLow = Color(0xFF1C1B18), surfaceContainer = Color(0xFF24221E),
        outline = Color(0xFF4A4741), error = Color(0xFFFFB4AB)
    )
    UiStyle.COLORFUL -> if (!dark) lightColorScheme(
        primary = accent.light, onPrimary = Color.White,
        primaryContainer = accent.light.copy(alpha = 0.14f).compositeOver(Color.White),
        onPrimaryContainer = accent.deep,
        secondary = accent.second, secondaryContainer = accent.second.copy(alpha = 0.16f).compositeOver(Color.White),
        tertiary = accent.third, tertiaryContainer = accent.third.copy(alpha = 0.16f).compositeOver(Color.White),
        background = accent.light.copy(alpha = 0.05f).compositeOver(Color(0xFFFBF8F4)),
        onBackground = Color(0xFF1B1830),
        surface = Color(0xFFFFFCF9), onSurface = Color(0xFF1B1830),
        surfaceVariant = accent.light.copy(alpha = 0.08f).compositeOver(Color(0xFFF3F0FF)),
        onSurfaceVariant = Color(0xFF564E6A),
        surfaceContainerLow = Color(0xFFF7F3FF),
        surfaceContainer = accent.light.copy(alpha = 0.07f).compositeOver(Color.White),
        surfaceContainerHigh = accent.light.copy(alpha = 0.11f).compositeOver(Color.White),
        outline = Color(0xFFD4CCE4), error = Color(0xFFC62828), onError = Color.White
    ) else darkColorScheme(
        primary = accent.dark, onPrimary = Color(0xFF14102E),
        primaryContainer = accent.deep, onPrimaryContainer = Color(0xFFF1EEFF),
        secondary = accent.second.copy(alpha = 0.9f).compositeOver(Color.Black),
        tertiary = accent.third.copy(alpha = 0.9f).compositeOver(Color.Black),
        background = Color(0xFF12101A), onBackground = Color(0xFFF4F0FF),
        surface = Color(0xFF1A1824), onSurface = Color(0xFFF4F0FF),
        surfaceVariant = Color(0xFF262334), onSurfaceVariant = Color(0xFFC8C0D8),
        surfaceContainerLow = Color(0xFF1A1824), surfaceContainer = Color(0xFF221F2E),
        outline = Color(0xFF4A455C), error = Color(0xFFFFB4AB)
    )
    UiStyle.NIGHT -> darkColorScheme(
        primary = Color(0xFFE2C48A), onPrimary = Color(0xFF1A1408),
        primaryContainer = Color(0xFF3E3420), onPrimaryContainer = Color(0xFFF6E6C4),
        secondary = Color(0xFF8BA4D4), onSecondary = Color(0xFF0C1220),
        secondaryContainer = Color(0xFF24344F), onSecondaryContainer = Color(0xFFD5E2F7),
        tertiary = Color(0xFFC9A0C8), background = Color(0xFF0A0B12), onBackground = Color(0xFFECE8F0),
        surface = Color(0xFF14161F), onSurface = Color(0xFFECE8F0),
        surfaceVariant = Color(0xFF1C2030), onSurfaceVariant = Color(0xFFB8B6C5),
        surfaceContainerLowest = Color(0xFF07080C),
        surfaceContainerLow = Color(0xFF12141C),
        surfaceContainer = Color(0xFF1A1C27),
        surfaceContainerHigh = Color(0xFF222533),
        outline = Color(0xFF3A3D4A), error = Color(0xFFFFB4AB), onError = Color(0xFF3B0000)
    )
    UiStyle.SHADE -> if (!dark) lightColorScheme(
        primary = Color(0xFF111111), onPrimary = Color.White,
        primaryContainer = Color(0xFF111111), onPrimaryContainer = Color.White,
        secondary = Color(0xFF111111), secondaryContainer = Color(0xFFEEEEEE),
        tertiary = Color(0xFF111111), background = Color.White, onBackground = Color.Black,
        surface = Color.White, onSurface = Color.Black,
        surfaceVariant = Color(0xFFF0F0F0), onSurfaceVariant = Color(0xFF222222),
        surfaceContainerLow = Color(0xFFFAFAFA), surfaceContainer = Color(0xFFF2F2F2),
        outline = Color(0xFF111111), error = Color(0xFFB00020), onError = Color.White
    ) else darkColorScheme(
        primary = Color.White, onPrimary = Color.Black,
        primaryContainer = Color.White, onPrimaryContainer = Color.Black,
        secondary = Color(0xFFFFE08A), background = Color.Black, onBackground = Color.White,
        surface = Color.Black, onSurface = Color.White,
        surfaceVariant = Color(0xFF1A1A1A), onSurfaceVariant = Color(0xFFEEEEEE),
        surfaceContainerLow = Color(0xFF0A0A0A), surfaceContainer = Color(0xFF161616),
        outline = Color.White, error = Color(0xFFFF8A80), onError = Color.Black
    )
}

@Composable
fun StylePicker(selected: String, persian: Boolean, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        UiStyle.entries.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { style ->
                    val sel = style.key == selected
                    val look = lookFor(style, style.forcedDark == true, Accent.VIOLET)
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { onSelect(style.key) }
                            .padding(12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            look.swatches.forEach { c ->
                                Box(Modifier.size(18.dp).clip(CircleShape).background(c).border(0.5.dp, Color.Black.copy(alpha = 0.15f), CircleShape))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(if (persian) style.fa else style.en, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(if (persian) style.hintFa else style.hintEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
