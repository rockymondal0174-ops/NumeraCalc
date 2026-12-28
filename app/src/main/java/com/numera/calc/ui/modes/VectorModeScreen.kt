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
import com.numera.calc.model.AngleUnit
import com.numera.calc.model.CalcMode
import com.numera.calc.model.CalcSettings
import com.numera.calc.ui.components.ContextToolAction
import com.numera.calc.ui.components.ContextToolsBottomSheet
import com.numera.calc.ui.theme.LocalNumeraColors

@Composable
fun VectorModeScreen(
    settings: CalcSettings,
    vectors: MutableMap<VectorSlot, VectorData>,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCatalog: () -> Unit = {}
) {
    val c = LocalNumeraColors.current

    var showTools by remember { mutableStateOf(false) }

    var editSlot by remember { mutableStateOf(VectorSlot.VCT_A) }
    var leftSlot by remember { mutableStateOf(VectorSlot.VCT_A) }
    var rightSlot by remember { mutableStateOf(VectorSlot.VCT_B) }
    var scalarText by remember { mutableStateOf("2") }

    var resultTitle by remember { mutableStateOf<String?>(null) }
    var resultVector by remember { mutableStateOf<VectorData?>(null) }
    var resultScalar by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun execVector(title: String, op: () -> VectorData) {
        error = null; resultScalar = null
        try {
            val res = op()
            vectors[VectorSlot.VCT_ANS] = res
            resultVector = res
            resultTitle = title
        } catch (e: Exception) {
            error = e.message ?: "Vector Error"
        }
    }

    fun execScalar(title: String, suffix: String = "", op: () -> Double) {
        error = null; resultVector = null
        try {
            val v = op()
            resultScalar = FormatEngine.formatDouble(v, settings) + suffix
            resultTitle = title
        } catch (e: Exception) {
            error = e.message ?: "Vector Error"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.chassisBg)
            .padding(horizontal = 6.dp)
    ) {
        ModeTopBar(CalcMode.VECTOR, settings, onOpenHome, onOpenSettings, onOpenCatalog, { showTools = true })

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Editor section
            Text("Edit Vector (VctA–VctD):", color = c.shiftAmber, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(VectorSlot.VCT_A, VectorSlot.VCT_B, VectorSlot.VCT_C, VectorSlot.VCT_D).forEach { slot ->
                    val sel = slot == editSlot
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (sel) c.keyOpBg else c.keySciBg)
                            .border(1.dp, if (sel) c.shiftAmber else c.dpadBorder, RoundedCornerShape(7.dp))
                            .clickable { editSlot = slot }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(slot.label, color = c.keyNumberText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            val cur = vectors[editSlot]!!
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Dimension:", color = c.keySciText, fontSize = 12.sp)
                listOf(2, 3).forEach { dim ->
                    val sel = cur.dimension == dim
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (sel) c.shiftAmber else c.keySciBg)
                            .clickable { vectors[editSlot] = cur.withDimension(dim) }
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Text("${dim}D", color = if (sel) c.chassisBg else c.keyNumberText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            val compLabels = listOf("i (x)", "j (y)", "k (z)")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until cur.dimension) {
                    var txt by remember(editSlot, cur.dimension, i) {
                        mutableStateOf(FormatEngine.formatDouble(cur.components[i], settings))
                    }
                    OutlinedTextField(
                        value = txt,
                        onValueChange = { v ->
                            txt = v
                            v.trim().toDoubleOrNull()?.let { num ->
                                vectors[editSlot] = vectors[editSlot]!!.withComponent(i, num)
                            }
                        },
                        label = { Text(compLabels[i], fontSize = 10.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                    )
                }
            }

            HorizontalDivider(color = c.dpadBorder)

            // Operations section
            Text("Operand u:", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            VectorSlotRow(leftSlot) { leftSlot = it }
            Text("Operand v:", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            VectorSlotRow(rightSlot) { rightSlot = it }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VctBtn("u · v (Dot)", Modifier.weight(1f)) {
                    execScalar("${leftSlot.label} · ${rightSlot.label}") {
                        VectorEngine.dot(vectors[leftSlot]!!, vectors[rightSlot]!!)
                    }
                }
                VctBtn("u × v (Cross)", Modifier.weight(1f)) {
                    execVector("${leftSlot.label} × ${rightSlot.label}") {
                        VectorEngine.cross(vectors[leftSlot]!!, vectors[rightSlot]!!)
                    }
                }
                VctBtn("Angle(u,v)", Modifier.weight(1f)) {
                    val unitSfx = when (settings.angleUnit) {
                        AngleUnit.DEG -> "°"
                        AngleUnit.RAD -> " rad"
                        AngleUnit.GRAD -> " g"
                    }
                    execScalar("∠(${leftSlot.label}, ${rightSlot.label})", unitSfx) {
                        VectorEngine.angleBetween(vectors[leftSlot]!!, vectors[rightSlot]!!, settings.angleUnit)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VctBtn("|u| (Mag)", Modifier.weight(1f)) {
                    execScalar("|${leftSlot.label}|") { VectorEngine.magnitude(vectors[leftSlot]!!) }
                }
                VctBtn("UnitV(u)", Modifier.weight(1f)) {
                    execVector("UnitV(${leftSlot.label})") { VectorEngine.normalize(vectors[leftSlot]!!) }
                }
                VctBtn("u + v", Modifier.weight(1f)) {
                    execVector("${leftSlot.label} + ${rightSlot.label}") {
                        VectorEngine.add(vectors[leftSlot]!!, vectors[rightSlot]!!)
                    }
                }
                VctBtn("u − v", Modifier.weight(1f)) {
                    execVector("${leftSlot.label} − ${rightSlot.label}") {
                        VectorEngine.subtract(vectors[leftSlot]!!, vectors[rightSlot]!!)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = scalarText,
                    onValueChange = { scalarText = it },
                    label = { Text("Scalar k") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                )
                Button(
                    onClick = {
                        val k = scalarText.trim().toDoubleOrNull()
                        if (k == null) error = "Invalid scalar"
                        else execVector("$k · ${leftSlot.label}") { VectorEngine.scale(k, vectors[leftSlot]!!) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg)
                ) { Text("Scale k·u", fontWeight = FontWeight.Bold) }
            }

            if (error != null) Text(error!!, color = c.errorText, fontFamily = FontFamily.Monospace, fontSize = 13.sp)

            if (resultVector != null || resultScalar != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.lcdBg)
                        .border(2.dp, c.lcdBorder, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(resultTitle.orEmpty(), color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    resultScalar?.let {
                        Text(it, color = c.lcdInk, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    resultVector?.let { v ->
                        val formatted = v.components.joinToString(",  ") { FormatEngine.formatDouble(it, settings) }
                        Text("[ $formatted ]", color = c.lcdInk, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("Stored in VctAns", color = c.lcdSubtleInk, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }

    if (showTools) {
        ContextToolsBottomSheet(
            mode = CalcMode.VECTOR,
            actions = listOf(
                ContextToolAction("unit", "Normalize Operand u (UnitV)", "Compute unit vector of selected operand u", "UNIT"),
                ContextToolAction("cross", "3D Cross Product u × v", "Compute perpendicular cross product vector", "u×v"),
                ContextToolAction("zero", "Reset All Vectors to Zero", "Clear VctA–VctD", "CLR")
            ),
            onSelectAction = { id ->
                when (id) {
                    "unit" -> execVector("UnitV(${leftSlot.label})") { VectorEngine.normalize(vectors[leftSlot]!!) }
                    "cross" -> execVector("${leftSlot.label} × ${rightSlot.label}") { VectorEngine.cross(vectors[leftSlot]!!, vectors[rightSlot]!!) }
                    "zero" -> listOf(VectorSlot.VCT_A, VectorSlot.VCT_B, VectorSlot.VCT_C, VectorSlot.VCT_D).forEach {
                        vectors[it] = VectorData.zero(vectors[it]!!.dimension)
                    }
                }
            },
            onDismiss = { showTools = false }
        )
    }
}

@Composable
private fun VectorSlotRow(selected: VectorSlot, onSelect: (VectorSlot) -> Unit) {
    val c = LocalNumeraColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        VectorSlot.entries.forEach { slot ->
            val sel = slot == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (sel) c.keyOpBg else c.keySciBg)
                    .border(1.dp, if (sel) c.shiftAmber else c.dpadBorder, RoundedCornerShape(6.dp))
                    .clickable { onSelect(slot) }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(slot.label, color = c.keyNumberText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun VctBtn(text: String, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalNumeraColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(c.keyOpBg)
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = c.keyOpText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
