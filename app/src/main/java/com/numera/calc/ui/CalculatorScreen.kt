package com.numera.calc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.numera.calc.ast.MathAstSerializer
import com.numera.calc.engine.EquationSolver
import com.numera.calc.model.CalcMode
import com.numera.calc.model.CalculatorUiState
import com.numera.calc.ui.components.*
import com.numera.calc.ui.modes.*
import com.numera.calc.ui.theme.LocalNumeraColors
import com.numera.calc.ui.theme.NumeraCalcTheme
import com.numera.calc.viewmodel.CalculatorViewModel
import kotlinx.coroutines.launch

@Composable
fun CalculatorScreen(viewModel: CalculatorViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedSheets by viewModel.savedSpreadsheets.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var activeGraph by remember { mutableStateOf<GraphPlotRequest?>(null) }

    fun openSettings() { scope.launch { drawerState.open() } }
    fun closeSettings() { scope.launch { drawerState.close() } }

    NumeraCalcTheme(mode = state.themeMode) {
        val c = LocalNumeraColors.current
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                GlobalSettingsDrawerContent(
                    settings = state.settings,
                    onUpdateSettings = viewModel::updateSettings,
                    onCloseDrawer = ::closeSettings
                )
            }
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = c.chassisBg,
                contentWindowInsets = WindowInsets.systemBars
            ) { innerPadding ->
                // Responsive multi-device container: small phones (5.5"), tall (20:9), & Android tablets
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    val isTablet = maxWidth > 600.dp
                    val metrics = when {
                        maxHeight < 670.dp -> KeypadScaleMetrics(31.dp, 34.dp, 40.dp, 86.dp, 3.dp)
                        maxHeight > 820.dp -> KeypadScaleMetrics(40.dp, 44.dp, 53.dp, 104.dp, 5.dp)
                        else -> KeypadScaleMetrics(36.dp, 40.dp, 47.dp, 96.dp, 4.dp)
                    }

                    val chassisModifier = if (isTablet) {
                        Modifier
                            .widthIn(max = 540.dp)
                            .fillMaxHeight()
                            .padding(vertical = 10.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.5.dp, c.dpadBorder, RoundedCornerShape(20.dp))
                    } else {
                        Modifier.fillMaxSize()
                    }

                    Box(modifier = chassisModifier) {
                        if (state.showHomeMenu) {
                            HomeMenuScreen(
                                activeMode = state.activeMode,
                                onSelectMode = viewModel::selectMode,
                                onOpenSettings = ::openSettings,
                                onClose = viewModel::closeHomeMenu
                            )
                        } else {
                            when (state.activeMode) {
                                CalcMode.CALCULATE -> CalculateModePane(
                                    state = state,
                                    metrics = metrics,
                                    viewModel = viewModel,
                                    onOpenSettings = ::openSettings,
                                    onLaunchGrapher = { activeGraph = it }
                                )
                                CalcMode.COMPLEX -> ComplexModeScreen(state.settings, viewModel::openHomeMenu, ::openSettings)
                                CalcMode.BASE_N -> BaseNModeScreen(state.settings, viewModel::openHomeMenu, ::openSettings)
                                CalcMode.EQUATION -> EquationModeScreen(
                                    settings = state.settings,
                                    onOpenHome = viewModel::openHomeMenu,
                                    onOpenSettings = ::openSettings,
                                    onOpenCatalog = viewModel::openCatalog,
                                    onLaunchGrapher = { activeGraph = it }
                                )
                                CalcMode.INEQUALITY -> InequalityModeScreen(
                                    settings = state.settings,
                                    onOpenHome = viewModel::openHomeMenu,
                                    onOpenSettings = ::openSettings,
                                    onOpenCatalog = viewModel::openCatalog,
                                    onLaunchGrapher = { activeGraph = it }
                                )
                                CalcMode.TABLE -> TableModeScreen(
                                    settings = state.settings,
                                    initialFx = if (state.variables.fxExpression.isNotBlank())
                                        MathAstSerializer.deserializeRow(state.variables.fxExpression).toPlainString() else "",
                                    initialGx = if (state.variables.gxExpression.isNotBlank())
                                        MathAstSerializer.deserializeRow(state.variables.gxExpression).toPlainString() else "",
                                    onOpenHome = viewModel::openHomeMenu,
                                    onOpenSettings = ::openSettings,
                                    onOpenCatalog = viewModel::openCatalog,
                                    onLaunchGrapher = { activeGraph = it }
                                )
                                CalcMode.MATRIX -> MatrixModeScreen(
                                    settings = state.settings,
                                    matrices = viewModel.matrixStore,
                                    onOpenHome = viewModel::openHomeMenu,
                                    onOpenSettings = ::openSettings,
                                    onOpenCatalog = viewModel::openCatalog
                                )
                                CalcMode.VECTOR -> VectorModeScreen(
                                    settings = state.settings,
                                    vectors = viewModel.vectorStore,
                                    onOpenHome = viewModel::openHomeMenu,
                                    onOpenSettings = ::openSettings,
                                    onOpenCatalog = viewModel::openCatalog
                                )
                                CalcMode.STATISTICS -> StatisticsModeScreen(
                                    settings = state.settings,
                                    onOpenHome = viewModel::openHomeMenu,
                                    onOpenSettings = ::openSettings,
                                    onOpenCatalog = viewModel::openCatalog,
                                    onLaunchGrapher = { activeGraph = it }
                                )
                                CalcMode.DISTRIBUTION -> DistributionModeScreen(state.settings, viewModel::openHomeMenu, ::openSettings)
                                CalcMode.SPREADSHEET -> SpreadsheetModeScreen(
                                    settings = state.settings,
                                    savedSheets = savedSheets,
                                    onSaveSheet = viewModel::saveSpreadsheet,
                                    onDeleteSheet = viewModel::deleteSpreadsheet,
                                    onOpenHome = viewModel::openHomeMenu,
                                    onOpenSettings = ::openSettings,
                                    onOpenCatalog = viewModel::openCatalog
                                )
                                CalcMode.RATIO -> RatioModeScreen(state.settings, viewModel::openHomeMenu, ::openSettings)
                                CalcMode.MATH_BOX -> MathBoxModeScreen(state.settings, viewModel::openHomeMenu, ::openSettings)
                            }
                        }
                    }

                    // Global Searchable CATALOG Modal
                    if (state.showCatalogDialog) {
                        CatalogDialog(
                            settings = state.settings,
                            onInsertToken = { tok ->
                                if (state.activeMode != CalcMode.CALCULATE) viewModel.selectMode(CalcMode.CALCULATE)
                                viewModel.insertCatalogToken(tok)
                            },
                            onInsertNumericValue = { num ->
                                if (state.activeMode != CalcMode.CALCULATE) viewModel.selectMode(CalcMode.CALCULATE)
                                viewModel.insertNumericLiteral(num)
                            },
                            onJumpToMode = viewModel::selectMode,
                            onDismiss = viewModel::dismissDialogs
                        )
                    }

                    // Global Interactive 2D Grapher Modal
                    activeGraph?.let { plotReq ->
                        InteractiveGrapherDialog(
                            request = plotReq,
                            settings = state.settings,
                            onDismiss = { activeGraph = null }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculateModePane(
    state: CalculatorUiState,
    metrics: KeypadScaleMetrics,
    viewModel: CalculatorViewModel,
    onOpenSettings: () -> Unit,
    onLaunchGrapher: (GraphPlotRequest) -> Unit
) {
    val c = LocalNumeraColors.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("NUMERA  SC-01", color = c.keySciText.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
            Text("v1.0 RELEASE • CALCULATE", color = c.shiftAmber.copy(alpha = 0.85f), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.lcdBg)
                .border(2.dp, c.lcdBorder, RoundedCornerShape(12.dp)),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            LcdStatusBar(
                state = state,
                onCycleAngle = viewModel::cycleAngleUnit,
                onOpenSettings = onOpenSettings,
                onOpenHistory = viewModel::openHistory
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                NaturalMathRow(
                    row = state.expression,
                    cursor = state.cursor,
                    fontSize = 24.sp,
                    inkColor = c.lcdInk,
                    onCursorTap = viewModel::onCursorTap
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = state.availableFormats.isNotEmpty()) {
                        viewModel.onKeyAction(KeyAction.FORMAT)
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val formatBadge = state.activeFormattedOutput?.format?.badge.orEmpty()
                if (formatBadge.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("[$formatBadge]", color = c.lcdSubtleInk, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        Text(
                            text = "COPY",
                            color = c.lcdCursor,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                state.activeFormattedOutput?.plainText?.let { clipboard.setText(AnnotatedString(it)) }
                            }
                        )
                    }
                } else Spacer(Modifier.width(1.dp))

                Box(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    when {
                        state.isComputing -> CircularProgressIndicator(Modifier.size(20.dp), color = c.lcdInk, strokeWidth = 2.dp)
                        state.errorMessage != null -> Text(state.errorMessage, color = c.errorText, fontSize = 14.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        state.activeFormattedOutput != null -> {
                            val out = state.activeFormattedOutput!!
                            if (out.astNode != null && state.mathOutputEnabled) {
                                NaturalMathRow(out.astNode, cursor = null, fontSize = 23.sp, inkColor = c.lcdInk)
                            } else {
                                Text(out.plainText, color = c.lcdInk, fontSize = 25.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                        }
                        else -> Text("0", color = c.lcdSubtleInk.copy(alpha = 0.5f), fontSize = 24.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }

        CalculatorKeypad(
            shiftActive = state.shiftActive,
            metrics = metrics,
            onAction = { act -> viewModel.onKeyAction(act, onOpenSettings) }
        )
    }

    if (state.showToolsSheet) {
        ContextToolsBottomSheet(
            mode = CalcMode.CALCULATE,
            actions = listOf(
                ContextToolAction("catalog", "Open Full CATALOG (540+ Functions)", "Search functions, 47 CODATA constants & 40 unit conversions", "CAT"),
                ContextToolAction("graph", "Plot Expression / f(x) in 2D Grapher", "Pinch-zoom graph of current expression in x", "GRAPH"),
                ContextToolAction("toggle_math", "Toggle 2D Math / Linear Output", "Switch textbook fractions & radicals vs line output", if (state.mathOutputEnabled) "LINE" else "MATH"),
                ContextToolAction("copy_res", "Copy Result to Clipboard", "Copy active formatted answer", "COPY"),
                ContextToolAction("history", "Multi-Replay History & Search", "Browse, search, copy & replay previous calculations", "HIST"),
                ContextToolAction("clear_mem", "Clear All Variables (A–F, x, y, z, Ans)", "Reset stored variable memory to zero", "CLR M")
            ),
            onSelectAction = { id ->
                when (id) {
                    "catalog" -> viewModel.openCatalog()
                    "graph" -> {
                        val exprStr = state.expression.toPlainString().ifBlank {
                            if (state.variables.fxExpression.isNotBlank())
                                MathAstSerializer.deserializeRow(state.variables.fxExpression).toPlainString()
                            else "sin(x)"
                        }
                        onLaunchGrapher(
                            GraphPlotRequest(
                                title = "y = $exprStr",
                                series = listOf(
                                    GraphSeries("y", Color(0xFF4FD1C5)) { x ->
                                        runCatching { EquationSolver.evaluateFormulaString(exprStr, mapOf("x" to x), state.angleUnit) }.getOrNull()
                                    }
                                )
                            )
                        )
                    }
                    "toggle_math" -> viewModel.toggleMathOutput()
                    "copy_res" -> state.activeFormattedOutput?.plainText?.let { clipboard.setText(AnnotatedString(it)) }
                    "history" -> viewModel.openHistory()
                    "clear_mem" -> viewModel.clearAllVariables()
                }
            },
            onDismiss = viewModel::dismissDialogs
        )
    }

    if (state.showVariablesDialog) {
        VariablesDialog(
            variables = state.variables,
            storeMode = state.storePending,
            onSelectVariable = viewModel::insertVariableToken,
            onStoreVariable = viewModel::storeResultInVariable,
            onClearAll = viewModel::clearAllVariables,
            onDismiss = viewModel::dismissDialogs
        )
    }

    if (state.showFunctionsDialog) {
        FunctionsDialog(
            variables = state.variables,
            onInsertCall = viewModel::insertFunctionCall,
            onSaveCurrentAsFx = { viewModel.saveCurrentExpressionAsFunction(true) },
            onSaveCurrentAsGx = { viewModel.saveCurrentExpressionAsFunction(false) },
            onDismiss = viewModel::dismissDialogs
        )
    }

    if (state.showHistorySheet) {
        HistoryDialog(
            records = state.history,
            onLoadRecord = viewModel::loadHistoryRecord,
            onClearHistory = viewModel::clearHistory,
            onDismiss = viewModel::dismissDialogs
        )
    }
}
