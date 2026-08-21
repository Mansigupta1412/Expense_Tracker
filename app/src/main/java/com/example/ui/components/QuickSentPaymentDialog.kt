package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.TransactionType
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSentPaymentDialog(
    viewModel: MainViewModel,
    initialType: TransactionType = TransactionType.EXPENSE,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var transactionType by remember { mutableStateOf(initialType) }
    val isExpense = transactionType == TransactionType.EXPENSE

    var partyName by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf("PhonePe") }
    var selectedCategory by remember { mutableStateOf(if (isExpense) "Transfer" else "Income") }
    var notes by remember { mutableStateOf("") }

    val apps = listOf("PhonePe", "Google Pay", "Paytm", "BHIM UPI", "Bank IMPS", "Cash")
    val quickAmounts = listOf("100", "250", "500", "1000", "2000", "5000", "10000")

    val expenseCategories = listOf("Transfer", "Food", "Shopping", "Travel", "Groceries", "Bills", "General")
    val incomeCategories = listOf("Income", "Salary", "UPI Received", "Cashback", "Freelance", "Refund", "Gift")
    val currentCategories = if (isExpense) expenseCategories else incomeCategories

    val accentColor by animateColorAsState(
        targetValue = if (isExpense) ElectricPurple else EmeraldGreen,
        label = "accent"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                .testTag("quick_payment_dialog"),
            color = DarkSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isExpense) ElectricPurpleContainer else EmeraldGreenContainer)
                                .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isExpense) Icons.Default.ArrowOutward else Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = if (isExpense) ElectricPurpleLight else EmeraldGreenLight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (isExpense) "Record Sent Money" else "Record Received Money",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isExpense) "UPI / PhonePe / Transfer Sent" else "UPI / PhonePe / Income Received",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                // Sent vs Received Segmented Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkSurfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Sent Tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isExpense) ElectricPurple else Color.Transparent)
                            .clickable {
                                transactionType = TransactionType.EXPENSE
                                if (selectedCategory !in expenseCategories) {
                                    selectedCategory = "Transfer"
                                }
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = null,
                                tint = if (isExpense) Color.White else TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Sent (Bheja)",
                                color = if (isExpense) Color.White else TextSecondary,
                                fontWeight = if (isExpense) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        }
                    }

                    // Received Tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (!isExpense) EmeraldGreen else Color.Transparent)
                            .clickable {
                                transactionType = TransactionType.INCOME
                                if (selectedCategory !in incomeCategories) {
                                    selectedCategory = "Income"
                                }
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Savings,
                                contentDescription = null,
                                tint = if (!isExpense) DarkBg else TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Received (Aaya)",
                                color = if (!isExpense) DarkBg else TextSecondary,
                                fontWeight = if (!isExpense) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // App Selector
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Payment App / Method", color = TextSecondary, fontSize = 11.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(apps) { app ->
                            val isSelected = selectedApp == app
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedApp = app },
                                label = { Text(app, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accentColor,
                                    selectedLabelColor = if (isExpense) Color.White else DarkBg,
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                // Amount Field + Quick Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text(if (isExpense) "Amount Sent (₹)" else "Amount Received (₹)") },
                        placeholder = { Text("e.g. 500") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = DarkBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(quickAmounts) { amt ->
                            SuggestionChip(
                                onClick = { amountText = amt },
                                label = { Text("₹$amt", fontSize = 11.sp) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }

                // Party Name (Recipient or Sender)
                OutlinedTextField(
                    value = partyName,
                    onValueChange = { partyName = it },
                    label = { Text(if (isExpense) "Sent To (Name / Phone / UPI ID)" else "Received From (Name / Sender / Company)") },
                    placeholder = { Text(if (isExpense) "e.g. Ramesh Kumar, Shopkeeper, Swiggy" else "e.g. Amit Sharma, Employer, Friend") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = DarkBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                // Category
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Category", color = TextSecondary, fontSize = 11.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(currentCategories) { cat ->
                            val isSelected = selectedCategory == cat
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accentColor,
                                    selectedLabelColor = if (isExpense) Color.White else DarkBg,
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                // Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Note / Purpose (Optional)") },
                    placeholder = { Text("e.g. Dinner share, Rent, Bonus, Cashback") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DarkBorder,
                        unfocusedBorderColor = DarkBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                // Save Action Button
                Button(
                    onClick = {
                        val finalAmt = amountText.toDoubleOrNull() ?: 0.0
                        if (finalAmt <= 0.0) {
                            Toast.makeText(context, "Please enter a valid amount", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val defaultParty = if (isExpense) "Direct UPI Payment" else "Direct UPI Credit"
                        val finalParty = if (partyName.isBlank()) defaultParty else partyName

                        viewModel.recordQuickTransaction(
                            type = transactionType,
                            partyName = finalParty,
                            amount = finalAmt,
                            paymentApp = selectedApp,
                            category = selectedCategory,
                            note = notes
                        )
                        val msg = if (isExpense) {
                            "₹$finalAmt sent to $finalParty recorded!"
                        } else {
                            "✅ ₹$finalAmt received from $finalParty recorded!"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isExpense) ElectricPurple else EmeraldGreen
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_quick_payment_btn")
                ) {
                    Icon(
                        imageVector = if (isExpense) Icons.Default.Send else Icons.Default.Check,
                        contentDescription = null,
                        tint = if (isExpense) Color.White else DarkBg
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isExpense) {
                            "Record ₹${amountText.ifEmpty { "0" }} Sent on $selectedApp"
                        } else {
                            "Record ₹${amountText.ifEmpty { "0" }} Received on $selectedApp"
                        },
                        color = if (isExpense) Color.White else DarkBg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
