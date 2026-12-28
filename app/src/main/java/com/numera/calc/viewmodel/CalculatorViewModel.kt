package com.numera.calc.viewmodel

import android.app.Application
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.numera.calc.ast.*
import com.numera.calc.data.CalculatorPreferences
import com.numera.calc.data.local.CalculatorDatabase
import com.numera.calc.data.local.HistoryEntity
import com.numera.calc.data.local.SpreadsheetEntity
import com.numera.calc.engine.*
import com.numera.calc.model.*
import com.numera.calc.ui.components.KeyAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = CalculatorPreferences(application)
    private val dao = CalculatorDatabase.getInstance(application).calculatorDao()

    val savedSpreadsheets: StateFlow<List<SpreadsheetEntity>> = dao.observeSpreadsheets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Persistent in-session Matrix & Vector stores (survive mode switches)
    val matrixStore = mutableStateMapOf(
        MatrixSlot.MAT_A to MatrixData(2, 2, listOf(listOf(1.0, 2.0), listOf(3.0, 4.0))),
        MatrixSlot.MAT_B to MatrixData(2, 2, listOf(listOf(2.0, 0.0), listOf(1.0, 2.0))),
        MatrixSlot.MAT_C to MatrixData.identity(3),
        MatrixSlot.MAT_D to MatrixData.zeros(2, 2),
        MatrixSlot.MAT_ANS to MatrixData.identity(2)
    )

    val vectorStore = mutableStateMapOf(
        VectorSlot.VCT_A to VectorData(3, listOf(1.0, 2.0, 3.0)),
        VectorSlot.VCT_B to VectorData(3, listOf(4.0, -5.0, 6.0)),
        VectorSlot.VCT_C to VectorData(2, listOf(3.0, 4.0)),
        VectorSlot.VCT_D to VectorData(2, listOf(0.0, 1.0)),
        VectorSlot.VCT_ANS to VectorData.zero(3)
    )

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    private var evalJob: Job? = null

    init {
        viewModelScope.launch {
            prefs.stateFlow.collect { saved ->
                _uiState.update { cur ->
                    val reformatted = cur.exactResult?.let { FormatEngine.buildFormats(it, saved.settings) }
                        ?: cur.availableFormats
                    cur.copy(
                        activeMode = saved.activeMode,
                        settings = saved.settings,
                        variables = saved.variables,
                        availableFormats = reformatted,
                        activeFormatIndex = cur.activeFormatIndex.coerceIn(0, (reformatted.size - 1).coerceAtLeast(0))
                    )
                }
            }
        }
        viewModelScope.launch {
            dao.observeHistory().collect { entities ->
                val records = entities.map {
                    HistoryRecord(
                        id = it.id,
                        expressionSerialized = it.expressionSerialized,
                        expressionDisplay = it.expressionDisplay,
                        resultDisplay = it.resultDisplay,
                        angleUnit = runCatching { AngleUnit.valueOf(it.angleUnit) }.getOrDefault(AngleUnit.DEG),
                        timestamp = it.timestamp
                    )
                }
                _uiState.update { it.copy(history = records) }
            }
        }
    }

    fun openHomeMenu() = _uiState.update { it.copy(showHomeMenu = true) }
    fun closeHomeMenu() = _uiState.update { it.copy(showHomeMenu = false) }
    fun openCatalog() = _uiState.update { it.copy(showCatalogDialog = true) }
    fun openTools() = _uiState.update { it.copy(showToolsSheet = true) }

    fun selectMode(mode: CalcMode) {
        _uiState.update { it.copy(activeMode = mode, showHomeMenu = false) }
        viewModelScope.launch { prefs.saveActiveMode(mode) }
    }

    fun updateSettings(newSettings: CalcSettings) {
        _uiState.update { cur ->
            val reformatted = cur.exactResult?.let { FormatEngine.buildFormats(it, newSettings) }
                ?: cur.availableFormats
            cur.copy(settings = newSettings, availableFormats = reformatted, activeFormatIndex = 0)
        }
        viewModelScope.launch { prefs.saveSettings(newSettings) }
    }

    fun cycleAngleUnit() {
        val current = _uiState.value.settings
        updateSettings(current.copy(angleUnit = current.angleUnit.next()))
    }

    fun toggleMathOutput() {
        val current = _uiState.value.settings
        updateSettings(current.copy(mathOutputEnabled = !current.mathOutputEnabled))
    }

    fun insertCatalogToken(token: String) {
        val funcSet = setOf("sin", "cos", "tan", "sin⁻¹", "cos⁻¹", "tan⁻¹", "sinh", "cosh", "tanh", "sinh⁻¹", "cosh⁻¹", "tanh⁻¹", "log", "ln", "abs", "f", "g")
        if (token in funcSet) {
            insertFunction(token)
        } else {
            insertToken(token)
        }
    }

    /**
     * Inserts a numeric literal (including scientific notation like 6.62607015E-34 from CODATA)
     * into the active Calculate AST expression cleanly.
     */
    fun insertNumericLiteral(raw: String) {
        val s = raw.trim().uppercase()
        if (s.isEmpty()) return
        if ("E" in s) {
            val parts = s.split("E")
            if (parts.size == 2) {
                for (ch in parts[0]) insertToken(ch.toString())
                insertToken("×10^")
                for (ch in parts[1]) insertToken(ch.toString())
                return
            }
        }
        for (ch in s) insertToken(ch.toString())
    }

    fun onKeyAction(action: KeyAction, onOpenSettingsDrawer: () -> Unit = {}) {
        if (action == KeyAction.SHIFT) {
            _uiState.update { it.copy(shiftActive = !it.shiftActive) }
            return
        }

        _uiState.update { it.copy(shiftActive = false, errorMessage = null, historyBrowseIndex = null) }

        when (action) {
            KeyAction.HOME -> openHomeMenu()
            KeyAction.SETTINGS -> onOpenSettingsDrawer()
            KeyAction.CATALOG -> openCatalog()
            KeyAction.TOOLS -> openTools()
            KeyAction.ANGLE_CYCLE -> cycleAngleUnit()
            KeyAction.VARS -> _uiState.update { it.copy(showVariablesDialog = true, storePending = false) }
            KeyAction.STO -> _uiState.update { it.copy(showVariablesDialog = true, storePending = true) }
            KeyAction.FUNCS -> _uiState.update { it.copy(showFunctionsDialog = true) }
            KeyAction.FORMAT -> cycleFormat()
            KeyAction.BACK -> handleBack()
            KeyAction.DPAD_LEFT -> moveCursor { root, cur -> MathAstEditor.moveLeft(root, cur) }
            KeyAction.DPAD_RIGHT -> moveCursor { root, cur -> MathAstEditor.moveRight(root, cur) }
            KeyAction.DPAD_UP -> handleUp()
            KeyAction.DPAD_DOWN -> handleDown()
            KeyAction.DPAD_OK, KeyAction.EXE -> evaluateCurrentExpression()
            KeyAction.DEL -> editAst { root, cur -> MathAstEditor.backspace(root, cur) }
            KeyAction.AC -> _uiState.update {
                it.copy(
                    expression = RowNode(),
                    cursor = CursorPath(),
                    exactResult = null,
                    availableFormats = emptyList(),
                    activeFormatIndex = 0,
                    errorMessage = null
                )
            }
            KeyAction.FRACTION -> editAst { root, cur -> MathAstEditor.insertFractionSmart(root, cur) }
            KeyAction.SQRT -> editAst { root, cur -> MathAstEditor.insertNode(root, cur, RootNode()) }
            KeyAction.NTH_ROOT -> editAst { root, cur ->
                MathAstEditor.insertNode(root, cur, RootNode(radicand = RowNode(), degree = RowNode()), targetSlot = 0)
            }
            KeyAction.SQUARE -> editAst { root, cur ->
                MathAstEditor.insertNode(root, cur, PowerNode(RowNode(listOf(TokenNode("2")))), enterFirstSlot = false)
            }
            KeyAction.RECIPROCAL -> editAst { root, cur ->
                MathAstEditor.insertNode(root, cur, PowerNode(RowNode(listOf(TokenNode("-"), TokenNode("1")))), enterFirstSlot = false)
            }
            KeyAction.POWER -> editAst { root, cur -> MathAstEditor.insertNode(root, cur, PowerNode()) }
            KeyAction.TEN_POW -> insertBaseWithPower("10")
            KeyAction.EXP_E -> insertBaseWithPower("e")
            KeyAction.LOG_BASE -> editAst { root, cur -> MathAstEditor.insertNode(root, cur, LogBaseNode()) }
            KeyAction.SIGMA -> editAst { root, cur -> MathAstEditor.insertNode(root, cur, SigmaNode()) }
            KeyAction.PRODUCT -> editAst { root, cur -> MathAstEditor.insertNode(root, cur, ProductNode()) }
            KeyAction.INTEGRAL -> editAst { root, cur -> MathAstEditor.insertNode(root, cur, IntegralNode()) }
            KeyAction.DERIVATIVE -> editAst { root, cur -> MathAstEditor.insertNode(root, cur, DerivativeNode()) }

            KeyAction.SIN -> insertFunction("sin")
            KeyAction.COS -> insertFunction("cos")
            KeyAction.TAN -> insertFunction("tan")
            KeyAction.ASIN -> insertFunction("sin⁻¹")
            KeyAction.ACOS -> insertFunction("cos⁻¹")
            KeyAction.ATAN -> insertFunction("tan⁻¹")
            KeyAction.LOG10 -> insertFunction("log")
            KeyAction.LN -> insertFunction("ln")
            KeyAction.ABS -> insertFunction("abs")

            KeyAction.D0 -> insertToken("0")
            KeyAction.D1 -> insertToken("1")
            KeyAction.D2 -> insertToken("2")
            KeyAction.D3 -> insertToken("3")
            KeyAction.D4 -> insertToken("4")
            KeyAction.D5 -> insertToken("5")
            KeyAction.D6 -> insertToken("6")
            KeyAction.D7 -> insertToken("7")
            KeyAction.D8 -> insertToken("8")
            KeyAction.D9 -> insertToken("9")
            KeyAction.DOT -> insertToken(".")
            KeyAction.PLUS -> insertOperatorWithAnsCarry("+")
            KeyAction.MINUS -> insertOperatorWithAnsCarry("−")
            KeyAction.MUL -> insertOperatorWithAnsCarry("×")
            KeyAction.DIV -> insertOperatorWithAnsCarry("÷")
            KeyAction.NEG -> insertToken("-")
            KeyAction.LPAREN -> insertToken("(")
            KeyAction.RPAREN -> insertToken(")")
            KeyAction.FACTORIAL -> insertToken("!")
            KeyAction.PERCENT -> insertToken("%")
            KeyAction.PI -> insertToken("π")
            KeyAction.EULER -> insertToken("e")
            KeyAction.VAR_X -> insertToken("x")
            KeyAction.VAR_Y -> insertToken("y")
            KeyAction.NPR -> insertToken("P")
            KeyAction.NCR -> insertToken("C")
            KeyAction.SCI_10X -> insertToken("×10^")
            KeyAction.ANS -> insertToken("Ans")
            KeyAction.SHIFT -> Unit
        }
    }

    fun onCursorTap(path: CursorPath) = _uiState.update { it.copy(cursor = path) }
    fun openHistory() = _uiState.update { it.copy(showHistorySheet = true) }

    fun dismissDialogs() = _uiState.update {
        it.copy(
            showVariablesDialog = false,
            showFunctionsDialog = false,
            showHistorySheet = false,
            showCatalogDialog = false,
            showToolsSheet = false,
            storePending = false
        )
    }

    fun insertVariableToken(name: String) { dismissDialogs(); insertToken(name) }

    fun storeResultInVariable(name: String) {
        val st = _uiState.value
        val valueToStore = st.exactResult ?: st.variables.ans
        dismissDialogs()
        viewModelScope.launch { prefs.saveVariable(name, valueToStore) }
    }

    fun clearAllVariables() { viewModelScope.launch { prefs.clearVariables() } }
    fun insertFunctionCall(funcName: String) { dismissDialogs(); insertFunction(funcName) }

    fun saveCurrentExpressionAsFunction(isFx: Boolean) {
        val st = _uiState.value
        val serialized = MathAstSerializer.serialize(st.expression)
        val newFx = if (isFx) serialized else st.variables.fxExpression
        val newGx = if (!isFx) serialized else st.variables.gxExpression
        dismissDialogs()
        viewModelScope.launch { prefs.saveFunctions(newFx, newGx) }
    }

    fun loadHistoryRecord(record: HistoryRecord) {
        val row = MathAstSerializer.deserializeRow(record.expressionSerialized)
        dismissDialogs()
        _uiState.update { it.copy(expression = row, cursor = CursorPath(emptyList(), row.children.size), errorMessage = null) }
    }

    fun clearHistory() { viewModelScope.launch { dao.clearHistory() } }

    fun saveSpreadsheet(title: String, serializedCells: String) {
        viewModelScope.launch {
            dao.upsertSpreadsheet(
                SpreadsheetEntity(
                    title = title,
                    rowsCount = 45,
                    colsCount = 5,
                    cellsJson = serializedCells,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteSpreadsheet(id: Long) {
        viewModelScope.launch { dao.deleteSpreadsheet(id) }
    }

    private fun cycleFormat() {
        _uiState.update { st ->
            if (st.availableFormats.isEmpty()) st
            else st.copy(activeFormatIndex = (st.activeFormatIndex + 1) % st.availableFormats.size)
        }
    }

    private fun handleBack() {
        val st = _uiState.value
        if (st.showVariablesDialog || st.showFunctionsDialog || st.showHistorySheet || st.showCatalogDialog || st.showToolsSheet) {
            dismissDialogs()
            return
        }
        if (st.cursor.steps.isNotEmpty()) {
            val last = st.cursor.steps.last()
            _uiState.update { it.copy(cursor = CursorPath(st.cursor.steps.dropLast(1), last.nodeIndex + 1)) }
        }
    }

    private fun handleUp() {
        val st = _uiState.value
        val moved = MathAstEditor.moveUp(st.expression, st.cursor)
        if (moved != null) { _uiState.update { it.copy(cursor = moved) }; return }
        if (st.history.isNotEmpty()) {
            val nextIdx = ((st.historyBrowseIndex ?: -1) + 1).coerceAtMost(st.history.lastIndex)
            val rec = st.history[nextIdx]
            val row = MathAstSerializer.deserializeRow(rec.expressionSerialized)
            _uiState.update { it.copy(expression = row, cursor = CursorPath(emptyList(), row.children.size), historyBrowseIndex = nextIdx) }
        }
    }

    private fun handleDown() {
        val st = _uiState.value
        val moved = MathAstEditor.moveDown(st.expression, st.cursor)
        if (moved != null) { _uiState.update { it.copy(cursor = moved) }; return }
        val curIdx = st.historyBrowseIndex ?: return
        if (curIdx > 0) {
            val rec = st.history[curIdx - 1]
            val row = MathAstSerializer.deserializeRow(rec.expressionSerialized)
            _uiState.update { it.copy(expression = row, cursor = CursorPath(emptyList(), row.children.size), historyBrowseIndex = curIdx - 1) }
        } else _uiState.update { it.copy(historyBrowseIndex = null) }
    }

    private fun insertToken(text: String) = editAst { root, cur -> MathAstEditor.insertToken(root, cur, text) }

    private fun insertOperatorWithAnsCarry(op: String) {
        val st = _uiState.value
        if (st.expression.children.isEmpty() && !st.variables.ans.isZero()) {
            val s1 = MathAstEditor.insertToken(st.expression, st.cursor, "Ans")
            val s2 = MathAstEditor.insertToken(s1.root, s1.cursor, op)
            _uiState.update { it.copy(expression = s2.root, cursor = s2.cursor) }
        } else insertToken(op)
    }

    private fun insertFunction(funcName: String) = editAst { root, cur ->
        val r1 = MathAstEditor.insertToken(root, cur, funcName)
        MathAstEditor.insertToken(r1.root, r1.cursor, "(")
    }

    private fun insertBaseWithPower(base: String) = editAst { root, cur ->
        val r1 = MathAstEditor.insertToken(root, cur, base)
        MathAstEditor.insertNode(r1.root, r1.cursor, PowerNode())
    }

    private fun editAst(block: (RowNode, CursorPath) -> EditResult) {
        _uiState.update { st -> val r = block(st.expression, st.cursor); st.copy(expression = r.root, cursor = r.cursor) }
    }

    private fun moveCursor(block: (RowNode, CursorPath) -> CursorPath) {
        _uiState.update { st -> st.copy(cursor = block(st.expression, st.cursor)) }
    }

    private fun evaluateCurrentExpression() {
        val snapshot = _uiState.value
        if (snapshot.expression.children.isEmpty()) return

        evalJob?.cancel()
        evalJob = viewModelScope.launch {
            _uiState.update { it.copy(isComputing = true, errorMessage = null) }
            try {
                val (result, formats) = withContext(Dispatchers.Default) {
                    val evaluator = MathEvaluator(snapshot.angleUnit, snapshot.variables)
                    val value = evaluator.evaluate(snapshot.expression)
                    val formatted = FormatEngine.buildFormats(value, snapshot.settings)
                    value to formatted
                }

                _uiState.update {
                    it.copy(
                        exactResult = result,
                        availableFormats = formats,
                        activeFormatIndex = 0,
                        isComputing = false,
                        errorMessage = null
                    )
                }

                prefs.saveAns(result)
                dao.insertHistory(
                    HistoryEntity(
                        expressionSerialized = MathAstSerializer.serialize(snapshot.expression),
                        expressionDisplay = snapshot.expression.toPlainString(),
                        resultDisplay = formats.firstOrNull()?.plainText ?: "0",
                        angleUnit = snapshot.angleUnit.name,
                        timestamp = System.currentTimeMillis()
                    )
                )
            } catch (e: Exception) {
                _uiState.update { it.copy(isComputing = false, errorMessage = e.message ?: "Math Error") }
            }
        }
    }
}
