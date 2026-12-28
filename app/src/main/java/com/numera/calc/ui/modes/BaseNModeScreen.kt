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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numera.calc.engine.BaseNEngine
import com.numera.calc.engine.NumberBase
import com.numera.calc.model.CalcMode
import com.numera.calc.model.CalcSettings
import com.numera.calc.ui.theme.LocalNumeraColors

@Composable
fun BaseNModeScreen(
    settings: CalcSettings,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val c = LocalNumeraColors.current
    val haptics = LocalHapticFeedback.current
    var activeBase by remember { mutableStateOf(NumberBase.DEC) }
    var expr by remember { mutableStateOf("") }
    var currentValue by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    fun evaluate() {
        error = null
        try {
            currentValue = BaseNEngine.evaluate(expr, activeBase)
        } catch (e: Exception) {
            error = e.message ?: "Base-N Error"
        }
    }

    fun switchBase(newBase: NumberBase) {
        if (expr.isNotBlank()) {
            runCatching { currentValue = BaseNEngine.evaluate(expr, activeBase) }
        }
        activeBase = newBase
        expr = BaseNEngine.formatValue(currentValue, newBase).replace(" ", "")
        error = null
    }

    fun press(token: String) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        error = null
        when (token) {
            "AC" -> { expr = ""; currentValue = 0 }
            "DEL" -> if (expr.isNotEmpty()) expr = expr.dropLast(1)
            "EXE" -> evaluate()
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
        ModeTopBar(CalcMode.BASE_N, settings, onOpenHome, onOpenSettings)

        // Base Selector Row
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NumberBase.entries.forEach { base ->
                val sel = base == activeBase
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) c.shiftAmber else c.keySciBg)
                        .clickable { switchBase(base) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = base.label,
                        color = if (sel) c.chassisBg else c.keyNumberText,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // LCD Readout showing active expression + live 32-bit signed conversions across all 4 bases
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.lcdBg)
                .border(2.dp, c.lcdBorder, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("32-BIT SIGNED TWO'S COMPLEMENT [${activeBase.label}]", color = c.lcdSubtleInk, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Text(
                    text = expr.ifEmpty { "0" },
                    color = c.lcdInk,
                    fontSize = 20.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )
            }

            if (error != null) {
                Text(error!!, color = c.errorText, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BaseReadoutLine("HEX", BaseNEngine.formatValue(currentValue, NumberBase.HEX), activeBase == NumberBase.HEX)
                    BaseReadoutLine("DEC", BaseNEngine.formatValue(currentValue, NumberBase.DEC), activeBase == NumberBase.DEC)
                    BaseReadoutLine("OCT", BaseNEngine.formatValue(currentValue, NumberBase.OCT), activeBase == NumberBase.OCT)
                    BaseReadoutLine("BIN", BaseNEngine.formatValue(currentValue, NumberBase.BIN), activeBase == NumberBase.BIN)
                }
            }
        }

        // Bitwise Logic Row
        val bitwiseKeys = listOf(
            "AND" to " AND ", "OR" to " OR ", "XOR" to " XOR ",
            "XNOR" to " XNOR ", "NOT" to "NOT ", "Neg" to "NEG "
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            bitwiseKeys.forEach { (label, tok) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(c.keyOpBg)
                        .clickable { press(tok) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = c.keyOpText, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Dynamic A-F Hex Key Row (Enabled ONLY in HEX mode)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf("A", "B", "C", "D", "E", "F").forEach { hexKey ->
                val enabled = BaseNEngine.isDigitValidForBase(hexKey, activeBase)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .alpha(if (enabled) 1f else 0.28f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (enabled) c.keySciBg else c.chassisBg)
                        .border(1.dp, if (enabled) c.shiftAmber.copy(alpha = 0.6f) else c.dpadBorder, RoundedCornerShape(7.dp))
                        .clickable(enabled = enabled) { press(hexKey) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(hexKey, color = c.shiftAmber, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            }
        }

        // Numeric & Arithmetic Grid with dynamic disabling for invalid digits (e.g., 2-9 in BIN, 8-9 in OCT)
        val grid = listOf(
            listOf("7", "8", "9", "DEL", "AC"),
            listOf("4", "5", "6", "×", "÷"),
            listOf("1", "2", "3", "+", "−"),
            listOf("0", "(", ")", "EXE")
        )
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(4.dp)) {
            grid.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { key ->
                        val enabled = BaseNEngine.isDigitValidForBase(key, activeBase)
                        val bg = when (key) {
                            "EXE" -> c.keyExeBg
                            "DEL", "AC" -> c.keyActionBg
                            "+", "−", "×", "÷" -> c.keyOpBg
                            else -> c.keyNumberBg
                        }
                        Box(
                            modifier = Modifier
                                .weight(if (key == "EXE") 2f else 1f)
                                .height(46.dp)
                                .alpha(if (enabled) 1f else 0.28f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .clickable(enabled = enabled) { press(key) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(key, color = c.keyNumberText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BaseReadoutLine(label: String, value: String, highlight: Boolean) {
    val c = LocalNumeraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (highlight) c.lcdCursor else c.lcdSubtleInk,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = value,
            color = if (highlight) c.lcdInk else c.lcdSubtleInk,
            fontSize = if (label == "BIN") 10.5.sp else 13.sp,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
    }
}
