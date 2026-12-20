package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryTotal
import com.example.data.local.MonthlyBarPoint
import com.example.ui.theme.*
import com.example.util.MoneyFormatter

@Composable
fun IncomeExpenseBarChart(
    points: List<MonthlyBarPoint>,
    useBengaliDigits: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp
) {
    val maxVal = remember(points) {
        val peak = points.maxOfOrNull { maxOf(it.incomePoisha, it.expensePoisha) } ?: 0L
        if (peak <= 0L) 100L else peak
    }
    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(points) { animateTrigger = true }
    val animProgress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "bar_progress"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        // Legend row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendDot(color = IncomeGreen, label = "আয়")
            ChartLegendDot(color = ExpenseCoral, label = "ব্যয়")
            Spacer(Modifier.weight(1f))
            if (points.any { it.incomePoisha > 0 || it.expensePoisha > 0 }) {
                Text(
                    text = "সর্বোচ্চ ${MoneyFormatter.formatCompactPoisha(maxVal, useBengaliDigits)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        Box(modifier = Modifier.fillMaxWidth().height(height)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topPad = 8.dp.toPx()
                val bottomPad = 6.dp.toPx()
                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val gridColor = DividerSoft
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

                // Horizontal subtle gridlines
                for (i in 0..3) {
                    val y = topPad + (chartHeight / 3f) * i
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (i < 3) dashEffect else null
                    )
                }

                if (points.isNotEmpty()) {
                    val slotWidth = size.width / points.size.toFloat()
                    val barGap = 4.dp.toPx()
                    val barWidth = ((slotWidth * 0.62f) - barGap).coerceIn(4.dp.toPx(), 18.dp.toPx())
                    val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())

                    points.forEachIndexed { idx, pt ->
                        val centerX = slotWidth * idx + slotWidth / 2f
                        val incFrac = (pt.incomePoisha.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * animProgress
                        val expFrac = (pt.expensePoisha.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * animProgress

                        val incHeight = if (pt.incomePoisha > 0L) (chartHeight * incFrac).coerceAtLeast(4.dp.toPx()) else 0f
                        val expHeight = if (pt.expensePoisha > 0L) (chartHeight * expFrac).coerceAtLeast(4.dp.toPx()) else 0f

                        if (incHeight > 0f) {
                            drawRoundRect(
                                color = IncomeGreen,
                                topLeft = Offset(centerX - barWidth - barGap / 2f, topPad + chartHeight - incHeight),
                                size = Size(barWidth, incHeight),
                                cornerRadius = corner
                            )
                        }
                        if (expHeight > 0f) {
                            drawRoundRect(
                                color = ExpenseCoral,
                                topLeft = Offset(centerX + barGap / 2f, topPad + chartHeight - expHeight),
                                size = Size(barWidth, expHeight),
                                cornerRadius = corner
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    items: List<CategoryTotal>,
    useBengaliDigits: Boolean,
    centerLabel: String = "মোট ব্যয়",
    modifier: Modifier = Modifier,
    chartSize: Dp = 176.dp
) {
    val total = remember(items) { items.sumOf { it.totalPoisha } }
    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(items) { animateTrigger = true }
    val sweepAnim by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 520),
        label = "donut_sweep"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(chartSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val strokeWidth = 24.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                if (total <= 0L || items.isEmpty()) {
                    drawArc(
                        color = SurfaceMuted,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                } else {
                    var startAngle = -90f
                    val gap = if (items.size > 1) 2.5f else 0f
                    items.forEachIndexed { idx, item ->
                        val color = parseHexColor(item.colorHex, ChartPalette[idx % ChartPalette.size])
                        val fullSweep = (item.totalPoisha.toFloat() / total.toFloat()) * 360f
                        val sweep = (fullSweep - gap).coerceAtLeast(1.5f) * sweepAnim
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        startAngle += fullSweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = MoneyFormatter.formatPoisha(total, useBengaliDigits = useBengaliDigits),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1
                )
            }
        }

        if (items.isNotEmpty() && total > 0L) {
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items.forEachIndexed { idx, item ->
                    val color = parseHexColor(item.colorHex, ChartPalette[idx % ChartPalette.size])
                    val pct = (item.totalPoisha.toDouble() / total.toDouble() * 100.0).toInt()
                    val pctText = if (useBengaliDigits) "${MoneyFormatter.toBengaliDigits(pct.toString())}%" else "$pct%"
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item.categoryName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pctText,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = MoneyFormatter.formatPoisha(item.totalPoisha, useBengaliDigits = useBengaliDigits),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(SurfaceMuted)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((item.totalPoisha.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(color)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IncomeExpenseCompareBars(
    incomePoisha: Long,
    expensePoisha: Long,
    useBengaliDigits: Boolean,
    modifier: Modifier = Modifier
) {
    val max = maxOf(incomePoisha, expensePoisha, 1L)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CompareBarRow(
            label = "মোট আয়",
            amountPoisha = incomePoisha,
            fraction = (incomePoisha.toFloat() / max.toFloat()).coerceIn(0f, 1f),
            color = IncomeGreen,
            useBengaliDigits = useBengaliDigits
        )
        CompareBarRow(
            label = "মোট ব্যয়",
            amountPoisha = expensePoisha,
            fraction = (expensePoisha.toFloat() / max.toFloat()).coerceIn(0f, 1f),
            color = ExpenseCoral,
            useBengaliDigits = useBengaliDigits
        )
    }
}

@Composable
private fun CompareBarRow(
    label: String,
    amountPoisha: Long,
    fraction: Float,
    color: Color,
    useBengaliDigits: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(
                text = MoneyFormatter.formatPoisha(amountPoisha, useBengaliDigits = useBengaliDigits),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(SurfaceMuted)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(5.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    }
}
