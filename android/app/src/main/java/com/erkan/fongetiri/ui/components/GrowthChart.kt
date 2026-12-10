package com.erkan.fongetiri.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.erkan.fongetiri.domain.ProjectionCalculator
import com.erkan.fongetiri.model.MonthRow
import com.erkan.fongetiri.ui.theme.BlueAccent
import com.erkan.fongetiri.ui.theme.EmeraldPrimary
import com.erkan.fongetiri.ui.theme.NavyDark
import com.erkan.fongetiri.ui.theme.SlateBorder
import com.erkan.fongetiri.ui.theme.SlateMuted
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun GrowthChart(
    rows: List<MonthRow>,
    modifier: Modifier = Modifier
) {
    if (rows.isEmpty()) return

    var selectedIndex by remember(rows) { mutableStateOf<Int?>(null) }
    val textMeasurer = rememberTextMeasurer()

    Column(modifier = modifier.fillMaxWidth()) {
        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem(color = EmeraldPrimary, label = "Net Değer")
            LegendItem(color = Color(0xFF94A3B8), label = "Brüt Değer")
            LegendItem(color = BlueAccent, label = "Ana Para")
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Active touch inspection pill
        val inspected = selectedIndex?.let { rows.getOrNull(it) } ?: rows.last()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFF8FAFC))
                .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${inspected.month}. Ay (${inspected.dateLabel})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavyDark
                )
                Text(
                    text = "Ana Para: ${ProjectionCalculator.formatTRY(inspected.totalPrincipal)}",
                    fontSize = 11.sp,
                    color = SlateMuted
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Net: ${ProjectionCalculator.formatTRY(inspected.netBalance)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldPrimary
                )
                Text(
                    text = "Net Kâr: +${ProjectionCalculator.formatTRY(inspected.netProfit)}",
                    fontSize = 11.sp,
                    color = BlueAccent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .pointerInput(rows) {
                        detectTapGestures { offset ->
                            val leftPad = 140f
                            val rightPad = 24f
                            val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val ratio = ((offset.x - leftPad) / plotW).coerceIn(0f, 1f)
                            val idx = (ratio * (rows.size - 1)).roundToInt().coerceIn(0, rows.lastIndex)
                            selectedIndex = idx
                        }
                    }
                    .pointerInput(rows) {
                        detectHorizontalDragGestures(
                            onDragEnd = { },
                            onHorizontalDrag = { change, _ ->
                                val leftPad = 140f
                                val rightPad = 24f
                                val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                                val ratio = ((change.position.x - leftPad) / plotW).coerceIn(0f, 1f)
                                val idx = (ratio * (rows.size - 1)).roundToInt().coerceIn(0, rows.lastIndex)
                                selectedIndex = idx
                            }
                        )
                    }
            ) {
                val leftPad = 140f
                val rightPad = 24f
                val topPad = 20f
                val bottomPad = 44f
                val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                val maxVal = max(1000.0, rows.maxOf { it.grossBalance }) * 1.06

                fun xAt(idx: Int): Float {
                    return if (rows.size <= 1) leftPad + plotW / 2f
                    else leftPad + (idx.toFloat() / (rows.size - 1)) * plotW
                }

                fun yAt(value: Double): Float {
                    return topPad + plotH - ((value / maxVal).toFloat() * plotH)
                }

                val labelStyle = TextStyle(color = SlateMuted, fontSize = 10.sp)

                // Horizontal grid lines + Y labels
                for (i in 0..4) {
                    val v = maxVal * i / 4.0
                    val y = yAt(v)
                    drawLine(
                        color = SlateBorder,
                        start = Offset(leftPad, y),
                        end = Offset(size.width - rightPad, y),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )
                    val measured = textMeasurer.measure(
                        ProjectionCalculator.formatCompactTRY(v),
                        style = labelStyle
                    )
                    drawText(
                        measured,
                        topLeft = Offset(
                            (leftPad - measured.size.width - 10f).coerceAtLeast(0f),
                            y - measured.size.height / 2f
                        )
                    )
                }

                // X-axis labels
                val step = when {
                    rows.size <= 12 -> 3
                    rows.size <= 36 -> 6
                    else -> 12
                }
                rows.forEachIndexed { idx, row ->
                    if (idx == 0 || row.month % step == 0 || idx == rows.lastIndex) {
                        val measured = textMeasurer.measure("${row.month}A", style = labelStyle)
                        val x = xAt(idx) - measured.size.width / 2f
                        drawText(
                            measured,
                            topLeft = Offset(
                                x.coerceIn(leftPad, size.width - measured.size.width),
                                topPad + plotH + 10f
                            )
                        )
                    }
                }

                // Paths
                val netPath = Path()
                val netAreaPath = Path()
                val grossPath = Path()
                val principalPath = Path()

                rows.forEachIndexed { idx, row ->
                    val x = xAt(idx)
                    val yNet = yAt(row.netBalance)
                    val yGross = yAt(row.grossBalance)
                    val yPrin = yAt(row.totalPrincipal)

                    if (idx == 0) {
                        netPath.moveTo(x, yNet)
                        netAreaPath.moveTo(x, yAt(0.0))
                        netAreaPath.lineTo(x, yNet)
                        grossPath.moveTo(x, yGross)
                        principalPath.moveTo(x, yPrin)
                    } else {
                        netPath.lineTo(x, yNet)
                        netAreaPath.lineTo(x, yNet)
                        grossPath.lineTo(x, yGross)
                        principalPath.lineTo(x, yPrin)
                    }

                    if (idx == rows.lastIndex) {
                        netAreaPath.lineTo(x, yAt(0.0))
                        netAreaPath.close()
                    }
                }

                drawPath(
                    path = netAreaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(EmeraldPrimary.copy(alpha = 0.25f), EmeraldPrimary.copy(alpha = 0.02f)),
                        startY = topPad,
                        endY = topPad + plotH
                    )
                )

                drawPath(
                    path = grossPath,
                    color = Color(0xFF94A3B8),
                    style = Stroke(
                        width = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )

                drawPath(
                    path = principalPath,
                    color = BlueAccent,
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )

                drawPath(
                    path = netPath,
                    color = EmeraldPrimary,
                    style = Stroke(width = 5.5f, cap = StrokeCap.Round)
                )

                // Active point indicator
                val activeIdx = selectedIndex ?: rows.lastIndex
                val activeRow = rows[activeIdx]
                val ax = xAt(activeIdx)
                drawLine(
                    color = NavyDark.copy(alpha = 0.28f),
                    start = Offset(ax, topPad),
                    end = Offset(ax, topPad + plotH),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )
                drawCircle(
                    color = Color.White,
                    radius = 10f,
                    center = Offset(ax, yAt(activeRow.netBalance))
                )
                drawCircle(
                    color = EmeraldPrimary,
                    radius = 7f,
                    center = Offset(ax, yAt(activeRow.netBalance))
                )
                drawCircle(
                    color = BlueAccent,
                    radius = 5.5f,
                    center = Offset(ax, yAt(activeRow.totalPrincipal))
                )
            }
        }

        Text(
            text = "Grafik üzerinde parmağınızı kaydırarak herhangi bir ayı inceleyebilirsiniz.",
            fontSize = 11.sp,
            color = SlateMuted
        )
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, fontSize = 11.sp, color = SlateMuted, fontWeight = FontWeight.Medium)
    }
}
