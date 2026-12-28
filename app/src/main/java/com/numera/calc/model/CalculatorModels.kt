package com.numera.calc.model

import com.numera.calc.ast.CursorPath
import com.numera.calc.ast.RowNode
import com.numera.calc.engine.ExactValue

enum class CalcMode(
    val title: String,
    val shortCode: String,
    val symbol: String,
    val subtitle: String
) {
    CALCULATE("Calculate", "CALC", "+−×÷", "Exact arithmetic & calculus"),
    COMPLEX("Complex", "CMPLX", "a+bi", "Rectangular & polar complex"),
    BASE_N("Base-N", "BASE", "0xFF", "32-bit DEC/HEX/BIN/OCT"),
    EQUATION("Equation", "EQN", "x=0", "Linear, Poly & Numeric solver"),
    INEQUALITY("Inequality", "INEQ", "x>0", "Degree 2–4 sign-chart solver"),
    TABLE("Table", "TBL", "f(x)", "Editable f(x), g(x) value table"),
    MATRIX("Matrix", "MAT", "[A]", "Up to 4×4 matrices & inverse"),
    VECTOR("Vector", "VCT", "v⃗", "2D/3D dot, cross & angle"),
    STATISTICS("Statistics", "STAT", "σ,x̄", "1-Var, 2-Var & 7 regressions"),
    DISTRIBUTION("Distribution", "DIST", "N(μ)", "Normal, Binomial & Poisson"),
    SPREADSHEET("Spreadsheet", "SHEET", "A1:E", "5×45 reactive formula grid"),
    RATIO("Ratio", "RATIO", "a:b", "Exact A:B = X:D & C:X"),
    MATH_BOX("Math Box", "MBOX", "🎲", "Dice & Coin trial simulators")
}

enum class AngleUnit(val badge: String, val label: String) {
    DEG("D", "Degrees"),
    RAD("R", "Radians"),
    GRAD("G", "Gradians");

    fun next(): AngleUnit = when (this) {
        DEG -> RAD
        RAD -> GRAD
        GRAD -> DEG
    }
}

enum class CalcThemeMode(val label: String) {
    CLASSIC_LCD("Classic LCD"),
    DARK_OLED("Dark Mode");

    fun toggle(): CalcThemeMode = when (this) {
        CLASSIC_LCD -> DARK_OLED
        DARK_OLED -> CLASSIC_LCD
    }
}

enum class NumberFormatType(val label: String) {
    NORM_1("Norm 1"),
    NORM_2("Norm 2"),
    FIX("Fix"),
    SCI("Sci")
}

enum class FractionResultMode(val label: String) {
    IMPROPER("d/c"),
    MIXED("ab/c")
}

enum class ComplexResultMode(val label: String) {
    RECTANGULAR("a+bi"),
    POLAR("r∠θ")
}

enum class DecimalMark(val char: Char, val label: String) {
    DOT('.', "Dot (.)"),
    COMMA(',', "Comma (,)")
}

data class CalcSettings(
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val numberFormatType: NumberFormatType = NumberFormatType.NORM_1,
    val numberFormatDigits: Int = 4,
    val fractionResultMode: FractionResultMode = FractionResultMode.IMPROPER,
    val complexResultMode: ComplexResultMode = ComplexResultMode.RECTANGULAR,
    val decimalMark: DecimalMark = DecimalMark.DOT,
    val digitSeparator: Boolean = false,
    val themeMode: CalcThemeMode = CalcThemeMode.CLASSIC_LCD,
    val mathOutputEnabled: Boolean = true
)

enum class DisplayFormat(val badge: String, val label: String) {
    EXACT("EXACT", "Exact Symbolic"),
    DECIMAL("DEC", "Decimal"),
    IMPROPER_FRAC("d/c", "Improper Fraction"),
    MIXED_FRAC("ab/c", "Mixed Fraction"),
    ENGINEERING("ENG", "Engineering"),
    PRIME_FACTOR("FACT", "Prime Factors"),
    DMS("°'\"", "Deg/Min/Sec")
}

data class FormattedOutput(
    val format: DisplayFormat,
    val plainText: String,
    val astNode: RowNode? = null
)

data class VariableStore(
    val values: Map<String, ExactValue> = emptyMap(),
    val ans: ExactValue = ExactValue.ZERO,
    val fxExpression: String = "",
    val gxExpression: String = ""
) {
    companion object {
        val USER_VARS = listOf("A", "B", "C", "D", "E", "F", "x", "y", "z")
    }

    fun hasAnyMemory(): Boolean =
        values.values.any { !it.isZero() } || !ans.isZero()
}

data class HistoryRecord(
    val id: Long = 0,
    val expressionSerialized: String,
    val expressionDisplay: String,
    val resultDisplay: String,
    val angleUnit: AngleUnit,
    val timestamp: Long
)

data class CalculatorUiState(
    val activeMode: CalcMode = CalcMode.CALCULATE,
    val showHomeMenu: Boolean = false,
    val settings: CalcSettings = CalcSettings(),
    val expression: RowNode = RowNode(),
    val cursor: CursorPath = CursorPath(),
    val exactResult: ExactValue? = null,
    val availableFormats: List<FormattedOutput> = emptyList(),
    val activeFormatIndex: Int = 0,
    val errorMessage: String? = null,
    val isComputing: Boolean = false,
    val shiftActive: Boolean = false,
    val storePending: Boolean = false,
    val variables: VariableStore = VariableStore(),
    val history: List<HistoryRecord> = emptyList(),
    val historyBrowseIndex: Int? = null,
    val showVariablesDialog: Boolean = false,
    val showFunctionsDialog: Boolean = false,
    val showHistorySheet: Boolean = false,
    val showCatalogDialog: Boolean = false,
    val showToolsSheet: Boolean = false
) {
    val angleUnit: AngleUnit get() = settings.angleUnit
    val themeMode: CalcThemeMode get() = settings.themeMode
    val mathOutputEnabled: Boolean get() = settings.mathOutputEnabled
    val activeFormattedOutput: FormattedOutput?
        get() = availableFormats.getOrNull(activeFormatIndex)
}
