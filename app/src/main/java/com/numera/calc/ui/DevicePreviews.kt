package com.numera.calc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.numera.calc.model.CalcThemeMode
import com.numera.calc.ui.components.CalculatorKeypad
import com.numera.calc.ui.components.KeypadScaleMetrics
import com.numera.calc.ui.theme.LocalNumeraColors
import com.numera.calc.ui.theme.NumeraCalcTheme

@Preview(name = "Small Phone 5.5 inch (360x640)", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
fun PreviewSmallPhone55() {
    PreviewShell(KeypadScaleMetrics(31.dp, 34.dp, 40.dp, 86.dp, 3.dp), CalcThemeMode.CLASSIC_LCD)
}

@Preview(name = "Tall Phone 20:9 (412x915)", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
fun PreviewTallPhone20x9() {
    PreviewShell(KeypadScaleMetrics(40.dp, 44.dp, 53.dp, 104.dp, 5.dp), CalcThemeMode.DARK_OLED)
}

@Preview(name = "Android Tablet (800x1280)", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
fun PreviewAndroidTablet() {
    PreviewShell(KeypadScaleMetrics(40.dp, 44.dp, 53.dp, 104.dp, 5.dp), CalcThemeMode.CLASSIC_LCD, tablet = true)
}

@Composable
private fun PreviewShell(metrics: KeypadScaleMetrics, mode: CalcThemeMode, tablet: Boolean = false) {
    NumeraCalcTheme(mode = mode) {
        val c = LocalNumeraColors.current
        Box(
            modifier = Modifier.fillMaxSize().background(c.chassisBg),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(modifier = if (tablet) Modifier.width(540.dp) else Modifier.fillMaxWidth()) {
                CalculatorKeypad(shiftActive = false, metrics = metrics, onAction = {})
            }
        }
    }
}
