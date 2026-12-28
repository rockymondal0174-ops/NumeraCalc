package com.numera.calc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numera.calc.model.CalculatorUiState
import com.numera.calc.model.NumberFormatType
import com.numera.calc.ui.theme.LocalNumeraColors

@Composable
fun LcdStatusBar(
    state: CalculatorUiState,
    onCycleAngle: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalNumeraColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusBadge(
                text = "S",
                active = state.shiftActive,
                activeBg = c.shiftAmber,
                activeFg = c.chassisBg
            )
            if (state.storePending) {
                StatusBadge("STO", true, activeBg = c.shiftAmber, activeFg = c.chassisBg)
            }
            StatusBadge(
                text = state.angleUnit.badge,
                active = true,
                modifier = Modifier.clickable { onCycleAngle() }
            )
            if (state.settings.numberFormatType == NumberFormatType.FIX) {
                StatusBadge("FIX${state.settings.numberFormatDigits}", true)
            } else if (state.settings.numberFormatType == NumberFormatType.SCI) {
                StatusBadge("SCI${state.settings.numberFormatDigits}", true)
            }
            StatusBadge(if (state.mathOutputEnabled) "Math" else "Line", true)
            if (state.variables.hasAnyMemory()) {
                StatusBadge("M", true)
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HIST",
                color = c.lcdSubtleInk,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onOpenHistory() }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
            Text(
                text = "⚙ SET",
                color = c.lcdSubtleInk,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onOpenSettings() }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun StatusBadge(
    text: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    activeBg: androidx.compose.ui.graphics.Color? = null,
    activeFg: androidx.compose.ui.graphics.Color? = null
) {
    val c = LocalNumeraColors.current
    val bg = if (active) (activeBg ?: c.statusBadgeBg) else c.lcdSubtleInk.copy(alpha = 0.14f)
    val fg = if (active) (activeFg ?: c.statusBadgeText) else c.lcdSubtleInk.copy(alpha = 0.45f)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(bg)
            .padding(horizontal = 4.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}
