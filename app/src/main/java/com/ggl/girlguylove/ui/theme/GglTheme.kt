package com.ggl.girlguylove.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ggl.girlguylove.domain.ThemeChoice
import com.ggl.girlguylove.domain.UserRole

@Immutable
data class GglPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val primary: Color,
    val secondary: Color,
    val goldAccent: Color,
    val ecoGreen: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val borderGlow: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
    // Proposal 3 (Leonida Tropical Twilight) + Proposal 5 (Vice Street Pop) tokens
    val twilightTop: Color,
    val twilightMid: Color,
    val sunsetGlow: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val bannerStart: Color,
    val bannerEnd: Color,
    val progressStart: Color,
    val progressEnd: Color,
    val coinProgressStart: Color,
    val coinProgressEnd: Color,
    val inkOutline: Color = Color(0xFF090412)
) {
    val accentBrush: Brush
        get() = Brush.horizontalGradient(listOf(gradientStart, gradientEnd))

    val twilightBgBrush: Brush
        get() = Brush.verticalGradient(listOf(twilightTop, twilightMid, background))

    val cardBrush: Brush
        get() = Brush.verticalGradient(listOf(cardTop, cardBottom))

    val bannerBrush: Brush
        get() = Brush.horizontalGradient(listOf(bannerStart, bannerEnd))

    val progressBannerBrush: Brush
        get() = Brush.horizontalGradient(listOf(progressStart, progressEnd))

    val coinBannerBrush: Brush
        get() = Brush.horizontalGradient(listOf(coinProgressStart, coinProgressEnd))

    val ctaBrush: Brush
        get() = Brush.horizontalGradient(listOf(gradientStart, gradientEnd))
}

object GglPalettes {
    val ViceSkyBlue = GglPalette(
        background = Color(0xFF0E1328),
        surface = Color(0xFF192140),
        surfaceElevated = Color(0xFF232B52),
        primary = Color(0xFF6EC6FF),
        secondary = Color(0xFF38BDF8),
        goldAccent = Color(0xFFFFD166),
        ecoGreen = Color(0xFF10B981),
        textPrimary = Color(0xFFF3F8FF),
        textMuted = Color(0xFFA9BDDB),
        borderGlow = Color(0xFF6EC6FF),
        gradientStart = Color(0xFF72D6FF),
        gradientEnd = Color(0xFFFF85C0),
        twilightTop = Color(0xFF1F1646),
        twilightMid = Color(0xFF161A3A),
        sunsetGlow = Color(0xFFFF85C0),
        cardTop = Color(0xFF23254B),
        cardBottom = Color(0xFF161530),
        bannerStart = Color(0xFF72D6FF),
        bannerEnd = Color(0xFFFFA6C9),
        progressStart = Color(0xFF7AD7FF),
        progressEnd = Color(0xFFF5A9B8),
        coinProgressStart = Color(0xFFFFD97D),
        coinProgressEnd = Color(0xFFFFA570)
    )

    val VicePink = GglPalette(
        background = Color(0xFF170B22),
        surface = Color(0xFF2D1536),
        surfaceElevated = Color(0xFF3D1C42),
        primary = Color(0xFFFF7EB9),
        secondary = Color(0xFF72D6FF),
        goldAccent = Color(0xFFFFD166),
        ecoGreen = Color(0xFF10B981),
        textPrimary = Color(0xFFFFF4FA),
        textMuted = Color(0xFFE0B4CE),
        borderGlow = Color(0xFFFF7EB9),
        gradientStart = Color(0xFFFF88B8),
        gradientEnd = Color(0xFFFFAE74),
        twilightTop = Color(0xFF3A163D),
        twilightMid = Color(0xFF271232),
        sunsetGlow = Color(0xFFFF8E6E),
        cardTop = Color(0xFF3A1B3E),
        cardBottom = Color(0xFF1F0F29),
        bannerStart = Color(0xFFFF78B4),
        bannerEnd = Color(0xFFFFB27D),
        progressStart = Color(0xFF72CEFF),
        progressEnd = Color(0xFFFF72B6),
        coinProgressStart = Color(0xFFFFDC73),
        coinProgressEnd = Color(0xFFFF8C7A)
    )

    val ViceDuo = GglPalette(
        background = Color(0xFF130E26),
        surface = Color(0xFF221840),
        surfaceElevated = Color(0xFF2E2054),
        primary = Color(0xFFC78DFF),
        secondary = Color(0xFF72D6FF),
        goldAccent = Color(0xFFFFD166),
        ecoGreen = Color(0xFF10B981),
        textPrimary = Color(0xFFF8F4FF),
        textMuted = Color(0xFFBBAEDB),
        borderGlow = Color(0xFFC78DFF),
        gradientStart = Color(0xFF72D6FF),
        gradientEnd = Color(0xFFFF7EB9),
        twilightTop = Color(0xFF2D164B),
        twilightMid = Color(0xFF1D1339),
        sunsetGlow = Color(0xFFFF7EB9),
        cardTop = Color(0xFF311F52),
        cardBottom = Color(0xFF191130),
        bannerStart = Color(0xFF72D6FF),
        bannerEnd = Color(0xFFFF88C6),
        progressStart = Color(0xFF7CD3FF),
        progressEnd = Color(0xFFD58BFF),
        coinProgressStart = Color(0xFFFFD875),
        coinProgressEnd = Color(0xFFFF8DA1)
    )

    val NeonSunset = GglPalette(
        background = Color(0xFF140B24),
        surface = Color(0xFF23153D),
        surfaceElevated = Color(0xFF321D4C),
        primary = Color(0xFFFF4DA6),
        secondary = Color(0xFF5EE7FF),
        goldAccent = Color(0xFFFFD166),
        ecoGreen = Color(0xFF10B981),
        textPrimary = Color(0xFFFFF6FC),
        textMuted = Color(0xFFC6B3DE),
        borderGlow = Color(0xFFFF7E5F),
        gradientStart = Color(0xFFFF5E9C),
        gradientEnd = Color(0xFFFFA86A),
        twilightTop = Color(0xFF3B1545),
        twilightMid = Color(0xFF231036),
        sunsetGlow = Color(0xFFFF7B54),
        cardTop = Color(0xFF361C48),
        cardBottom = Color(0xFF1B102E),
        bannerStart = Color(0xFFFFD166),
        bannerEnd = Color(0xFFFF5E9C),
        progressStart = Color(0xFF5EE7FF),
        progressEnd = Color(0xFFFF5E9C),
        coinProgressStart = Color(0xFFFFD66B),
        coinProgressEnd = Color(0xFFFF8364)
    )

    val ViceAmber = GglPalette(
        background = Color(0xFF0E161D),
        surface = Color(0xFF182730),
        surfaceElevated = Color(0xFF233640),
        primary = Color(0xFFFFBE3B),
        secondary = Color(0xFF38DEC9),
        goldAccent = Color(0xFFFFD166),
        ecoGreen = Color(0xFF10B981),
        textPrimary = Color(0xFFFFFAEF),
        textMuted = Color(0xFFA7C7C9),
        borderGlow = Color(0xFFFFBE3B),
        gradientStart = Color(0xFFFFBE3B),
        gradientEnd = Color(0xFFFF785A),
        twilightTop = Color(0xFF2C1E2F),
        twilightMid = Color(0xFF16212A),
        sunsetGlow = Color(0xFFFF884D),
        cardTop = Color(0xFF26313E),
        cardBottom = Color(0xFF121C22),
        bannerStart = Color(0xFFFFD166),
        bannerEnd = Color(0xFFFF7D54),
        progressStart = Color(0xFF38DEC9),
        progressEnd = Color(0xFFFFBE3B),
        coinProgressStart = Color(0xFFFFDF73),
        coinProgressEnd = Color(0xFFFF8C54)
    )

    val ViceEmerald = GglPalette(
        background = Color(0xFF091B18),
        surface = Color(0xFF122C27),
        surfaceElevated = Color(0xFF1B3D36),
        primary = Color(0xFF34D399),
        secondary = Color(0xFF38BDF8),
        goldAccent = Color(0xFFFFD166),
        ecoGreen = Color(0xFF10B981),
        textPrimary = Color(0xFFF0FDF9),
        textMuted = Color(0xFF9DD6C5),
        borderGlow = Color(0xFF34D399),
        gradientStart = Color(0xFF34D399),
        gradientEnd = Color(0xFF38BDF8),
        twilightTop = Color(0xFF152936),
        twilightMid = Color(0xFF0E2321),
        sunsetGlow = Color(0xFF38BDF8),
        cardTop = Color(0xFF173630),
        cardBottom = Color(0xFF0D201D),
        bannerStart = Color(0xFF34D399),
        bannerEnd = Color(0xFF38BDF8),
        progressStart = Color(0xFF38BDF8),
        progressEnd = Color(0xFFFFD166),
        coinProgressStart = Color(0xFFFFD97D),
        coinProgressEnd = Color(0xFF34D399)
    )

    fun resolve(role: UserRole, themeChoice: ThemeChoice): GglPalette = when (themeChoice) {
        ThemeChoice.SKY_BLUE -> ViceSkyBlue
        ThemeChoice.PINK -> VicePink
        ThemeChoice.DUO -> ViceDuo
        ThemeChoice.SUNSET -> NeonSunset
        ThemeChoice.VICE_AMBER -> ViceAmber
        ThemeChoice.AUTO -> when (role) {
            UserRole.GUY -> ViceSkyBlue
            UserRole.GIRL -> VicePink
            UserRole.GAY -> ViceDuo
            UserRole.SINGLE -> NeonSunset
            UserRole.BROMANCE -> ViceAmber
            UserRole.FAMILY -> ViceEmerald
        }
    }
}

val LocalGglPalette = staticCompositionLocalOf { GglPalettes.NeonSunset }

private val GglTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 30.sp,
        letterSpacing = 1.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        letterSpacing = 0.6.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun GglTheme(
    role: UserRole,
    themeChoice: ThemeChoice,
    content: @Composable () -> Unit
) {
    val palette = GglPalettes.resolve(role, themeChoice)
    val colorScheme = darkColorScheme(
        primary = palette.primary,
        onPrimary = Color(0xFF0A0A12),
        secondary = palette.secondary,
        onSecondary = Color(0xFF0A0A12),
        tertiary = palette.goldAccent,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceElevated,
        onSurfaceVariant = palette.textMuted,
        outline = palette.borderGlow.copy(alpha = 0.45f)
    )

    CompositionLocalProvider(LocalGglPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GglTypography,
            content = content
        )
    }
}
