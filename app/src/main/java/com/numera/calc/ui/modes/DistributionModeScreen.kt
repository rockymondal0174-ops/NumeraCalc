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
import com.numera.calc.ui.theme.LocalNumeraColors

@Composable
fun DistributionModeScreen(
    settings: CalcSettings,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val c = LocalNumeraColors.current

    var distType by remember { mutableStateOf(DistributionType.NORMAL_PD) }
    var isListMode by remember { mutableStateOf(false) }

    // Inputs
    var singleX by remember { mutableStateOf("1.96") }
    var listInput by remember { mutableStateOf("0, 1, 2, 3") }
    var lowerText by remember { mutableStateOf("-1.96") }
    var upperText by remember { mutableStateOf("1.96") }
    var muText by remember { mutableStateOf("0") }
    var sigmaText by remember { mutableStateOf("1") }
    var areaText by remember { mutableStateOf("0.95") }
    var invTail by remember { mutableStateOf(InvNormalTail.LEFT) }
    var binomNText by remember { mutableStateOf("10") }
    var binomPText by remember { mutableStateOf("0.5") }
    var lambdaText by remember { mutableStateOf("3.5") }

    var results by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    fun compute() {
        error = null
        try {
            val out = mutableListOf<Pair<String, String>>()
            when (distType) {
                DistributionType.NORMAL_PD -> {
                    val mu = muText.trim().toDouble(); val sig = sigmaText.trim().toDouble()
                    val xs = if (isListMode) parseDoubleList(listInput) else listOf(singleX.trim().toDouble())
                    xs.forEach { x ->
                        val p = DistributionEngine.normalPdf(x, mu, sig)
                        out.add("x=${FormatEngine.formatDouble(x, settings)}" to FormatEngine.formatDouble(p, settings))
                    }
                }
                DistributionType.NORMAL_CD -> {
                    val mu = muText.trim().toDouble(); val sig = sigmaText.trim().toDouble()
                    if (!isListMode) {
                        val lo = lowerText.trim().toDouble(); val hi = upperText.trim().toDouble()
                        val p = DistributionEngine.normalCdf(lo, hi, mu, sig)
                        out.add("P($lo ≤ X ≤ $hi)" to FormatEngine.formatDouble(p, settings))
                    } else {
                        val xs = parseDoubleList(listInput)
                        xs.forEach { hi ->
                            val p = DistributionEngine.standardNormalCdf((hi - mu) / sig)
                            out.add("P(X ≤ ${FormatEngine.formatDouble(hi, settings)})" to FormatEngine.formatDouble(p, settings))
                        }
                    }
                }
                DistributionType.INVERSE_NORMAL -> {
                    val mu = muText.trim().toDouble(); val sig = sigmaText.trim().toDouble()
                    val areas = if (isListMode) parseDoubleList(listInput) else listOf(areaText.trim().toDouble())
                    areas.forEach { a ->
                        val xs = DistributionEngine.inverseNormal(a, mu, sig, invTail)
                        val formatted = xs.joinToString(", ") { FormatEngine.formatDouble(it, settings) }
                        out.add("Area=$a (${invTail.label})" to formatted)
                    }
                }
                DistributionType.BINOMIAL_PD -> {
                    val n = binomNText.trim().toInt(); val p = binomPText.trim().toDouble()
                    val ks = if (isListMode) parseIntList(listInput) else listOf(singleX.trim().toDouble().toInt())
                    ks.forEach { k ->
                        out.add("P(X = $k)" to FormatEngine.formatDouble(DistributionEngine.binomialPdf(k, n, p), settings))
                    }
                }
                DistributionType.BINOMIAL_CD -> {
                    val n = binomNText.trim().toInt(); val p = binomPText.trim().toDouble()
                    val ks = if (isListMode) parseIntList(listInput) else listOf(singleX.trim().toDouble().toInt())
                    ks.forEach { k ->
                        out.add("P(X ≤ $k)" to FormatEngine.formatDouble(DistributionEngine.binomialCdf(k, n, p), settings))
                    }
                }
                DistributionType.POISSON_PD -> {
                    val lam = lambdaText.trim().toDouble()
                    val ks = if (isListMode) parseIntList(listInput) else listOf(singleX.trim().toDouble().toInt())
                    ks.forEach { k ->
                        out.add("P(X = $k)" to FormatEngine.formatDouble(DistributionEngine.poissonPdf(k, lam), settings))
                    }
                }
                DistributionType.POISSON_CD -> {
                    val lam = lambdaText.trim().toDouble()
                    val ks = if (isListMode) parseIntList(listInput) else listOf(singleX.trim().toDouble().toInt())
                    ks.forEach { k ->
                        out.add("P(X ≤ $k)" to FormatEngine.formatDouble(DistributionEngine.poissonCdf(k, lam), settings))
                    }
                }
            }
            results = out
        } catch (e: Exception) {
            error = e.message ?: "Distribution Error"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.chassisBg)
            .padding(horizontal = 6.dp)
    ) {
        ModeTopBar(CalcMode.DISTRIBUTION, settings, onOpenHome, onOpenSettings)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Distribution selector strip
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DistributionType.entries.forEach { dt ->
                    val sel = dt == distType
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) c.shiftAmber else c.keySciBg)
                            .clickable { distType = dt; results = emptyList(); error = null }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(dt.label, color = if (sel) c.chassisBg else c.keyNumberText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Single vs List input toggle
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(false to "Single Value (Var)", true to "List Input (x₁, x₂, ...)").forEach { (listFlag, label) ->
                    val sel = isListMode == listFlag
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) c.keyOpBg else c.keySciBg)
                            .border(1.dp, if (sel) c.shiftAmber else c.dpadBorder, RoundedCornerShape(8.dp))
                            .clickable { isListMode = listFlag; results = emptyList() }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = c.keyNumberText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Parameter fields per distribution
            when (distType) {
                DistributionType.NORMAL_PD, DistributionType.NORMAL_CD, DistributionType.INVERSE_NORMAL -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NumField("Mean μ", muText, { muText = it }, Modifier.weight(1f))
                        NumField("Std Dev σ", sigmaText, { sigmaText = it }, Modifier.weight(1f))
                    }
                    if (distType == DistributionType.NORMAL_CD && !isListMode) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NumField("Lower", lowerText, { lowerText = it }, Modifier.weight(1f))
                            NumField("Upper", upperText, { upperText = it }, Modifier.weight(1f))
                        }
                    } else if (distType == DistributionType.INVERSE_NORMAL) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            InvNormalTail.entries.forEach { t ->
                                val sel = t == invTail
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (sel) c.shiftAmber else c.keySciBg)
                                        .clickable { invTail = t }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Tail: ${t.label}", color = if (sel) c.chassisBg else c.keyNumberText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (!isListMode) NumField("Area (0 < p < 1)", areaText, { areaText = it }, Modifier.fillMaxWidth())
                    } else if (!isListMode) {
                        NumField("x", singleX, { singleX = it }, Modifier.fillMaxWidth())
                    }
                }
                DistributionType.BINOMIAL_PD, DistributionType.BINOMIAL_CD -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NumField("Trials N", binomNText, { binomNText = it }, Modifier.weight(1f))
                        NumField("Prob p (0..1)", binomPText, { binomPText = it }, Modifier.weight(1f))
                    }
                    if (!isListMode) NumField("x (Successes)", singleX, { singleX = it }, Modifier.fillMaxWidth())
                }
                DistributionType.POISSON_PD, DistributionType.POISSON_CD -> {
                    NumField("Mean λ (> 0)", lambdaText, { lambdaText = it }, Modifier.fillMaxWidth())
                    if (!isListMode) NumField("x (Events)", singleX, { singleX = it }, Modifier.fillMaxWidth())
                }
            }

            if (isListMode) {
                OutlinedTextField(
                    value = listInput,
                    onValueChange = { listInput = it },
                    label = { Text(if (distType == DistributionType.INVERSE_NORMAL) "Areas (comma-separated)" else "Values x (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                )
            }

            Button(
                onClick = ::compute,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg)
            ) { Text("COMPUTE ${distType.label.uppercase()}", fontWeight = FontWeight.Bold) }

            if (error != null) Text(error!!, color = c.errorText, fontFamily = FontFamily.Monospace, fontSize = 13.sp)

            if (results.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.lcdBg)
                        .border(2.dp, c.lcdBorder, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(distType.label.uppercase(), color = c.lcdSubtleInk, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    results.forEach { (lhs, rhs) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(lhs, color = c.lcdSubtleInk, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                            Text(rhs, color = c.lcdInk, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    val c = LocalNumeraColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 10.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
    )
}

private fun parseDoubleList(s: String): List<Double> {
    val items = s.split(",", ";", " ").mapNotNull { it.trim().takeIf { t -> t.isNotEmpty() }?.toDouble() }
    if (items.isEmpty()) throw IllegalArgumentException("Enter at least one number in the list")
    return items
}

private fun parseIntList(s: String): List<Int> {
    val items = s.split(",", ";", " ").mapNotNull { it.trim().takeIf { t -> t.isNotEmpty() }?.toDouble()?.toInt() }
    if (items.isEmpty()) throw IllegalArgumentException("Enter at least one integer in the list")
    return items
}
