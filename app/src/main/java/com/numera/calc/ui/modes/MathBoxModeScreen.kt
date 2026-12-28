package com.numera.calc.ui.modes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numera.calc.engine.*
import com.numera.calc.model.CalcMode
import com.numera.calc.model.CalcSettings
import com.numera.calc.ui.theme.LocalNumeraColors

@Composable
fun MathBoxModeScreen(
    settings: CalcSettings,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val c = LocalNumeraColors.current
    var simKind by remember { mutableStateOf(SimulationKind.DICE_ROLL) }
    var itemCount by remember { mutableIntStateOf(2) } // 1..3 dice or coins
    var trials by remember { mutableIntStateOf(100) } // 1..250
    var summary by remember { mutableStateOf<SimulationSummary?>(null) }

    fun runSim() {
        summary = when (simKind) {
            SimulationKind.DICE_ROLL -> MathBoxEngine.simulateDice(itemCount, trials)
            SimulationKind.COIN_TOSS -> MathBoxEngine.simulateCoins(itemCount, trials)
        }
    }

    LaunchedEffect(Unit) { runSim() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.chassisBg)
            .padding(horizontal = 6.dp)
    ) {
        ModeTopBar(CalcMode.MATH_BOX, settings, onOpenHome, onOpenSettings)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Simulator Type Switch
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SimulationKind.entries.forEach { k ->
                    val sel = k == simKind
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) c.shiftAmber else c.keySciBg)
                            .clickable { simKind = k; runSim() }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(k.label, color = if (sel) c.chassisBg else c.keyNumberText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Item count (1..3)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (simKind == SimulationKind.DICE_ROLL) "Dice:" else "Coins:",
                    color = c.keySciText,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
                (1..3).forEach { n ->
                    val sel = n == itemCount
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (sel) c.keyOpBg else c.keySciBg)
                            .border(1.dp, if (sel) c.shiftAmber else c.dpadBorder, RoundedCornerShape(7.dp))
                            .clickable { itemCount = n; runSim() }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$n", color = c.keyNumberText, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Trials Slider (1..250)
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Trials: $trials (max 250)", color = c.keySciText, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    Text("Mean: ${summary?.let { FormatEngine.formatDouble(it.sampleMean, settings) } ?: "—"}", color = c.shiftAmber, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = trials.toFloat(),
                    onValueChange = { trials = it.toInt().coerceIn(1, MathBoxEngine.MAX_TRIALS) },
                    valueRange = 1f..MathBoxEngine.MAX_TRIALS.toFloat(),
                    colors = SliderDefaults.colors(thumbColor = c.shiftAmber, activeTrackColor = c.shiftAmber)
                )
            }

            Button(
                onClick = ::runSim,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg)
            ) {
                Text(if (simKind == SimulationKind.DICE_ROLL) "ROLL $itemCount DICE × $trials" else "TOSS $itemCount COINS × $trials", fontWeight = FontWeight.Bold)
            }

            // Relative Frequency Table + Horizontal Bar Summary
            summary?.let { sim ->
                val maxFreq = sim.rows.maxOfOrNull { it.relativeFreq }?.coerceAtLeast(0.01) ?: 1.0
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.lcdBg)
                        .border(2.dp, c.lcdBorder, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Outcome", color = c.lcdSubtleInk, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1.1f))
                        Text("Freq", color = c.lcdSubtleInk, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(0.6f))
                        Text("Rel.F", color = c.lcdSubtleInk, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(0.9f))
                        Text("Theory", color = c.lcdSubtleInk, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(0.9f))
                    }
                    HorizontalDivider(color = c.lcdBorder)
                    sim.rows.forEach { row ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(row.outcomeLabel, color = c.lcdInk, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1.1f))
                                Text("${row.count}", color = c.lcdInk, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(0.6f))
                                Text(String.format("%.3f", row.relativeFreq), color = c.lcdInk, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(0.9f))
                                Text(String.format("%.3f", row.theoreticalProb), color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(0.9f))
                            }
                            // Bar summary
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(c.lcdBorder.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((row.relativeFreq / maxFreq).toFloat().coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(c.lcdCursor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
