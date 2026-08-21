package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.SplitBillEntity
import com.example.data.SplitMember
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DueStatus(val label: String) {
    SETTLED("Settled ✅"),
    OVERDUE("Overdue ⚠️"),
    DUE_TODAY("Due Today 🚨"),
    DUE_SOON("Due in 2-3 Days ⏳"),
    UPCOMING("Upcoming 📅")
}

data class DueInfo(
    val status: DueStatus,
    val daysDiff: Long,
    val formattedDate: String
)

object SplitBillAlertHelper {

    fun calculateDueInfo(dueDateStr: String, isSettled: Boolean): DueInfo {
        if (isSettled) {
            return DueInfo(DueStatus.SETTLED, 0, dueDateStr)
        }

        val formats = listOf(
            SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH),
            SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH),
            SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH),
            SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
        )

        var parsedDate: Date? = null
        for (fmt in formats) {
            try {
                parsedDate = fmt.parse(dueDateStr.trim())
                if (parsedDate != null) break
            } catch (e: Exception) {
                // continue
            }
        }

        if (parsedDate == null) {
            return DueInfo(DueStatus.UPCOMING, 0, dueDateStr)
        }

        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val dueCal = Calendar.getInstance().apply {
            time = parsedDate
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val diffMillis = dueCal.timeInMillis - todayCal.timeInMillis
        val diffDays = diffMillis / (1000 * 60 * 60 * 24)

        val status = when {
            diffDays < 0 -> DueStatus.OVERDUE
            diffDays == 0L -> DueStatus.DUE_TODAY
            diffDays in 1..3 -> DueStatus.DUE_SOON
            else -> DueStatus.UPCOMING
        }

        return DueInfo(status, diffDays, dueDateStr)
    }

    fun buildUpiPaymentUri(upiId: String, payeeName: String, amount: Double, billTitle: String): String {
        val cleanUpi = upiId.trim().ifBlank { "8960512890@upi" }
        val note = "Split: ${billTitle.take(25)}"
        val encodedNote = Uri.encode(note)
        val encodedName = Uri.encode(payeeName.ifBlank { "Smart Expense User" })
        return "upi://pay?pa=$cleanUpi&pn=$encodedName&am=${String.format(Locale.ENGLISH, "%.2f", amount)}&cu=INR&tn=$encodedNote"
    }

    fun buildAlertMessage(
        bill: SplitBillEntity,
        member: SplitMember,
        dueInfo: DueInfo
    ): String {
        val amountStr = "₹${String.format(Locale.ENGLISH, "%,.2f", member.shareAmount)}"
        val upiLink = buildUpiPaymentUri(bill.myUpiId, bill.payerName, member.shareAmount, bill.title)

        val urgencyHeader = when (dueInfo.status) {
            DueStatus.OVERDUE -> "⚠️ *PAYMENT OVERDUE REMINDER*"
            DueStatus.DUE_TODAY -> "🚨 *PAYMENT DUE TODAY*"
            DueStatus.DUE_SOON -> "⏳ *UPCOMING PAYMENT REMINDER*"
            else -> "📢 *EXPENSE SPLIT REMINDER*"
        }

        val dateNote = when {
            dueInfo.daysDiff < 0 -> "Was due on ${bill.dueDate} (${-dueInfo.daysDiff} days overdue)"
            dueInfo.daysDiff == 0L -> "Due TODAY (${bill.dueDate})"
            else -> "Due on ${bill.dueDate} (${dueInfo.daysDiff} days left)"
        }

        return """
$urgencyHeader

Hi ${member.name}! 👋
This is a quick reminder for your share of *"${bill.title}"*.

💰 *Amount Due:* $amountStr
📅 *Settlement Date:* $dateNote
💳 *Payable To:* ${bill.payerName} (${bill.myUpiId})

⚡ *Click here to pay directly via UPI (GPay/PhonePe/Paytm):*
$upiLink

Thank you! ✨
Sent via TrackFlow
        """.trimIndent()
    }

    fun sendWhatsAppAlert(
        context: Context,
        bill: SplitBillEntity,
        member: SplitMember
    ) {
        val dueInfo = calculateDueInfo(bill.dueDate, member.isSettled)
        val message = buildAlertMessage(bill, member, dueInfo)
        val cleanPhone = member.phone.filter { it.isDigit() }

        try {
            val encodedMessage = URLEncoder.encode(message, "UTF-8")
            val uri = if (cleanPhone.length >= 10) {
                val fullPhone = if (cleanPhone.length == 10) "91$cleanPhone" else cleanPhone
                Uri.parse("https://wa.me/$fullPhone?text=$encodedMessage")
            } else {
                Uri.parse("https://api.whatsapp.com/send?text=$encodedMessage")
            }

            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback to general share chooser
            shareGeneralReminder(context, message, "Split Bill Reminder: ${member.name}")
        }
    }

    fun sendSmsAlert(
        context: Context,
        bill: SplitBillEntity,
        member: SplitMember
    ) {
        val dueInfo = calculateDueInfo(bill.dueDate, member.isSettled)
        val message = buildAlertMessage(bill, member, dueInfo)
        val cleanPhone = member.phone.filter { it.isDigit() }

        try {
            val uri = if (cleanPhone.isNotBlank()) Uri.parse("smsto:$cleanPhone") else Uri.parse("smsto:")
            val smsIntent = Intent(Intent.ACTION_SENDTO, uri).apply {
                putExtra("sms_body", message)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(smsIntent)
        } catch (e: Exception) {
            shareGeneralReminder(context, message, "Split Bill Reminder")
        }
    }

    fun shareGeneralReminder(context: Context, message: String, title: String) {
        try {
            val sendIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, message)
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, title).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(shareIntent)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not launch share: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
