package com.numera.calc.ui.modes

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
import com.numera.calc.model.CalcMode
import com.numera.calc.model.CalcSettings
import com.numera.calc.ui.theme.LocalNumeraColors

@Composable
fun ModeTopBar(
    mode: CalcMode,
    settings: CalcSettings,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCatalog: (() -> Unit)? = null,
    onOpenTools: (() -> Unit)? = null
) {
    val c = LocalNumeraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderChip("HOME", c.keyOpBg, c.keyOpText, onOpenHome)
            Column {
                Text(mode.title.uppercase(), color = c.keyNumberText, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "${settings.angleUnit.badge} · ${settings.numberFormatType.label}",
                    color = c.shiftAmber,
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            onOpenCatalog?.let { HeaderChip("CAT", c.keySciBg, c.shiftAmber, it) }
            onOpenTools?.let { HeaderChip("TOOLS", c.keyOpBg, c.keyOpText, it) }
            HeaderChip("⚙", c.keySciBg, c.keySciText, onOpenSettings)
        }
    }
}

@Composable
private fun HeaderChip(
    label: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(label, color = fg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
    }
}
