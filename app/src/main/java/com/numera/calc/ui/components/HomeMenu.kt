package com.numera.calc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numera.calc.model.CalcMode
import com.numera.calc.ui.theme.LocalNumeraColors

@Composable
fun HomeMenuScreen(
    activeMode: CalcMode,
    onSelectMode: (CalcMode) -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalNumeraColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.chassisBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "NUMERA HOME",
                    color = c.keyNumberText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "All 13 Apps Active • ${activeMode.title}",
                    color = c.shiftAmber,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(c.keyOpBg)
                        .clickable { onOpenSettings() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("⚙ SETTINGS", color = c.keyOpText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(c.keySciBg)
                        .clickable { onClose() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("BACK", color = c.keySciText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(CalcMode.entries) { mode ->
                val isSelected = mode == activeMode
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) c.keyOpBg else c.keySciBg)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) c.shiftAmber else c.dpadBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectMode(mode) }
                        .padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(mode.shortCode, color = c.shiftAmber, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        if (isSelected) {
                            Text("●", color = c.shiftAmber, fontSize = 9.sp)
                        }
                    }

                    Text(mode.symbol, color = c.keyNumberText, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(mode.title, color = c.keyNumberText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(mode.subtitle, color = c.lcdSubtleInk, fontSize = 8.5.sp, textAlign = TextAlign.Center, maxLines = 1)
                    }
                }
            }
        }
    }
}
