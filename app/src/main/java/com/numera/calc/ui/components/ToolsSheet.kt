package com.numera.calc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numera.calc.model.CalcMode
import com.numera.calc.ui.theme.LocalNumeraColors

data class ContextToolAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String = ""
)

/**
 * Context-aware TOOLS bottom sheet: adapts its action set dynamically to the active mode.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContextToolsBottomSheet(
    mode: CalcMode,
    actions: List<ContextToolAction>,
    onSelectAction: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalNumeraColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.chassisBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${mode.title.uppercase()} TOOLS",
                        color = c.shiftAmber,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Context-aware actions for ${mode.title} mode",
                        color = c.lcdSubtleInk,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("CLOSE", color = c.keyNumberText, fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = c.dpadBorder)

            actions.forEach { act ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.keySciBg)
                        .border(1.dp, c.dpadBorder, RoundedCornerShape(10.dp))
                        .clickable {
                            onDismiss()
                            onSelectAction(act.id)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(act.title, color = c.keyNumberText, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Text(act.subtitle, color = c.lcdSubtleInk, fontSize = 11.sp)
                    }
                    if (act.badge.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(c.keyOpBg)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(act.badge, color = c.shiftAmber, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
