package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.viewmodel.MetricSummary
import java.util.Locale

@Composable
fun FintechHeaderMetrics(
    metrics: MetricSummary,
    onAnomalyClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Row 1: Net Balance & Spend Meter (Glassmorphism KPI Cards)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                title = "Total Balance",
                value = "₹" + String.format(Locale.ENGLISH, "%,.0f", metrics.netBalance),
                valueColor = EmeraldGreen,
                subtitle = "Income: ₹${String.format(Locale.ENGLISH, "%,.0f", metrics.totalIncome)}",
                icon = Icons.Default.AccountBalanceWallet,
                iconColor = EmeraldGreen,
                iconBg = EmeraldGreenContainer,
                borderColor = GlassBorder,
                modifier = Modifier
                    .weight(1f)
                    .testTag("metric_total_balance")
            )

            val spendRatio = metrics.budgetSpendPercent
            val meterColor = when {
                spendRatio >= 1.0f -> CoralRed
                spendRatio >= 0.75f -> WarningAmber
                else -> EmeraldGreen
            }

            MetricCardWithProgress(
                title = "Monthly Spend",
                value = "₹" + String.format(Locale.ENGLISH, "%,.0f", metrics.totalExpense),
                progress = spendRatio.coerceIn(0f, 1f),
                progressText = "${(spendRatio * 100).toInt()}% of budget",
                progressColor = meterColor,
                icon = Icons.Default.TrendingDown,
                iconColor = meterColor,
                iconBg = DarkSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .testTag("metric_monthly_spend")
            )
        }

        // Row 2: Active Subscriptions & Anomaly Alerts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                title = "Active Subscriptions",
                value = "${metrics.activeSubscriptionsCount} Services",
                valueColor = NeonCyan,
                subtitle = "₹${String.format(Locale.ENGLISH, "%,.0f", metrics.monthlySubscriptionCost)}/mo recurring",
                icon = Icons.Default.Autorenew,
                iconColor = NeonCyan,
                iconBg = NeonCyanContainer,
                borderColor = GlassBorder,
                modifier = Modifier
                    .weight(1f)
                    .testTag("metric_active_subscriptions")
            )

            val anomalyCount = metrics.anomalyCount
            val anomalyColor = if (anomalyCount > 0) CoralRed else EmeraldGreen
            val anomalyBg = if (anomalyCount > 0) CoralRedContainer else EmeraldGreenContainer

            MetricCard(
                title = "Anomaly Alerts",
                value = if (anomalyCount > 0) "$anomalyCount Flagged" else "0 Anomalies",
                valueColor = if (anomalyCount > 0) CoralRed else TextPrimary,
                subtitle = if (anomalyCount > 0) "₹${String.format(Locale.ENGLISH, "%,.0f", metrics.anomalyTotalAmount)} (Txn > ₹10k)" else "All within safety limits",
                icon = if (anomalyCount > 0) Icons.Default.WarningAmber else Icons.Default.CheckCircle,
                iconColor = anomalyColor,
                iconBg = anomalyBg,
                borderColor = if (anomalyCount > 0) CoralRed.copy(alpha = 0.5f) else GlassBorder,
                onClick = onAnomalyClick,
                badge = if (anomalyCount > 0) "ALERT" else "OK",
                badgeColor = anomalyColor,
                modifier = Modifier
                    .weight(1f)
                    .testTag("metric_anomaly_alerts")
            )
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    iconBg: Color,
    modifier: Modifier = Modifier,
    valueColor: Color = TextPrimary,
    borderColor: Color = GlassBorder,
    onClick: (() -> Unit)? = null,
    badge: String? = null,
    badgeColor: Color = EmeraldGreen
) {
    Box(
        modifier = modifier
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(16.dp), spotColor = Color.Black.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(16.dp))
            .background(DarkSurfaceGlass)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconBg)
                        .border(1.dp, iconColor.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeColor.copy(alpha = 0.2f))
                            .border(1.dp, badgeColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge,
                            color = badgeColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text(
                text = title,
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = value,
                color = valueColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )

            Text(
                text = subtitle,
                color = TextMuted,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MetricCardWithProgress(
    title: String,
    value: String,
    progress: Float,
    progressText: String,
    progressColor: Color,
    icon: ImageVector,
    iconColor: Color,
    iconBg: Color,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "spend_progress")

    Box(
        modifier = modifier
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(16.dp), spotColor = Color.Black.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(16.dp))
            .background(DarkSurfaceGlass)
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconBg)
                        .border(1.dp, iconColor.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = progressText,
                    color = progressColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = title,
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = value,
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )

            // Dynamic neon progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(DarkBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(progressColor)
                )
            }
        }
    }
}

