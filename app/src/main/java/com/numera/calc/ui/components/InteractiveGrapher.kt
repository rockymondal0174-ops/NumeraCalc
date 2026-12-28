package com.numera.calc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.numera.calc.engine.FormatEngine
import com.numera.calc.model.CalcSettings
import com.numera.calc.ui.theme.LocalNumeraColors
import kotlin.math.*

data class GraphSeries(
    val label: String,
    val color: Color,
    val evaluator: (Double) -> Double?
)

data class GraphPoint(
    val x: Double,
    val y: Double,
    val label: String = "",
    val color: Color = Color(0xFFFFB74D)
)

data class GraphPlotRequest(
    val title: String,
    val series: List<GraphSeries> = emptyList(),
    val scatterPoints: List<GraphPoint> = emptyList(),
    val highlightMarkers: List<GraphPoint> = emptyList(),
    val initialXRange: ClosedFloatingPointRange<Double> = -10.0..10.0,
    val initialYRange: ClosedFloatingPointRange<Double> = -10.0..10.0
)

/**
 * Mobile-native Interactive 2D Grapher (replaces physical QR export).
 * Supports pinch-to-zoom, 2D pan, tap-to-trace (x, y) readout, multi-curve rendering,
 * scatter plots, and root/vertex markers.
 */
@Composable
fun InteractiveGrapherDialog(
    request: GraphPlotRequest,
    settings: CalcSettings,
    onDismiss: () -> Unit
) {
    val c = LocalNumeraColors.current
    var centerX by remember(request) { mutableDoubleStateOf(0.5 * (request.initialXRange.start + request.initialXRange.endInclusive)) }
    var centerY by remember(request) { mutableDoubleStateOf(0.5 * (request.initialYRange.start + request.initialYRange.endInclusive)) }
    var spanX by remember(request) { mutableDoubleStateOf((request.initialXRange.endInclusive - request.initialXRange.start).coerceAtLeast(1e-3)) }
    var spanY by remember(request) { mutableDoubleStateOf((request.initialYRange.endInclusive - request.initialYRange.start).coerceAtLeast(1e-3)) }
    var traceX by remember(request) { mutableStateOf<Double?>(null) }

    fun resetView() {
        centerX = 0.5 * (request.initialXRange.start + request.initialXRange.endInclusive)
        centerY = 0.5 * (request.initialYRange.start + request.initialYRange.endInclusive)
        spanX = (request.initialXRange.endInclusive - request.initialXRange.start).coerceAtLeast(1e-3)
        spanY = (request.initialYRange.endInclusive - request.initialYRange.start).coerceAtLeast(1e-3)
        traceX = null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.86f)
                .clip(RoundedCornerShape(16.dp))
                .background(c.chassisBg)
                .border(1.5.dp, c.dpadBorder, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("2D INTERACTIVE GRAPHER", color = c.shiftAmber, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    Text(request.title, color = c.keyNumberText, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
                }
                TextButton(onClick = onDismiss) { Text("CLOSE", color = c.keyNumberText, fontWeight = FontWeight.Bold) }
            }

            // Legend + Trace Readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    request.series.forEach { s ->
                        Text("■ ${s.label}", color = s.color, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    if (request.scatterPoints.isNotEmpty()) {
                        Text("● Data (${request.scatterPoints.size})", color = c.shiftAmber, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }

            val traceReadout = remember(traceX, request) {
                val tx = traceX ?: return@remember "Pinch to zoom · Drag to pan · Tap to trace"
                val vals = request.series.mapNotNull { s ->
                    val y = runCatching { s.evaluator(tx) }.getOrNull()
                    if (y != null && y.isFinite()) "${s.label}=${FormatEngine.formatDouble(y, settings)}" else null
                }
                val suffix = if (vals.isEmpty()) "" else "  |  " + vals.joinToString("  ")
                "x = ${FormatEngine.formatDouble(tx, settings)}$suffix"
            }

            Text(
                text = traceReadout,
                color = c.lcdCursor,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )

            // Interactive Canvas Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0E141B))
                    .border(1.5.dp, c.lcdBorder, RoundedCornerShape(12.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val z = zoom.coerceIn(0.5f, 2.5f).toDouble()
                                val nextSpanX = (spanX / z).coerceIn(1e-4, 1e6)
                                val nextSpanY = (spanY / z).coerceIn(1e-4, 1e6)
                                val dxWorld = -pan.x / size.width.coerceAtLeast(1) * nextSpanX
                                val dyWorld = pan.y / size.height.coerceAtLeast(1) * nextSpanY
                                spanX = nextSpanX
                                spanY = nextSpanY
                                centerX += dxWorld
                                centerY += dyWorld
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val xMin = centerX - spanX / 2.0
                                traceX = xMin + (offset.x / size.width.coerceAtLeast(1)) * spanX
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val xMin = centerX - spanX / 2.0
                    val xMax = centerX + spanX / 2.0
                    val yMin = centerY - spanY / 2.0
                    val yMax = centerY + spanY / 2.0

                    fun toScreenX(x: Double): Float = ((x - xMin) / (xMax - xMin) * w).toFloat()
                    fun toScreenY(y: Double): Float = (h - (y - yMin) / (yMax - yMin) * h).toFloat()

                    // 1. Adaptive Gridlines
                    val stepX = niceGridStep(spanX / 6.0)
                    val stepY = niceGridStep(spanY / 6.0)
                    val gridColor = Color(0xFF233040)
                    val axisColor = Color(0xFF6B829E)

                    var gx = floor(xMin / stepX) * stepX
                    var guard = 0
                    while (gx <= xMax && guard++ < 60) {
                        val sx = toScreenX(gx)
                        drawLine(gridColor, Offset(sx, 0f), Offset(sx, h), strokeWidth = 1f)
                        gx += stepX
                    }

                    var gy = floor(yMin / stepY) * stepY
                    guard = 0
                    while (gy <= yMax && guard++ < 60) {
                        val sy = toScreenY(gy)
                        drawLine(gridColor, Offset(0f, sy), Offset(w, sy), strokeWidth = 1f)
                        gy += stepY
                    }

                    // 2. X & Y Origin Axes
                    if (0.0 in xMin..xMax) {
                        val ox = toScreenX(0.0)
                        drawLine(axisColor, Offset(ox, 0f), Offset(ox, h), strokeWidth = 2.5f)
                    }
                    if (0.0 in yMin..yMax) {
                        val oy = toScreenY(0.0)
                        drawLine(axisColor, Offset(0f, oy), Offset(w, oy), strokeWidth = 2.5f)
                    }

                    // 3. Plot Continuous Curve Series with Asymptote Discontinuity Guard
                    val samples = 280
                    for (series in request.series) {
                        val path = Path()
                        var penDown = false
                        var prevScreenY = 0f
                        for (i in 0..samples) {
                            val x = xMin + (i.toDouble() / samples) * (xMax - xMin)
                            val y = runCatching { series.evaluator(x) }.getOrNull()
                            if (y == null || !y.isFinite()) {
                                penDown = false
                                continue
                            }
                            val sx = toScreenX(x)
                            val sy = toScreenY(y)
                            val jumpTooLarge = penDown && abs(sy - prevScreenY) > h * 1.4f
                            if (!penDown || jumpTooLarge || sy < -h * 2f || sy > h * 3f) {
                                if (sy in -h * 2f..h * 3f) {
                                    path.moveTo(sx, sy)
                                    penDown = true
                                } else {
                                    penDown = false
                                }
                            } else {
                                path.lineTo(sx, sy)
                            }
                            prevScreenY = sy
                        }
                        drawPath(path, color = series.color, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
                    }

                    // 4. Scatter Points (Statistics Mode)
                    for (pt in request.scatterPoints) {
                        val sx = toScreenX(pt.x)
                        val sy = toScreenY(pt.y)
                        if (sx in -20f..(w + 20f) && sy in -20f..(h + 20f)) {
                            drawCircle(color = pt.color, radius = 7f, center = Offset(sx, sy))
                            drawCircle(color = Color.White, radius = 3f, center = Offset(sx, sy))
                        }
                    }

                    // 5. Highlight Markers (Roots / Vertex / Extrema)
                    for (mk in request.highlightMarkers) {
                        val sx = toScreenX(mk.x)
                        val sy = toScreenY(mk.y)
                        if (sx in -20f..(w + 20f) && sy in -20f..(h + 20f)) {
                            drawCircle(color = mk.color, radius = 9f, center = Offset(sx, sy), style = Stroke(width = 3f))
                            drawCircle(color = mk.color, radius = 4f, center = Offset(sx, sy))
                        }
                    }

                    // 6. Trace Crosshair
                    traceX?.let { tx ->
                        val sx = toScreenX(tx)
                        drawLine(Color(0x994FD1C5), Offset(sx, 0f), Offset(sx, h), strokeWidth = 1.8f)
                        request.series.forEach { s ->
                            val ty = runCatching { s.evaluator(tx) }.getOrNull()
                            if (ty != null && ty.isFinite()) {
                                val sy = toScreenY(ty)
                                if (sy in 0f..h) {
                                    drawCircle(color = s.color, radius = 7f, center = Offset(sx, sy))
                                    drawCircle(color = Color.White, radius = 3f, center = Offset(sx, sy))
                                }
                            }
                        }
                    }
                }

                // Viewport bounds overlay
                val xMin = centerX - spanX / 2.0
                val xMax = centerX + spanX / 2.0
                val yMin = centerY - spanY / 2.0
                val yMax = centerY + spanY / 2.0
                Text(
                    text = "X:[${String.format("%.2g", xMin)}, ${String.format("%.2g", xMax)}]  Y:[${String.format("%.2g", yMin)}, ${String.format("%.2g", yMax)}]",
                    color = Color(0xFFB8C7DC),
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xAA0E141B))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // Zoom & Reset Controls
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { spanX *= 0.65; spanY *= 0.65 },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = c.keyOpBg)
                ) { Text("Zoom +", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                Button(
                    onClick = { spanX *= 1.5; spanY *= 1.5 },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = c.keyOpBg)
                ) { Text("Zoom −", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                Button(
                    onClick = ::resetView,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = c.keyExeBg)
                ) { Text("Reset View", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            }
        }
    }
}

private fun niceGridStep(rawStep: Double): Double {
    if (!rawStep.isFinite() || rawStep <= 0.0) return 1.0
    val exp = floor(log10(rawStep))
    val base = 10.0.pow(exp)
    val frac = rawStep / base
    val nice = when {
        frac < 1.5 -> 1.0
        frac < 3.5 -> 2.0
        frac < 7.5 -> 5.0
        else -> 10.0
    }
    return nice * base
}
