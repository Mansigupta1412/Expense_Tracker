package com.example.ui.components

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.SplitMember
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class MemberDraft(
    val id: String = UUID.randomUUID().toString(),
    var name: String = "",
    var phone: String = "",
    var amount: String = "",
    var isPayer: Boolean = false,
    var isSettled: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSplitBillDialog(
    initialTitle: String = "",
    initialAmount: Double = 0.0,
    onDismiss: () -> Unit,
    onSave: (title: String, totalAmount: Double, dueDate: String, members: List<SplitMember>, myUpiId: String, category: String, notes: String) -> Unit
) {
    val context = LocalContext.current
    val calendar = Calendar.getInstance()

    var billTitle by remember { mutableStateOf(initialTitle) }
    var totalAmountStr by remember { mutableStateOf(if (initialAmount > 0) initialAmount.toInt().toString() else "") }
    var myUpiId by remember { mutableStateOf("8960512890@upi") }
    var selectedCategory by remember { mutableStateOf("Dining / Food") }
    var notes by remember { mutableStateOf("") }
    var isEqualSplit by remember { mutableStateOf(true) }

    // Due Date state (default 3 days from now)
    val defaultDueDate = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, 3)
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        df.format(cal.time)
    }
    var selectedDueDate by remember { mutableStateOf(defaultDueDate) }

    // Draft Members list (starts with "You" and 2 friends)
    var membersList by remember {
        mutableStateOf(
            listOf(
                MemberDraft(name = "You", isPayer = true, isSettled = true),
                MemberDraft(name = "Rohit", phone = "9876543210"),
                MemberDraft(name = "Priya", phone = "9812345678")
            )
        )
    }

    fun recalculateEqualSplit() {
        val total = totalAmountStr.toDoubleOrNull() ?: 0.0
        val count = membersList.size
        if (count > 0 && total > 0) {
            val perHead = total / count
            val formatted = String.format(Locale.ENGLISH, "%.0f", perHead)
            membersList = membersList.map { it.copy(amount = formatted) }
        }
    }

    LaunchedEffect(totalAmountStr, membersList.size, isEqualSplit) {
        if (isEqualSplit) {
            recalculateEqualSplit()
        }
    }

    val categories = listOf("Dining / Food", "Travel & Trips", "Flat / Rent", "Groceries", "Entertainment", "Utilities", "Others")

    // DatePicker Dialog launcher
    val datePickerDialog = remember {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val cal = Calendar.getInstance()
                cal.set(year, month, dayOfMonth)
                val df = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                selectedDueDate = df.format(cal.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .padding(12.dp)
                .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(NeonCyanContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Group, contentDescription = null, tint = NeonCyanLight, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Split Expense & Set Alert", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Auto-calculate share & send due date alerts", color = TextSecondary, fontSize = 11.sp)
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                    }
                }

                Divider(color = DarkBorder, thickness = 1.dp, modifier = Modifier.padding(vertical = 10.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Bill Title & Amount
                    item {
                        OutlinedTextField(
                            value = billTitle,
                            onValueChange = { billTitle = it },
                            label = { Text("Expense / Event Title (e.g. Goa Dinner, Rent)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("split_title_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = totalAmountStr,
                                onValueChange = { totalAmountStr = it },
                                label = { Text("Total Bill Amount (₹)") },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("split_amount_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EmeraldGreen,
                                    unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = myUpiId,
                                onValueChange = { myUpiId = it },
                                label = { Text("Your UPI ID") },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("split_upi_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    // Fix Due Date & Alert Section
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                            shape = RoundedCornerShape(14.dp),
                            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(WarningAmber.copy(alpha = 0.6f)))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Alarm, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                                        Text("Fix Due Date for Alerts:", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = { datePickerDialog.show() },
                                        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber.copy(alpha = 0.2f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(selectedDueDate, color = WarningAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Text(
                                    text = "When this date arrives, automatic alert badges trigger and you can send 1-tap WhatsApp/SMS reminders with payment links.",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )

                                // Quick Date Shortcut Chips
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    listOf(
                                        "Today" to 0,
                                        "Tomorrow" to 1,
                                        "In 3 Days" to 3,
                                        "In 7 Days" to 7
                                    ).forEach { (label, days) ->
                                        AssistChip(
                                            onClick = {
                                                val c = Calendar.getInstance()
                                                c.add(Calendar.DAY_OF_MONTH, days)
                                                val df = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                                                selectedDueDate = df.format(c.time)
                                            },
                                            label = { Text(label, fontSize = 10.sp) },
                                            colors = AssistChipDefaults.assistChipColors(
                                                containerColor = DarkBg,
                                                labelColor = TextPrimary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Split Mode Toggle & Add Member
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Group Members (${membersList.size}):", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = isEqualSplit,
                                    onClick = { isEqualSplit = true },
                                    label = { Text("Equal Split", fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldGreenContainer,
                                        selectedLabelColor = EmeraldGreenLight
                                    )
                                )

                                FilterChip(
                                    selected = !isEqualSplit,
                                    onClick = { isEqualSplit = false },
                                    label = { Text("Custom ₹", fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonCyanContainer,
                                        selectedLabelColor = NeonCyanLight
                                    )
                                )
                            }
                        }
                    }

                    // Members List
                    itemsIndexed(
                        items = membersList,
                        key = { _, member -> member.id }
                    ) { index, member ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                            shape = RoundedCornerShape(10.dp),
                            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(DarkBorder))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (member.isPayer) EmeraldGreenContainer else NeonCyanContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = member.name.take(1).uppercase().ifBlank { "?" },
                                        color = if (member.isPayer) EmeraldGreenLight else NeonCyanLight,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    OutlinedTextField(
                                        value = member.name,
                                        onValueChange = { newName ->
                                            membersList = membersList.toMutableList().also {
                                                it[index] = it[index].copy(name = newName)
                                            }
                                        },
                                        placeholder = { Text("Name") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = NeonCyan,
                                            unfocusedBorderColor = DarkBorder,
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    )

                                    if (!member.isPayer) {
                                        Spacer(Modifier.height(4.dp))
                                        OutlinedTextField(
                                            value = member.phone,
                                            onValueChange = { newPhone ->
                                                membersList = membersList.toMutableList().also {
                                                    it[index] = it[index].copy(phone = newPhone)
                                                }
                                            },
                                            placeholder = { Text("Mobile (for WhatsApp Alert)") },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = NeonCyan,
                                                unfocusedBorderColor = DarkBorder,
                                                focusedTextColor = TextPrimary,
                                                unfocusedTextColor = TextPrimary
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = member.amount,
                                    onValueChange = { newAmt ->
                                        membersList = membersList.toMutableList().also {
                                            it[index] = it[index].copy(amount = newAmt)
                                        }
                                    },
                                    enabled = !isEqualSplit,
                                    label = { Text("₹ Share") },
                                    modifier = Modifier.width(84.dp),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = EmeraldGreen,
                                        unfocusedBorderColor = DarkBorder,
                                        disabledBorderColor = DarkBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        disabledTextColor = TextSecondary
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )

                                if (membersList.size > 2 && !member.isPayer) {
                                    IconButton(
                                        onClick = {
                                            membersList = membersList.filterIndexed { i, _ -> i != index }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove", tint = CoralRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Add Another Member Button
                    item {
                        Button(
                            onClick = {
                                membersList = membersList + MemberDraft(name = "Friend ${membersList.size}")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant),
                            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(NeonCyan)),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, tint = NeonCyanLight)
                            Spacer(Modifier.width(6.dp))
                            Text("+ Add Another Person to Split", color = NeonCyanLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Category
                    item {
                        OutlinedTextField(
                            value = selectedCategory,
                            onValueChange = { selectedCategory = it },
                            label = { Text("Category (Dining, Travel, Rent, etc.)") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    // Notes
                    item {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes / Description (Optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                Divider(color = DarkBorder, thickness = 1.dp, modifier = Modifier.padding(vertical = 10.dp))

                // Bottom Save Action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }

                    Button(
                        onClick = {
                            val totalAmt = totalAmountStr.toDoubleOrNull() ?: 0.0
                            if (billTitle.isBlank()) {
                                Toast.makeText(context, "Please enter a bill title", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (totalAmt <= 0) {
                                Toast.makeText(context, "Please enter a valid bill amount", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            val splitMembers = membersList.map { m ->
                                SplitMember(
                                    id = m.id,
                                    name = m.name.ifBlank { "Member" },
                                    phone = m.phone,
                                    shareAmount = m.amount.toDoubleOrNull() ?: (totalAmt / membersList.size),
                                    isSettled = m.isSettled,
                                    settledDate = if (m.isSettled) SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date()) else ""
                                )
                            }

                            onSave(
                                billTitle,
                                totalAmt,
                                selectedDueDate,
                                splitMembers,
                                myUpiId,
                                selectedCategory,
                                notes
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("save_split_bill_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = DarkBg)
                        Spacer(Modifier.width(6.dp))
                        Text("Create Split & Alert", color = DarkBg, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
