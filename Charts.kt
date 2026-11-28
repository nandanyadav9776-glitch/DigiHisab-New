package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryBreakdown
import com.example.data.model.DailyCashflowPoint
import com.example.data.repository.AccountingCalculator
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGrey
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceStroke

@Composable
fun IncomeExpenseBarChart(
    points: List<DailyCashflowPoint>,
    incomeLabel: String,
    expenseLabel: String,
    modifier: Modifier = Modifier
) {
    var playAnim by remember { mutableStateOf(false) }
    LaunchedEffect(points) { playAnim = true }
    val progress by animateFloatAsState(
        targetValue = if (playAnim) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "chartProgress"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(SuccessGreen))
                Spacer(Modifier.width(6.dp))
                Text(incomeLabel, style = MaterialTheme.typography.labelMedium, color = SoftGrey)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(DangerRed))
                Spacer(Modifier.width(6.dp))
                Text(expenseLabel, style = MaterialTheme.typography.labelMedium, color = SoftGrey)
            }
        }
        Spacer(Modifier.height(14.dp))

        if (points.isEmpty()) {
            Text(
                text = "—",
                color = SoftGrey,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            val maxVal = points.maxOfOrNull { maxOf(it.incomePaise, it.expensePaise) }?.coerceAtLeast(100L) ?: 100L
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val count = points.size
                val slotWidth = size.width / count.toFloat()
                val barWidth = (slotWidth * 0.28f).coerceAtMost(24.dp.toPx())
                val chartHeight = size.height - 8.dp.toPx()

                // Horizontal grid lines
                for (i in 0..2) {
                    val y = chartHeight * (i / 2f)
                    drawLine(
                        color = SurfaceStroke.copy(alpha = 0.5f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                points.forEachIndexed { index, pt ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val incRatio = (pt.incomePaise.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * progress
                    val expRatio = (pt.expensePaise.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * progress

                    val incH = (chartHeight * incRatio).coerceAtLeast(if (pt.incomePaise > 0) 4.dp.toPx() else 0f)
                    val expH = (chartHeight * expRatio).coerceAtLeast(if (pt.expensePaise > 0) 4.dp.toPx() else 0f)

                    if (incH > 0f) {
                        drawRoundRect(
                            color = SuccessGreen,
                            topLeft = Offset(centerX - barWidth - 2.dp.toPx(), chartHeight - incH),
                            size = Size(barWidth, incH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                    if (expH > 0f) {
                        drawRoundRect(
                            color = DangerRed,
                            topLeft = Offset(centerX + 2.dp.toPx(), chartHeight - expH),
                            size = Size(barWidth, expH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { pt ->
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftGrey,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryBreakdownList(
    items: List<CategoryBreakdown>,
    barColor: Color = PrimaryPurple,
    currencySymbol: String = "₹",
    emptyLabel: String
) {
    if (items.isEmpty()) {
        Text(emptyLabel, style = MaterialTheme.typography.bodyMedium, color = SoftGrey)
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.take(6).forEach { cat ->
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cat.category,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = AccountingCalculator.formatInr(cat.amountPaise, currencySymbol),
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = barColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { cat.fraction.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = barColor,
                        trackColor = ElevatedCharcoal,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
