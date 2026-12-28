package com.numera.calc.ui.modes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numera.calc.engine.EquationSolver
import com.numera.calc.engine.FormatEngine
import com.numera.calc.engine.InequalityOp
import com.numera.calc.engine.InequalityResult
import com.numera.calc.model.CalcMode
import com.numera.calc.model.CalcSettings
import androidx.compose.ui.graphics.Color
import com.numera.calc.ui.components.*
import com.numera.calc.ui.theme.LocalNumeraColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun InequalityModeScreen(
    settings: CalcSettings,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCatalog: () -> Unit = {},
    onLaunchGrapher: (GraphPlotRequest) -> Unit = {}
) {
    val c = LocalNumeraColors.current
    val scope = rememberCoroutineScope()
    var degree by remember { mutableIntStateOf(3) }
    var op by remember { mutableStateOf(InequalityOp.LT) }
    val labels = listOf("a", "b", "c", "d", "e")
    val coeffs = remember(degree) {
        mutableStateListOf<String>().apply {
            when (degree) {
                2 -> addAll(listOf("1", "-1", "-6"))
                3 -> addAll(listOf("1", "-2", "-5", "6")) // roots -2, 1, 3
                else -> addAll(listOf("1", "0", "-5", "0", "4"))
            }
        }
    }
    var result by remember { mutableStateOf<InequalityResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.chassisBg)
            .padding(horizontal = 6.dp)
    ) {
        ModeTopBar(CalcMode.INEQUALITY, settings, onOpenHome, onOpenSettings, onOpenCatalog, null)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (2..4).forEach { d ->
                    val sel = d == degree
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) c.keyOpBg else c.keySciBg)
                            .border(1.dp, if (sel) c.shiftAmber else c.dpadBorder, RoundedCornerShape(8.dp))
                            .clickable { degree = d; result = null }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Degree $d", color = c.keyNumberText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InequalityOp.entries.forEach { item ->
                    val sel = item == op
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) c.shiftAmber else c.keySciBg)
                            .clickable { op = item; result = null }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "P(x) ${item.symbol}",
                            color = if (sel) c.chassisBg else c.keyNumberText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (i in 0..degree) {
                    OutlinedTextField(
                        value = coeffs[i],
                        onValueChange = { coeffs[i] = it },
                        label = { Text(labels[i], fontSize = 10.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                    )
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        error = null
                        try {
                            val parsed = coeffs.map { it.trim().toDouble() }
                            result = withContext(Dispatchers.Default) {
                                EquationSolver.solveInequality(parsed, op, settings)
                            }
                        } catch (e: Exception) {
                            error = e.message ?: "Invalid polynomial"
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg)
            ) {
                Text("SOLVE INEQUALITY", fontWeight = FontWeight.Bold)
            }

            if (error != null) Text(error!!, color = c.errorText, fontFamily = FontFamily.Monospace)

            result?.let { res ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.lcdBg)
                        .border(2.dp, c.lcdBorder, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Solution Set:", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text(
                        text = res.solutionText,
                        color = c.lcdInk,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    if (res.realRoots.isNotEmpty()) {
                        Text(
                            text = "Real Roots: " + res.realRoots.joinToString(", ") { FormatEngine.formatDouble(it, settings) },
                            color = c.lcdSubtleInk,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    HorizontalDivider(color = c.lcdBorder)
                    Text("Sign-Chart Intervals:", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    res.signChart.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (row.satisfies) c.lcdCursor.copy(alpha = 0.16f) else c.lcdBg)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(row.rangeLabel, color = c.lcdInk, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                            Text(
                                text = "Sign: ${row.sampleSign}  ${if (row.satisfies) "✓" else "✗"}",
                                color = if (row.satisfies) c.lcdCursor else c.lcdSubtleInk,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val parsed = coeffs.mapNotNull { it.trim().toDoubleOrNull() }
                            if (parsed.size >= 2) {
                                onLaunchGrapher(
                                    GraphPlotRequest(
                                        title = "Inequality P(x) ${op.symbol}",
                                        series = listOf(
                                            GraphSeries("P(x)", Color(0xFF4FD1C5)) { x ->
                                                var acc = 0.0
                                                for (coef in parsed) acc = acc * x + coef
                                                acc
                                            }
                                        ),
                                        highlightMarkers = res.realRoots.map { GraphPoint(it, 0.0, "Root", Color(0xFFFFB74D)) }
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("📈 PLOT P(x) IN 2D GRAPHER", color = c.lcdCursor, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                }
            }
        }
    }
}
