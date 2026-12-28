package com.numera.calc.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.numera.calc.model.CalcThemeMode

data class NumeraColors(
    val chassisBg: Color,
    val lcdBg: Color,
    val lcdBorder: Color,
    val lcdInk: Color,
    val lcdSubtleInk: Color,
    val lcdCursor: Color,
    val statusBadgeBg: Color,
    val statusBadgeText: Color,
    val shiftAmber: Color,
    val keyNumberBg: Color,
    val keyNumberText: Color,
    val keySciBg: Color,
    val keySciText: Color,
    val keyOpBg: Color,
    val keyOpText: Color,
    val keyActionBg: Color,
    val keyActionText: Color,
    val keyExeBg: Color,
    val keyExeText: Color,
    val dpadBg: Color,
    val dpadBorder: Color,
    val errorText: Color
)

val ClassicLcdPalette = NumeraColors(
    chassisBg = Color(0xFF1F242B),
    lcdBg = Color(0xFFC8D6C0),
    lcdBorder = Color(0xFF455046),
    lcdInk = Color(0xFF111914),
    lcdSubtleInk = Color(0xFF3E4E42),
    lcdCursor = Color(0xFF0A4F3C),
    statusBadgeBg = Color(0xFF1A251D),
    statusBadgeText = Color(0xFFC8D6C0),
    shiftAmber = Color(0xFFF5A623),
    keyNumberBg = Color(0xFF343C46),
    keyNumberText = Color(0xFFF7F9FC),
    keySciBg = Color(0xFF262C34),
    keySciText = Color(0xFFE1E7EF),
    keyOpBg = Color(0xFF2D4356),
    keyOpText = Color(0xFFFFFFFF),
    keyActionBg = Color(0xFF9E3B33),
    keyActionText = Color(0xFFFFFFFF),
    keyExeBg = Color(0xFF237A57),
    keyExeText = Color(0xFFFFFFFF),
    dpadBg = Color(0xFF2B323C),
    dpadBorder = Color(0xFF495463),
    errorText = Color(0xFF8B1E1E)
)

val DarkOledPalette = NumeraColors(
    chassisBg = Color(0xFF0D1014),
    lcdBg = Color(0xFF151A22),
    lcdBorder = Color(0xFF283242),
    lcdInk = Color(0xFFECF3FF),
    lcdSubtleInk = Color(0xFF8B9BB4),
    lcdCursor = Color(0xFF4FD1C5),
    statusBadgeBg = Color(0xFF2B3648),
    statusBadgeText = Color(0xFF4FD1C5),
    shiftAmber = Color(0xFFFFB74D),
    keyNumberBg = Color(0xFF202630),
    keyNumberText = Color(0xFFF5F8FF),
    keySciBg = Color(0xFF161B23),
    keySciText = Color(0xFFC5D0E0),
    keyOpBg = Color(0xFF1C304A),
    keyOpText = Color(0xFF81C7FF),
    keyActionBg = Color(0xFF7A2828),
    keyActionText = Color(0xFFFFD6D6),
    keyExeBg = Color(0xFF0E6B5B),
    keyExeText = Color(0xFFE6FFF9),
    dpadBg = Color(0xFF1B212B),
    dpadBorder = Color(0xFF313C4E),
    errorText = Color(0xFFFF7A7A)
)

val LocalNumeraColors = staticCompositionLocalOf { ClassicLcdPalette }

@Composable
fun NumeraCalcTheme(
    mode: CalcThemeMode,
    content: @Composable () -> Unit
) {
    val palette = when (mode) {
        CalcThemeMode.CLASSIC_LCD -> ClassicLcdPalette
        CalcThemeMode.DARK_OLED -> DarkOledPalette
    }
    CompositionLocalProvider(LocalNumeraColors provides palette) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                background = palette.chassisBg,
                surface = palette.keySciBg,
                primary = palette.keyExeBg,
                secondary = palette.shiftAmber
            ),
            content = content
        )
    }
}
