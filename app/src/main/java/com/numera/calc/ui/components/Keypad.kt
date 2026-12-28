package com.numera.calc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numera.calc.ui.theme.LocalNumeraColors

enum class KeyStyle { NUMBER, SCIENTIFIC, OPERATOR, ACTION, EXE, SHIFT }

enum class KeyAction {
    SHIFT, HOME, SETTINGS, CATALOG, TOOLS, ANGLE_CYCLE, VARS, FUNCS, FORMAT, BACK,
    DPAD_UP, DPAD_DOWN, DPAD_LEFT, DPAD_RIGHT, DPAD_OK,
    FRACTION, SQRT, NTH_ROOT, SQUARE, POWER, RECIPROCAL,
    LOG10, LN, LOG_BASE, EXP_E, TEN_POW,
    SIN, COS, TAN, ASIN, ACOS, ATAN,
    LPAREN, RPAREN, SIGMA, PRODUCT, INTEGRAL, DERIVATIVE, FACTORIAL, ABS,
    VAR_X, VAR_Y, PI, EULER, NPR, NCR, PERCENT, SCI_10X,
    D0, D1, D2, D3, D4, D5, D6, D7, D8, D9, DOT,
    PLUS, MINUS, MUL, DIV, NEG,
    DEL, AC, ANS, EXE, STO
}

data class KeySpec(
    val primaryLabel: String,
    val primaryAction: KeyAction,
    val shiftLabel: String = "",
    val shiftAction: KeyAction? = null,
    val style: KeyStyle = KeyStyle.SCIENTIFIC
)

data class KeypadScaleMetrics(
    val utilHeight: Dp = 36.dp,
    val sciHeight: Dp = 40.dp,
    val numHeight: Dp = 48.dp,
    val dpadSize: Dp = 98.dp,
    val rowSpacing: Dp = 4.dp
)

@Composable
fun CalculatorKeypad(
    shiftActive: Boolean,
    metrics: KeypadScaleMetrics = KeypadScaleMetrics(),
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    fun dispatch(spec: KeySpec) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val act = if (shiftActive && spec.shiftAction != null) spec.shiftAction else spec.primaryAction
        onAction(act)
    }

    fun dispatchRaw(action: KeyAction) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onAction(action)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(metrics.rowSpacing)
    ) {
        // Top Utility Cluster (HOME, CATALOG, TOOLS, SHIFT, VAR, BACK) + D-Pad
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(metrics.rowSpacing)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DualKey(KeySpec("SHIFT", KeyAction.SHIFT, style = KeyStyle.SHIFT), shiftActive, metrics.utilHeight, Modifier.weight(1f)) { dispatchRaw(KeyAction.SHIFT) }
                    DualKey(KeySpec("HOME", KeyAction.HOME, "SET", KeyAction.SETTINGS, KeyStyle.OPERATOR), shiftActive, metrics.utilHeight, Modifier.weight(1f)) { dispatch(it) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DualKey(KeySpec("CAT", KeyAction.CATALOG, "VAR", KeyAction.VARS, KeyStyle.OPERATOR), shiftActive, metrics.utilHeight, Modifier.weight(1f)) { dispatch(it) }
                    DualKey(KeySpec("BACK", KeyAction.BACK, "D/R/G", KeyAction.ANGLE_CYCLE), shiftActive, metrics.utilHeight, Modifier.weight(1f)) { dispatch(it) }
                }
            }

            DPadCluster(
                size = metrics.dpadSize,
                onUp = { dispatchRaw(KeyAction.DPAD_UP) },
                onDown = { dispatchRaw(KeyAction.DPAD_DOWN) },
                onLeft = { dispatchRaw(KeyAction.DPAD_LEFT) },
                onRight = { dispatchRaw(KeyAction.DPAD_RIGHT) },
                onOk = { dispatchRaw(KeyAction.DPAD_OK) }
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(metrics.rowSpacing)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DualKey(KeySpec("TOOLS", KeyAction.TOOLS, "STO", KeyAction.STO, KeyStyle.OPERATOR), shiftActive, metrics.utilHeight, Modifier.weight(1f)) { dispatch(it) }
                    DualKey(KeySpec("f(x)", KeyAction.FUNCS, "VAR", KeyAction.VARS), shiftActive, metrics.utilHeight, Modifier.weight(1f)) { dispatch(it) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DualKey(KeySpec("x", KeyAction.VAR_X, "y", KeyAction.VAR_Y), shiftActive, metrics.utilHeight, Modifier.weight(1f)) { dispatch(it) }
                    DualKey(KeySpec("FORMAT", KeyAction.FORMAT, "%", KeyAction.PERCENT, KeyStyle.OPERATOR), shiftActive, metrics.utilHeight, Modifier.weight(1f)) { dispatch(it) }
                }
            }
        }

        // Scientific Grid (3 rows x 6 keys)
        val sciRows = listOf(
            listOf(
                KeySpec("a/b", KeyAction.FRACTION, "x⁻¹", KeyAction.RECIPROCAL),
                KeySpec("√□", KeyAction.SQRT, "ⁿ√□", KeyAction.NTH_ROOT),
                KeySpec("x²", KeyAction.SQUARE, "x□", KeyAction.POWER),
                KeySpec("x□", KeyAction.POWER, "10□", KeyAction.TEN_POW),
                KeySpec("log", KeyAction.LOG10, "logₐb", KeyAction.LOG_BASE),
                KeySpec("ln", KeyAction.LN, "e□", KeyAction.EXP_E)
            ),
            listOf(
                KeySpec("(−)", KeyAction.NEG, "abs", KeyAction.ABS),
                KeySpec("sin", KeyAction.SIN, "sin⁻¹", KeyAction.ASIN),
                KeySpec("cos", KeyAction.COS, "cos⁻¹", KeyAction.ACOS),
                KeySpec("tan", KeyAction.TAN, "tan⁻¹", KeyAction.ATAN),
                KeySpec("(", KeyAction.LPAREN, "nPr", KeyAction.NPR),
                KeySpec(")", KeyAction.RPAREN, "nCr", KeyAction.NCR)
            ),
            listOf(
                KeySpec("∫dx", KeyAction.INTEGRAL, "d/dx", KeyAction.DERIVATIVE),
                KeySpec("Σ", KeyAction.SIGMA, "∏", KeyAction.PRODUCT),
                KeySpec("x!", KeyAction.FACTORIAL, "π", KeyAction.PI),
                KeySpec("π", KeyAction.PI, "e", KeyAction.EULER),
                KeySpec("logₐb", KeyAction.LOG_BASE, "ⁿ√□", KeyAction.NTH_ROOT),
                KeySpec("VAR", KeyAction.VARS, "STO", KeyAction.STO)
            )
        )

        sciRows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { spec ->
                    DualKey(spec, shiftActive, metrics.sciHeight, Modifier.weight(1f)) { dispatch(it) }
                }
            }
        }

        // Main Numeric & Operator Pad (4 rows x 5 keys)
        val numRows = listOf(
            listOf(
                KeySpec("7", KeyAction.D7, style = KeyStyle.NUMBER),
                KeySpec("8", KeyAction.D8, style = KeyStyle.NUMBER),
                KeySpec("9", KeyAction.D9, style = KeyStyle.NUMBER),
                KeySpec("DEL", KeyAction.DEL, style = KeyStyle.ACTION),
                KeySpec("AC", KeyAction.AC, style = KeyStyle.ACTION)
            ),
            listOf(
                KeySpec("4", KeyAction.D4, style = KeyStyle.NUMBER),
                KeySpec("5", KeyAction.D5, style = KeyStyle.NUMBER),
                KeySpec("6", KeyAction.D6, style = KeyStyle.NUMBER),
                KeySpec("×", KeyAction.MUL, "nPr", KeyAction.NPR, style = KeyStyle.OPERATOR),
                KeySpec("÷", KeyAction.DIV, "nCr", KeyAction.NCR, style = KeyStyle.OPERATOR)
            ),
            listOf(
                KeySpec("1", KeyAction.D1, style = KeyStyle.NUMBER),
                KeySpec("2", KeyAction.D2, style = KeyStyle.NUMBER),
                KeySpec("3", KeyAction.D3, style = KeyStyle.NUMBER),
                KeySpec("+", KeyAction.PLUS, style = KeyStyle.OPERATOR),
                KeySpec("−", KeyAction.MINUS, style = KeyStyle.OPERATOR)
            ),
            listOf(
                KeySpec("0", KeyAction.D0, style = KeyStyle.NUMBER),
                KeySpec(".", KeyAction.DOT, style = KeyStyle.NUMBER),
                KeySpec("×10ˣ", KeyAction.SCI_10X, "π", KeyAction.PI, style = KeyStyle.NUMBER),
                KeySpec("Ans", KeyAction.ANS, "%", KeyAction.PERCENT, style = KeyStyle.SCIENTIFIC),
                KeySpec("EXE", KeyAction.EXE, "≈", KeyAction.FORMAT, style = KeyStyle.EXE)
            )
        )

        numRows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEach { spec ->
                    DualKey(spec, shiftActive, metrics.numHeight, Modifier.weight(1f)) { dispatch(it) }
                }
            }
        }
    }
}

@Composable
private fun DualKey(
    spec: KeySpec,
    shiftActive: Boolean,
    height: Dp,
    modifier: Modifier = Modifier,
    onClick: (KeySpec) -> Unit
) {
    val c = LocalNumeraColors.current
    val bgColor = when (spec.style) {
        KeyStyle.NUMBER -> c.keyNumberBg
        KeyStyle.SCIENTIFIC -> c.keySciBg
        KeyStyle.OPERATOR -> c.keyOpBg
        KeyStyle.ACTION -> c.keyActionBg
        KeyStyle.EXE -> c.keyExeBg
        KeyStyle.SHIFT -> if (shiftActive) c.shiftAmber else c.keySciBg
    }
    val fgColor = when (spec.style) {
        KeyStyle.NUMBER -> c.keyNumberText
        KeyStyle.SCIENTIFIC -> c.keySciText
        KeyStyle.OPERATOR -> c.keyOpText
        KeyStyle.ACTION -> c.keyActionText
        KeyStyle.EXE -> c.keyExeText
        KeyStyle.SHIFT -> if (shiftActive) c.chassisBg else c.shiftAmber
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (spec.shiftLabel.isNotEmpty()) {
            Text(
                text = spec.shiftLabel,
                color = if (shiftActive) c.shiftAmber else c.shiftAmber.copy(alpha = 0.78f),
                fontSize = 8.5.sp,
                fontWeight = if (shiftActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        } else {
            Spacer(modifier = Modifier.height(11.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(8.dp))
                .background(bgColor)
                .border(
                    width = if (shiftActive && spec.shiftAction != null) 1.dp else 0.5.dp,
                    color = if (shiftActive && spec.shiftAction != null) c.shiftAmber.copy(alpha = 0.65f)
                    else Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(8.dp)
                )
                .clickable { onClick(spec) },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = spec.primaryLabel,
                color = fgColor,
                fontSize = if (spec.style == KeyStyle.NUMBER || spec.style == KeyStyle.OPERATOR) 15.5.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
private fun DPadCluster(
    size: Dp,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onOk: () -> Unit
) {
    val c = LocalNumeraColors.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(c.dpadBg)
            .border(1.5.dp, c.dpadBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.align(Alignment.TopCenter).size(38.dp, 26.dp).clickable { onUp() }, Alignment.Center) {
            Text("▲", color = c.keySciText, fontSize = 10.sp)
        }
        Box(Modifier.align(Alignment.BottomCenter).size(38.dp, 26.dp).clickable { onDown() }, Alignment.Center) {
            Text("▼", color = c.keySciText, fontSize = 10.sp)
        }
        Box(Modifier.align(Alignment.CenterStart).size(26.dp, 38.dp).clickable { onLeft() }, Alignment.Center) {
            Text("◀", color = c.keySciText, fontSize = 10.sp)
        }
        Box(Modifier.align(Alignment.CenterEnd).size(26.dp, 38.dp).clickable { onRight() }, Alignment.Center) {
            Text("▶", color = c.keySciText, fontSize = 10.sp)
        }
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(c.keyOpBg).border(1.dp, c.dpadBorder, CircleShape).clickable { onOk() },
            Alignment.Center
        ) {
            Text("OK", color = c.keyOpText, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}
