package com.numera.calc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numera.calc.model.*
import com.numera.calc.ui.theme.LocalNumeraColors

@Composable
fun GlobalSettingsDrawerContent(
    settings: CalcSettings,
    onUpdateSettings: (CalcSettings) -> Unit,
    onCloseDrawer: () -> Unit
) {
    val c = LocalNumeraColors.current
    ModalDrawerSheet(
        drawerContainerColor = c.chassisBg,
        modifier = Modifier.width(310.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "GLOBAL SETTINGS",
                    color = c.shiftAmber,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                TextButton(onClick = onCloseDrawer) {
                    Text("DONE", color = c.keyNumberText, fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = c.dpadBorder)

            // 1. Angle Unit
            SettingSectionTitle("Angle Unit")
            SegmentedOptions(
                options = AngleUnit.entries,
                selected = settings.angleUnit,
                labelOf = { "${it.badge} · ${it.label}" },
                onSelect = { onUpdateSettings(settings.copy(angleUnit = it)) }
            )

            // 2. Number Format (Fix, Sci, Norm 1, Norm 2)
            SettingSectionTitle("Number Format")
            SegmentedOptions(
                options = NumberFormatType.entries,
                selected = settings.numberFormatType,
                labelOf = { it.label },
                onSelect = { onUpdateSettings(settings.copy(numberFormatType = it)) }
            )
            if (settings.numberFormatType == NumberFormatType.FIX || settings.numberFormatType == NumberFormatType.SCI) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (settings.numberFormatType == NumberFormatType.FIX)
                            "Decimal places: ${settings.numberFormatDigits}"
                        else
                            "Significant digits: ${settings.numberFormatDigits.coerceIn(1, 9)}",
                        color = c.keySciText,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Slider(
                    value = settings.numberFormatDigits.toFloat(),
                    onValueChange = { onUpdateSettings(settings.copy(numberFormatDigits = it.toInt())) },
                    valueRange = if (settings.numberFormatType == NumberFormatType.SCI) 1f..9f else 0f..9f,
                    steps = if (settings.numberFormatType == NumberFormatType.SCI) 7 else 8,
                    colors = SliderDefaults.colors(thumbColor = c.shiftAmber, activeTrackColor = c.shiftAmber)
                )
            }

            // 3. Fraction Result (ab/c vs d/c)
            SettingSectionTitle("Fraction Result")
            SegmentedOptions(
                options = FractionResultMode.entries,
                selected = settings.fractionResultMode,
                labelOf = { "${it.label} (${if (it == FractionResultMode.MIXED) "Mixed" else "Improper"})" },
                onSelect = { onUpdateSettings(settings.copy(fractionResultMode = it)) }
            )

            // 4. Complex Result (a+bi vs r∠θ)
            SettingSectionTitle("Complex Result")
            SegmentedOptions(
                options = ComplexResultMode.entries,
                selected = settings.complexResultMode,
                labelOf = { it.label },
                onSelect = { onUpdateSettings(settings.copy(complexResultMode = it)) }
            )

            // 5. Decimal Mark (. vs ,)
            SettingSectionTitle("Decimal Mark")
            SegmentedOptions(
                options = DecimalMark.entries,
                selected = settings.decimalMark,
                labelOf = { it.label },
                onSelect = { onUpdateSettings(settings.copy(decimalMark = it)) }
            )

            // 6. Digit Separator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(c.keySciBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Digit Separator", color = c.keyNumberText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Group thousands (1,234,567)", color = c.lcdSubtleInk, fontSize = 11.sp)
                }
                Switch(
                    checked = settings.digitSeparator,
                    onCheckedChange = { onUpdateSettings(settings.copy(digitSeparator = it)) },
                    colors = SwitchDefaults.colors(checkedThumbColor = c.chassisBg, checkedTrackColor = c.shiftAmber)
                )
            }

            // 7. Display Theme & Textbook Output
            SettingSectionTitle("Display Theme")
            SegmentedOptions(
                options = CalcThemeMode.entries,
                selected = settings.themeMode,
                labelOf = { it.label },
                onSelect = { onUpdateSettings(settings.copy(themeMode = it)) }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(c.keySciBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("2D Math Output", color = c.keyNumberText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Textbook fractions & radicals", color = c.lcdSubtleInk, fontSize = 11.sp)
                }
                Switch(
                    checked = settings.mathOutputEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(mathOutputEnabled = it)) },
                    colors = SwitchDefaults.colors(checkedThumbColor = c.chassisBg, checkedTrackColor = c.shiftAmber)
                )
            }
        }
    }
}

@Composable
private fun SettingSectionTitle(title: String) {
    val c = LocalNumeraColors.current
    Text(
        text = title.uppercase(),
        color = c.lcdSubtleInk,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
    )
}

@Composable
private fun <T> SegmentedOptions(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    val c = LocalNumeraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { opt ->
            val isSel = opt == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSel) c.shiftAmber else c.keySciBg)
                    .border(1.dp, if (isSel) c.shiftAmber else c.dpadBorder, RoundedCornerShape(8.dp))
                    .clickable { onSelect(opt) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelOf(opt),
                    color = if (isSel) c.chassisBg else c.keyNumberText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
