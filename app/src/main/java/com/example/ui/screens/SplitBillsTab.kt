package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SplitBillEntity
import com.example.data.SplitMember
import com.example.engine.DueInfo
import com.example.engine.DueStatus
import com.example.engine.SplitBillAlertHelper
import com.example.ui.components.AddSplitBillDialog
import com.example.ui.components.MetricCard
import com.example.ui.components.MetricCardWithProgress
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitBillsTab(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val splitBills by viewModel.splitBills.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf("All") } // "All", "Alerts", "Pending", "Settled"

    // Computations
    val totalToCollect = splitBills.sumOf { bill ->
        val members = bill.getMembers()
        members.filter { !it.isSettled && !it.name.equals("You", ignoreCase = true) }
            .sumOf { it.shareAmount }
    }

    val totalYouOwe = splitBills.sumOf { bill ->
        val members = bill.getMembers()
        if (!bill.payerName.equals("You", ignoreCase = true)) {
            members.filter { !it.isSettled && it.name.equals("You", ignoreCase = true) }
                .sumOf { it.shareAmount }
        } else {
            0.0
        }
    }

    val totalCollected = splitBills.sumOf { bill ->
        val members = bill.getMembers()
        members.filter { it.isSettled && !it.name.equals("You", ignoreCase = true) }
            .sumOf { it.shareAmount }
    }

    val urgentAlertsCount = splitBills.count { bill ->
        if (bill.isFullySettled) false
        else {
            val due = SplitBillAlertHelper.calculateDueInfo(bill.dueDate, false)
            due.status == DueStatus.OVERDUE || due.status == DueStatus.DUE_TODAY || due.status == DueStatus.DUE_SOON
        }
    }

    val filteredBills = splitBills.filter { bill ->
        when (selectedFilter) {
            "Alerts" -> {
                if (bill.isFullySettled) false
                else {
                    val due = SplitBillAlertHelper.calculateDueInfo(bill.dueDate, false)
                    due.status == DueStatus.OVERDUE || due.status == DueStatus.DUE_TODAY || due.status == DueStatus.DUE_SOON
                }
            }
            "Pending" -> !bill.isFullySettled
            "Settled" -> bill.isFullySettled
            else -> true
        }
    }

    if (showAddDialog) {
        AddSplitBillDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, totalAmt, dueDate, members, myUpiId, category, notes ->
                viewModel.addSplitBill(
                    title = title,
                    totalAmount = totalAmt,
                    dueDate = dueDate,
                    members = members,
                    myUpiId = myUpiId,
                    category = category,
                    notes = notes
                )
                showAddDialog = false
                Toast.makeText(context, "✅ Split Bill '$title' created with Due Date alerts!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 90.dp)
    ) {
        // Split Bills Header Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "To Collect",
                    value = "₹${String.format(Locale.ENGLISH, "%,.0f", totalToCollect)}",
                    subtitle = "Pending from others",
                    icon = Icons.Default.ArrowDownward,
                    iconColor = NeonCyan,
                    iconBg = NeonCyanContainer,
                    modifier = Modifier.weight(1f)
                )

                MetricCard(
                    title = "You Owe",
                    value = "₹${String.format(Locale.ENGLISH, "%,.0f", totalYouOwe)}",
                    subtitle = "Pending to others",
                    icon = Icons.Default.ArrowUpward,
                    iconColor = CoralRed,
                    iconBg = CoralRedContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Hero Header & Metrics
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(18.dp),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(NeonCyan))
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyanContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GroupWork,
                                    contentDescription = null,
                                    tint = NeonCyanLight,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Split Bills & Due Date Alerts",
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Group expenses, udhaar & 1-tap reminders",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Button(
                            onClick = { showAddDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("create_new_split_bill_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = DarkBg, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Split Bill", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    // Receivables & Alerts Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 1. Pending to Receive
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.CallReceived, contentDescription = null, tint = EmeraldGreenLight, modifier = Modifier.size(14.dp))
                                    Text("You'll Get", color = TextSecondary, fontSize = 11.sp)
                                }
                                Text(
                                    text = "₹${String.format(Locale.ENGLISH, "%,.0f", totalToCollect)}",
                                    color = EmeraldGreenLight,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        // 2. Urgent Alerts Counter
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(
                                containerColor = if (urgentAlertsCount > 0) WarningAmber.copy(alpha = 0.15f) else DarkSurfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            border = if (urgentAlertsCount > 0) CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(WarningAmber)) else null
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = if (urgentAlertsCount > 0) WarningAmber else TextSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text("Due Alerts", color = TextSecondary, fontSize = 11.sp)
                                }
                                Text(
                                    text = "$urgentAlertsCount Urgent",
                                    color = if (urgentAlertsCount > 0) WarningAmber else TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    // Filter Chips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(
                            "All" to "All (${splitBills.size})",
                            "Alerts" to "⚠️ Due Alerts ($urgentAlertsCount)",
                            "Pending" to "Pending",
                            "Settled" to "Settled ✅"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = selectedFilter == key,
                                onClick = { selectedFilter = key },
                                label = { Text(label, fontSize = 11.sp) },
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

        // Empty State
        if (filteredBills.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Group, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                        Text("No Split Bills Found", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Split group bills (trips, rent, dinners) with friends and set fix due dates to send 1-tap WhatsApp payment alerts.",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { showAddDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Create First Split Bill", color = DarkBg, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Split Bills Cards
        items(filteredBills, key = { it.id }) { bill ->
            val members = bill.getMembers()
            val dueInfo = SplitBillAlertHelper.calculateDueInfo(bill.dueDate, bill.isFullySettled)

            val settledCount = members.count { it.isSettled }
            val settledAmt = members.filter { it.isSettled }.sumOf { it.shareAmount }
            val progress = if (bill.totalAmount > 0) (settledAmt / bill.totalAmount).toFloat() else 0f

            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(
                        when (dueInfo.status) {
                            DueStatus.OVERDUE -> CoralRed
                            DueStatus.DUE_TODAY -> WarningAmber
                            DueStatus.DUE_SOON -> WarningAmber.copy(alpha = 0.7f)
                            DueStatus.SETTLED -> EmeraldGreen
                            else -> DarkBorder
                        }
                    )
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header Row (Title, Total Amount & Due Badge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bill.title,
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${bill.category} • Created ${bill.createdDate.ifBlank { "Recently" }}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "₹${String.format(Locale.ENGLISH, "%,.0f", bill.totalAmount)}",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black
                            )

                            // Status / Due Date Alert Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when (dueInfo.status) {
                                            DueStatus.OVERDUE -> CoralRed.copy(alpha = 0.2f)
                                            DueStatus.DUE_TODAY -> WarningAmber.copy(alpha = 0.25f)
                                            DueStatus.DUE_SOON -> WarningAmber.copy(alpha = 0.2f)
                                            DueStatus.SETTLED -> EmeraldGreenContainer
                                            else -> DarkSurfaceVariant
                                        }
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = when (dueInfo.status) {
                                        DueStatus.OVERDUE -> "⚠️ Overdue (${bill.dueDate})"
                                        DueStatus.DUE_TODAY -> "🚨 DUE TODAY"
                                        DueStatus.DUE_SOON -> "⏳ Due in ${dueInfo.daysDiff} Days"
                                        DueStatus.SETTLED -> "✅ Settled"
                                        else -> "📅 Due ${bill.dueDate}"
                                    },
                                    color = when (dueInfo.status) {
                                        DueStatus.OVERDUE -> CoralRed
                                        DueStatus.DUE_TODAY -> WarningAmber
                                        DueStatus.DUE_SOON -> WarningAmber
                                        DueStatus.SETTLED -> EmeraldGreenLight
                                        else -> TextSecondary
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Progress Bar of Collection
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Collected: ₹${String.format(Locale.ENGLISH, "%,.0f", settledAmt)} / ₹${String.format(Locale.ENGLISH, "%,.0f", bill.totalAmount)} ($settledCount/${members.size} paid)",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                color = if (progress >= 1f) EmeraldGreenLight else NeonCyanLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (progress >= 1f) EmeraldGreen else NeonCyan,
                            trackColor = DarkSurfaceVariant
                        )
                    }

                    // Notes if any
                    if (bill.notes.isNotBlank()) {
                        Text(
                            text = "Note: ${bill.notes}",
                            color = TextMuted,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                    }

                    Divider(color = DarkBorder, thickness = 0.5.dp)

                    // Members List & 1-Tap Alert Controls
                    Text(
                        text = "Members & Payment Status:",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        members.forEach { member ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (member.isSettled) DarkSurfaceVariant.copy(alpha = 0.5f) else DarkSurfaceVariant
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Left: Avatar & Name
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(if (member.isSettled) EmeraldGreenContainer else NeonCyanContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (member.isSettled) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = EmeraldGreenLight, modifier = Modifier.size(16.dp))
                                            } else {
                                                Text(
                                                    text = member.name.take(1).uppercase(),
                                                    color = NeonCyanLight,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Column {
                                            Text(
                                                text = member.name,
                                                color = if (member.isSettled) TextMuted else TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (member.phone.isNotBlank()) {
                                                Text(
                                                    text = member.phone,
                                                    color = TextMuted,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                    }

                                    // Right: Amount & Actions (WhatsApp / SMS / Toggle)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "₹${String.format(Locale.ENGLISH, "%,.0f", member.shareAmount)}",
                                            color = if (member.isSettled) TextMuted else EmeraldGreenLight,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        if (!member.isSettled && !member.name.equals("You", ignoreCase = true)) {
                                            // 1-Tap WhatsApp Alert Button
                                            IconButton(
                                                onClick = {
                                                    SplitBillAlertHelper.sendWhatsAppAlert(context, bill, member)
                                                    Toast.makeText(context, "Sending WhatsApp reminder to ${member.name}...", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF25D366).copy(alpha = 0.2f))
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Send,
                                                    contentDescription = "WhatsApp Alert",
                                                    tint = Color(0xFF25D366),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }

                                            // 1-Tap SMS Alert Button
                                            IconButton(
                                                onClick = {
                                                    SplitBillAlertHelper.sendSmsAlert(context, bill, member)
                                                    Toast.makeText(context, "Sending SMS reminder to ${member.name}...", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(NeonCyanContainer)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Sms,
                                                    contentDescription = "SMS Alert",
                                                    tint = NeonCyanLight,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        // Mark Paid Checkbox
                                        Checkbox(
                                            checked = member.isSettled,
                                            onCheckedChange = {
                                                viewModel.toggleMemberSettlement(bill.id, member.id)
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = EmeraldGreen,
                                                checkmarkColor = DarkBg,
                                                uncheckedColor = TextMuted
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Card Bottom Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Delete Bill
                        IconButton(
                            onClick = {
                                viewModel.deleteSplitBill(bill)
                                Toast.makeText(context, "Deleted split bill", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = TextMuted, modifier = Modifier.size(18.dp))
                        }

                        // Send Alert to All Pending Members Button
                        val pendingCount = members.count { !it.isSettled && !it.name.equals("You", ignoreCase = true) }
                        if (pendingCount > 0) {
                            Button(
                                onClick = {
                                    val firstPending = members.firstOrNull { !it.isSettled && !it.name.equals("You", ignoreCase = true) }
                                    if (firstPending != null) {
                                        SplitBillAlertHelper.sendWhatsAppAlert(context, bill, firstPending)
                                        Toast.makeText(context, "Opening alert for pending members with UPI links!", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Campaign, contentDescription = null, tint = DarkBg, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Send Alerts ($pendingCount pending)", color = DarkBg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
