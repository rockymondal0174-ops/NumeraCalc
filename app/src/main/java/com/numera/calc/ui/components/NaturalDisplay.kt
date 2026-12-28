package com.numera.calc.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numera.calc.ast.*
import com.numera.calc.ui.theme.LocalNumeraColors

@Composable
fun NaturalMathRow(
    row: RowNode,
    cursor: CursorPath?,
    currentSteps: List<SlotStep> = emptyList(),
    fontSize: TextUnit = 24.sp,
    inkColor: Color = LocalNumeraColors.current.lcdInk,
    onCursorTap: ((CursorPath) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = LocalNumeraColors.current
    val isCursorHere = cursor != null && cursor.steps == currentSteps

    val infiniteTransition = rememberInfiniteTransition(label = "cursorBlink")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 900
                1f at 0
                1f at 450
                0f at 460
                0f at 890
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "blinkAlpha"
    )

    Row(
        modifier = modifier.clickable(
            enabled = onCursorTap != null,
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) {
            onCursorTap?.invoke(CursorPath(currentSteps, row.children.size))
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (row.children.isEmpty()) {
            if (isCursorHere) {
                CursorCaret(height = (fontSize.value * 1.1f).dp, color = c.lcdCursor.copy(alpha = cursorAlpha))
            }
            if (currentSteps.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(width = (fontSize.value * 0.65f).dp, height = (fontSize.value * 0.9f).dp)
                        .border(1.dp, inkColor.copy(alpha = 0.45f), RoundedCornerShape(2.dp))
                        .clickable(enabled = onCursorTap != null) {
                            onCursorTap?.invoke(CursorPath(currentSteps, 0))
                        }
                )
            }
        } else {
            row.children.forEachIndexed { idx, node ->
                if (isCursorHere && cursor?.index == idx) {
                    CursorCaret(height = (fontSize.value * 1.1f).dp, color = c.lcdCursor.copy(alpha = cursorAlpha))
                }
                Box(
                    modifier = Modifier.clickable(
                        enabled = onCursorTap != null && node is TokenNode,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onCursorTap?.invoke(CursorPath(currentSteps, idx + 1))
                    }
                ) {
                    RenderNode(node, cursor, currentSteps, idx, fontSize, inkColor, onCursorTap)
                }
            }
            if (isCursorHere && cursor?.index == row.children.size) {
                CursorCaret(height = (fontSize.value * 1.1f).dp, color = c.lcdCursor.copy(alpha = cursorAlpha))
            }
        }
    }
}

@Composable
private fun RenderNode(
    node: MathNode,
    cursor: CursorPath?,
    nodePath: List<SlotStep>,
    nodeIndex: Int,
    fontSize: TextUnit,
    inkColor: Color,
    onCursorTap: ((CursorPath) -> Unit)?
) {
    val subFontSize = (fontSize.value * 0.72f).coerceAtLeast(11f).sp
    val tinyFontSize = (fontSize.value * 0.56f).coerceAtLeast(9f).sp

    when (node) {
        is TokenNode -> {
            Text(node.text, color = inkColor, fontSize = fontSize, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium)
        }
        is FractionNode -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(IntrinsicSize.Max).padding(horizontal = 3.dp)
            ) {
                NaturalMathRow(node.numerator, cursor, nodePath + SlotStep(nodeIndex, 0), subFontSize, inkColor, onCursorTap, Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                Canvas(modifier = Modifier.widthIn(min = 24.dp).fillMaxWidth().height(2.dp)) {
                    drawLine(inkColor, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 2.5f)
                }
                NaturalMathRow(node.denominator, cursor, nodePath + SlotStep(nodeIndex, 1), subFontSize, inkColor, onCursorTap, Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
            }
        }
        is RootNode -> {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 2.dp)) {
                if (node.degree != null) {
                    Box(modifier = Modifier.offset(y = (-6).dp)) {
                        NaturalMathRow(node.degree, cursor, nodePath + SlotStep(nodeIndex, 0), tinyFontSize, inkColor, onCursorTap)
                    }
                }
                val radSlot = if (node.degree != null) 1 else 0
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 1.dp)) {
                    Canvas(modifier = Modifier.width(11.dp).height((fontSize.value * 1.15f).dp)) {
                        val path = Path().apply {
                            moveTo(0f, size.height * 0.58f)
                            lineTo(size.width * 0.35f, size.height * 0.52f)
                            lineTo(size.width * 0.65f, size.height * 0.94f)
                            lineTo(size.width, size.height * 0.06f)
                        }
                        drawPath(path, inkColor, style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    Column(modifier = Modifier.width(IntrinsicSize.Max)) {
                        Canvas(modifier = Modifier.widthIn(min = 18.dp).fillMaxWidth().height(2.dp)) {
                            drawLine(inkColor, Offset(0f, 1f), Offset(size.width, 1f), strokeWidth = 2.4f)
                        }
                        NaturalMathRow(node.radicand, cursor, nodePath + SlotStep(nodeIndex, radSlot), (fontSize.value * 0.9f).coerceAtLeast(13f).sp, inkColor, onCursorTap, Modifier.padding(start = 2.dp, end = 4.dp, top = 2.dp))
                    }
                }
            }
        }
        is PowerNode -> {
            Box(modifier = Modifier.offset(y = (-fontSize.value * 0.38f).dp).padding(horizontal = 1.dp)) {
                NaturalMathRow(node.exponent, cursor, nodePath + SlotStep(nodeIndex, 0), subFontSize, inkColor, onCursorTap)
            }
        }
        is LogBaseNode -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("log", color = inkColor, fontSize = fontSize, fontFamily = FontFamily.Monospace)
                Box(modifier = Modifier.offset(y = (fontSize.value * 0.28f).dp)) {
                    NaturalMathRow(node.base, cursor, nodePath + SlotStep(nodeIndex, 0), tinyFontSize, inkColor, onCursorTap)
                }
                Text("(", color = inkColor, fontSize = fontSize, fontFamily = FontFamily.Monospace)
                NaturalMathRow(node.argument, cursor, nodePath + SlotStep(nodeIndex, 1), fontSize, inkColor, onCursorTap)
                Text(")", color = inkColor, fontSize = fontSize, fontFamily = FontFamily.Monospace)
            }
        }
        is SigmaNode -> RenderBigOperator("Σ", node.lower, node.upper, node.body, cursor, nodePath, nodeIndex, fontSize, subFontSize, tinyFontSize, inkColor, onCursorTap)
        is ProductNode -> RenderBigOperator("∏", node.lower, node.upper, node.body, cursor, nodePath, nodeIndex, fontSize, subFontSize, tinyFontSize, inkColor, onCursorTap)
        is IntegralNode -> {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 2.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    NaturalMathRow(node.upper, cursor, nodePath + SlotStep(nodeIndex, 1), tinyFontSize, inkColor, onCursorTap)
                    Text("∫", color = inkColor, fontSize = (fontSize.value * 1.35f).sp, fontWeight = FontWeight.Medium)
                    NaturalMathRow(node.lower, cursor, nodePath + SlotStep(nodeIndex, 0), tinyFontSize, inkColor, onCursorTap)
                }
                Text("(", color = inkColor, fontSize = fontSize, fontFamily = FontFamily.Monospace)
                NaturalMathRow(node.body, cursor, nodePath + SlotStep(nodeIndex, 2), subFontSize, inkColor, onCursorTap)
                Text(")dx", color = inkColor, fontSize = subFontSize, fontFamily = FontFamily.Monospace)
            }
        }
        is DerivativeNode -> {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 2.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(IntrinsicSize.Max)) {
                    Text("d", color = inkColor, fontSize = tinyFontSize, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    Canvas(modifier = Modifier.width(18.dp).height(1.5.dp)) {
                        drawLine(inkColor, Offset(0f, 0.75f), Offset(size.width, 0.75f), strokeWidth = 2f)
                    }
                    Text("dx", color = inkColor, fontSize = tinyFontSize, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
                Text("(", color = inkColor, fontSize = fontSize, fontFamily = FontFamily.Monospace)
                NaturalMathRow(node.body, cursor, nodePath + SlotStep(nodeIndex, 0), subFontSize, inkColor, onCursorTap)
                Text(")|", color = inkColor, fontSize = fontSize, fontFamily = FontFamily.Monospace)
                Box(modifier = Modifier.offset(y = (fontSize.value * 0.22f).dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("x=", color = inkColor, fontSize = tinyFontSize, fontFamily = FontFamily.Monospace)
                        NaturalMathRow(node.atPoint, cursor, nodePath + SlotStep(nodeIndex, 1), tinyFontSize, inkColor, onCursorTap)
                    }
                }
            }
        }
        is RowNode -> NaturalMathRow(node, cursor, nodePath, fontSize, inkColor, onCursorTap)
    }
}

@Composable
private fun RenderBigOperator(
    symbol: String,
    lower: RowNode,
    upper: RowNode,
    body: RowNode,
    cursor: CursorPath?,
    nodePath: List<SlotStep>,
    nodeIndex: Int,
    fontSize: TextUnit,
    subFontSize: TextUnit,
    tinyFontSize: TextUnit,
    inkColor: Color,
    onCursorTap: ((CursorPath) -> Unit)?
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 2.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            NaturalMathRow(upper, cursor, nodePath + SlotStep(nodeIndex, 1), tinyFontSize, inkColor, onCursorTap)
            Text(symbol, color = inkColor, fontSize = (fontSize.value * 1.25f).sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("x=", color = inkColor, fontSize = tinyFontSize, fontFamily = FontFamily.Monospace)
                NaturalMathRow(lower, cursor, nodePath + SlotStep(nodeIndex, 0), tinyFontSize, inkColor, onCursorTap)
            }
        }
        Text("(", color = inkColor, fontSize = fontSize, fontFamily = FontFamily.Monospace)
        NaturalMathRow(body, cursor, nodePath + SlotStep(nodeIndex, 2), subFontSize, inkColor, onCursorTap)
        Text(")", color = inkColor, fontSize = fontSize, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun CursorCaret(height: androidx.compose.ui.unit.Dp, color: Color) {
    Canvas(modifier = Modifier.width(2.dp).height(height)) {
        drawLine(color, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), strokeWidth = 4f)
    }
}
