package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.viewmodel.CategorySpend
import java.util.Locale

val categoryColors = listOf(
    Color(0xFF10B981), // Food - Emerald
    Color(0xFF06B6D4), // Shopping - Cyan
    Color(0xFFF59E0B), // Travel - Amber
    Color(0xFFEC4899), // Utilities - Pink
    Color(0xFF8B5CF6), // Subscriptions - Purple
    Color(0xFF3B82F6), // Health - Blue
    Color(0xFFEF4444), // Entertainment - Red
    Color(0xFF64748B)  // Others - Slate
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DonutChart(
    categorySpends: List<CategorySpend>,
    modifier: Modifier = Modifier
) {
    val totalExpense = categorySpends.sumOf { it.totalSpent }
    var selectedCategoryIndex by remember { mutableStateOf<Int?>(null) }

    var animationTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(categorySpends) {
        animationTrigger = true
    }
    val animatedProgress by animateFloatAsState(
        targetValue = if (animationTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 800),
        label = "donut_anim"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (totalExpense <= 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No expense data to display yet.",
                    color = TextMuted,
                    fontSize = 13.sp
                )
            }
        } else {
            // Chart Canvas + Center Text
            Box(
                modifier = Modifier.size(190.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val strokeWidth = 28.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(
                        (size.width - diameter) / 2,
                        (size.height - diameter) / 2
                    )
                    val arcSize = Size(diameter, diameter)

                    var startAngle = -90f

                    categorySpends.forEachIndexed { index, item ->
                        val sweep = if (totalExpense > 0) {
                            ((item.totalSpent / totalExpense) * 360f * animatedProgress).toFloat()
                        } else 0f

                        val color = categoryColors[index % categoryColors.size]
                        val isSelected = selectedCategoryIndex == index

                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweep.coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = if (isSelected) strokeWidth + 6f else strokeWidth,
                                cap = StrokeCap.Round
                            )
                        )

                        startAngle += sweep
                    }
                }

                // Center Summary Text
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val sel = selectedCategoryIndex?.let { categorySpends.getOrNull(it) }
                    if (sel != null) {
                        Text(
                            text = sel.category,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "₹${String.format(Locale.ENGLISH, "%,.0f", sel.totalSpent)}",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${((sel.totalSpent / totalExpense) * 100).toInt()}%",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Text(
                            text = "Total Spent",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "₹${String.format(Locale.ENGLISH, "%,.0f", totalExpense)}",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Category Breakdown Legends
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categorySpends.forEachIndexed { index, item ->
                    val color = categoryColors[index % categoryColors.size]
                    val isSelected = selectedCategoryIndex == index
                    val percent = if (totalExpense > 0) ((item.totalSpent / totalExpense) * 100).toInt() else 0

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) DarkSurfaceVariant else DarkSurface)
                            .clickable {
                                selectedCategoryIndex = if (isSelected) null else index
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = "${item.category} ($percent%)",
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}
