package com.numera.calc.ui.modes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import com.numera.calc.engine.*
import com.numera.calc.model.CalcMode
import com.numera.calc.model.CalcSettings
import androidx.compose.ui.graphics.Color
import com.numera.calc.ui.components.*
import com.numera.calc.ui.theme.LocalNumeraColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class EditableStatRow(val x: String, val y: String = "", val freq: String = "1")

@Composable
fun StatisticsModeScreen(
    settings: CalcSettings,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCatalog: () -> Unit = {},
    onLaunchGrapher: (GraphPlotRequest) -> Unit = {}
) {
    val c = LocalNumeraColors.current
    val scope = rememberCoroutineScope()

    var isTwoVar by remember { mutableStateOf(false) }
    var useFreq by remember { mutableStateOf(false) }
    var selectedModel by remember { mutableStateOf(RegressionModel.LINEAR) }

    val rows = remember {
        mutableStateListOf(
            EditableStatRow("1", "2.1", "1"),
            EditableStatRow("2", "3.9", "1"),
            EditableStatRow("3", "6.2", "1"),
            EditableStatRow("4", "8.0", "1"),
            EditableStatRow("5", "10.1", "1")
        )
    }

    var oneVarResult by remember { mutableStateOf<OneVarStats?>(null) }
    var regResult by remember { mutableStateOf<RegressionResult?>(null) }
    var predXInput by remember { mutableStateOf("") }
    var predYInput by remember { mutableStateOf("") }
    var predOutput by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var showTools by remember { mutableStateOf(false) }

    fun plotScatterAndFit() {
        val pts = rows.mapNotNull { r ->
            val xv = r.x.trim().toDoubleOrNull() ?: return@mapNotNull null
            val yv = if (isTwoVar) r.y.trim().toDoubleOrNull() ?: return@mapNotNull null else 0.0
            GraphPoint(xv, yv)
        }
        if (pts.isEmpty()) return
        val minX = pts.minOf { it.x } - 1.5
        val maxX = pts.maxOf { it.x } + 1.5
        val minY = (pts.minOf { it.y } - 1.5).coerceAtMost(-1.0)
        val maxY = (pts.maxOf { it.y } + 1.5).coerceAtLeast(1.0)
        val fitSeries = regResult?.let { reg ->
            listOf(GraphSeries(reg.model.label, Color(0xFF4FD1C5)) { x -> runCatching { reg.predictY(x) }.getOrNull() })
        } ?: emptyList()
        onLaunchGrapher(
            GraphPlotRequest(
                title = if (regResult != null) "Scatter + ${regResult!!.model.label} Fit" else "Statistics Scatter Plot",
                series = fitSeries,
                scatterPoints = pts,
                initialXRange = minX..maxX,
                initialYRange = minY..maxY
            )
        )
    }

    fun calculate() {
        scope.launch {
            error = null; predOutput = null
            try {
                val points = rows.mapNotNull { r ->
                    if (r.x.isBlank()) return@mapNotNull null
                    val xv = r.x.trim().toDouble()
                    val yv = if (isTwoVar) r.y.trim().toDouble() else 0.0
                    val fv = if (useFreq) r.freq.trim().toDouble() else 1.0
                    StatDataPoint(xv, yv, fv)
                }
                val (ov, reg) = withContext(Dispatchers.Default) {
                    val o = StatisticsEngine.computeOneVar(points)
                    val rg = if (isTwoVar) StatisticsEngine.computeRegression(points, selectedModel) else null
                    o to rg
                }
                oneVarResult = ov
                regResult = reg
            } catch (e: Exception) {
                error = e.message ?: "Statistics Error"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.chassisBg)
            .padding(horizontal = 6.dp)
    ) {
        ModeTopBar(CalcMode.STATISTICS, settings, onOpenHome, onOpenSettings, onOpenCatalog, { showTools = true })

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Mode & Freq Toggles
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(false to "1-Variable", true to "2-Variable & Reg").forEach { (two, label) ->
                    val sel = isTwoVar == two
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) c.shiftAmber else c.keySciBg)
                            .clickable { isTwoVar = two; regResult = null }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (sel) c.chassisBg else c.keyNumberText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (useFreq) c.keyOpBg else c.keySciBg)
                        .border(1.dp, if (useFreq) c.shiftAmber else c.dpadBorder, RoundedCornerShape(8.dp))
                        .clickable { useFreq = !useFreq }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(if (useFreq) "Freq: ON" else "Freq: OFF", color = c.keyNumberText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // 7 Regression Model Selector when in 2-Var mode
            if (isTwoVar) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    RegressionModel.entries.forEach { m ->
                        val sel = m == selectedModel
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (sel) c.keyOpBg else c.keySciBg)
                                .border(1.dp, if (sel) c.shiftAmber else c.dpadBorder, RoundedCornerShape(7.dp))
                                .clickable { selectedModel = m }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("${m.label} (${m.formula})", color = c.keyNumberText, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            // Editable Data Table
            rows.forEachIndexed { idx, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${idx + 1}", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(18.dp))
                    OutlinedTextField(
                        value = row.x,
                        onValueChange = { rows[idx] = row.copy(x = it) },
                        label = { Text("x", fontSize = 9.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                    )
                    if (isTwoVar) {
                        OutlinedTextField(
                            value = row.y,
                            onValueChange = { rows[idx] = row.copy(y = it) },
                            label = { Text("y", fontSize = 9.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                        )
                    }
                    if (useFreq) {
                        OutlinedTextField(
                            value = row.freq,
                            onValueChange = { rows[idx] = row.copy(freq = it) },
                            label = { Text("Freq", fontSize = 9.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(0.75f),
                            textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                        )
                    }
                    Text(
                        text = "✕",
                        color = c.errorText,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clickable { if (rows.size > 1) rows.removeAt(idx) }
                            .padding(horizontal = 4.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { rows.add(EditableStatRow("", "", "1")) },
                    modifier = Modifier.weight(1f)
                ) { Text("+ Add Row", color = c.shiftAmber, fontSize = 12.sp) }
                Button(
                    onClick = ::calculate,
                    modifier = Modifier.weight(1.4f),
                    colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg)
                ) { Text("CALCULATE", fontWeight = FontWeight.Bold) }
            }

            if (error != null) Text(error!!, color = c.errorText, fontSize = 12.5.sp, fontFamily = FontFamily.Monospace)

            // 1-Var Results LCD Card
            oneVarResult?.let { st ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.lcdBg)
                        .border(2.dp, c.lcdBorder, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("1-VARIABLE STATISTICS & 5-NUMBER SUMMARY", color = c.lcdSubtleInk, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    StatPairRow("n", st.n, "x̄", st.mean, settings)
                    StatPairRow("Σx", st.sumX, "Σx²", st.sumX2, settings)
                    StatPairRow("σ² (Pop)", st.popVariance, "σx (Pop)", st.popStdDev, settings)
                    if (st.sampleVariance != null && st.sampleStdDev != null) {
                        StatPairRow("s² (Samp)", st.sampleVariance, "sx (Samp)", st.sampleStdDev, settings)
                    }
                    HorizontalDivider(color = c.lcdBorder, modifier = Modifier.padding(vertical = 3.dp))
                    Text(
                        text = "min=${FormatEngine.formatDouble(st.min, settings)} | Q1=${FormatEngine.formatDouble(st.q1, settings)} | Med=${FormatEngine.formatDouble(st.median, settings)} | Q3=${FormatEngine.formatDouble(st.q3, settings)} | max=${FormatEngine.formatDouble(st.max, settings)}",
                        color = c.lcdInk,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Regression & Estimators Card
            regResult?.let { reg ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.lcdBg)
                        .border(2.dp, c.lcdBorder, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("${reg.model.label.uppercase()} REGRESSION (${reg.model.formula})", color = c.lcdSubtleInk, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    Text("a = ${FormatEngine.formatDouble(reg.a, settings)}", color = c.lcdInk, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text("b = ${FormatEngine.formatDouble(reg.b, settings)}", color = c.lcdInk, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    reg.c?.let {
                        Text("c = ${FormatEngine.formatDouble(it, settings)}", color = c.lcdInk, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    Text(
                        text = "r = ${reg.r?.let { FormatEngine.formatDouble(it, settings) } ?: "—"}   |   R² = ${FormatEngine.formatDouble(reg.rSquared, settings)}",
                        color = c.lcdCursor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Prediction Estimators x̂ and ŷ
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = predXInput, onValueChange = { predXInput = it }, label = { Text("Given x → ŷ") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                    )
                    Button(
                        onClick = {
                            predOutput = runCatching {
                                val xVal = predXInput.trim().toDouble()
                                "ŷ(${FormatEngine.formatDouble(xVal, settings)}) = ${FormatEngine.formatDouble(reg.predictY(xVal), settings)}"
                            }.getOrElse { it.message ?: "Error" }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.keyOpBg)
                    ) { Text("ŷ", fontWeight = FontWeight.Bold) }

                    OutlinedTextField(
                        value = predYInput, onValueChange = { predYInput = it }, label = { Text("Given y → x̂") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                    )
                    Button(
                        onClick = {
                            predOutput = runCatching {
                                val yVal = predYInput.trim().toDouble()
                                val xs = reg.predictX(yVal).joinToString(", ") { FormatEngine.formatDouble(it, settings) }
                                "x̂(${FormatEngine.formatDouble(yVal, settings)}) = $xs"
                            }.getOrElse { it.message ?: "Error" }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.keyOpBg)
                    ) { Text("x̂", fontWeight = FontWeight.Bold) }
                }

                predOutput?.let {
                    Text(it, color = c.shiftAmber, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                OutlinedButton(onClick = ::plotScatterAndFit, modifier = Modifier.fillMaxWidth()) {
                    Text("📈 PLOT SCATTER & REGRESSION CURVE", color = c.shiftAmber, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                }
            }
        }
    }

    if (showTools) {
        ContextToolsBottomSheet(
            mode = CalcMode.STATISTICS,
            actions = listOf(
                ContextToolAction("sort_asc", "Sort Data Ascending (by x)", "Order dataset rows from lowest to highest x", "SORT ↑"),
                ContextToolAction("sort_desc", "Sort Data Descending (by x)", "Order dataset rows from highest to lowest x", "SORT ↓"),
                ContextToolAction("toggle_var", "Toggle 1-Var / 2-Var Regression", "Switch between univariate and paired regression", if (isTwoVar) "1-VAR" else "2-VAR"),
                ContextToolAction("plot", "Plot Scatter & Regression in 2D Grapher", "Interactive pinch-zoom scatter & trendline", "GRAPH"),
                ContextToolAction("recalc", "Recalculate Statistics", "Compute summary & active regression model", "CALC")
            ),
            onSelectAction = { id ->
                when (id) {
                    "sort_asc" -> {
                        val sorted = rows.sortedBy { it.x.trim().toDoubleOrNull() ?: Double.MAX_VALUE }
                        rows.clear(); rows.addAll(sorted)
                    }
                    "sort_desc" -> {
                        val sorted = rows.sortedByDescending { it.x.trim().toDoubleOrNull() ?: Double.MIN_VALUE }
                        rows.clear(); rows.addAll(sorted)
                    }
                    "toggle_var" -> { isTwoVar = !isTwoVar; regResult = null }
                    "plot" -> { calculate(); plotScatterAndFit() }
                    "recalc" -> calculate()
                }
            },
            onDismiss = { showTools = false }
        )
    }
}

@Composable
private fun StatPairRow(l1: String, v1: Double, l2: String, v2: Double, settings: CalcSettings) {
    val c = LocalNumeraColors.current
    Row(modifier = Modifier.fillMaxWidth()) {
        Text("$l1 = ${FormatEngine.formatDouble(v1, settings)}", color = c.lcdInk, fontSize = 12.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
        Text("$l2 = ${FormatEngine.formatDouble(v2, settings)}", color = c.lcdInk, fontSize = 12.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
    }
}
