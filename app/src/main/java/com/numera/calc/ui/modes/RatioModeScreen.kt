package com.numera.calc.ui.modes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import com.numera.calc.ast.FractionNode
import com.numera.calc.ast.RowNode
import com.numera.calc.ast.TokenNode
import com.numera.calc.engine.FormatEngine
import com.numera.calc.engine.RatioEngine
import com.numera.calc.engine.RatioResult
import com.numera.calc.engine.RatioTemplate
import com.numera.calc.model.CalcMode
import com.numera.calc.model.CalcSettings
import com.numera.calc.ui.components.NaturalMathRow
import com.numera.calc.ui.theme.LocalNumeraColors

@Composable
fun RatioModeScreen(
    settings: CalcSettings,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val c = LocalNumeraColors.current
    var template by remember { mutableStateOf(RatioTemplate.SOLVE_C) }
    var aText by remember { mutableStateOf("3") }
    var bText by remember { mutableStateOf("4") }
    var thirdText by remember { mutableStateOf("10") }
    var result by remember { mutableStateOf<RatioResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.chassisBg)
            .padding(horizontal = 8.dp)
    ) {
        ModeTopBar(CalcMode.RATIO, settings, onOpenHome, onOpenSettings)

        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RatioTemplate.entries.forEach { t ->
                    val sel = t == template
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) c.shiftAmber else c.keySciBg)
                            .clickable { template = t; result = null; error = null }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(t.label, color = if (sel) c.chassisBg else c.keyNumberText, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }
                }
            }

            // Visual proportion template card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.keySciBg)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(aText.ifBlank { "A" }, color = c.keyNumberText, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Text(":", color = c.shiftAmber, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(bText.ifBlank { "B" }, color = c.keyNumberText, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Text("=", color = c.shiftAmber, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (template == RatioTemplate.SOLVE_C) {
                    Text("X", color = c.shiftAmber, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                    Text(":", color = c.shiftAmber, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(thirdText.ifBlank { "D" }, color = c.keyNumberText, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                } else {
                    Text(thirdText.ifBlank { "C" }, color = c.keyNumberText, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text(":", color = c.shiftAmber, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("X", color = c.shiftAmber, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = aText, onValueChange = { aText = it }, label = { Text("A") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                )
                OutlinedTextField(
                    value = bText, onValueChange = { bText = it }, label = { Text("B") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                )
                OutlinedTextField(
                    value = thirdText, onValueChange = { thirdText = it },
                    label = { Text(if (template == RatioTemplate.SOLVE_C) "D" else "C") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                )
            }

            Button(
                onClick = {
                    error = null
                    try {
                        result = RatioEngine.solve(template, aText, bText, thirdText)
                    } catch (e: Exception) {
                        error = e.message ?: "Ratio Error"
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg)
            ) { Text("SOLVE FOR X", fontWeight = FontWeight.Bold) }

            error?.let { Text(it, color = c.errorText, fontFamily = FontFamily.Monospace) }

            result?.let { res ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.lcdBg)
                        .border(2.dp, c.lcdBorder, RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("EXACT FRACTION OUTPUT", color = c.lcdSubtleInk, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    val frac = res.exactFraction
                    if (frac.isInteger) {
                        Text("X = ${frac.num}", color = c.lcdInk, fontSize = 26.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("X =", color = c.lcdInk, fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            val ast = RowNode(
                                buildList {
                                    if (frac.signum < 0) add(TokenNode("-"))
                                    add(
                                        FractionNode(
                                            RowNode(listOf(TokenNode(frac.num.abs().toString()))),
                                            RowNode(listOf(TokenNode(frac.den.toString())))
                                        )
                                    )
                                }
                            )
                            NaturalMathRow(row = ast, cursor = null, fontSize = 26.sp, inkColor = c.lcdInk)
                        }
                        Text(
                            text = "≈ ${FormatEngine.formatNumber(res.decimalValue, settings)}",
                            color = c.lcdSubtleInk,
                            fontSize = 15.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
