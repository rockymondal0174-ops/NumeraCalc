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
import com.numera.calc.engine.*
import com.numera.calc.model.CalcMode
import com.numera.calc.model.CalcSettings
import androidx.compose.ui.graphics.Color
import com.numera.calc.ui.components.*
import com.numera.calc.ui.theme.LocalNumeraColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class EquationSubMode(val label: String) {
    SIMULTANEOUS("Simultaneous"),
    POLYNOMIAL("Polynomial"),
    NUMERIC("Numeric Solver")
}

@Composable
fun EquationModeScreen(
    settings: CalcSettings,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCatalog: () -> Unit = {},
    onLaunchGrapher: (GraphPlotRequest) -> Unit = {}
) {
    val c = LocalNumeraColors.current
    var subMode by remember { mutableStateOf(EquationSubMode.SIMULTANEOUS) }
    var showTools by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.chassisBg)
            .padding(horizontal = 6.dp)
    ) {
        ModeTopBar(CalcMode.EQUATION, settings, onOpenHome, onOpenSettings, onOpenCatalog, { showTools = true })

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EquationSubMode.entries.forEach { tab ->
                val selected = tab == subMode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) c.shiftAmber else c.keySciBg)
                        .clickable { subMode = tab }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (selected) c.chassisBg else c.keyNumberText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (subMode) {
                EquationSubMode.SIMULTANEOUS -> SimultaneousSolverPane(settings)
                EquationSubMode.POLYNOMIAL -> PolynomialSolverPane(settings, onLaunchGrapher)
                EquationSubMode.NUMERIC -> NumericSolverPane(settings, onLaunchGrapher)
            }
        }
    }
    if (showTools) {
        ContextToolsBottomSheet(
            mode = CalcMode.EQUATION,
            actions = listOf(
                ContextToolAction("sim", "Simultaneous Linear (2–4 Unknowns)", "Gaussian elimination with partial pivoting", "SIMUL"),
                ContextToolAction("poly", "Polynomial Solver (Degree 2–4)", "Real/complex roots + vertex & 2D plot", "POLY"),
                ContextToolAction("num", "Numeric Solver (Newton / Brent)", "Solve any arbitrary equation LHS = RHS", "SOLVE")
            ),
            onSelectAction = { id ->
                subMode = when (id) {
                    "sim" -> EquationSubMode.SIMULTANEOUS
                    "poly" -> EquationSubMode.POLYNOMIAL
                    else -> EquationSubMode.NUMERIC
                }
            },
            onDismiss = { showTools = false }
        )
    }
}

@Composable
private fun SimultaneousSolverPane(settings: CalcSettings) {
    val c = LocalNumeraColors.current
    val scope = rememberCoroutineScope()
    var unknowns by remember { mutableIntStateOf(2) }
    val varLabels = listOf("x", "y", "z", "w")
    val coeffs = remember(unknowns) {
        mutableStateListOf<MutableList<String>>().apply {
            repeat(unknowns) { r ->
                add(MutableList(unknowns + 1) { col -> if (col == r) "1" else "0" })
            }
        }
    }
    var result by remember { mutableStateOf<LinearSystemResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Text("System Size (Unknowns)", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (2..4).forEach { n ->
            val sel = n == unknowns
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (sel) c.keyOpBg else c.keySciBg)
                    .border(1.dp, if (sel) c.shiftAmber else c.dpadBorder, RoundedCornerShape(8.dp))
                    .clickable { unknowns = n; result = null; error = null }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("$n Unknowns", color = c.keyNumberText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    Text("Enter coefficients for a₁x + a₂y + ... = c", color = c.keySciText, fontSize = 12.sp)

    for (r in 0 until unknowns) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (col in 0..unknowns) {
                val label = if (col < unknowns) varLabels[col] else "="
                OutlinedTextField(
                    value = coeffs[r][col],
                    onValueChange = { v ->
                        val updatedRow = coeffs[r].toMutableList()
                        updatedRow[col] = v
                        coeffs[r] = updatedRow
                    },
                    label = { Text(label, fontSize = 10.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                )
            }
        }
    }

    Button(
        onClick = {
            scope.launch {
                error = null
                try {
                    val aMat = List(unknowns) { r -> List(unknowns) { col -> coeffs[r][col].trim().toDouble() } }
                    val bVec = List(unknowns) { r -> coeffs[r][unknowns].trim().toDouble() }
                    result = withContext(Dispatchers.Default) {
                        EquationSolver.solveLinearSystem(aMat, bVec)
                    }
                } catch (e: Exception) {
                    error = e.message ?: "Invalid coefficients"
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg)
    ) {
        Text("SOLVE SYSTEM", fontWeight = FontWeight.Bold)
    }

    if (error != null) {
        Text(error!!, color = c.errorText, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
    }

    result?.let { res ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(c.lcdBg)
                .border(2.dp, c.lcdBorder, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            when (res) {
                is LinearSystemResult.NoSolution -> {
                    Text("No Solution (Inconsistent System)", color = c.errorText, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 15.sp)
                }
                is LinearSystemResult.InfiniteSolutions -> {
                    Text("Infinite Solutions (Dependent System)", color = c.lcdInk, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 15.sp)
                }
                is LinearSystemResult.Unique -> {
                    Text("Unique Solution:", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    res.values.forEachIndexed { i, v ->
                        Text(
                            text = "${varLabels[i]} = ${FormatEngine.formatDouble(v, settings)}",
                            color = c.lcdInk,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PolynomialSolverPane(settings: CalcSettings, onLaunchGrapher: (GraphPlotRequest) -> Unit) {
    val c = LocalNumeraColors.current
    val scope = rememberCoroutineScope()
    var degree by remember { mutableIntStateOf(2) }
    val labels = listOf("a", "b", "c", "d", "e")
    val coeffs = remember(degree) {
        mutableStateListOf<String>().apply {
            when (degree) {
                2 -> addAll(listOf("1", "-5", "6"))
                3 -> addAll(listOf("1", "-6", "11", "-6"))
                else -> addAll(listOf("1", "0", "-5", "0", "4"))
            }
        }
    }
    var result by remember { mutableStateOf<PolynomialResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (2..4).forEach { d ->
            val sel = d == degree
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (sel) c.keyOpBg else c.keySciBg)
                    .border(1.dp, if (sel) c.shiftAmber else c.dpadBorder, RoundedCornerShape(8.dp))
                    .clickable { degree = d; result = null; error = null }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Degree $d", color = c.keyNumberText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    val formulaHint = when (degree) {
        2 -> "ax² + bx + c = 0"
        3 -> "ax³ + bx² + cx + d = 0"
        else -> "ax⁴ + bx³ + cx² + dx + e = 0"
    }
    Text(formulaHint, color = c.shiftAmber, fontSize = 13.sp, fontFamily = FontFamily.Monospace)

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
                    result = withContext(Dispatchers.Default) { EquationSolver.solvePolynomial(parsed) }
                } catch (e: Exception) {
                    error = e.message ?: "Invalid polynomial"
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg)
    ) {
        Text("SOLVE POLYNOMIAL", fontWeight = FontWeight.Bold)
    }

    if (error != null) Text(error!!, color = c.errorText, fontSize = 13.sp, fontFamily = FontFamily.Monospace)

    result?.let { res ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(c.lcdBg)
                .border(2.dp, c.lcdBorder, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text("Roots (Real & Complex):", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            res.roots.forEachIndexed { idx, root ->
                Text(
                    text = "x${idx + 1} = ${ComplexEngine.format(root, settings.complexResultMode, settings)}",
                    color = c.lcdInk,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            if (res.extrema.isNotEmpty()) {
                HorizontalDivider(color = c.lcdBorder, modifier = Modifier.padding(vertical = 4.dp))
                Text("Vertex / Local Extrema:", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                res.extrema.forEach { pt ->
                    Text(
                        text = "${pt.label}: (${FormatEngine.formatDouble(pt.x, settings)}, ${FormatEngine.formatDouble(pt.y, settings)})",
                        color = c.lcdInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    val parsed = coeffs.mapNotNull { it.trim().toDoubleOrNull() }
                    if (parsed.size >= 2) {
                        val rootMarkers = res.roots.filter { it.isReal(1e-6) }.map {
                            GraphPoint(it.re, 0.0, "Root", Color(0xFFFF6B6B))
                        }
                        val extMarkers = res.extrema.map {
                            GraphPoint(it.x, it.y, it.label, Color(0xFFFFB74D))
                        }
                        onLaunchGrapher(
                            GraphPlotRequest(
                                title = "Polynomial P(x) (Deg $degree)",
                                series = listOf(
                                    GraphSeries("P(x)", Color(0xFF4FD1C5)) { x ->
                                        var acc = 0.0
                                        for (coef in parsed) acc = acc * x + coef
                                        acc
                                    }
                                ),
                                highlightMarkers = rootMarkers + extMarkers
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("📈 PLOT P(x) & ROOTS IN 2D GRAPHER", color = c.lcdCursor, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun NumericSolverPane(settings: CalcSettings, onLaunchGrapher: (GraphPlotRequest) -> Unit) {
    val c = LocalNumeraColors.current
    val scope = rememberCoroutineScope()
    var equation by remember { mutableStateOf("A = P*(1+r)^t") }
    val detectedVars = remember(equation) { EquationSolver.extractVariables(equation) }
    var targetVar by remember(detectedVars) { mutableStateOf(detectedVars.lastOrNull() ?: "x") }
    val varInputs = remember { mutableStateMapOf("A" to "1500", "P" to "1000", "r" to "0.08", "t" to "5") }
    var initialGuess by remember { mutableStateOf("1") }
    var result by remember { mutableStateOf<NumericSolveResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    OutlinedTextField(
        value = equation,
        onValueChange = { equation = it; result = null; error = null },
        label = { Text("Equation (LHS = RHS)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, color = c.keyNumberText)
    )

    if (detectedVars.isNotEmpty()) {
        Text("Select Variable to Solve For:", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            detectedVars.forEach { v ->
                val sel = v == targetVar
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) c.shiftAmber else c.keySciBg)
                        .clickable { targetVar = v }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(v, color = if (sel) c.chassisBg else c.keyNumberText, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            }
        }

        val knowns = detectedVars.filter { it != targetVar }
        if (knowns.isNotEmpty()) {
            Text("Known Variable Values:", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            knowns.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { v ->
                        OutlinedTextField(
                            value = varInputs[v] ?: "1",
                            onValueChange = { varInputs[v] = it },
                            label = { Text("$v =") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                        )
                    }
                }
            }
        }
    }

    OutlinedTextField(
        value = initialGuess,
        onValueChange = { initialGuess = it },
        label = { Text("Initial Guess for $targetVar") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, color = c.keyNumberText)
    )

    Button(
        onClick = {
            scope.launch {
                error = null
                try {
                    val knownMap = detectedVars.filter { it != targetVar }.associateWith { v ->
                        (varInputs[v] ?: "0").trim().toDouble()
                    }
                    val guess = initialGuess.trim().toDoubleOrNull() ?: 1.0
                    result = withContext(Dispatchers.Default) {
                        EquationSolver.solveNumericEquation(equation, targetVar, knownMap, guess, settings.angleUnit)
                    }
                } catch (e: Exception) {
                    error = e.message ?: "Could not solve equation"
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg)
    ) {
        Text("SOLVE FOR $targetVar", fontWeight = FontWeight.Bold)
    }

    if (error != null) Text(error!!, color = c.errorText, fontSize = 13.sp, fontFamily = FontFamily.Monospace)

    result?.let { res ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(c.lcdBg)
                .border(2.dp, c.lcdBorder, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${res.targetVar} = ${FormatEngine.formatDouble(res.root, settings)}",
                color = c.lcdInk,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "L − R = ${FormatEngine.formatDouble(res.residual, settings)}  (${res.methodUsed})",
                color = c.lcdSubtleInk,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            OutlinedButton(
                onClick = {
                    val sides = equation.split("=")
                    val lhs = sides[0].trim()
                    val rhs = if (sides.size >= 2) sides[1].trim() else "0"
                    val knownMap = detectedVars.filter { it != targetVar }.associateWith { v ->
                        (varInputs[v] ?: "0").trim().toDoubleOrNull() ?: 0.0
                    }
                    val span = kotlin.math.max(5.0, kotlin.math.abs(res.root) * 1.5)
                    onLaunchGrapher(
                        GraphPlotRequest(
                            title = "f($targetVar) = ($lhs) − ($rhs)",
                            series = listOf(
                                GraphSeries("L−R", Color(0xFF4FD1C5)) { x ->
                                    runCatching {
                                        val m = knownMap + (targetVar to x)
                                        EquationSolver.evaluateFormulaString(lhs, m, settings.angleUnit) -
                                            EquationSolver.evaluateFormulaString(rhs, m, settings.angleUnit)
                                    }.getOrNull()
                                }
                            ),
                            highlightMarkers = listOf(GraphPoint(res.root, 0.0, "$targetVar*", Color(0xFFFFB74D))),
                            initialXRange = (res.root - span)..(res.root + span)
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("📈 PLOT RESIDUAL & ROOT", color = c.lcdCursor, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            }
        }
    }
}
