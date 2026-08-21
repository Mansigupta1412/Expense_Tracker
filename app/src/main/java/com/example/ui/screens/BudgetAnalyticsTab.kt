package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BudgetEntity
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.components.DonutChart
import com.example.ui.components.MetricCard
import com.example.ui.components.MetricCardWithProgress
import com.example.ui.components.TransactionDetailDialog
import com.example.ui.components.TrendBarChart
import com.example.ui.theme.*
import com.example.viewmodel.CategorySpend
import com.example.viewmodel.MainViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetAnalyticsTab(
    viewModel: MainViewModel,
    onShowExportDialog: () -> Unit,
    onNavigateToAnalytics: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val metrics by viewModel.dashboardMetrics.collectAsState()
    val categorySpends by viewModel.categorySpendList.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val filteredTransactions by viewModel.filteredTransactions.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategoryFilter by viewModel.selectedCategoryFilter.collectAsState()
    val showOnlyAnomalies by viewModel.showOnlyAnomalies.collectAsState()

    var editingBudgetCategory by remember { mutableStateOf<CategorySpend?>(null) }
    var selectedTransactionForDetails by remember { mutableStateOf<TransactionEntity?>(null) }

    val categories = listOf("All", "Food", "Shopping", "Travel", "Utilities", "Subscriptions", "Salary", "Health", "Entertainment", "Others")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 90.dp)
    ) {
        // Analytics Header Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val spendRatio = if (metrics.totalBudgetLimit > 0) (metrics.totalExpense / metrics.totalBudgetLimit).toFloat().coerceIn(0f, 1f) else 0f
                val meterColor = when {
                    spendRatio > 0.9f -> CoralRed
                    spendRatio > 0.75f -> Color(0xFFFB923C) // Orange
                    else -> EmeraldGreen
                }
                
                MetricCardWithProgress(
                    title = "Monthly Spend",
                    value = "₹${String.format(Locale.ENGLISH, "%,.0f", metrics.totalExpense)}",
                    progress = spendRatio,
                    progressText = "${(spendRatio * 100).toInt()}%",
                    progressColor = meterColor,
                    icon = Icons.Default.TrendingDown,
                    iconColor = meterColor,
                    iconBg = DarkSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )

                val anomalyCount = metrics.anomalyCount
                val anomalyColor = if (anomalyCount > 0) CoralRed else EmeraldGreen
                val anomalyBg = if (anomalyCount > 0) CoralRedContainer else EmeraldGreenContainer
                
                MetricCard(
                    title = "Anomaly Alerts",
                    value = if (anomalyCount > 0) "$anomalyCount Flagged" else "All Clear",
                    subtitle = if (anomalyCount > 0) "Review needed" else "Normal spending",
                    icon = if (anomalyCount > 0) Icons.Default.WarningAmber else Icons.Default.CheckCircle,
                    iconColor = anomalyColor,
                    iconBg = anomalyBg,
                    borderColor = if (anomalyCount > 0) CoralRed.copy(alpha = 0.5f) else GlassBorder,
                    badge = if (anomalyCount > 0) "ALERT" else "OK",
                    badgeColor = anomalyColor,
                    onClick = onNavigateToAnalytics,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Card 1: Interactive Charts (Donut + Velocity)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(DarkBorder))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PieChart,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Category Expense Breakdown",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = onShowExportDialog,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("export_report_btn")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = DarkBg, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export Report", color = DarkBg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Interactive Canvas Donut Chart
                    DonutChart(categorySpends = categorySpends)
                }
            }
        }

        // Card 2: Spend Velocity Trend Bar Chart
        item {
            TrendBarChart(transactions = transactions)
        }

        // Card 3: Category Monthly Budget Limits & Progress Bars
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(DarkBorder))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Monthly Budget Limits & Meters",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap to edit limit",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }

                    categorySpends.forEach { item ->
                        CategoryBudgetProgressRow(
                            spend = item,
                            onClick = { editingBudgetCategory = item }
                        )
                    }
                }
            }
        }

        // Card 4: Filterable Transactions Data Table
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(DarkBorder))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Transactions Data Table (${filteredTransactions.size})",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    // Search input
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Search transactions, merchants, banks...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ledger_search_field"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = DarkBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )

                    // Category Filter Chips & Anomaly Toggle
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Anomaly Only Filter Chip
                        item {
                            FilterChip(
                                selected = showOnlyAnomalies,
                                onClick = { viewModel.toggleAnomalyOnly() },
                                label = { Text("⚠️ Anomalies Only", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CoralRedContainer,
                                    selectedLabelColor = CoralRedLight,
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = TextPrimary
                                )
                            )
                        }

                        items(categories) { cat ->
                            val isSelected = selectedCategoryFilter == cat
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setCategoryFilter(cat) },
                                label = { Text(cat, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyanContainer,
                                    selectedLabelColor = NeonCyanLight,
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Transactions List Rows
        items(filteredTransactions, key = { it.id }) { tx ->
            val isExpense = tx.type == TransactionType.EXPENSE
            val sign = if (isExpense) "-" else "+"
            val color = if (isExpense) CoralRed else EmeraldGreen

            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(12.dp),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(
                        if (tx.isAnomaly) CoralRed else DarkBorder
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedTransactionForDetails = tx }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = tx.title,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (tx.isAnomaly) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CoralRed)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "ANOMALY",
                                        color = TextPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Text(
                            text = "${tx.category} • ${tx.merchant} • ${tx.date}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$sign₹${String.format(Locale.ENGLISH, "%,.2f", tx.amount)}",
                            color = color,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        IconButton(
                            onClick = { viewModel.deleteTransaction(tx.id) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete",
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Edit Budget Dialog
    val editing = editingBudgetCategory
    if (editing != null) {
        var newLimit by remember { mutableStateOf(editing.budgetLimit.toInt().toString()) }

        AlertDialog(
            onDismissRequest = { editingBudgetCategory = null },
            containerColor = DarkSurface,
            title = {
                Text(
                    text = "Edit Budget: ${editing.category}",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Current Spent: ₹${String.format(Locale.ENGLISH, "%,.0f", editing.totalSpent)}",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = newLimit,
                        onValueChange = { newLimit = it },
                        label = { Text("Monthly Budget Limit (₹ INR)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = DarkBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = newLimit.toDoubleOrNull() ?: editing.budgetLimit
                        viewModel.saveBudget(editing.category, parsed)
                        editingBudgetCategory = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                ) {
                    Text("Save Limit", color = DarkBg, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingBudgetCategory = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    val detailTx = selectedTransactionForDetails
    if (detailTx != null) {
        TransactionDetailDialog(
            transaction = detailTx,
            onDismiss = { selectedTransactionForDetails = null },
            onDelete = { viewModel.deleteTransaction(detailTx.id) }
        )
    }
}

@Composable
fun CategoryBudgetProgressRow(
    spend: CategorySpend,
    onClick: () -> Unit
) {
    val percent = spend.percent
    val barColor = when {
        percent >= 1.0f -> CoralRed
        percent >= 0.75f -> WarningAmber
        else -> EmeraldGreen
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = spend.category,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "₹${String.format(Locale.ENGLISH, "%,.0f", spend.totalSpent)} / ₹${String.format(Locale.ENGLISH, "%,.0f", spend.budgetLimit)}",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = "(${(percent * 100).toInt()}%)",
                    color = barColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(DarkBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(percent.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }
    }
}
