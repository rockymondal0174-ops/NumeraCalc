package com.numera.calc.ui.modes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numera.calc.engine.ComplexEngine
import com.numera.calc.engine.ComplexNumber
import com.numera.calc.engine.FormatEngine
import com.numera.calc.model.CalcMode
import com.numera.calc.model.CalcSettings
import com.numera.calc.model.ComplexResultMode
import com.numera.calc.ui.theme.LocalNumeraColors

@Composable
fun ComplexModeScreen(
    settings: CalcSettings,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val c = LocalNumeraColors.current
    val haptics = LocalHapticFeedback.current
    var expr by remember { mutableStateOf("") }
    var lastResult by remember { mutableStateOf<ComplexNumber?>(null) }
    var displayMode by remember(settings.complexResultMode) { mutableStateOf(settings.complexResultMode) }
    var error by remember { mutableStateOf<String?>(null) }

    fun evaluate() {
        error = null
        try {
            lastResult = ComplexEngine.evaluate(expr, settings.angleUnit, lastResult ?: ComplexNumber.ZERO)
        } catch (e: Exception) {
            error = e.message ?: "Complex Math Error"
        }
    }

    fun press(token: String) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        error = null
        when (token) {
            "AC" -> { expr = ""; lastResult = null }
            "DEL" -> if (expr.isNotEmpty()) expr = expr.dropLast(1)
            "EXE" -> evaluate()
            "FMT" -> displayMode = if (displayMode == ComplexResultMode.RECTANGULAR) ComplexResultMode.POLAR else ComplexResultMode.RECTANGULAR
            else -> expr += token
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.chassisBg)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ModeTopBar(CalcMode.COMPLEX, settings, onOpenHome, onOpenSettings)

        // LCD Display Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.lcdBg)
                .border(2.dp, c.lcdBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("COMPLEX [${displayMode.label}]", color = c.lcdSubtleInk, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Text("Tap FORMAT to toggle a+bi ↔ r∠θ", color = c.lcdSubtleInk, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
            }

            Text(
                text = expr.ifEmpty { "e.g. (3+4i) × 2∠30" },
                color = if (expr.isEmpty()) c.lcdSubtleInk.copy(alpha = 0.55f) else c.lcdInk,
                fontSize = 22.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium
            )

            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                if (error != null) {
                    Text(error!!, color = c.errorText, fontSize = 14.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                } else if (lastResult != null) {
                    val z = lastResult!!
                    Text(
                        text = ComplexEngine.format(z, displayMode, settings),
                        color = c.lcdInk,
                        fontSize = 24.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { press("FMT") }
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "|z|=${FormatEngine.formatDouble(z.modulus, settings)}   arg=${FormatEngine.formatDouble(z.argument(settings.angleUnit), settings)}   z̄=${ComplexEngine.format(z.conjugate(), ComplexResultMode.RECTANGULAR, settings)}",
                        color = c.lcdSubtleInk,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Complex Keypad
        val rows = listOf(
            listOf("i" to "i", "∠" to "∠", "|z|" to "abs(", "arg" to "arg(", "Conj" to "conj("),
            listOf("Re" to "re(", "Im" to "im(", "√" to "sqrt(", "(" to "(", ")" to ")"),
            listOf("7" to "7", "8" to "8", "9" to "9", "DEL" to "DEL", "AC" to "AC"),
            listOf("4" to "4", "5" to "5", "6" to "6", "×" to "×", "÷" to "÷"),
            listOf("1" to "1", "2" to "2", "3" to "3", "+" to "+", "−" to "−"),
            listOf("0" to "0", "." to ".", "^" to "^", "FORMAT" to "FMT", "EXE" to "EXE")
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(4.dp)) {
            rows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (label, tok) ->
                        val bg = when (tok) {
                            "EXE" -> c.keyExeBg
                            "DEL", "AC" -> c.keyActionBg
                            "FMT", "+", "−", "×", "÷", "∠", "i" -> c.keyOpBg
                            else -> if (label.length == 1 && (label[0].isDigit() || label == ".")) c.keyNumberBg else c.keySciBg
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .clickable { press(tok) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = c.keyNumberText, fontSize = if (label.length <= 2) 16.sp else 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
