package com.numera.calc.ui.modes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import com.numera.calc.model.CalcMode
import com.numera.calc.model.CalcSettings
import androidx.compose.ui.graphics.Color
import com.numera.calc.ui.components.ContextToolAction
import com.numera.calc.ui.components.ContextToolsBottomSheet
import com.numera.calc.ui.components.GraphPlotRequest
import com.numera.calc.ui.components.GraphSeries
import com.numera.calc.ui.theme.LocalNumeraColors

private data class TableRowData(
    val xText: String,
    val fxText: String,
    val gxText: String
)

@Composable
fun TableModeScreen(
    settings: CalcSettings,
    initialFx: String,
    initialGx: String,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCatalog: () -> Unit = {},
    onLaunchGrapher: (GraphPlotRequest) -> Unit = {}
) {
    val c = LocalNumeraColors.current
    var fxExpr by remember { mutableStateOf(initialFx.ifBlank { "x^2 - 2*x" }) }
    var gxExpr by remember { mutableStateOf(initialGx) }
    var startText by remember { mutableStateOf("-2") }
    var endText by remember { mutableStateOf("5") }
    var stepText by remember { mutableStateOf("1") }
    var error by remember { mutableStateOf<String?>(null) }
    var showTools by remember { mutableStateOf(false) }

    fun launchPlot() {
        val lo = startText.trim().toDoubleOrNull() ?: -5.0
        val hi = endText.trim().toDoubleOrNull() ?: 5.0
        val xMin = minOf(lo, hi)
        val xMax = maxOf(lo, hi).let { if (it <= xMin) xMin + 10.0 else it }
        val series = buildList {
            if (fxExpr.isNotBlank()) {
                add(GraphSeries("f(x)", Color(0xFF4FD1C5)) { x ->
                    runCatching { EquationSolver.evaluateFormulaString(fxExpr, mapOf("x" to x), settings.angleUnit) }.getOrNull()
                })
            }
            if (gxExpr.isNotBlank()) {
                add(GraphSeries("g(x)", Color(0xFFFFB74D)) { x ->
                    runCatching { EquationSolver.evaluateFormulaString(gxExpr, mapOf("x" to x), settings.angleUnit) }.getOrNull()
                })
            }
        }
        onLaunchGrapher(
            GraphPlotRequest(
                title = "f(x) = $fxExpr" + if (gxExpr.isNotBlank()) " , g(x) = $gxExpr" else "",
                series = series,
                initialXRange = xMin..xMax,
                initialYRange = -10.0..10.0
            )
        )
    }

    val rows = remember { mutableStateListOf<TableRowData>() }

    fun evalRow(xVal: Double): TableRowData {
        val fx = runCatching {
            FormatEngine.formatDouble(
                EquationSolver.evaluateFormulaString(fxExpr, mapOf("x" to xVal), settings.angleUnit),
                settings
            )
        }.getOrElse { "Err" }
        val gx = if (gxExpr.isBlank()) "—" else runCatching {
            FormatEngine.formatDouble(
                EquationSolver.evaluateFormulaString(gxExpr, mapOf("x" to xVal), settings.angleUnit),
                settings
            )
        }.getOrElse { "Err" }
        return TableRowData(FormatEngine.formatDouble(xVal, settings), fx, gx)
    }

    fun generateTable() {
        error = null
        val start = startText.trim().toDoubleOrNull()
        val end = endText.trim().toDoubleOrNull()
        val step = stepText.trim().toDoubleOrNull()
        if (start == null || end == null || step == null || step == 0.0) {
            error = "Enter valid Start, End, and non-zero Step"
            return
        }
        if ((end > start && step < 0) || (end < start && step > 0)) {
            error = "Step direction does not move from Start to End"
            return
        }
        val count = (kotlin.math.abs((end - start) / step)).toInt() + 1
        if (count > 300) {
            error = "Table capped at 300 rows (requested $count)"
            return
        }
        rows.clear()
        for (i in 0 until count) {
            val x = start + i * step
            rows.add(evalRow(x))
        }
    }

    LaunchedEffect(Unit) { generateTable() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.chassisBg)
            .padding(horizontal = 8.dp)
    ) {
        ModeTopBar(CalcMode.TABLE, settings, onOpenHome, onOpenSettings, onOpenCatalog, { showTools = true })

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = fxExpr,
                    onValueChange = { fxExpr = it },
                    label = { Text("f(x)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                )
                OutlinedTextField(
                    value = gxExpr,
                    onValueChange = { gxExpr = it },
                    label = { Text("g(x) optional") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = startText, onValueChange = { startText = it }, label = { Text("Start") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                )
                OutlinedTextField(
                    value = endText, onValueChange = { endText = it }, label = { Text("End") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                )
                OutlinedTextField(
                    value = stepText, onValueChange = { stepText = it }, label = { Text("Step") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                )
                Button(
                    onClick = { generateTable() },
                    colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    Text("GO", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (error != null) {
            Text(error!!, color = c.errorText, fontSize = 12.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(vertical = 4.dp))
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Tap any x cell to edit live:", color = c.lcdSubtleInk, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
            TextButton(onClick = ::launchPlot, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                Text("📈 PLOT 2D GRAPH", color = c.shiftAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Table Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(c.keyOpBg)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text("x (edit)", color = c.shiftAmber, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("f(x)", color = c.keyOpText, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("g(x)", color = c.keyOpText, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 12.sp, modifier = Modifier.weight(1f))
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                .background(c.lcdBg)
                .border(1.5.dp, c.lcdBorder, RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
        ) {
            itemsIndexed(rows) { idx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (idx % 2 == 0) c.lcdBg else c.lcdBorder.copy(alpha = 0.10f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = row.xText,
                        onValueChange = { newX ->
                            val parsed = newX.trim().toDoubleOrNull()
                            rows[idx] = if (parsed != null) {
                                val rec = evalRow(parsed)
                                rec.copy(xText = newX)
                            } else {
                                row.copy(xText = newX, fxText = "…", gxText = "…")
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).padding(end = 6.dp),
                        textStyle = LocalTextStyle.current.copy(
                            color = c.lcdInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                    Text(row.fxText, color = c.lcdInk, fontFamily = FontFamily.Monospace, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(row.gxText, color = c.lcdInk, fontFamily = FontFamily.Monospace, fontSize = 13.sp, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (showTools) {
        ContextToolsBottomSheet(
            mode = CalcMode.TABLE,
            actions = listOf(
                ContextToolAction("plot", "Plot f(x) & g(x) in 2D Grapher", "Pinch-to-zoom & pan interactive graph", "GRAPH"),
                ContextToolAction("reset_range", "Reset Table Range (-5 to 5, Step 1)", "Restore default viewing interval", "RANGE")
            ),
            onSelectAction = { id ->
                when (id) {
                    "plot" -> launchPlot()
                    "reset_range" -> { startText = "-5"; endText = "5"; stepText = "1"; generateTable() }
                }
            },
            onDismiss = { showTools = false }
        )
    }
}
