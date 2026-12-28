package com.numera.calc.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.numera.calc.engine.BigRational
import com.numera.calc.engine.ExactValue
import com.numera.calc.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.math.BigInteger

private val Context.calcDataStore: DataStore<Preferences> by preferencesDataStore(name = "numera_prefs")

data class PersistedAppState(
    val activeMode: CalcMode = CalcMode.CALCULATE,
    val settings: CalcSettings = CalcSettings(),
    val variables: VariableStore = VariableStore()
)

class CalculatorPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_MODE = stringPreferencesKey("active_mode")
        val ANGLE_UNIT = stringPreferencesKey("angle_unit")
        val NUM_FMT_TYPE = stringPreferencesKey("num_fmt_type")
        val NUM_FMT_DIGITS = intPreferencesKey("num_fmt_digits")
        val FRAC_RESULT = stringPreferencesKey("frac_result")
        val COMPLEX_RESULT = stringPreferencesKey("complex_result")
        val DECIMAL_MARK = stringPreferencesKey("decimal_mark")
        val DIGIT_SEP = booleanPreferencesKey("digit_sep")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MATH_OUTPUT = booleanPreferencesKey("math_output")
        val ANS = stringPreferencesKey("var_Ans")
        val FX = stringPreferencesKey("func_fx")
        val GX = stringPreferencesKey("func_gx")
        fun varKey(name: String) = stringPreferencesKey("var_$name")
    }

    val stateFlow: Flow<PersistedAppState> = context.calcDataStore.data.map { prefs ->
        val mode = prefs[Keys.ACTIVE_MODE]?.let { runCatching { CalcMode.valueOf(it) }.getOrNull() }
            ?: CalcMode.CALCULATE
        val settings = CalcSettings(
            angleUnit = prefs[Keys.ANGLE_UNIT]?.let { runCatching { AngleUnit.valueOf(it) }.getOrNull() }
                ?: AngleUnit.DEG,
            numberFormatType = prefs[Keys.NUM_FMT_TYPE]?.let { runCatching { NumberFormatType.valueOf(it) }.getOrNull() }
                ?: NumberFormatType.NORM_1,
            numberFormatDigits = (prefs[Keys.NUM_FMT_DIGITS] ?: 4).coerceIn(0, 9),
            fractionResultMode = prefs[Keys.FRAC_RESULT]?.let { runCatching { FractionResultMode.valueOf(it) }.getOrNull() }
                ?: FractionResultMode.IMPROPER,
            complexResultMode = prefs[Keys.COMPLEX_RESULT]?.let { runCatching { ComplexResultMode.valueOf(it) }.getOrNull() }
                ?: ComplexResultMode.RECTANGULAR,
            decimalMark = prefs[Keys.DECIMAL_MARK]?.let { runCatching { DecimalMark.valueOf(it) }.getOrNull() }
                ?: DecimalMark.DOT,
            digitSeparator = prefs[Keys.DIGIT_SEP] ?: false,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { CalcThemeMode.valueOf(it) }.getOrNull() }
                ?: CalcThemeMode.CLASSIC_LCD,
            mathOutputEnabled = prefs[Keys.MATH_OUTPUT] ?: true
        )
        val ans = prefs[Keys.ANS]?.let { decodeExactValue(it) } ?: ExactValue.ZERO
        val varMap = buildMap {
            for (name in VariableStore.USER_VARS) {
                prefs[Keys.varKey(name)]?.let { encoded ->
                    decodeExactValue(encoded)?.let { put(name, it) }
                }
            }
        }
        PersistedAppState(
            activeMode = mode,
            settings = settings,
            variables = VariableStore(
                values = varMap,
                ans = ans,
                fxExpression = prefs[Keys.FX].orEmpty(),
                gxExpression = prefs[Keys.GX].orEmpty()
            )
        )
    }

    suspend fun saveActiveMode(mode: CalcMode) {
        context.calcDataStore.edit { it[Keys.ACTIVE_MODE] = mode.name }
    }

    suspend fun saveSettings(settings: CalcSettings) {
        context.calcDataStore.edit {
            it[Keys.ANGLE_UNIT] = settings.angleUnit.name
            it[Keys.NUM_FMT_TYPE] = settings.numberFormatType.name
            it[Keys.NUM_FMT_DIGITS] = settings.numberFormatDigits
            it[Keys.FRAC_RESULT] = settings.fractionResultMode.name
            it[Keys.COMPLEX_RESULT] = settings.complexResultMode.name
            it[Keys.DECIMAL_MARK] = settings.decimalMark.name
            it[Keys.DIGIT_SEP] = settings.digitSeparator
            it[Keys.THEME_MODE] = settings.themeMode.name
            it[Keys.MATH_OUTPUT] = settings.mathOutputEnabled
        }
    }

    suspend fun saveAns(value: ExactValue) {
        context.calcDataStore.edit { it[Keys.ANS] = encodeExactValue(value) }
    }

    suspend fun saveVariable(name: String, value: ExactValue) {
        context.calcDataStore.edit { it[Keys.varKey(name)] = encodeExactValue(value) }
    }

    suspend fun clearVariables() {
        context.calcDataStore.edit { prefs ->
            VariableStore.USER_VARS.forEach { prefs.remove(Keys.varKey(it)) }
            prefs.remove(Keys.ANS)
        }
    }

    suspend fun saveFunctions(fxSerialized: String, gxSerialized: String) {
        context.calcDataStore.edit {
            it[Keys.FX] = fxSerialized
            it[Keys.GX] = gxSerialized
        }
    }

    private fun encodeExactValue(v: ExactValue): String = when (v) {
        is ExactValue.Rational -> "Q|${v.value.num}|${v.value.den}"
        is ExactValue.Radical -> "R|${v.coeff.num}|${v.coeff.den}|${v.radicand}"
        is ExactValue.PiMultiple -> "P|${v.coeff.num}|${v.coeff.den}"
        is ExactValue.Decimal -> "D|${v.value.toPlainString()}"
    }

    private fun decodeExactValue(s: String): ExactValue? = runCatching {
        val p = s.split("|")
        when (p[0]) {
            "Q" -> ExactValue.Rational(BigRational.create(BigInteger(p[1]), BigInteger(p[2])))
            "R" -> ExactValue.Radical(BigRational.create(BigInteger(p[1]), BigInteger(p[2])), BigInteger(p[3]))
            "P" -> ExactValue.PiMultiple(BigRational.create(BigInteger(p[1]), BigInteger(p[2])))
            "D" -> ExactValue.Decimal(BigDecimal(p[1]))
            else -> null
        }
    }.getOrNull()
}
