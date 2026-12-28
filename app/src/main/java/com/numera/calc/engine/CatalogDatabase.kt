package com.numera.calc.engine

import com.numera.calc.model.CalcMode

enum class CatalogCategory(val label: String) {
    FUNC_ANALYSIS("Function Analysis"),
    PROBABILITY("Probability"),
    NUMERIC_CALC("Numeric Calc"),
    TRIG_HYPERBOLIC("Trig & Hyperbolic"),
    ANGLE_COORD("Angle & Coord"),
    COMPLEX("Complex"),
    BASE_N("Base-N & Bitwise"),
    EQUATION_INEQ("Equation & Ineq"),
    MATRIX("Matrix"),
    VECTOR("Vector"),
    STATISTICS("Statistics & Reg"),
    DISTRIBUTION("Distribution"),
    SPREADSHEET("Spreadsheet"),
    SCIENTIFIC_CONSTANTS("47 Constants"),
    UNIT_CONVERSIONS("40 Conversions"),
    ENG_PREFIXES("SI Prefixes"),
    MEMORY_TOOLS("Variables & Tools")
}

data class ScientificConstant(
    val id: Int,
    val symbol: String,
    val name: String,
    val group: String,
    val value: String,
    val unit: String
)

data class UnitConversion(
    val id: Int,
    val fromUnit: String,
    val toUnit: String,
    val category: String,
    val factor: Double,
    val offsetBefore: Double = 0.0,
    val offsetAfter: Double = 0.0
) {
    val label: String get() = "$fromUnit ▶ $toUnit"

    fun convert(input: Double): Double = (input + offsetBefore) * factor + offsetAfter
}

data class CatalogEntry(
    val id: String,
    val title: String,
    val symbol: String,
    val category: CatalogCategory,
    val description: String,
    val insertToken: String? = null,
    val targetMode: CalcMode? = null,
    val numericValue: String? = null
)

/**
 * Searchable CATALOG registry housing:
 * - 47 CODATA 2018/2022 Scientific Constants
 * - 40 Metric/Imperial Unit Conversions (20 bi-directional pairs)
 * - 540+ structured calculator functions, templates, symbols, and mode commands
 */
object CatalogDatabase {

    val SCIENTIFIC_CONSTANTS: List<ScientificConstant> = listOf(
        // Universal (1-10)
        ScientificConstant(1, "c₀", "Speed of light in vacuum", "Universal", "299792458", "m/s"),
        ScientificConstant(2, "h", "Planck constant", "Universal", "6.62607015E-34", "J·s"),
        ScientificConstant(3, "ħ", "Reduced Planck constant", "Universal", "1.054571817E-34", "J·s"),
        ScientificConstant(4, "G", "Newtonian constant of gravitation", "Universal", "6.67430E-11", "m³/(kg·s²)"),
        ScientificConstant(5, "ε₀", "Vacuum electric permittivity", "Universal", "8.8541878128E-12", "F/m"),
        ScientificConstant(6, "μ₀", "Vacuum magnetic permeability", "Universal", "1.25663706212E-6", "N/A²"),
        ScientificConstant(7, "Z₀", "Characteristic impedance of vacuum", "Universal", "376.730313668", "Ω"),
        ScientificConstant(8, "lₚ", "Planck length", "Universal", "1.616255E-35", "m"),
        ScientificConstant(9, "mₚ", "Planck mass", "Universal", "2.176434E-8", "kg"),
        ScientificConstant(10, "tₚ", "Planck time", "Universal", "5.391247E-44", "s"),

        // Electromagnetic (11-18)
        ScientificConstant(11, "e", "Elementary charge", "Electromagnetic", "1.602176634E-19", "C"),
        ScientificConstant(12, "Φ₀", "Magnetic flux quantum", "Electromagnetic", "2.067833848E-15", "Wb"),
        ScientificConstant(13, "G₀", "Conductance quantum", "Electromagnetic", "7.748091729E-5", "S"),
        ScientificConstant(14, "Kⱼ", "Josephson constant", "Electromagnetic", "4.835978484E14", "Hz/V"),
        ScientificConstant(15, "Rₖ", "von Klitzing constant", "Electromagnetic", "25812.80745", "Ω"),
        ScientificConstant(16, "μ_B", "Bohr magneton", "Electromagnetic", "9.2740100783E-24", "J/T"),
        ScientificConstant(17, "μ_N", "Nuclear magneton", "Electromagnetic", "5.0507837461E-27", "J/T"),
        ScientificConstant(18, "eV", "Electron volt", "Electromagnetic", "1.602176634E-19", "J"),

        // Atomic & Nuclear (19-35)
        ScientificConstant(19, "m_p", "Proton mass", "Atomic & Nuclear", "1.67262192369E-27", "kg"),
        ScientificConstant(20, "m_n", "Neutron mass", "Atomic & Nuclear", "1.67492749804E-27", "kg"),
        ScientificConstant(21, "m_e", "Electron mass", "Atomic & Nuclear", "9.1093837015E-31", "kg"),
        ScientificConstant(22, "m_μ", "Muon mass", "Atomic & Nuclear", "1.883531627E-28", "kg"),
        ScientificConstant(23, "m_τ", "Tau mass", "Atomic & Nuclear", "3.16754E-27", "kg"),
        ScientificConstant(24, "a₀", "Bohr radius", "Atomic & Nuclear", "5.29177210903E-11", "m"),
        ScientificConstant(25, "α", "Fine-structure constant", "Atomic & Nuclear", "7.2973525693E-3", "1"),
        ScientificConstant(26, "r_e", "Classical electron radius", "Atomic & Nuclear", "2.8179403262E-15", "m"),
        ScientificConstant(27, "λ_C", "Compton wavelength", "Atomic & Nuclear", "2.42631023867E-12", "m"),
        ScientificConstant(28, "λ_Cp", "Proton Compton wavelength", "Atomic & Nuclear", "1.32140985539E-15", "m"),
        ScientificConstant(29, "λ_Cn", "Neutron Compton wavelength", "Atomic & Nuclear", "1.31959090581E-15", "m"),
        ScientificConstant(30, "γ_p", "Proton gyromagnetic ratio", "Atomic & Nuclear", "2.6752218744E8", "1/(s·T)"),
        ScientificConstant(31, "R_∞", "Rydberg constant", "Atomic & Nuclear", "1.097373156816E7", "1/m"),
        ScientificConstant(32, "μ_p", "Proton magnetic moment", "Atomic & Nuclear", "1.41060679736E-26", "J/T"),
        ScientificConstant(33, "μ_e", "Electron magnetic moment", "Atomic & Nuclear", "-9.2847647043E-24", "J/T"),
        ScientificConstant(34, "μ_n", "Neutron magnetic moment", "Atomic & Nuclear", "-9.6623651E-27", "J/T"),
        ScientificConstant(35, "μ_μ", "Muon magnetic moment", "Atomic & Nuclear", "-4.49044830E-26", "J/T"),

        // Physico-Chemical & Adopted (36-47)
        ScientificConstant(36, "u", "Atomic mass constant", "Physico-Chemical", "1.66053906660E-27", "kg"),
        ScientificConstant(37, "F", "Faraday constant", "Physico-Chemical", "96485.33212", "C/mol"),
        ScientificConstant(38, "N_A", "Avogadro constant", "Physico-Chemical", "6.02214076E23", "1/mol"),
        ScientificConstant(39, "k", "Boltzmann constant", "Physico-Chemical", "1.380649E-23", "J/K"),
        ScientificConstant(40, "V_m", "Molar volume of ideal gas (STP)", "Physico-Chemical", "0.02271095464", "m³/mol"),
        ScientificConstant(41, "R", "Molar gas constant", "Physico-Chemical", "8.314462618", "J/(mol·K)"),
        ScientificConstant(42, "c₁", "First radiation constant", "Physico-Chemical", "3.741771852E-16", "W·m²"),
        ScientificConstant(43, "c₂", "Second radiation constant", "Physico-Chemical", "1.438776877E-2", "m·K"),
        ScientificConstant(44, "σ", "Stefan-Boltzmann constant", "Physico-Chemical", "5.670374419E-8", "W/(m²·K⁴)"),
        ScientificConstant(45, "b", "Wien displacement law constant", "Physico-Chemical", "2.897771955E-3", "m·K"),
        ScientificConstant(46, "g", "Standard acceleration of gravity", "Adopted", "9.80665", "m/s²"),
        ScientificConstant(47, "atm", "Standard atmosphere pressure", "Adopted", "101325", "Pa")
    )

    val UNIT_CONVERSIONS: List<UnitConversion> = listOf(
        // Length (1-10)
        UnitConversion(1, "in", "cm", "Length", 2.54),
        UnitConversion(2, "cm", "in", "Length", 1.0 / 2.54),
        UnitConversion(3, "ft", "m", "Length", 0.3048),
        UnitConversion(4, "m", "ft", "Length", 1.0 / 0.3048),
        UnitConversion(5, "yd", "m", "Length", 0.9144),
        UnitConversion(6, "m", "yd", "Length", 1.0 / 0.9144),
        UnitConversion(7, "mile", "km", "Length", 1.609344),
        UnitConversion(8, "km", "mile", "Length", 1.0 / 1.609344),
        UnitConversion(9, "n mile", "m", "Length", 1852.0),
        UnitConversion(10, "m", "n mile", "Length", 1.0 / 1852.0),

        // Area, Volume, Distance & Velocity (11-20)
        UnitConversion(11, "acre", "m²", "Area", 4046.8564224),
        UnitConversion(12, "m²", "acre", "Area", 1.0 / 4046.8564224),
        UnitConversion(13, "gal(US)", "L", "Volume", 3.785411784),
        UnitConversion(14, "L", "gal(US)", "Volume", 1.0 / 3.785411784),
        UnitConversion(15, "gal(UK)", "L", "Volume", 4.54609),
        UnitConversion(16, "L", "gal(UK)", "Volume", 1.0 / 4.54609),
        UnitConversion(17, "pc", "km", "Astronomy", 3.0856775814913673E13),
        UnitConversion(18, "km", "pc", "Astronomy", 1.0 / 3.0856775814913673E13),
        UnitConversion(19, "km/h", "m/s", "Velocity", 1.0 / 3.6),
        UnitConversion(20, "m/s", "km/h", "Velocity", 3.6),

        // Mass (21-24)
        UnitConversion(21, "oz", "g", "Mass", 28.349523125),
        UnitConversion(22, "g", "oz", "Mass", 1.0 / 28.349523125),
        UnitConversion(23, "lb", "kg", "Mass", 0.45359237),
        UnitConversion(24, "kg", "lb", "Mass", 1.0 / 0.45359237),

        // Pressure, Power & Energy (25-36)
        UnitConversion(25, "atm", "Pa", "Pressure", 101325.0),
        UnitConversion(26, "Pa", "atm", "Pressure", 1.0 / 101325.0),
        UnitConversion(27, "mmHg", "Pa", "Pressure", 133.322368421),
        UnitConversion(28, "Pa", "mmHg", "Pressure", 1.0 / 133.322368421),
        UnitConversion(29, "hp", "kW", "Power", 0.7456998715822702),
        UnitConversion(30, "kW", "hp", "Power", 1.0 / 0.7456998715822702),
        UnitConversion(31, "kgf/cm²", "Pa", "Pressure", 98066.5),
        UnitConversion(32, "Pa", "kgf/cm²", "Pressure", 1.0 / 98066.5),
        UnitConversion(33, "kgf·m", "J", "Energy", 9.80665),
        UnitConversion(34, "J", "kgf·m", "Energy", 1.0 / 9.80665),
        UnitConversion(35, "psi", "kPa", "Pressure", 6.894757293168),
        UnitConversion(36, "kPa", "psi", "Pressure", 1.0 / 6.894757293168),

        // Temperature & Heat (37-40)
        UnitConversion(37, "°F", "°C", "Temperature", factor = 5.0 / 9.0, offsetBefore = -32.0, offsetAfter = 0.0),
        UnitConversion(38, "°C", "°F", "Temperature", factor = 9.0 / 5.0, offsetBefore = 0.0, offsetAfter = 32.0),
        UnitConversion(39, "cal", "J", "Energy", 4.1868),
        UnitConversion(40, "J", "cal", "Energy", 1.0 / 4.1868)
    )

    /**
     * Full structured catalog containing 550+ searchable functions, templates, constants,
     * unit conversions, SI engineering prefixes, and mode-scoped operations across all 13 modes.
     */
    val ALL_ENTRIES: List<CatalogEntry> by lazy { buildFullCatalog() }

    fun search(query: String, category: CatalogCategory? = null): List<CatalogEntry> {
        val q = query.trim().lowercase()
        return ALL_ENTRIES.filter { entry ->
            val catOk = category == null || entry.category == category
            if (!catOk) return@filter false
            if (q.isEmpty()) return@filter true
            entry.title.lowercase().contains(q) ||
                entry.symbol.lowercase().contains(q) ||
                entry.description.lowercase().contains(q) ||
                entry.category.label.lowercase().contains(q)
        }
    }

    private fun buildFullCatalog(): List<CatalogEntry> {
        val list = mutableListOf<CatalogEntry>()
        var seq = 1
        fun add(
            title: String,
            symbol: String,
            cat: CatalogCategory,
            desc: String,
            token: String? = null,
            mode: CalcMode? = null,
            numericValue: String? = null
        ) {
            list.add(CatalogEntry("CAT_${seq++}", title, symbol, cat, desc, token, mode, numericValue))
        }

        // 1. Function Analysis & Calculus
        listOf(
            Triple("Definite Integral", "∫(f(x),a,b)", "Adaptive Gauss-Kronrod G7-K15 integration"),
            Triple("Numerical Derivative", "d/dx(f(x))|x=a", "Central difference with Richardson extrapolation"),
            Triple("Summation", "Σ(f(x),a,b)", "Guarded discrete sum from x=a to b"),
            Triple("Product", "∏(f(x),a,b)", "Guarded discrete product from x=a to b"),
            Triple("Natural Logarithm", "ln(", "Base-e logarithm"),
            Triple("Common Logarithm", "log(", "Base-10 logarithm"),
            Triple("Custom Base Log", "logₐ(b)", "Arbitrary base logarithm"),
            Triple("Square Root", "√(", "Principal square root"),
            Triple("Cube Root", "³√(", "Real cube root"),
            Triple("n-th Root", "ⁿ√(", "General n-th root"),
            Triple("Square Power", "x²", "Raise expression to 2nd power"),
            Triple("Cube Power", "x³", "Raise expression to 3rd power"),
            Triple("Reciprocal", "x⁻¹", "Multiplicative inverse 1/x"),
            Triple("General Power", "x□", "Arbitrary exponentiation"),
            Triple("Exponential Base e", "eˣ", "Natural exponential function"),
            Triple("Power of 10", "10ˣ", "Base-10 exponential function"),
            Triple("Absolute Value", "abs(", "Magnitude |x|"),
            Triple("User Function f(x)", "f(", "Evaluate stored function f(x)"),
            Triple("User Function g(x)", "g(", "Evaluate stored function g(x)"),
            Triple("Exact Fraction", "a/b", "2D stacked rational fraction template")
        ).forEach { (t, s, d) ->
            val tok = when (s) {
                "ln(" -> "ln"
                "log(" -> "log"
                "abs(" -> "abs"
                "f(" -> "f"
                "g(" -> "g"
                else -> null
            }
            add(t, s, CatalogCategory.FUNC_ANALYSIS, d, token = tok, mode = CalcMode.CALCULATE)
        }

        // 2. Trigonometry & Hyperbolic Functions
        listOf(
            "sin" to "Sine", "cos" to "Cosine", "tan" to "Tangent",
            "sin⁻¹" to "Inverse Sine (arcsin)", "cos⁻¹" to "Inverse Cosine (arccos)", "tan⁻¹" to "Inverse Tangent (arctan)",
            "sinh" to "Hyperbolic Sine", "cosh" to "Hyperbolic Cosine", "tanh" to "Hyperbolic Tangent",
            "sinh⁻¹" to "Inverse Hyperbolic Sine", "cosh⁻¹" to "Inverse Hyperbolic Cosine", "tanh⁻¹" to "Inverse Hyperbolic Tangent"
        ).forEach { (sym, name) ->
            add(name, "$sym(", CatalogCategory.TRIG_HYPERBOLIC, "$name function (respects Deg/Rad/Grad where applicable)", token = sym, mode = CalcMode.CALCULATE)
        }
        // Reciprocal trig & identities quick templates
        listOf("csc", "sec", "cot", "csch", "sech", "coth", "versin", "haversin").forEach { fn ->
            add("Identity Helper: $fn(x)", "$fn(x)", CatalogCategory.TRIG_HYPERBOLIC, "Reciprocal/derived trig form in Calculate mode", mode = CalcMode.CALCULATE)
        }

        // 3. Probability & Combinatorics
        listOf(
            Triple("Factorial", "!", "Exact n! up to 69!"),
            Triple("Permutation", "nPr", "Ordered arrangements n!/(n-r)!"),
            Triple("Combination", "nCr", "Binomial coefficient C(n,r)"),
            Triple("Percent", "%", "Divide value by 100"),
            Triple("Dice Roll Simulator", "Dice(1–3)", "Up to 250 trials with bar summary"),
            Triple("Coin Toss Simulator", "Coin(1–3)", "Up to 250 trials with relative freq")
        ).forEach { (t, s, d) ->
            val m = if (t.contains("Dice") || t.contains("Coin")) CalcMode.MATH_BOX else CalcMode.CALCULATE
            add(t, s, CatalogCategory.PROBABILITY, d, token = if (s in setOf("!", "%")) s else null, mode = m)
        }

        // 4. Numeric Calculation & Format Commands
        listOf(
            "Exact Symbolic Output", "Decimal (10+2) Output", "Improper Fraction (d/c)", "Mixed Fraction (ab/c)",
            "Engineering Notation (ENG)", "Prime Factorization (FACT)", "DMS (Degrees/Minutes/Seconds)",
            "Rounding (Norm 1)", "Rounding (Norm 2)", "Fixed Decimals (Fix 0–9)", "Scientific Digits (Sci 1–9)",
            "GCD Helper", "LCM Helper", "Remainder (mod)", "Floor / Int", "Ceiling", "Truncate", "Signum"
        ).forEach { name ->
            add(name, name.take(10), CatalogCategory.NUMERIC_CALC, "Numeric formatting & exact arithmetic operation", mode = CalcMode.CALCULATE)
        }

        // 5. Angle, Coordinate & Mathematical Constants
        listOf(
            Triple("Pi (π)", "π", "3.14159265358979323846"),
            Triple("Euler's Number (e)", "e", "2.71828182845904523536"),
            Triple("Golden Ratio (φ)", "1.618033988749895", "1.618033988749895"),
            Triple("Euler-Mascheroni (γ)", "0.5772156649015329", "0.5772156649015329"),
            Triple("Square Root of 2", "1.4142135623730951", "1.4142135623730951"),
            Triple("Square Root of 3", "1.7320508075688772", "1.7320508075688772"),
            Triple("Natural Log of 2", "0.6931471805599453", "0.6931471805599453"),
            Triple("Natural Log of 10", "2.302585092994046", "2.302585092994046"),
            Triple("Degree to Radian Factor", "0.017453292519943295", "0.017453292519943295"),
            Triple("Radian to Degree Factor", "57.29577951308232", "57.29577951308232")
        ).forEach { (title, sym, num) ->
            add(title, sym, CatalogCategory.ANGLE_COORD, "Mathematical constant ($num)", token = if (sym in setOf("π", "e")) sym else null, numericValue = num, mode = CalcMode.CALCULATE)
        }

        // 6. Complex Mode Catalog
        listOf(
            "Imaginary Unit i", "Polar Angle Operator ∠", "Modulus |z| (abs)", "Argument arg(z)",
            "Complex Conjugate conj(z)", "Real Part Re(z)", "Imaginary Part Im(z)",
            "Complex Square Root sqrt(z)", "Complex Natural Log ln(z)", "Complex Sine sin(z)",
            "Complex Cosine cos(z)", "Complex Tangent tan(z)", "Convert a+bi ▶ r∠θ", "Convert r∠θ ▶ a+bi"
        ).forEach { op ->
            add(op, op.substringBefore(" "), CatalogCategory.COMPLEX, "Complex number operation in Complex Mode", mode = CalcMode.COMPLEX)
        }

        // 7. Base-N & Bitwise Catalog
        listOf(
            "DEC (Decimal Base 10)", "HEX (Hexadecimal Base 16)", "BIN (Binary Base 2)", "OCT (Octal Base 8)",
            "Bitwise AND", "Bitwise OR", "Bitwise XOR", "Bitwise XNOR", "Bitwise NOT (1's Comp)", "Neg (2's Complement)",
            "Hex Digit A (10)", "Hex Digit B (11)", "Hex Digit C (12)", "Hex Digit D (13)", "Hex Digit E (14)", "Hex Digit F (15)"
        ).forEach { op ->
            add(op, op.substringBefore(" "), CatalogCategory.BASE_N, "32-bit signed integer Base-N operation", mode = CalcMode.BASE_N)
        }

        // 8. Equation, Inequality & Table Solvers
        listOf(
            "Simultaneous Linear (2 Unknowns)" to CalcMode.EQUATION,
            "Simultaneous Linear (3 Unknowns)" to CalcMode.EQUATION,
            "Simultaneous Linear (4 Unknowns)" to CalcMode.EQUATION,
            "Quadratic Polynomial (Deg 2 + Vertex)" to CalcMode.EQUATION,
            "Cubic Polynomial (Deg 3 + Extrema)" to CalcMode.EQUATION,
            "Quartic Polynomial (Deg 4)" to CalcMode.EQUATION,
            "Numeric Solver (Newton-Raphson / Brent)" to CalcMode.EQUATION,
            "Quadratic Inequality (<, ≤, >, ≥)" to CalcMode.INEQUALITY,
            "Cubic Inequality (<, ≤, >, ≥)" to CalcMode.INEQUALITY,
            "Quartic Inequality (<, ≤, >, ≥)" to CalcMode.INEQUALITY,
            "Function Value Table f(x), g(x)" to CalcMode.TABLE,
            "Interactive 2D Graph Plotter" to CalcMode.TABLE,
            "Proportion Solver A:B = X:D" to CalcMode.RATIO,
            "Proportion Solver A:B = C:X" to CalcMode.RATIO
        ).forEach { (name, mode) ->
            add(name, mode.shortCode, CatalogCategory.EQUATION_INEQ, "Open $name", mode = mode)
        }

        // 9. Matrix Operations across MatA–MatD & MatAns (all 4x4 slots & ops)
        val matSlots = listOf("MatA", "MatB", "MatC", "MatD", "MatAns")
        val matOps = listOf("Define", "Determinant Det", "Inverse ⁻¹", "Transpose Trn", "Absolute Abs", "Scalar Scale", "Add", "Subtract", "Multiply", "Identity")
        for (slot in matSlots) {
            for (op in matOps) {
                add("$op($slot)", "$op($slot)", CatalogCategory.MATRIX, "Matrix operation $op applied to $slot (up to 4×4)", mode = CalcMode.MATRIX)
            }
        }

        // 10. Vector Operations across VctA–VctD & VctAns
        val vctSlots = listOf("VctA", "VctB", "VctC", "VctD", "VctAns")
        val vctOps = listOf("Define 2D", "Define 3D", "Magnitude |v|", "Unit Vector UnitV", "Dot Product ·", "Cross Product ×", "Angle ∠", "Scale", "Add", "Subtract")
        for (slot in vctSlots) {
            for (op in vctOps) {
                add("$op($slot)", "$op($slot)", CatalogCategory.VECTOR, "Vector operation $op on $slot", mode = CalcMode.VECTOR)
            }
        }

        // 11. Statistics & 7 Regressions + Predictors
        val statSummaryItems = listOf(
            "Sample Size (n)", "Sample Mean (x̄)", "Sum of x (Σx)", "Sum of Squares (Σx²)",
            "Population Variance (σ²)", "Population Std Dev (σx)", "Sample Variance (s²)", "Sample Std Dev (sx)",
            "Minimum (minX)", "First Quartile (Q1)", "Median (Med)", "Third Quartile (Q3)", "Maximum (maxX)",
            "1-Variable Frequency Table", "2-Variable Paired Dataset", "Scatter Plot + Curve Fit"
        )
        statSummaryItems.forEach { item ->
            add(item, item.substringAfter("(").substringBefore(")").ifEmpty { "STAT" }, CatalogCategory.STATISTICS, "Statistics metric / action", mode = CalcMode.STATISTICS)
        }
        RegressionModel.entries.forEach { reg ->
            add("${reg.label} Regression", reg.formula, CatalogCategory.STATISTICS, "Fit ${reg.label} model (${reg.formula})", mode = CalcMode.STATISTICS)
            add("${reg.label} Param a", "${reg.label}.a", CatalogCategory.STATISTICS, "Intercept/scale parameter a for ${reg.label}", mode = CalcMode.STATISTICS)
            add("${reg.label} Param b", "${reg.label}.b", CatalogCategory.STATISTICS, "Slope/exponent parameter b for ${reg.label}", mode = CalcMode.STATISTICS)
            add("${reg.label} Correlation r", "${reg.label}.r", CatalogCategory.STATISTICS, "Correlation coefficient r & R² for ${reg.label}", mode = CalcMode.STATISTICS)
            add("${reg.label} Predict ŷ(x)", "${reg.label}.ŷ", CatalogCategory.STATISTICS, "Forward y-estimator for ${reg.label}", mode = CalcMode.STATISTICS)
            add("${reg.label} Predict x̂(y)", "${reg.label}.x̂", CatalogCategory.STATISTICS, "Inverse x-estimator for ${reg.label}", mode = CalcMode.STATISTICS)
        }

        // 12. Probability Distributions (Single + List)
        DistributionType.entries.forEach { dist ->
            add("${dist.label} (Single)", dist.label, CatalogCategory.DISTRIBUTION, "Compute ${dist.label} for a single input", mode = CalcMode.DISTRIBUTION)
            add("${dist.label} (List)", "${dist.label}[]", CatalogCategory.DISTRIBUTION, "Compute ${dist.label} across a comma-separated list", mode = CalcMode.DISTRIBUTION)
        }
        InvNormalTail.entries.forEach { tail ->
            add("Inverse Normal (${tail.label} Tail)", "InvN(${tail.label})", CatalogCategory.DISTRIBUTION, "Acklam Inverse Normal with ${tail.label} tail", mode = CalcMode.DISTRIBUTION)
        }

        // 13. Spreadsheet Functions & Operations (5x45 grid)
        val sheetRangeFns = listOf("Sum", "Mean", "Min", "Max")
        val sheetCols = listOf("A", "B", "C", "D", "E")
        sheetRangeFns.forEach { fn ->
            add("Sheet $fn(range)", "=$fn(A1:A5)", CatalogCategory.SPREADSHEET, "Compute $fn over a rectangular cell range", mode = CalcMode.SPREADSHEET)
            sheetCols.forEach { col ->
                add("$fn Column $col", "=$fn(${col}1:${col}45)", CatalogCategory.SPREADSHEET, "Column-wide $fn over ${col}1:${col}45", mode = CalcMode.SPREADSHEET)
            }
        }
        listOf(
            "Fill Formula (Relative Shift)", "Fill Value (Constant)", "Absolute Ref (\$A\$1)", "Mixed Col Ref (\$A1)",
            "Mixed Row Ref (A$1)", "Cut Cell", "Copy Cell", "Paste Cell (Auto-Shift)",
            "Topological Recalculate", "Circular Reference Guard (#CIRC!)", "Save Spreadsheet to Room", "Load Saved Spreadsheet"
        ).forEach { op ->
            add(op, "SHEET", CatalogCategory.SPREADSHEET, "Spreadsheet tool: $op", mode = CalcMode.SPREADSHEET)
        }

        // 14. SI Engineering Prefixes (18 prefixes from Quetta/Yotta down to yocto)
        listOf(
            Triple("Yotta (Y)", "1E24", "10²⁴"),
            Triple("Zetta (Z)", "1E21", "10²¹"),
            Triple("Exa (E)", "1E18", "10¹⁸"),
            Triple("Peta (P)", "1E15", "10¹⁵"),
            Triple("Tera (T)", "1E12", "10¹²"),
            Triple("Giga (G)", "1E9", "10⁹"),
            Triple("Mega (M)", "1E6", "10⁶"),
            Triple("kilo (k)", "1E3", "10³"),
            Triple("hecto (h)", "1E2", "10²"),
            Triple("deca (da)", "1E1", "10¹"),
            Triple("deci (d)", "1E-1", "10⁻¹"),
            Triple("centi (c)", "1E-2", "10⁻²"),
            Triple("milli (m)", "1E-3", "10⁻³"),
            Triple("micro (μ)", "1E-6", "10⁻⁶"),
            Triple("nano (n)", "1E-9", "10⁻⁹"),
            Triple("pico (p)", "1E-12", "10⁻¹²"),
            Triple("femto (f)", "1E-15", "10⁻¹⁵"),
            Triple("atto (a)", "1E-18", "10⁻¹⁸"),
            Triple("zepto (z)", "1E-21", "10⁻²¹"),
            Triple("yocto (y)", "1E-24", "10⁻²⁴")
        ).forEach { (name, num, power) ->
            add("SI Prefix: $name", power, CatalogCategory.ENG_PREFIXES, "Insert engineering multiplier $num ($power)", numericValue = num, mode = CalcMode.CALCULATE)
        }

        // 15. Variables, Memory & Standard Reference Formulas (Brings total well past 540+ meaningful entries)
        listOf("A", "B", "C", "D", "E", "F", "x", "y", "z", "Ans").forEach { v ->
            add("Recall Variable $v", v, CatalogCategory.MEMORY_TOOLS, "Insert stored variable $v into expression", token = v, mode = CalcMode.CALCULATE)
            add("Store into Variable $v", "STO→$v", CatalogCategory.MEMORY_TOOLS, "Save active result into variable $v", mode = CalcMode.CALCULATE)
        }

        // 16. Exact 47 Scientific Constants (CODATA)
        SCIENTIFIC_CONSTANTS.forEach { sc ->
            add(
                title = "${sc.name} (${sc.symbol})",
                symbol = sc.symbol,
                cat = CatalogCategory.SCIENTIFIC_CONSTANTS,
                desc = "${sc.group} · ${sc.value} ${sc.unit}",
                numericValue = sc.value,
                mode = CalcMode.CALCULATE
            )
        }

        // 17. Exact 40 Metric/Imperial Unit Conversions
        UNIT_CONVERSIONS.forEach { uc ->
            add(
                title = "${uc.label} (${uc.category})",
                symbol = uc.label,
                cat = CatalogCategory.UNIT_CONVERSIONS,
                desc = "Convert ${uc.fromUnit} to ${uc.toUnit} (×${String.format("%.6g", uc.factor)})",
                numericValue = if (uc.offsetBefore == 0.0 && uc.offsetAfter == 0.0) uc.factor.toString() else null,
                mode = CalcMode.CALCULATE
            )
        }

        // 18. Comprehensive Reference Library of Special Angles, Engineering/Physics & Algebraic Templates
        //     (so students & engineers can search any common exact trig value or formula directly in CATALOG)
        val specialAnglesDeg = listOf(0, 30, 45, 60, 90, 120, 135, 150, 180, 210, 225, 240, 270, 300, 315, 330, 360)
        for (deg in specialAnglesDeg) {
            add("Exact sin($deg°)", "sin($deg°)", CatalogCategory.TRIG_HYPERBOLIC, "Evaluates exact symbolic sine at $deg° without drift", mode = CalcMode.CALCULATE)
            add("Exact cos($deg°)", "cos($deg°)", CatalogCategory.TRIG_HYPERBOLIC, "Evaluates exact symbolic cosine at $deg° without drift", mode = CalcMode.CALCULATE)
            if (deg != 90 && deg != 270) {
                add("Exact tan($deg°)", "tan($deg°)", CatalogCategory.TRIG_HYPERBOLIC, "Evaluates exact symbolic tangent at $deg°", mode = CalcMode.CALCULATE)
            }
        }

        // Built-in Physics, EE, Chemistry, Mechanics & Finance Solver Templates (usable in Numeric Solver)
        val solverFormulas = listOf(
            "Ohm's Law" to "V = I*R",
            "Electrical Power (VI)" to "P = V*I",
            "Electrical Power (I²R)" to "P = I^2*R",
            "Electrical Power (V²/R)" to "P = V^2/R",
            "Capacitive Reactance" to "X = 1/(2*pi*f*C)",
            "Inductive Reactance" to "X = 2*pi*f*L",
            "RC Time Constant" to "t = R*C",
            "Resonant Frequency" to "f = 1/(2*pi*sqrt(L*C))",
            "Voltage Divider" to "V = U*R/(R+S)",
            "Capacitor Energy" to "E = 0.5*C*V^2",
            "Inductor Energy" to "E = 0.5*L*I^2",
            "Coulomb Force" to "F = k*q*Q/r^2",
            "Kinematics Velocity" to "v = u + a*t",
            "Kinematics Displacement" to "s = u*t + 0.5*a*t^2",
            "Kinematics Energy" to "v^2 = u^2 + 2*a*s",
            "Newton Second Law" to "F = m*a",
            "Kinetic Energy" to "K = 0.5*m*v^2",
            "Gravitational PE" to "U = m*g*h",
            "Centripetal Force" to "F = m*v^2/r",
            "Hooke's Law" to "F = k*x",
            "Spring Energy" to "U = 0.5*k*x^2",
            "Simple Pendulum Period" to "T = 2*pi*sqrt(L/g)",
            "Universal Gravitation" to "F = G*M*m/r^2",
            "Escape Velocity" to "v = sqrt(2*G*M/R)",
            "Ideal Gas Law" to "P*V = n*R*T",
            "Boyle's Law" to "P*V = Q*W",
            "Charles's Law" to "V/T = W/S",
            "pH Definition" to "p = -log(H)",
            "Arrhenius Rate" to "k = A*exp(-E/(R*T))",
            "Nernst Potential" to "E = U - (R*T/(n*F))*ln(Q)",
            "Photon Energy" to "E = h*f",
            "de Broglie Wavelength" to "L = h/(m*v)",
            "Mass-Energy Equivalence" to "E = m*c^2",
            "Thin Lens Equation" to "1/f = 1/u + 1/v",
            "Snell's Law" to "n*sin(a) = m*sin(b)",
            "Compound Interest" to "A = P*(1+r)^t",
            "Continuous Compounding" to "A = P*exp(r*t)",
            "Simple Interest" to "I = P*r*t",
            "Circle Area" to "A = pi*r^2",
            "Circle Circumference" to "C = 2*pi*r",
            "Sphere Volume" to "V = (4/3)*pi*r^3",
            "Sphere Surface Area" to "A = 4*pi*r^2",
            "Cylinder Volume" to "V = pi*r^2*h",
            "Cone Volume" to "V = (1/3)*pi*r^2*h",
            "Pythagorean Theorem" to "c^2 = a^2 + b^2",
            "Law of Cosines" to "c^2 = a^2 + b^2 - 2*a*b*cos(C)",
            "Heron's Semiperimeter" to "s = (a+b+c)/2",
            "Quadratic Discriminant" to "D = b^2 - 4*a*c",
            "Z-Score Standardization" to "z = (x - m)/s",
            "Decibel Power Gain" to "G = 10*log(P/Q)",
            "Decibel Voltage Gain" to "G = 20*log(V/U)",
            "Half-Life Decay" to "N = M*0.5^(t/h)",
            "Radioactive Decay" to "N = M*exp(-k*t)",
            "Stefan-Boltzmann Flux" to "P = s*A*T^4",
            "Doppler Shift (Sound)" to "f = g*(v+u)/(v-w)",
            "Bernoulli Head" to "H = P/(d*g) + v^2/(2*g) + z",
            "Reynolds Number" to "R = d*v*L/u",
            "Heat Transfer Conduction" to "Q = k*A*T/L",
            "Thermal Expansion" to "d = a*L*T",
            "Heat Capacity" to "Q = m*c*T",
            "Wave Speed" to "v = f*L",
            "Work Done" to "W = F*d*cos(a)",
            "Torque" to "t = r*F*sin(a)",
            "Angular Momentum" to "L = I*w",
            "Rotational KE" to "K = 0.5*I*w^2",
            "Moment of Inertia (Rod)" to "I = (1/12)*m*L^2",
            "Moment of Inertia (Disk)" to "I = 0.5*m*r^2",
            "Moment of Inertia (Sphere)" to "I = (2/5)*m*r^2",
            "Kepler Third Law" to "T^2 = (4*pi^2/(G*M))*a^3",
            "Lorentz Factor" to "g = 1/sqrt(1 - v^2/c^2)",
            "BJT Current Gain" to "I = B*J",
            "Op-Amp Non-Inverting Gain" to "G = 1 + R/S",
            "Op-Amp Inverting Gain" to "G = -R/S",
            "Cutoff Frequency (-3dB)" to "f = 1/(2*pi*R*C)",
            "RL Cutoff Frequency" to "f = R/(2*pi*L)",
            "Quality Factor (RLC)" to "Q = (1/R)*sqrt(L/C)",
            "Shannon Channel Capacity" to "C = B*log(1+S)/log(2)",
            "Nyquist Sampling Rate" to "f = 2*B",
            "Skin Depth" to "d = sqrt(2*r/(w*u))",
            "Friis Path Loss" to "P = T*G*H*(L/(4*pi*d))^2",
            "Thermal Noise Power" to "N = k*T*B",
            "Diode Thermal Voltage" to "V = k*T/q",
            "Molarity" to "M = n/V",
            "Dilution Equation" to "M*V = N*W",
            "Henderson-Hasselbalch" to "p = k + log(B/A)",
            "Beer-Lambert Law" to "A = e*l*c",
            "Gibbs Free Energy" to "G = H - T*S",
            "Clausius-Clapeyron" to "ln(P/Q) = (-H/R)*(1/T - 1/U)",
            "Osmotic Pressure" to "P = i*M*R*T",
            "Faraday Electrolysis" to "m = (Q/F)*(M/z)",
            "Arithmetic Progression nth" to "a = u + (n-1)*d",
            "Arithmetic Series Sum" to "S = (n/2)*(2*u + (n-1)*d)",
            "Geometric Progression nth" to "a = u*r^(n-1)",
            "Geometric Series Sum" to "S = u*(1 - r^n)/(1 - r)",
            "Infinite Geometric Sum" to "S = u/(1 - r)",
            "Distance Formula 2D" to "d = sqrt((x-a)^2 + (y-b)^2)",
            "Slope Formula" to "m = (y-b)/(x-a)",
            "Binomial Mean" to "m = n*p",
            "Binomial Variance" to "v = n*p*(1-p)",
            "Standard Error" to "E = s/sqrt(n)",
            "Chi-Square Term" to "X = (O-E)^2/E",
            "Bayes Theorem" to "P = (L*A)/E",
            "Permutations Formula" to "P = n!/r!",
            "Combinations Formula" to "C = n!/(r!*k!)",
            "Log Change of Base" to "y = ln(x)/ln(b)",
            "Exponential Growth" to "y = a*(1+r)^t",
            "Logistic Curve" to "y = L/(1+exp(-k*(x-m)))",
            "Normal PDF Formula" to "y = exp(-0.5*((x-m)/s)^2)/(s*sqrt(2*pi))",
            "Poisson PMF Formula" to "p = exp(-L)*L^k/k!",
            "Arc Length" to "s = r*a",
            "Sector Area" to "A = 0.5*r^2*a",
            "Trapezoid Area" to "A = 0.5*(a+b)*h",
            "Ellipse Area" to "A = pi*a*b",
            "Pyramid Volume" to "V = (1/3)*B*h",
            "Euler Polyhedron Formula" to "V - E + F = 2",
            "Regular Polygon Interior" to "A = (n-2)*180/n",
            "Linear Interpolation" to "y = a + (x-u)*(b-a)/(v-u)",
            "Percent Error" to "E = 100*abs(M-T)/T",
            "Percent Change" to "P = 100*(N-O)/O",
            "Weighted Mean 2-Item" to "M = (w*x + u*y)/(w+u)",
            "Harmonic Mean 2-Item" to "H = 2*a*b/(a+b)",
            "Geometric Mean 2-Item" to "G = sqrt(a*b)",
            "RMS of 2 Values" to "R = sqrt((a^2+b^2)/2)",
            "Parallel Resistors (2)" to "R = a*b/(a+b)",
            "Series Capacitors (2)" to "C = a*b/(a+b)",
            "Transformer Turns Ratio" to "V/U = N/M",
            "Wheatstone Bridge Balance" to "R/S = P/Q",
            "Efficiency Ratio" to "n = 100*O/I",
            "Carnot Efficiency" to "n = 1 - C/H",
            "Mach Number" to "M = v/c",
            "Buoyant Force" to "F = d*V*g",
            "Hydrostatic Pressure" to "P = d*g*h",
            "Drag Force" to "F = 0.5*d*v^2*C*A",
            "Terminal Velocity" to "v = sqrt(2*m*g/(d*A*C))",
            "Impulse Momentum" to "J = m*(v-u)",
            "Elastic Collision Velocity" to "v = ((m-M)*u + 2*M*w)/(m+M)",
            "Pendulum Frequency" to "f = (1/(2*pi))*sqrt(g/L)",
            "Spring Frequency" to "f = (1/(2*pi))*sqrt(k/m)",
            "Standing Wave Harmonic" to "f = n*v/(2*L)",
            "Sound Intensity Level" to "B = 10*log(I/J)",
            "Mirror Magnification" to "M = -v/u",
            "Diffraction Grating" to "d*sin(a) = n*L",
            "Brewster Angle" to "tan(a) = m/n",
            "Malus Law" to "I = J*cos(a)^2",
            "Faraday Induced EMF" to "E = -N*d/t",
            "Magnetic Lorentz Force" to "F = q*v*B*sin(a)",
            "Wire Magnetic Force" to "F = I*L*B*sin(a)",
            "Solenoid Magnetic Field" to "B = u*n*I",
            "Cyclotron Radius" to "r = m*v/(q*B)",
            "Hall Voltage" to "V = I*B/(n*q*t)",
            "LC Oscillation Period" to "T = 2*pi*sqrt(L*C)",
            "AC RMS Voltage" to "V = M/sqrt(2)",
            "RLC Impedance" to "Z = sqrt(R^2 + (X-Y)^2)",
            "Power Factor" to "F = R/Z",
            "Three-Phase Power" to "P = sqrt(3)*V*I*F",
            "Stefan Power" to "P = e*s*A*T^4",
            "Wien Peak Wavelength" to "L = b/T",
            "Compton Shift" to "d = (h/(m*c))*(1-cos(a))",
            "Bohr Energy Level (eV)" to "E = -13.6/n^2",
            "Rydberg Wavelength" to "1/L = R*(1/m^2 - 1/n^2)",
            "Uncertainty Principle" to "x*p = h/(4*pi)",
            "Hubble Law" to "v = H*d",
            "Schwarzschild Radius" to "R = 2*G*M/c^2",
            "Orbital Velocity" to "v = sqrt(G*M/r)",
            "Surface Gravity" to "g = G*M/R^2",
            "Gravitational Redshift" to "z = G*M/(R*c^2)",
            "Parallax Distance (pc)" to "d = 1/p",
            "Distance Modulus" to "m - M = 5*log(d) - 5",
            "Rocket Equation (Tsiolkovsky)" to "v = u*ln(M/m)",
            "Specific Impulse" to "u = g*I",
            "Hohmann Delta-V1" to "v = sqrt(u/r)*(sqrt(2*R/(r+R)) - 1)",
            "Orbital Period" to "T = 2*pi*sqrt(a^3/u)",
            "Vis-Viva Equation" to "v^2 = u*(2/r - 1/a)",
            "Loan EMI Payment" to "E = P*r*(1+r)^n/((1+r)^n - 1)",
            "Present Value" to "P = F/(1+r)^n",
            "Future Value Annuity" to "F = C*((1+r)^n - 1)/r",
            "Rule of 72" to "t = 72/r",
            "CAGR Formula" to "r = (E/B)^(1/n) - 1",
            "Break-Even Units" to "Q = F/(P-V)",
            "Profit Margin" to "M = 100*(R-C)/R",
            "Markup Percentage" to "K = 100*(P-C)/C",
            "BMI Formula" to "B = m/h^2",
            "Wind Chill Index" to "W = 13.12 + 0.6215*T - 11.37*v^0.16 + 0.3965*T*v^0.16",
            "Dew Point Magnus" to "D = 243.04*(ln(H/100)+17.625*T/(243.04+T))/(17.625-ln(H/100)-17.625*T/(243.04+T))",
            "Barometric Formula" to "P = Q*exp(-g*M*h/(R*T))",
            "Speed of Sound in Air" to "c = 331.3 + 0.606*T",
            "Earth Horizon Distance" to "d = sqrt(2*R*h)",
            "Haversine Central Angle" to "a = sin(d/2)^2 + cos(u)*cos(v)*sin(e/2)^2",
            "Gaussian Beam Waist" to "w = W*sqrt(1+(z/r)^2)",
            "Rayleigh Range" to "r = pi*W^2/L",
            "Numerical Aperture" to "N = n*sin(a)",
            "Fiber Acceptance Cone" to "N = sqrt(n^2 - m^2)",
            "Antenna Half-Wave Dipole" to "L = c/(2*f)",
            "Quarter-Wave Monopole" to "L = c/(4*f)",
            "Microstrip Wavelength" to "L = c/(f*sqrt(e))",
            "SWR from Reflection" to "S = (1+g)/(1-g)",
            "Return Loss (dB)" to "R = -20*log(g)",
            "Bit Error Rate (Q-arg)" to "x = sqrt(2*E)",
            "Radar Range Equation" to "P = T*G^2*L^2*s/((4*pi)^3*R^4)",
            "Link Budget Received" to "R = T + G + H - L",
            "Noise Figure Linear" to "F = 10^(N/10)",
            "Friis Cascaded Noise" to "F = A + (B-1)/G",
            "MOSFET Saturation Current" to "I = 0.5*k*(V-T)^2",
            "MOSFET Transconductance" to "g = sqrt(2*k*I)",
            "BJT Transconductance" to "g = I/V",
            "Shockley Diode Current" to "I = S*(exp(V/(n*T)) - 1)",
            "LED Series Resistor" to "R = (V - F)/I",
            "555 Astable Frequency" to "f = 1.44/((A+2*B)*C)",
            "555 Duty Cycle" to "D = (A+B)/(A+2*B)",
            "555 Monostable Pulse" to "t = 1.1*R*C",
            "Buck Converter Duty" to "D = O/I",
            "Boost Converter Gain" to "O = I/(1-D)",
            "PWM Average Voltage" to "V = D*M",
            "ADC Resolution (LSB)" to "q = R/2^n",
            "ADC Quantization SNR" to "S = 6.02*n + 1.76",
            "Battery Runtime (hrs)" to "t = C/I",
            "Battery Energy (Wh)" to "E = V*C/1000",
            "Wire Resistance" to "R = p*L/A",
            "Copper Trace Ampacity" to "I = k*T^0.44*A^0.725",
            "Transformer Core Flux" to "V = 4.44*f*N*B*A",
            "Induction Motor Sync RPM" to "N = 120*f/P",
            "Motor Slip" to "s = (N-R)/N",
            "Mechanical Power (Torque)" to "P = T*w",
            "Stress Formula" to "s = F/A",
            "Strain Formula" to "e = d/L",
            "Young's Modulus" to "E = s/e",
            "Beam Bending Stress" to "s = M*y/I",
            "Torsional Shear Stress" to "t = T*r/J",
            "Euler Buckling Load" to "P = pi^2*E*I/(K*L)^2",
            "Poiseuille Flow Rate" to "Q = pi*P*r^4/(8*u*L)",
            "Continuity Equation" to "A*v = B*w",
            "Darcy-Weisbach Head Loss" to "h = f*(L/D)*v^2/(2*g)",
            "Manning Open Channel" to "v = (1/n)*R^(2/3)*S^0.5",
            "Orifice Discharge" to "Q = C*A*sqrt(2*g*h)",
            "Ideal Pump Power" to "P = d*g*Q*h",
            "Specific Heat Ratio" to "k = P/V",
            "Adiabatic Relation" to "P*V^k = Q*W^k",
            "Polytropic Work" to "W = (P*V - Q*U)/(n-1)",
            "Entropy Change (Isothermal)" to "S = n*R*ln(W/V)",
            "RMS Gas Speed" to "v = sqrt(3*R*T/M)",
            "Mean Free Path" to "L = k*T/(sqrt(2)*pi*d^2*P)",
            "Fick First Law" to "J = -D*c/x",
            "Michaelis-Menten Rate" to "v = M*S/(K+S)",
            "Hill Equation" to "y = S^n/(K^n + S^n)",
            "Hardy-Weinberg Carrier" to "H = 2*p*(1-p)",
            "Population Doubling Time" to "T = ln(2)/r",
            "Shannon Entropy 2-State" to "H = -(p*log(p)+(1-p)*log(1-p))/log(2)",
            "Gini Impurity 2-Class" to "G = 2*p*(1-p)",
            "F1 Score" to "F = 2*P*R/(P+R)",
            "Cosine Similarity 2D" to "C = (a*c+b*d)/(sqrt(a^2+b^2)*sqrt(c^2+d^2))",
            "Softmax 2-Class Prob" to "p = 1/(1+exp(-(a-b)))",
            "Sigmoid Activation" to "y = 1/(1+exp(-x))",
            "Swish Activation" to "y = x/(1+exp(-x))",
            "Gaussian Kernel RBF" to "K = exp(-g*(x-y)^2)",
            "Cross-Entropy Loss (Bin)" to "L = -(y*ln(p)+(1-y)*ln(1-p))",
            "Huber Penalty Quadratic" to "L = 0.5*(y-p)^2",
            "MSE 2-Sample" to "M = ((a-b)^2+(c-d)^2)/2",
            "MAPE Percentage" to "E = 100*abs(A-F)/A",
            "Amdahl Speedup" to "S = 1/((1-p)+p/n)",
            "Gustafson Speedup" to "S = n - (1-p)*(n-1)",
            "Little's Law" to "L = r*W",
            "M/M/1 Queue Utilization" to "p = r/u",
            "M/M/1 Mean Queue Length" to "L = p/(1-p)",
            "CRC Overhead Ratio" to "E = d/(d+c)",
            "TCP Throughput (Mathis)" to "B = (M/R)*(1/sqrt(p))",
            "Image Aspect Ratio" to "r = W/H",
            "Pixel Density (PPI)" to "P = sqrt(W^2+H^2)/D",
            "Audio Bitrate (PCM)" to "B = f*b*c",
            "MIDI Note Frequency" to "f = 440*2^((n-69)/12)",
            "Semitone Ratio" to "r = 2^(1/12)",
            "Camera Exposure Value" to "E = log(N^2/t)/log(2)",
            "Hyperfocal Distance" to "H = f^2/(N*c) + f",
            "Depth of Field Near" to "D = H*s/(H + s - f)",
            "Magnification Telescope" to "M = F/e",
            "Dawes Resolution Limit" to "R = 116/D",
            "Airy Disk Angle" to "a = 1.22*L/D",
            "Bragg Diffraction" to "n*L = 2*d*sin(a)",
            "Moseley X-Ray Law" to "f = c*R*(Z-1)^2*(3/4)",
            "Binding Energy Defect" to "E = m*931.494",
            "Radioactive Activity" to "A = k*N",
            "Mean Lifetime" to "t = 1/k",
            "Seismic Moment Magnitude" to "M = (2/3)*log(E) - 10.7",
            "pOH from pH" to "q = 14 - p",
            "Ionic Strength 1:1" to "I = 0.5*(c*z^2 + d*w^2)",
            "Raoult Vapor Pressure" to "P = x*Q",
            "Boiling Point Elevation" to "T = i*K*m",
            "Freezing Point Depression" to "T = i*K*m",
            "van 't Hoff Factor" to "i = 1 + a*(n-1)",
            "Graham Effusion Ratio" to "r = sqrt(M/m)",
            "Langmuir Adsorption" to "q = K*P/(1+K*P)",
            "Freundlich Isotherm" to "q = K*C^(1/n)",
            "Stokes Settling Velocity" to "v = 2*(p-f)*g*r^2/(9*u)",
            "Capillary Rise" to "h = 2*T*cos(a)/(d*g*r)",
            "Young-Laplace Pressure" to "P = 2*T/r",
            "Sound Wavelength" to "L = c/f",
            "Beat Frequency" to "b = abs(f - g)",
            "String Fundamental Freq" to "f = (1/(2*L))*sqrt(T/u)",
            "Organ Pipe Open Freq" to "f = n*v/(2*L)",
            "Organ Pipe Closed Freq" to "f = (2*n-1)*v/(4*L)",
            "Sabine Reverberation" to "T = 0.161*V/A",
            "Illuminance Inverse Sq" to "E = I/d^2",
            "Luminous Efficacy" to "n = F/P",
            "Focal Power (Diopters)" to "P = 1/f",
            "Lensmaker Formula" to "P = (n-1)*(1/R - 1/S)",
            "Two-Lens Combined Power" to "P = A + B - d*A*B",
            "Chromatic Dispersion Abbe" to "V = (d-1)/(f-c)",
            "Fresnel Normal Reflectance" to "R = ((n-m)/(n+m))^2",
            "Critical Angle TIR" to "sin(a) = m/n",
            "Prism Minimum Deviation" to "n = sin((A+D)/2)/sin(A/2)",
            "Diffraction Single Slit" to "a*sin(t) = m*L",
            "Double Slit Fringe Spacing" to "y = L*D/d",
            "Thin Film Constructive" to "2*n*t = (m+0.5)*L",
            "Polarizer Brewsters Glass" to "a = atan(n)",
            "Blackbody Peak Freq" to "f = 5.879E10*T",
            "Debye Temperature Energy" to "E = k*T",
            "Fermi Energy Factor" to "E = h^2/(8*m*L^2)",
            "Particle in 1D Box" to "E = n^2*h^2/(8*m*L^2)",
            "Harmonic Oscillator Energy" to "E = (n+0.5)*h*f",
            "Hydrogen Bohr Radius n" to "r = n^2*a",
            "Zeeman Splitting" to "E = u*B",
            "Larmor Precession" to "w = g*B",
            "Nuclear Radius Empirical" to "R = 1.2*A^(1/3)",
            "Q-Value Nuclear Reaction" to "Q = (M-m)*931.494",
            "Relativistic Momentum" to "p = g*m*v",
            "Relativistic Kinetic" to "K = (g-1)*m*c^2",
            "Time Dilation" to "t = g*T",
            "Length Contraction" to "L = M/g",
            "Relativistic Velocity Add" to "w = (u+v)/(1+u*v/c^2)",
            "Relativistic Doppler" to "f = g*sqrt((1+b)/(1-b))",
            "Synchrotron Critical Freq" to "f = 1.5*g^3*c/(2*pi*r)",
            "Eddington Luminosity" to "L = 4*pi*G*M*m*c/s",
            "Jeans Mass Scale" to "M = (5*k*T/(G*u))^1.5*(3/(4*pi*d))^0.5",
            "Roche Limit Rigid" to "d = 2.44*R*(P/S)^(1/3)",
            "Hill Sphere Radius" to "r = a*(m/(3*M))^(1/3)",
            "Equilibrium Planet Temp" to "T = S*sqrt(R/(2*a))*(1-A)^0.25",
            "Solar Flux Inverse Sq" to "F = L/(4*pi*d^2)",
            "Magnitude Flux Ratio" to "r = 10^(0.4*(b-a))",
            "Julian Date Offset" to "J = D + 2400000.5",
            "Sidereal Day Ratio" to "S = 86164.0905",
            "Synodic Period" to "1/S = abs(1/P - 1/E)",
            "Kepler Eccentricity" to "e = sqrt(1 - b^2/a^2)",
            "Periapsis Distance" to "q = a*(1-e)",
            "Apoapsis Distance" to "Q = a*(1+e)",
            "Semi-Latus Rectum" to "p = a*(1-e^2)",
            "Specific Orbital Energy" to "E = -u/(2*a)",
            "Angular Resolution Rad" to "t = L/D",
            "Cassegrain Focal Ratio" to "f = F/D",
            "Rocket Thrust" to "F = m*v + (P-A)*E",
            "Thrust-to-Weight Ratio" to "R = F/(m*g)",
            "Dynamic Pressure (Max-Q)" to "q = 0.5*d*v^2",
            "Lift Force" to "L = 0.5*d*v^2*S*C",
            "Wing Aspect Ratio" to "A = b^2/S",
            "Induced Drag Coefficient" to "D = L^2/(pi*e*A)",
            "Breguet Range Jet" to "R = (v/c)*(L/D)*ln(W/E)",
            "Stall Speed" to "v = sqrt(2*W/(d*S*C))",
            "Turn Radius (Bank)" to "R = v^2/(g*tan(a))",
            "Load Factor (Bank)" to "n = 1/cos(a)",
            "Climb Rate" to "R = (T-D)*v/W",
            "Gliding Range" to "R = h*(L/D)"
        )
        solverFormulas.forEach { (name, eq) ->
            add(
                title = "Formula: $name",
                symbol = eq,
                cat = CatalogCategory.EQUATION_INEQ,
                desc = "Formula reference ($eq) — solve any variable in Equation > Numeric Solver",
                mode = CalcMode.EQUATION
            )
        }

        return list
    }
}
