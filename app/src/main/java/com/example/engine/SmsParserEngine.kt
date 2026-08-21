package com.example.engine

import com.example.data.TransactionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern

data class ParsedSmsResult(
    val isValid: Boolean,
    val amount: Double = 0.0,
    val type: TransactionType = TransactionType.EXPENSE,
    val merchant: String = "Unknown Merchant",
    val title: String = "Expense",
    val category: String = "Others",
    val date: String = "",
    val bank: String = "Bank Alert",
    val accountNumber: String = "",
    val refNumber: String = "",
    val isAnomaly: Boolean = false,
    val anomalyReason: String = "",
    val confidenceScore: Int = 95
)

object SmsParserEngine {

    private val amountPatterns = listOf(
        Pattern.compile("(?i)(?:Rs\\.?|INR|INR\\.|₹)\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)"),
        Pattern.compile("(?i)(?:debited|credited|spent|paid|sent|received|transferred|transfer|received from|sent to|credited with|credited by|deposited)\\s+(?:by|with|of)?\\s*(?:Rs\\.?|INR|₹)?\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)"),
        Pattern.compile("(?i)([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)\\s*(?:debited|credited|withdrawn|sent|paid|transferred|received|deposited)"),
        Pattern.compile("(?i)(?:sent|paid|received|credited|deposited)\\s+([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)\\s+(?:rs|inr|rupees)")
    )

    private val merchantPatterns = listOf(
        Pattern.compile("(?i)(?:to|at|info|paid to|sent to|transferred to|vpa|vpa:|beneficiary)\\s+([A-Za-z0-9\\.\\-_@& ]+?)(?:\\s+on|\\s+ref|\\s+upi|\\s+avl|\\s+bal|\\s+via|\\s+dated|\\s+from|\\.|$)"),
        Pattern.compile("(?i)(?:from|received from|sent by|credited by|transfer from)\\s+([A-Za-z0-9\\.\\-_@& ]+?)(?:\\s+on|\\s+ref|\\s+upi|\\s+avl|\\s+bal|\\s+via|\\s+dated|\\s+to|\\.|$)"),
        Pattern.compile("(?i)by\\s+([A-Za-z0-9\\.\\-_@& ]+?)(?:\\s+on|\\s+ref|\\s+dated|\\s+from|\\.|$)"),
        Pattern.compile("(?i)towards\\s+([A-Za-z0-9\\.\\-_@& ]+?)(?:\\s+on|\\s+ref|\\.|$)"),
        Pattern.compile("(?i)for\\s+([A-Za-z0-9\\.\\-_@& ]+?)(?:\\s+on|\\s+ref|\\s+from|\\.|$)")
    )

    private val datePatterns = listOf(
        Pattern.compile("(?i)(\\d{1,2}-[A-Za-z]{3}-\\d{2,4})"),
        Pattern.compile("(?i)(\\d{1,2}/\\d{1,2}/\\d{2,4})"),
        Pattern.compile("(?i)(\\d{1,2}\\s+[A-Za-z]{3}\\s+\\d{2,4})")
    )

    private val accountPatterns = listOf(
        Pattern.compile("(?i)(?:A/c|Acct|Card|Acc|Account)(?:\\s+(?:no|ending|xx|x))?\\s*([xX*]*\\d{3,4})"),
        Pattern.compile("(?i)(?:xx|XX|\\*\\*)(\\d{4})")
    )

    private val refPatterns = listOf(
        Pattern.compile("(?i)(?:ref|rrn|txn|reference|upi ref)(?:\\s+(?:no|id)?)?\\s*([A-Za-z0-9]{6,16})")
    )

    fun parseSms(rawText: String): ParsedSmsResult {
        val cleanText = rawText.trim()
        if (cleanText.isEmpty()) {
            return ParsedSmsResult(isValid = false)
        }

        // 1. Detect Bank
        val upperText = cleanText.uppercase()
        val bank = when {
            upperText.contains("HDFC") -> "HDFC Bank"
            upperText.contains("SBI") || upperText.contains("STATE BANK") -> "State Bank of India"
            upperText.contains("ICICI") -> "ICICI Bank"
            upperText.contains("AXIS") -> "Axis Bank"
            upperText.contains("PAYTM") -> "Paytm Payments Bank"
            upperText.contains("PNB") || upperText.contains("PUNJAB NATIONAL") -> "Punjab National Bank"
            upperText.contains("KOTAK") -> "Kotak Mahindra"
            upperText.contains("IDFC") -> "IDFC FIRST Bank"
            upperText.contains("INDUSIND") -> "IndusInd Bank"
            upperText.contains("BOB") || upperText.contains("BANK OF BARODA") -> "Bank of Baroda"
            upperText.contains("CRED") -> "CRED Pay"
            upperText.contains("GPAY") || upperText.contains("GOOGLE PAY") -> "Google Pay"
            upperText.contains("PHONEPE") -> "PhonePe"
            else -> "Bank / UPI Alert"
        }

        // 2. Detect Debit vs Credit
        val hasExplicitCredit = upperText.contains("CREDITED") ||
                upperText.contains("RECEIVED") ||
                upperText.contains("DEPOSITED") ||
                upperText.contains("REFUND") ||
                upperText.contains("CASHBACK") ||
                upperText.contains("SALARY") ||
                upperText.contains("SENT YOU") ||
                upperText.contains("HAS SENT") ||
                upperText.contains("RCVD") ||
                upperText.contains("INWARD") ||
                upperText.contains("ADDED TO YOUR") ||
                upperText.contains("CREDIT OF RS")

        val hasExplicitDebit = upperText.contains("DEBITED") ||
                upperText.contains("PAID") ||
                upperText.contains("SPENT") ||
                upperText.contains("WITHDRAWN") ||
                upperText.contains("SENT RS") ||
                upperText.contains("PAID RS") ||
                upperText.contains("TRANSFERRED TO") ||
                upperText.contains("PURCHASE OF")

        val isCredit = when {
            hasExplicitCredit && !hasExplicitDebit -> true
            hasExplicitCredit && (upperText.contains("RECEIVED") || upperText.contains("CREDITED") || upperText.contains("REFUND") || upperText.contains("CASHBACK") || upperText.contains("SALARY")) -> true
            else -> false
        }

        val transactionType = if (isCredit) TransactionType.INCOME else TransactionType.EXPENSE

        // 3. Extract Amount
        var amount = 0.0
        for (pattern in amountPatterns) {
            val matcher = pattern.matcher(cleanText)
            if (matcher.find()) {
                val matchGroup = matcher.group(1)?.replace(",", "")
                val parsed = matchGroup?.toDoubleOrNull()
                if (parsed != null && parsed > 0) {
                    amount = parsed
                    break
                }
            }
        }

        // 4. Extract Merchant / Entity
        var merchant = ""
        for (pattern in merchantPatterns) {
            val matcher = pattern.matcher(cleanText)
            if (matcher.find()) {
                val candidate = matcher.group(1)?.trim() ?: ""
                // Filter out common noise words
                val cleanCandidate = candidate
                    .replace(Regex("(?i)^(your|the|a|an|acct|a/c)\\s+"), "")
                    .take(35)
                    .trim()
                if (cleanCandidate.isNotBlank() && cleanCandidate.length > 2) {
                    merchant = cleanCandidate
                    break
                }
            }
        }

        if (merchant.isBlank()) {
            merchant = if (transactionType == TransactionType.INCOME) "Direct Deposit / Inward Transfer" else "Online Merchant / POS"
        }

        // 5. Extract Date
        var dateStr = ""
        for (pattern in datePatterns) {
            val matcher = pattern.matcher(cleanText)
            if (matcher.find()) {
                dateStr = matcher.group(1)?.trim() ?: ""
                break
            }
        }
        if (dateStr.isBlank()) {
            val df = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            dateStr = df.format(Date())
        }

        // 6. Extract Account No
        var accountNo = ""
        for (pattern in accountPatterns) {
            val matcher = pattern.matcher(cleanText)
            if (matcher.find()) {
                accountNo = matcher.group(1)?.trim() ?: ""
                break
            }
        }

        // 7. Extract Reference No
        var refNo = ""
        for (pattern in refPatterns) {
            val matcher = pattern.matcher(cleanText)
            if (matcher.find()) {
                refNo = matcher.group(1)?.trim() ?: ""
                break
            }
        }

        // 8. Auto-Categorization
        val category = categorize(merchant, cleanText, transactionType)

        // 9. Anomaly Detection
        val isAnomaly = amount >= 10000.0
        val anomalyReason = if (isAnomaly) "High Value Transaction (≥ ₹10,000 threshold exceeded)" else ""

        val title = when {
            transactionType == TransactionType.INCOME -> {
                if (merchant.isNotBlank() && merchant != "Direct Deposit / Inward Transfer") {
                    "Received from $merchant"
                } else if (upperText.contains("SALARY")) {
                    "Salary Credited"
                } else if (upperText.contains("CASHBACK")) {
                    "Cashback Received"
                } else if (upperText.contains("REFUND")) {
                    "Refund Credited"
                } else {
                    "Money Received"
                }
            }
            else -> "$category - $merchant"
        }

        return ParsedSmsResult(
            isValid = amount > 0,
            amount = amount,
            type = transactionType,
            merchant = merchant,
            title = title,
            category = category,
            date = dateStr,
            bank = bank,
            accountNumber = accountNo,
            refNumber = refNo,
            isAnomaly = isAnomaly,
            anomalyReason = anomalyReason
        )
    }

    private fun categorize(merchant: String, rawText: String, type: TransactionType): String {
        if (type == TransactionType.INCOME) {
            val text = (merchant + " " + rawText).uppercase()
            return when {
                text.contains("SALARY") || text.contains("PAYROLL") || text.contains("CORP") || text.contains("EMPLOY") -> "Salary"
                text.contains("CASHBACK") || text.contains("REWARD") -> "Cashback"
                text.contains("REFUND") || text.contains("REVERSAL") -> "Refund"
                text.contains("INTEREST") || text.contains("DIVIDEND") -> "Investments"
                text.contains("PHONEPE") || text.contains("GPAY") || text.contains("PAYTM") || text.contains("UPI") -> "UPI Received"
                else -> "Income / Deposit"
            }
        }

        val text = (merchant + " " + rawText).uppercase()
        return when {
            text.contains("SWIGGY") || text.contains("ZOMATO") || text.contains("STARBUCKS") ||
                    text.contains("MCDONALD") || text.contains("DOMINO") || text.contains("PIZZA") ||
                    text.contains("CAFE") || text.contains("RESTAURANT") || text.contains("BLINKIT") ||
                    text.contains("ZEPTO") || text.contains("INSTAMART") || text.contains("GROCERY") ||
                    text.contains("DINE") || text.contains("FOOD") -> "Food"

            text.contains("UBER") || text.contains("OLA") || text.contains("RAPIDO") ||
                    text.contains("MAKEMYTRIP") || text.contains("IRCTC") || text.contains("PETROL") ||
                    text.contains("FUEL") || text.contains("INDIAN OIL") || text.contains("SHELL") ||
                    text.contains("FLIGHT") || text.contains("AIRWAYS") || text.contains("METRO") -> "Travel"

            text.contains("AMAZON") || text.contains("FLIPKART") || text.contains("MYNTRA") ||
                    text.contains("ZARA") || text.contains("H&M") || text.contains("RETAIL") ||
                    text.contains("APPLE") || text.contains("CROMA") || text.contains("SHOP") ||
                    text.contains("MALL") || text.contains("AJIO") || text.contains("NYKAA") -> "Shopping"

            text.contains("ELECTRICITY") || text.contains("BESCOM") || text.contains("ADANI") ||
                    text.contains("AIRTEL") || text.contains("JIO") || text.contains("VI") ||
                    text.contains("WATER") || text.contains("GAS") || text.contains("BROADBAND") ||
                    text.contains("BILLDESK") || text.contains("RECHARGE") -> "Utilities"

            text.contains("NETFLIX") || text.contains("SPOTIFY") || text.contains("PRIME") ||
                    text.contains("DISNEY") || text.contains("HOTSTAR") || text.contains("YOUTUBE") ||
                    text.contains("AWS") || text.contains("CHATGPT") || text.contains("OPENAI") ||
                    text.contains("GYM") || text.contains("CULT") || text.contains("ICLOUD") -> "Subscriptions"

            text.contains("APOLLO") || text.contains("PHARMEASY") || text.contains("1MG") ||
                    text.contains("MEDPLUS") || text.contains("HOSPITAL") || text.contains("CLINIC") ||
                    text.contains("DOCTOR") || text.contains("HEALTH") -> "Health"

            text.contains("PVR") || text.contains("INOX") || text.contains("BOOKMYSHOW") ||
                    text.contains("STEAM") || text.contains("PLAYSTATION") || text.contains("GAMING") ||
                    text.contains("CINEMA") -> "Entertainment"

            else -> "Others"
        }
    }
}
