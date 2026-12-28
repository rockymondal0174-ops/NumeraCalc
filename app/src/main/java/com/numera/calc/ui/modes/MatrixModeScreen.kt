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
import com.numera.calc.ui.components.ContextToolAction
import com.numera.calc.ui.components.ContextToolsBottomSheet
import com.numera.calc.ui.theme.LocalNumeraColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MatrixModeScreen(
    settings: CalcSettings,
    matrices: MutableMap<MatrixSlot, MatrixData>,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCatalog: () -> Unit = {}
) {
    val c = LocalNumeraColors.current
    val scope = rememberCoroutineScope()

    var showTools by remember { mutableStateOf(false) }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Edit, 1 = Calculate
    var editSlot by remember { mutableStateOf(MatrixSlot.MAT_A) }
    var leftSlot by remember { mutableStateOf(MatrixSlot.MAT_A) }
    var rightSlot by remember { mutableStateOf(MatrixSlot.MAT_B) }
    var scalarText by remember { mutableStateOf("2") }
    var identityDim by remember { mutableIntStateOf(3) }

    var resultTitle by remember { mutableStateOf<String?>(null) }
    var resultMatrix by remember { mutableStateOf<MatrixData?>(null) }
    var resultScalar by remember { mutableStateOf<Double?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun runMatrixOp(title: String, block: () -> MatrixData) {
        scope.launch {
            error = null
            resultScalar = null
            try {
                val res = withContext(Dispatchers.Default) { block() }
                matrices[MatrixSlot.MAT_ANS] = res
                resultMatrix = res
                resultTitle = title
            } catch (e: Exception) {
                error = e.message ?: "Matrix Error"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.chassisBg)
            .padding(horizontal = 6.dp)
    ) {
        ModeTopBar(CalcMode.MATRIX, settings, onOpenHome, onOpenSettings, onOpenCatalog, { showTools = true })

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Edit Matrices (A–D)", "Matrix Operations").forEachIndexed { idx, title ->
                val sel = activeTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) c.shiftAmber else c.keySciBg)
                        .clickable { activeTab = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(title, color = if (sel) c.chassisBg else c.keyNumberText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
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
            if (activeTab == 0) {
                // Slot picker (MatA..MatD)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(MatrixSlot.MAT_A, MatrixSlot.MAT_B, MatrixSlot.MAT_C, MatrixSlot.MAT_D).forEach { slot ->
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
                            Text(slot.label, color = c.keyNumberText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                val current = matrices[editSlot]!!

                // Dimension controls (1..4 x 1..4)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DimPicker("Rows", current.rows) { r -> matrices[editSlot] = current.resized(r, current.cols) }
                    DimPicker("Cols", current.cols) { col -> matrices[editSlot] = current.resized(current.rows, col) }
                }

                // Editable grid cells
                for (r in 0 until current.rows) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (col in 0 until current.cols) {
                            var cellText by remember(editSlot, current.rows, current.cols, r, col) {
                                mutableStateOf(FormatEngine.formatDouble(current[r, col], settings))
                            }
                            OutlinedTextField(
                                value = cellText,
                                onValueChange = { txt ->
                                    cellText = txt
                                    txt.trim().toDoubleOrNull()?.let { num ->
                                        matrices[editSlot] = matrices[editSlot]!!.withCell(r, col, num)
                                    }
                                },
                                label = { Text("${r + 1},${col + 1}", fontSize = 9.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                textStyle = LocalTextStyle.current.copy(
                                    fontSize = 12.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = c.keyNumberText
                                )
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            val dim = minOf(current.rows, current.cols)
                            matrices[editSlot] = MatrixData.identity(dim)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Set Identity", color = c.shiftAmber, fontSize = 11.5.sp) }
                    OutlinedButton(
                        onClick = { matrices[editSlot] = MatrixData.zeros(current.rows, current.cols) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Zero Fill", color = c.errorText, fontSize = 11.5.sp) }
                }
            } else {
                // Operand Selectors (MatA..MatAns)
                Text("Left Matrix (X):", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                SlotRow(leftSlot) { leftSlot = it }

                Text("Right Matrix (Y):", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                SlotRow(rightSlot) { rightSlot = it }

                // Binary ops
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OpButton("X + Y", Modifier.weight(1f)) {
                        runMatrixOp("${leftSlot.label} + ${rightSlot.label}") {
                            MatrixEngine.add(matrices[leftSlot]!!, matrices[rightSlot]!!)
                        }
                    }
                    OpButton("X − Y", Modifier.weight(1f)) {
                        runMatrixOp("${leftSlot.label} − ${rightSlot.label}") {
                            MatrixEngine.subtract(matrices[leftSlot]!!, matrices[rightSlot]!!)
                        }
                    }
                    OpButton("X × Y", Modifier.weight(1f)) {
                        runMatrixOp("${leftSlot.label} × ${rightSlot.label}") {
                            MatrixEngine.multiply(matrices[leftSlot]!!, matrices[rightSlot]!!)
                        }
                    }
                }

                // Unary ops on Left Matrix X
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OpButton("Det(X)", Modifier.weight(1f)) {
                        scope.launch {
                            error = null; resultMatrix = null
                            try {
                                val d = withContext(Dispatchers.Default) { MatrixEngine.determinant(matrices[leftSlot]!!) }
                                resultScalar = d
                                resultTitle = "Det(${leftSlot.label})"
                            } catch (e: Exception) { error = e.message }
                        }
                    }
                    OpButton("X⁻¹", Modifier.weight(1f)) {
                        runMatrixOp("${leftSlot.label}⁻¹") { MatrixEngine.inverse(matrices[leftSlot]!!) }
                    }
                    OpButton("Trn(X)", Modifier.weight(1f)) {
                        runMatrixOp("Trn(${leftSlot.label})") { MatrixEngine.transpose(matrices[leftSlot]!!) }
                    }
                    OpButton("Abs(X)", Modifier.weight(1f)) {
                        runMatrixOp("Abs(${leftSlot.label})") { MatrixEngine.absElements(matrices[leftSlot]!!) }
                    }
                }

                // Scalar scaling & Identity generator
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = scalarText,
                        onValueChange = { scalarText = it },
                        label = { Text("Scalar k") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                    )
                    Button(
                        onClick = {
                            val k = scalarText.trim().toDoubleOrNull()
                            if (k == null) error = "Invalid scalar"
                            else runMatrixOp("$k × ${leftSlot.label}") { MatrixEngine.scale(k, matrices[leftSlot]!!) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.keyOpBg)
                    ) { Text("k × X", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    DimPicker("Identity n", identityDim) { identityDim = it }
                    Button(
                        onClick = {
                            runMatrixOp("Identity($identityDim)") { MatrixEngine.identity(identityDim) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg)
                    ) { Text("Generate Iₙ", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }

                if (error != null) {
                    Text(error!!, color = c.errorText, fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                // LCD Result Display
                if (resultMatrix != null || resultScalar != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.lcdBg)
                            .border(2.dp, c.lcdBorder, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(resultTitle.orEmpty(), color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        resultScalar?.let { sc ->
                            Text(
                                text = FormatEngine.formatDouble(sc, settings),
                                color = c.lcdInk,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        resultMatrix?.let { m ->
                            for (r in 0 until m.rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    for (col in 0 until m.cols) {
                                        Text(
                                            text = FormatEngine.formatDouble(m[r, col], settings),
                                            color = c.lcdInk,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                listOf(MatrixSlot.MAT_A, MatrixSlot.MAT_B, MatrixSlot.MAT_C, MatrixSlot.MAT_D).forEach { target ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(c.statusBadgeBg)
                                            .clickable { matrices[target] = m }
                                            .padding(vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("→${target.label}", color = c.statusBadgeText, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTools) {
        ContextToolsBottomSheet(
            mode = CalcMode.MATRIX,
            actions = listOf(
                ContextToolAction("define", "Define / Edit Matrix (MatA–MatD)", "Resize up to 4×4 and edit cell values", "EDIT"),
                ContextToolAction("ops", "Matrix Operations Pane", "Determinant, Inverse, Transpose & Multiply", "CALC"),
                ContextToolAction("id", "Set Active Matrix to Identity", "Fill diagonal with 1s", "Iₙ"),
                ContextToolAction("clear", "Reset All Matrices to Zero", "Clear MatA–MatD", "CLR")
            ),
            onSelectAction = { id ->
                when (id) {
                    "define" -> activeTab = 0
                    "ops" -> activeTab = 1
                    "id" -> {
                        val m = matrices[editSlot]!!
                        matrices[editSlot] = MatrixData.identity(minOf(m.rows, m.cols))
                    }
                    "clear" -> {
                        listOf(MatrixSlot.MAT_A, MatrixSlot.MAT_B, MatrixSlot.MAT_C, MatrixSlot.MAT_D).forEach {
                            matrices[it] = MatrixData.zeros(2, 2)
                        }
                    }
                }
            },
            onDismiss = { showTools = false }
        )
    }
}

@Composable
private fun DimPicker(label: String, value: Int, onChange: (Int) -> Unit) {
    val c = LocalNumeraColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$label:", color = c.keySciText, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace)
        (1..4).forEach { n ->
            val sel = n == value
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (sel) c.shiftAmber else c.keySciBg)
                    .clickable { onChange(n) },
                contentAlignment = Alignment.Center
            ) {
                Text("$n", color = if (sel) c.chassisBg else c.keyNumberText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SlotRow(selected: MatrixSlot, onSelect: (MatrixSlot) -> Unit) {
    val c = LocalNumeraColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        MatrixSlot.entries.forEach { slot ->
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
private fun OpButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalNumeraColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(c.keyOpBg)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = c.keyOpText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
