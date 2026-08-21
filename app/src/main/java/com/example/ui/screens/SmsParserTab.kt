package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.engine.ParsedSmsResult
import com.example.engine.SmsParserEngine
import com.example.ui.components.MetricCard
import com.example.ui.components.MetricCardWithProgress
import com.example.ui.components.TransactionDetailDialog
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsParserTab(
    viewModel: MainViewModel,
    onNavigateToScan: () -> Unit = {},
    onOpenVoiceRecord: () -> Unit = {},
    onOpenQuickSent: () -> Unit = {},
    onOpenQuickReceived: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val metrics by viewModel.dashboardMetrics.collectAsState()
    var rawSmsText by remember { mutableStateOf("") }
    var parseResult by remember { mutableStateOf<ParsedSmsResult?>(null) }
    val transactions by viewModel.transactions.collectAsState()
    var isSyncingSms by remember { mutableStateOf(false) }
    var selectedTransactionForDetails by remember { mutableStateOf<TransactionEntity?>(null) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val readGranted = permissions[Manifest.permission.READ_SMS] == true
        val receiveGranted = permissions[Manifest.permission.RECEIVE_SMS] == true
        if (readGranted || receiveGranted) {
            isSyncingSms = true
            viewModel.syncInboxSms(context) { count ->
                isSyncingSms = false
                if (count > 0) {
                    Toast.makeText(context, "✅ $count new SMS transaction(s) recorded!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "SMS synced. All recent bank transactions are up to date.", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            Toast.makeText(context, "SMS permission required to auto-read bank messages. You can also paste SMS or use Quick Record.", Toast.LENGTH_LONG).show()
        }
    }

    val sampleSmsList = listOf(
        "PhonePe Recv ₹1,200" to "Received Rs. 1,200.00 from Suresh Kumar via PhonePe UPI on 20-Aug-2026 ref 99482012.",
        "PhonePe Sent ₹500" to "Paid Rs. 500.00 to Ramesh Kumar via PhonePe UPI on 20-Aug-2026 ref 49201948.",
        "GPay Recv ₹350" to "You have received Rs. 350.00 from Ankit Sharma via Google Pay UPI ref 84729104.",
        "TechCorp Salary ₹95,000" to "Salary of Rs. 95,000.00 credited to HDFC A/C xx4921 on 01-Aug-2026 by TechCorp Infotech India Pvt Ltd.",
        "HDFC Swiggy ₹1,450" to "Paid Rs. 1,450.00 to Swiggy UPI id swiggy@icici on 19-Aug-2026 ref 49201948 from HDFC A/c xx4921.",
        "SBI Grocery ₹2,890" to "Debited Rs 2,890.00 from SBI A/c xx7712 to Blinkit Groceries on 17-Aug-2026 via UPI ref 82019284.",
        "Paytm Cashback ₹50" to "Cashback of Rs. 50.00 credited to Paytm Wallet from Paytm Offer on 18-Aug-2026."
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 90.dp)
    ) {
        // SMS Parser Header Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val totalIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
                val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                
                MetricCard(
                    title = "Total Received",
                    value = "₹${String.format(Locale.ENGLISH, "%,.0f", totalIncome)}",
                    subtitle = "All accounts",
                    icon = Icons.Default.TrendingUp,
                    iconColor = EmeraldGreen,
                    iconBg = EmeraldGreenContainer,
                    modifier = Modifier.weight(1f)
                )
                
                MetricCard(
                    title = "Total Spent",
                    value = "₹${String.format(Locale.ENGLISH, "%,.0f", totalExpense)}",
                    subtitle = "All accounts",
                    icon = Icons.Default.TrendingDown,
                    iconColor = CoralRed,
                    iconBg = CoralRedContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Action Row 1: Sent Money (Kharcha) & Received Money (Amdani)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Sent Money Card (PhonePe / UPI)
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceGlass),
                    shape = RoundedCornerShape(16.dp),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(ElectricPurple)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenQuickSent() }
                        .testTag("quick_sent_money_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(ElectricPurpleContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowOutward,
                                    contentDescription = "Sent Money",
                                    tint = ElectricPurpleLight,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Sent Money",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "PhonePe / UPI Bheja",
                                    color = ElectricPurpleLight,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                // Received Money Card (PhonePe / UPI / Bank)
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceGlass),
                    shape = RoundedCornerShape(16.dp),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(EmeraldGreen)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenQuickReceived() }
                        .testTag("quick_received_money_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(EmeraldGreenContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward,
                                    contentDescription = "Received Money",
                                    tint = EmeraldGreenLight,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Received Money",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "PhonePe / Bank Aaya",
                                    color = EmeraldGreenLight,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Action Row 2: Sync Phone SMS Inbox
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceGlass),
                shape = RoundedCornerShape(16.dp),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(AmberWarning)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val hasRead = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
                        if (hasRead) {
                            isSyncingSms = true
                            viewModel.syncInboxSms(context) { count ->
                                isSyncingSms = false
                                if (count > 0) {
                                    Toast.makeText(context, "✅ $count new SMS transaction(s) added!", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, "SMS inbox is up to date!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            smsPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.READ_SMS,
                                    Manifest.permission.RECEIVE_SMS
                                )
                            )
                        }
                    }
                    .testTag("sync_sms_inbox_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(AmberWarningContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSyncingSms) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = AmberWarning,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "Sync SMS",
                                    tint = AmberWarning,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (isSyncingSms) "Scanning SMS Inbox..." else "Sync Phone Bank SMS",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Auto-fetch & parse all recent bank transaction SMS",
                                color = AmberWarning,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = AmberWarning,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Section 1: Intro / Engine Badge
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sms,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Auto Bank SMS Parser & Anomaly Engine",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(NeonCyanContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "NLP REGEX",
                                color = NeonCyanLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = "Paste any transactional SMS from Indian banks (HDFC, SBI, ICICI, Axis, Paytm, PNB, UPI). The parser extracts Amount, Merchant, Date, Bank, and checks for Anomalies.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    // Quick Sample Chips
                    Text(
                        text = "Try with sample SMS:",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(sampleSmsList) { (label, sms) ->
                            SuggestionChip(
                                onClick = {
                                    rawSmsText = sms
                                    parseResult = SmsParserEngine.parseSms(sms)
                                },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = TextPrimary
                                ),
                                border = SuggestionChipDefaults.suggestionChipBorder(
                                    enabled = true,
                                    borderColor = DarkBorder
                                )
                            )
                        }
                    }

                    // SMS Input Text Field
                    OutlinedTextField(
                        value = rawSmsText,
                        onValueChange = {
                            rawSmsText = it
                            if (it.isNotBlank()) {
                                parseResult = SmsParserEngine.parseSms(it)
                            } else {
                                parseResult = null
                            }
                        },
                        label = { Text("Paste Bank SMS text here...") },
                        placeholder = { Text("e.g. Debited Rs. 4,500.00 from HDFC A/C xx4921 to Swiggy on 19-Aug-2026...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .testTag("sms_input_field"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = DarkBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = NeonCyan
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipText = clipboardManager.getText()?.text
                                if (!clipText.isNullOrBlank()) {
                                    rawSmsText = clipText
                                    parseResult = SmsParserEngine.parseSms(clipText)
                                    Toast.makeText(context, "Pasted from clipboard", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(NeonCyan)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "Paste",
                                tint = NeonCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Paste SMS", color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (rawSmsText.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        rawSmsText = ""
                                        parseResult = null
                                    }
                                ) {
                                    Text("Clear", color = CoralRed, fontSize = 12.sp)
                                }
                            }

                            Button(
                                onClick = {
                                    if (rawSmsText.isNotBlank()) {
                                        parseResult = SmsParserEngine.parseSms(rawSmsText)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("parse_sms_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = DarkBg,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Parse SMS", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Live Parsed Extraction Result
        val res = parseResult
        if (res != null) {
            item {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + expandVertically()
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (res.isAnomaly) CoralRedContainer.copy(alpha = 0.4f) else DarkSurface
                        ),
                        shape = RoundedCornerShape(16.dp),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = androidx.compose.ui.graphics.SolidColor(
                                if (res.isAnomaly) CoralRed else EmeraldGreen
                            )
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Header badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (res.isValid) Icons.Default.CheckCircle else Icons.Default.Error,
                                        contentDescription = null,
                                        tint = if (res.isValid) EmeraldGreen else CoralRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (res.isValid) "Parsed Successfully (${res.confidenceScore}% Confidence)" else "Incomplete SMS format",
                                        color = if (res.isValid) EmeraldGreen else CoralRed,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                val typeColor = if (res.type == TransactionType.INCOME) EmeraldGreen else CoralRed
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(typeColor.copy(alpha = 0.2f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = res.type.name,
                                        color = typeColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Anomaly Alert Banner
                            if (res.isAnomaly) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CoralRed.copy(alpha = 0.2f))
                                        .border(1.dp, CoralRed, RoundedCornerShape(8.dp))
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = CoralRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "ANOMALY DETECTED: High Value Transaction",
                                                color = CoralRed,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Amount ₹${String.format(Locale.ENGLISH, "%,.2f", res.amount)} exceeds ₹10,000 threshold.",
                                                color = TextPrimary,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }

                            // Details Grid
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DarkSurfaceVariant)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ParsedFieldRow(label = "Amount", value = "₹${String.format(Locale.ENGLISH, "%,.2f", res.amount)}", highlight = true)
                                ParsedFieldRow(label = "Merchant / Entity", value = res.merchant)
                                ParsedFieldRow(label = "Category", value = res.category)
                                ParsedFieldRow(label = "Bank / Source", value = res.bank)
                                if (res.accountNumber.isNotBlank()) {
                                    ParsedFieldRow(label = "Account / Card", value = res.accountNumber)
                                }
                                ParsedFieldRow(label = "Date", value = res.date)
                            }

                            // Confirm Button
                            Button(
                                onClick = {
                                    if (res.isValid && res.amount > 0) {
                                        viewModel.addParsedSmsTransaction(res, rawSmsText)
                                        Toast.makeText(context, "Added transaction: ${res.merchant} (₹${res.amount.toInt()})", Toast.LENGTH_SHORT).show()
                                        rawSmsText = ""
                                        parseResult = null
                                    }
                                },
                                enabled = res.isValid && res.amount > 0,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (res.type == TransactionType.INCOME) EmeraldGreen else EmeraldGreenLight
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_parsed_sms_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddCircle,
                                    contentDescription = null,
                                    tint = DarkBg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Save to Transactions & Budget",
                                    color = DarkBg,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Recent SMS Extracted Records
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions Ledger (${transactions.size})",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Real-time Room DB",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }

        items(transactions.take(20), key = { it.id }) { tx ->
            TransactionLedgerItem(
                transaction = tx,
                onClick = { selectedTransactionForDetails = tx },
                onDelete = { viewModel.deleteTransaction(tx.id) }
            )
        }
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
fun ParsedFieldRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextSecondary, fontSize = 12.sp)
        Text(
            text = value,
            color = if (highlight) EmeraldGreen else TextPrimary,
            fontSize = if (highlight) 14.sp else 12.sp,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
fun TransactionLedgerItem(
    transaction: TransactionEntity,
    onClick: () -> Unit = {},
    onDelete: () -> Unit
) {
    val isExpense = transaction.type == TransactionType.EXPENSE
    val amountColor = if (isExpense) CoralRed else EmeraldGreen
    val sign = if (isExpense) "-" else "+"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkSurface)
            .border(
                1.dp,
                if (transaction.isAnomaly) CoralRed.copy(alpha = 0.6f) else DarkBorder,
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isExpense) CoralRedContainer else EmeraldGreenContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isExpense) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                        contentDescription = null,
                        tint = amountColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = transaction.title,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        if (transaction.isAnomaly) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CoralRed)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "HIGH VAL",
                                    color = TextPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Text(
                        text = "${transaction.category} • ${transaction.bank} • ${transaction.date}",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$sign₹${String.format(Locale.ENGLISH, "%,.2f", transaction.amount)}",
                    color = amountColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                IconButton(
                    onClick = onDelete,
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
