package com.example.wisespend.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.wisespend.data.model.CategorySpend
import com.example.wisespend.data.model.MonthlyTrend
import com.example.wisespend.ui.theme.ExpenseRed
import com.example.wisespend.ui.theme.IncomeGreen
import com.example.wisespend.util.MoneyFormat
import java.text.DateFormatSymbols
import java.util.Locale

@Composable
fun CategoryDonutChart(
    items: List<CategorySpend>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Spending by category", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            if (items.isEmpty()) {
                EmptyState("No expenses in this period")
            } else {
                val total = items.sumOf { it.total }.coerceAtLeast(1L)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(modifier = Modifier.size(150.dp)) {
                        val stroke = 28.dp.toPx()
                        var startAngle = -90f
                        items.forEach { item ->
                            val sweep = (item.total.toFloat() / total.toFloat()) * 360f
                            drawArc(
                                color = parseHexColor(item.categoryColor),
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Butt),
                                size = Size(size.minDimension, size.minDimension),
                                topLeft = Offset(
                                    (size.width - size.minDimension) / 2f,
                                    (size.height - size.minDimension) / 2f
                                )
                            )
                            startAngle += sweep
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items.take(6).forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(parseHexColor(item.categoryColor), CircleShape)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = item.categoryName,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = MoneyFormat.format(item.total),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IncomeExpenseBarChart(
    trends: List<MonthlyTrend>,
    modifier: Modifier = Modifier
) {
    val display = trends.takeLast(6)
    val monthLabels = DateFormatSymbols.getInstance(Locale.getDefault()).shortMonths

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Income vs expenses", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot("Income", IncomeGreen)
                LegendDot("Expenses", ExpenseRed)
            }
            Spacer(Modifier.height(12.dp))
            if (display.isEmpty()) {
                EmptyState("Not enough data for trends yet")
            } else {
                val maxValue = display.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1L).toFloat()
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    val groupWidth = size.width / display.size
                    val barWidth = groupWidth * 0.28f
                    display.forEachIndexed { index, trend ->
                        val xBase = index * groupWidth + groupWidth * 0.22f
                        val incomeH = (trend.income / maxValue) * (size.height * 0.8f)
                        val expenseH = (trend.expense / maxValue) * (size.height * 0.8f)
                        drawRoundRect(
                            color = IncomeGreen,
                            topLeft = Offset(xBase, size.height - incomeH),
                            size = Size(barWidth, incomeH),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                        drawRoundRect(
                            color = ExpenseRed,
                            topLeft = Offset(xBase + barWidth + 8f, size.height - expenseH),
                            size = Size(barWidth, expenseH),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    display.forEach { trend ->
                        Text(
                            text = if (trend.month in 1..12) monthLabels[trend.month - 1] else "${trend.month}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
