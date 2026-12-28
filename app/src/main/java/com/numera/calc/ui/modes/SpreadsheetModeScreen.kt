package com.numera.calc.ui.modes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numera.calc.data.local.SpreadsheetEntity
import com.numera.calc.engine.*
import com.numera.calc.model.CalcMode
import com.numera.calc.model.CalcSettings
import com.numera.calc.ui.components.ContextToolAction
import com.numera.calc.ui.components.ContextToolsBottomSheet
import com.numera.calc.ui.theme.LocalNumeraColors

private data class ClipboardCell(
    val source: CellCoord,
    val raw: String,
    val isCut: Boolean
)

@Composable
fun SpreadsheetModeScreen(
    settings: CalcSettings,
    savedSheets: List<SpreadsheetEntity>,
    onSaveSheet: (String, String) -> Unit,
    onDeleteSheet: (Long) -> Unit,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCatalog: () -> Unit = {}
) {
    val c = LocalNumeraColors.current

    var sheetState by remember {
        val seed = mapOf(
            CellCoord(0, 0) to "10",
            CellCoord(0, 1) to "20",
            CellCoord(0, 2) to "30",
            CellCoord(1, 0) to "=A1*2",
            CellCoord(1, 1) to "=A2*2",
            CellCoord(1, 2) to "=A3*2",
            CellCoord(0, 3) to "=Sum(A1:A3)",
            CellCoord(1, 3) to "=Mean(B1:B3)"
        )
        mutableStateOf(SpreadsheetEngine.recalculate(seed, settings.angleUnit))
    }

    var selectedCell by remember { mutableStateOf(CellCoord(0, 0)) }
    var formulaBarText by remember(selectedCell, sheetState.rawCells) {
        mutableStateOf(sheetState.rawCells[selectedCell].orEmpty())
    }
    var clipboard by remember { mutableStateOf<ClipboardCell?>(null) }
    var statusNote by remember { mutableStateOf<String?>(null) }

    var showFillDialog by remember { mutableStateOf(false) }
    var fillIsFormula by remember { mutableStateOf(true) }
    var showSheetsDialog by remember { mutableStateOf(false) }
    var showTools by remember { mutableStateOf(false) }

    fun applyRawCells(newRaw: Map<CellCoord, String>) {
        sheetState = SpreadsheetEngine.recalculate(newRaw, settings.angleUnit)
    }

    fun commitFormulaBar() {
        val next = sheetState.rawCells.toMutableMap()
        if (formulaBarText.isBlank()) next.remove(selectedCell) else next[selectedCell] = formulaBarText.trim()
        applyRawCells(next)
        statusNote = "Updated ${selectedCell.label}"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.chassisBg)
            .padding(horizontal = 6.dp)
    ) {
        ModeTopBar(CalcMode.SPREADSHEET, settings, onOpenHome, onOpenSettings, onOpenCatalog, { showTools = true })

        // Formula Bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(c.shiftAmber)
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Text(selectedCell.label, color = c.chassisBg, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            }
            OutlinedTextField(
                value = formulaBarText,
                onValueChange = { formulaBarText = it },
                placeholder = { Text("Value or =Sum(A1:A5) / =\$A\$1*2", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
            )
            Button(
                onClick = ::commitFormulaBar,
                colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Text("SET", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Quick Action Toolbar: Cut, Copy, Paste, Fill Formula, Fill Value, Save/Load, Clear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            SheetActionChip("Cut") {
                val raw = sheetState.rawCells[selectedCell].orEmpty()
                clipboard = ClipboardCell(selectedCell, raw, isCut = true)
                statusNote = "Cut ${selectedCell.label}"
            }
            SheetActionChip("Copy") {
                val raw = sheetState.rawCells[selectedCell].orEmpty()
                clipboard = ClipboardCell(selectedCell, raw, isCut = false)
                statusNote = "Copied ${selectedCell.label}"
            }
            SheetActionChip("Paste") {
                val clip = clipboard
                if (clip != null) {
                    val shifted = SpreadsheetEngine.shiftFormula(
                        clip.raw,
                        selectedCell.col - clip.source.col,
                        selectedCell.row - clip.source.row
                    )
                    val next = sheetState.rawCells.toMutableMap()
                    if (clip.isCut) next.remove(clip.source)
                    if (shifted.isBlank()) next.remove(selectedCell) else next[selectedCell] = shifted
                    applyRawCells(next)
                    if (clip.isCut) clipboard = null
                    statusNote = "Pasted into ${selectedCell.label}"
                }
            }
            SheetActionChip("Fill Formula") { fillIsFormula = true; showFillDialog = true }
            SheetActionChip("Fill Value") { fillIsFormula = false; showFillDialog = true }
            SheetActionChip("Sum/Mean") {
                formulaBarText = "=Sum(A1:A5)"
            }
            SheetActionChip("Save/Load") { showSheetsDialog = true }
            SheetActionChip("Clear") {
                applyRawCells(emptyMap())
                statusNote = "Cleared grid"
            }
        }

        statusNote?.let {
            Text(it, color = c.shiftAmber, fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
        }

        // Column Header Row (A .. E)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(c.keyOpBg)
                .padding(vertical = 6.dp)
        ) {
            Box(Modifier.width(34.dp), Alignment.Center) {
                Text("#", color = c.shiftAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
            for (col in 0 until SpreadsheetEngine.COLS) {
                Box(Modifier.weight(1f), Alignment.Center) {
                    Text(('A' + col).toString(), color = c.keyOpText, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                }
            }
        }

        // Reactive 5x45 LazyColumn Grid (A1:E45)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                .background(c.lcdBg)
                .border(1.5.dp, c.lcdBorder, RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
        ) {
            items(SpreadsheetEngine.ROWS) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .border(0.5.dp, c.lcdBorder.copy(alpha = 0.35f)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .fillMaxHeight()
                            .background(c.lcdBorder.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${row + 1}", color = c.lcdSubtleInk, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    for (col in 0 until SpreadsheetEngine.COLS) {
                        val coord = CellCoord(col, row)
                        val isSel = coord == selectedCell
                        val evalRes = sheetState.evaluated[coord]
                        val displayTxt = SpreadsheetEngine.formatCellDisplay(evalRes, settings)
                        val isErr = evalRes is CellEvalResult.Error
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(if (isSel) c.lcdCursor.copy(alpha = 0.22f) else c.lcdBg)
                                .border(
                                    width = if (isSel) 1.5.dp else 0.5.dp,
                                    color = if (isSel) c.lcdCursor else c.lcdBorder.copy(alpha = 0.3f)
                                )
                                .clickable { selectedCell = coord }
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = displayTxt,
                                color = if (isErr) c.errorText else c.lcdInk,
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (isSel || isErr) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    // Fill Formula / Fill Value Dialog
    if (showFillDialog) {
        var fillText by remember { mutableStateOf(if (fillIsFormula) formulaBarText.ifBlank { "=A1*2" } else "0") }
        var rangeText by remember { mutableStateOf("${selectedCell.label}:${('A' + selectedCell.col)}${(selectedCell.row + 5).coerceAtMost(45)}") }
        var fillErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showFillDialog = false },
            containerColor = c.chassisBg,
            title = {
                Text(if (fillIsFormula) "Fill Formula (Relative Shift)" else "Fill Constant Value", color = c.keyNumberText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fillText,
                        onValueChange = { fillText = it },
                        label = { Text(if (fillIsFormula) "Formula (from ${selectedCell.label})" else "Value") },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                    )
                    OutlinedTextField(
                        value = rangeText,
                        onValueChange = { rangeText = it },
                        label = { Text("Target Range (e.g. B1:B10)") },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                    )
                    fillErr?.let { Text(it, color = c.errorText, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    try {
                        val targets = SpreadsheetEngine.parseRange(rangeText)
                        val updated = if (fillIsFormula) {
                            SpreadsheetEngine.fillFormula(sheetState.rawCells, selectedCell, fillText, targets)
                        } else {
                            SpreadsheetEngine.fillValue(sheetState.rawCells, fillText, targets)
                        }
                        applyRawCells(updated)
                        statusNote = "Filled ${targets.size} cells ($rangeText)"
                        showFillDialog = false
                    } catch (e: Exception) {
                        fillErr = e.message ?: "Invalid range"
                    }
                }) { Text("APPLY", color = c.shiftAmber, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showFillDialog = false }) { Text("Cancel", color = c.keySciText) }
            }
        )
    }

    // Room Save / Load Spreadsheets Dialog
    if (showSheetsDialog) {
        var titleInput by remember { mutableStateOf("Sheet ${savedSheets.size + 1}") }
        AlertDialog(
            onDismissRequest = { showSheetsDialog = false },
            containerColor = c.chassisBg,
            title = { Text("Saved Spreadsheets (Room SQLite)", color = c.keyNumberText, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = { Text("Sheet Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = c.keyNumberText)
                        )
                        Button(
                            onClick = {
                                val payload = SpreadsheetEngine.serializeCells(sheetState.rawCells)
                                onSaveSheet(titleInput.ifBlank { "Untitled" }, payload)
                                statusNote = "Saved '$titleInput'"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg)
                        ) { Text("Save", fontSize = 12.sp) }
                    }
                    HorizontalDivider(color = c.dpadBorder)
                    if (savedSheets.isEmpty()) {
                        Text("No saved spreadsheets yet.", color = c.lcdSubtleInk, fontSize = 12.sp)
                    } else {
                        savedSheets.forEach { sheet ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(c.keySciBg)
                                    .clickable {
                                        val loaded = SpreadsheetEngine.deserializeCells(sheet.cellsJson)
                                        applyRawCells(loaded)
                                        statusNote = "Loaded '${sheet.title}'"
                                        showSheetsDialog = false
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(sheet.title, color = c.keyNumberText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "Delete",
                                    color = c.errorText,
                                    fontSize = 11.sp,
                                    modifier = Modifier.clickable { onDeleteSheet(sheet.id) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSheetsDialog = false }) { Text("Close", color = c.shiftAmber) }
            }
        )
    }

    if (showTools) {
        ContextToolsBottomSheet(
            mode = CalcMode.SPREADSHEET,
            actions = listOf(
                ContextToolAction("fill_f", "Fill Formula across Range", "Auto-shift relative refs while preserving \$A\$1", "FILL="),
                ContextToolAction("fill_v", "Fill Constant Value across Range", "Populate target cells with a fixed number", "FILL"),
                ContextToolAction("recalc", "Force Full Topological Recalculate", "Rebuild DAG & detect circular refs", "CALC"),
                ContextToolAction("save", "Save / Load Spreadsheets (Room)", "Persist sheets locally in SQLite", "ROOM"),
                ContextToolAction("clear", "Clear Entire 5×45 Sheet", "Erase all raw formulas and values", "CLR")
            ),
            onSelectAction = { id ->
                when (id) {
                    "fill_f" -> { fillIsFormula = true; showFillDialog = true }
                    "fill_v" -> { fillIsFormula = false; showFillDialog = true }
                    "recalc" -> { applyRawCells(sheetState.rawCells); statusNote = "Recalculated entire sheet" }
                    "save" -> showSheetsDialog = true
                    "clear" -> { applyRawCells(emptyMap()); statusNote = "Cleared grid" }
                }
            },
            onDismiss = { showTools = false }
        )
    }
}

@Composable
private fun SheetActionChip(label: String, onClick: () -> Unit) {
    val c = LocalNumeraColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(c.keySciBg)
            .border(1.dp, c.dpadBorder, RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        Text(label, color = c.keyNumberText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
