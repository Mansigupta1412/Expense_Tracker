package com.example.engine

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern

data class CurrencyRate(
    val code: String,
    val symbol: String,
    val name: String,
    val rateToInr: Double,
    val flag: String
)

data class ReceiptScanResult(
    val merchantName: String,
    val totalAmount: Double,
    val originalCurrency: String,
    val convertedAmountInr: Double,
    val date: String,
    val time: String = "",
    val category: String,
    val paymentSource: String = "UPI / Card",
    val upiRefId: String = "",
    val isScreenshot: Boolean = false,
    val isExpense: Boolean = true,
    val tax: Double = 0.0,
    val items: List<String> = emptyList(),
    val rawOcrText: String = "",
    val confidence: Int = 95
)

data class SampleReceipt(
    val id: String,
    val title: String,
    val merchant: String,
    val originalCurrency: String,
    val originalAmount: Double,
    val category: String,
    val ocrText: String,
    val storeCity: String,
    val isScreenshot: Boolean = false
)

object OcrEngine {

    val supportedCurrencies = listOf(
        CurrencyRate("INR", "₹", "Indian Rupee", 1.00, "🇮🇳"),
        CurrencyRate("USD", "$", "US Dollar", 86.50, "🇺🇸"),
        CurrencyRate("EUR", "€", "Euro", 92.20, "🇪🇺"),
        CurrencyRate("GBP", "£", "British Pound", 108.50, "🇬🇧"),
        CurrencyRate("AED", "AED", "UAE Dirham", 23.55, "🇦🇪"),
        CurrencyRate("SGD", "S$", "Singapore Dollar", 64.30, "🇸🇬"),
        CurrencyRate("CAD", "C$", "Canadian Dollar", 63.20, "🇨🇦"),
        CurrencyRate("JPY", "¥", "Japanese Yen", 0.58, "🇯🇵")
    )

    val sampleReceipts = listOf(
        SampleReceipt(
            id = "upi_gpay_1",
            title = "Google Pay UPI - Zomato",
            merchant = "Zomato Limited",
            originalCurrency = "INR",
            originalAmount = 485.00,
            category = "Food",
            storeCity = "Google Pay UPI",
            isScreenshot = true,
            ocrText = """
                Google Pay
                Payment of ₹485.00
                Completed
                Paid to Zomato Limited
                zomato@icici
                From: State Bank of India XX4921
                UPI transaction ID: 423891048291
                Google transaction ID: CICAgOD4k82_BA
                Aug 20, 2026, 01:25 PM
            """.trimIndent()
        ),
        SampleReceipt(
            id = "upi_phonepe_1",
            title = "PhonePe - Ramesh Kumar",
            merchant = "Ramesh Kumar",
            originalCurrency = "INR",
            originalAmount = 1250.00,
            category = "Shopping",
            storeCity = "PhonePe UPI",
            isScreenshot = true,
            ocrText = """
                PhonePe
                Transaction Successful
                Paid to Ramesh Kumar
                ₹1,250
                Debited from HDFC Bank XX8192
                UTR: 423910849201
                Transaction ID: T240820143058
                20 Aug 2026, 02:30 PM
            """.trimIndent()
        ),
        SampleReceipt(
            id = "upi_paytm_1",
            title = "Paytm - Sharma General Store",
            merchant = "Sharma General Store",
            originalCurrency = "INR",
            originalAmount = 340.00,
            category = "Food",
            storeCity = "Paytm UPI",
            isScreenshot = true,
            ocrText = """
                Paytm
                Money Sent to Sharma General Store
                ₹340.00
                Payment Successful
                UPI Ref No: 492019482910
                From Paytm Payments Bank A/C XX3910
                Date: 20 Aug 2026, 11:15 AM
            """.trimIndent()
        ),
        SampleReceipt(
            id = "rec_starbucks",
            title = "Starbucks Coffee Bill",
            merchant = "Starbucks Coffee",
            originalCurrency = "INR",
            originalAmount = 395.00,
            category = "Food",
            storeCity = "Starbucks India",
            isScreenshot = false,
            ocrText = """
                STARBUCKS COFFEE INDIA
                Indiranagar, Bangalore
                ------------------------------
                1x Caramel Java Chip Frap   ₹345.00
                CGST 2.5%:                   ₹25.00
                SGST 2.5%:                   ₹25.00
                ------------------------------
                TOTAL DUE:                  ₹395.00
                Date: 20-Aug-2026 16:40
                Payment: UPI (Google Pay)
            """.trimIndent()
        ),
        SampleReceipt(
            id = "rec_us_store",
            title = "Apple Store NY (USD FX)",
            merchant = "Apple Store Fifth Ave",
            originalCurrency = "USD",
            originalAmount = 149.00,
            category = "Shopping",
            storeCity = "New York, USA",
            isScreenshot = false,
            ocrText = """
                APPLE FIFTH AVENUE
                767 5th Ave, New York, NY
                ------------------------------
                1x MagSafe Duo Charger     $129.00
                Sales Tax (8.875%):         $20.00
                ------------------------------
                TOTAL AMOUNT:              $149.00
                Date: 15-Aug-2026 14:15 PM
            """.trimIndent()
        )
    )

    fun getRate(currencyCode: String): Double {
        return supportedCurrencies.find { it.code.equals(currencyCode, ignoreCase = true) }?.rateToInr ?: 1.0
    }

    fun parseReceiptText(text: String, overrideCurrency: String? = null): ReceiptScanResult {
        if (text.isBlank()) {
            val df = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            return ReceiptScanResult(
                merchantName = "Unidentified Merchant",
                totalAmount = 0.0,
                originalCurrency = overrideCurrency ?: "INR",
                convertedAmountInr = 0.0,
                date = df.format(Date()),
                category = "Shopping",
                rawOcrText = ""
            )
        }

        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val upperText = text.uppercase()

        // Detect if this is an Indian UPI / Banking Screenshot
        val isUpiScreenshot = upperText.contains("GOOGLE PAY") ||
                upperText.contains("PHONEPE") ||
                upperText.contains("PAYTM") ||
                upperText.contains("UPI TRANSACTION ID") ||
                upperText.contains("TRANSACTION SUCCESSFUL") ||
                upperText.contains("PAID TO") ||
                upperText.contains("MONEY SENT TO") ||
                upperText.contains("CREDITED TO") ||
                upperText.contains("DEBITED FROM") ||
                upperText.contains("UTR:") ||
                upperText.contains("PAYMENT OF ₹") ||
                upperText.contains("BHIM") ||
                upperText.contains("CRED") ||
                upperText.contains("AMAZON PAY")

        // Detect Expense vs Income
        val isExpense = when {
            upperText.contains("RECEIVED FROM") || upperText.contains("MONEY RECEIVED") || upperText.contains("CREDITED") -> false
            upperText.contains("PAID TO") || upperText.contains("SENT TO") || upperText.contains("DEBITED") || upperText.contains("PAYMENT TO") -> true
            else -> true
        }

        // Currency Detection
        val detectedCurrency = overrideCurrency ?: detectCurrency(text)
        val rate = getRate(detectedCurrency)

        // 1. Detect Merchant / Paid To Name
        var merchant = extractMerchant(lines, isUpiScreenshot)

        // 2. Extract Amount
        val amount = extractAmount(text, lines)

        // 3. Extract Date & Time
        val (dateStr, timeStr) = extractDateAndTime(text)

        // 4. Extract UPI Reference / UTR
        val upiRef = extractUpiRef(text)

        // 5. Extract Payment Source (Bank or App)
        val paymentSource = extractPaymentSource(text, isUpiScreenshot)

        // 6. Categorize
        val category = autoCategorizeReceipt(merchant, text)

        val inrAmount = amount * rate

        return ReceiptScanResult(
            merchantName = merchant,
            totalAmount = amount,
            originalCurrency = detectedCurrency,
            convertedAmountInr = inrAmount,
            date = dateStr,
            time = timeStr,
            category = category,
            paymentSource = paymentSource,
            upiRefId = upiRef,
            isScreenshot = isUpiScreenshot,
            isExpense = isExpense,
            rawOcrText = text,
            confidence = if (amount > 0 && merchant.isNotBlank()) 96 else 75
        )
    }

    private fun extractMerchant(lines: List<String>, isUpiScreenshot: Boolean): String {
        // Pattern 1: Look for "Paid to [Name]" or "Money Sent to [Name]" or "To [Name]"
        val toPatterns = listOf(
            Pattern.compile("(?i)(?:paid\\s+to|money\\s+sent\\s+to|sent\\s+to|transfer\\s+to|payment\\s+to|received\\s+from|from)\\s*[:\\-]?\\s*([A-Za-z0-9\\s&'\\.\\-_]{2,35})"),
            Pattern.compile("(?i)^To\\s*[:\\-]?\\s*([A-Za-z0-9\\s&'\\.\\-_]{2,35})")
        )

        for (line in lines) {
            for (pattern in toPatterns) {
                val matcher = pattern.matcher(line)
                if (matcher.find()) {
                    val candidate = matcher.group(1)?.trim() ?: ""
                    val cleanCandidate = cleanMerchantName(candidate)
                    if (isValidMerchantName(cleanCandidate)) {
                        return cleanCandidate
                    }
                }
            }
        }

        // Pattern 2: For UPI screenshots, the recipient is often a prominent line after "Google Pay" or "Transaction Successful"
        if (isUpiScreenshot) {
            for (line in lines) {
                val clean = cleanMerchantName(line)
                if (isValidMerchantName(clean) && !isNoiseLine(clean)) {
                    return clean
                }
            }
        }

        // Pattern 3: For Paper receipts, take the top non-header line
        for (i in 0 until minOf(4, lines.size)) {
            val line = lines[i]
            val clean = cleanMerchantName(line)
            if (clean.length > 3 && !isNoiseLine(clean)) {
                return clean
            }
        }

        return "Merchant / Store"
    }

    private fun cleanMerchantName(name: String): String {
        return name
            .replace(Regex("(?i)(?:completed|successful|payment|debit|credit|₹|Rs\\.?|USD|INR|[0-9]{5,}|@\\w+)"), "")
            .replace(Regex("[#*\\-_=:;]"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
    }

    private fun isValidMerchantName(name: String): Boolean {
        if (name.length < 3) return false
        val upper = name.uppercase()
        if (upper in listOf("GOOGLE PAY", "PHONEPE", "PAYTM", "UPI", "TRANSACTION", "SUCCESSFUL", "COMPLETED", "DEBITED", "CREDITED")) {
            return false
        }
        return true
    }

    private fun isNoiseLine(line: String): Boolean {
        val upper = line.uppercase()
        return upper.contains("---") || upper.contains("===") || upper.contains("HTTP") ||
                upper.contains("WWW.") || upper.contains(".COM") || upper.contains("RECEIPT") ||
                upper.contains("TAX INVOICE") || upper.contains("BILL") || upper.contains("TRANSACTION ID") ||
                upper.contains("GOOGLE TRANSACTION") || upper.contains("UPI ID") || upper.contains("UTR:") ||
                upper.contains("FROM:") || upper.contains("DEBITED FROM") || upper.contains("STATE BANK OF INDIA")
    }

    private fun extractAmount(text: String, lines: List<String>): Double {
        // High priority: Payment of ₹XXX or ₹XXX.XX or INR XXX
        val upiAmountPatterns = listOf(
            Pattern.compile("(?i)(?:payment of|paid|amount|total|sent|received|balance due)\\s*[:=]?\\s*(?:₹|Rs\\.?|INR|USD|EUR|GBP|[$€£])?\\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?)"),
            Pattern.compile("(?:₹|Rs\\.?)\\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?)"),
            Pattern.compile("[$€£]\\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?)"),
            Pattern.compile("(?i)(?:INR|AED|USD|EUR|GBP|SGD|CAD|JPY)\\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?)")
        )

        for (pattern in upiAmountPatterns) {
            for (line in lines.reversed()) {
                val matcher = pattern.matcher(line)
                if (matcher.find()) {
                    val numStr = matcher.group(1)?.replace(",", "")
                    val parsed = numStr?.toDoubleOrNull()
                    if (parsed != null && parsed > 0 && parsed < 10000000) {
                        return parsed
                    }
                }
            }
        }

        // Fallback: search anywhere in text
        val genericPattern = Pattern.compile("([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{2}))")
        val matcher = genericPattern.matcher(text)
        var maxFound = 0.0
        while (matcher.find()) {
            val numStr = matcher.group(1)?.replace(",", "")
            val parsed = numStr?.toDoubleOrNull() ?: 0.0
            if (parsed > maxFound && parsed < 10000000) {
                maxFound = parsed
            }
        }

        return maxFound
    }

    private fun extractDateAndTime(text: String): Pair<String, String> {
        var dateStr = ""
        var timeStr = ""

        // Date matchers: "20 Aug 2026", "Aug 20, 2026", "20/08/2026", "20-08-2026"
        val datePatterns = listOf(
            Pattern.compile("(?i)(\\d{1,2}\\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s+\\d{2,4})"),
            Pattern.compile("(?i)((?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s+\\d{1,2},?\\s+\\d{2,4})"),
            Pattern.compile("(\\d{1,2}[-/]\\d{1,2}[-/]\\d{2,4})")
        )

        for (pattern in datePatterns) {
            val m = pattern.matcher(text)
            if (m.find()) {
                dateStr = m.group(1) ?: ""
                break
            }
        }

        // Time matchers: "01:25 PM", "14:30", "02:30 PM"
        val timePattern = Pattern.compile("(?i)(\\d{1,2}:\\d{2}(?::\\d{2})?\\s*(?:AM|PM)?)")
        val timeM = timePattern.matcher(text)
        if (timeM.find()) {
            timeStr = timeM.group(1) ?: ""
        }

        if (dateStr.isBlank()) {
            val df = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            dateStr = df.format(Date())
        }

        return Pair(dateStr, timeStr)
    }

    private fun extractUpiRef(text: String): String {
        val patterns = listOf(
            Pattern.compile("(?i)(?:UPI transaction ID|UPI Ref No|UTR|Txn ID|Transaction ID|Ref ID)\\s*[:=]?\\s*([A-Za-z0-9_-]{8,25})"),
            Pattern.compile("(?i)Google transaction ID\\s*[:=]?\\s*([A-Za-z0-9_-]+)")
        )

        for (pattern in patterns) {
            val m = pattern.matcher(text)
            if (m.find()) {
                return m.group(1) ?: ""
            }
        }
        return ""
    }

    private fun extractPaymentSource(text: String, isUpi: Boolean): String {
        val upper = text.uppercase()
        return when {
            upper.contains("GOOGLE PAY") -> "Google Pay UPI"
            upper.contains("PHONEPE") -> "PhonePe UPI"
            upper.contains("PAYTM") -> "Paytm UPI"
            upper.contains("AMAZON PAY") -> "Amazon Pay"
            upper.contains("CRED") -> "CRED Pay"
            upper.contains("BHIM") -> "BHIM UPI"
            upper.contains("STATE BANK OF INDIA") || upper.contains("SBI") -> "SBI Bank"
            upper.contains("HDFC") -> "HDFC Bank"
            upper.contains("ICICI") -> "ICICI Bank"
            upper.contains("AXIS") -> "Axis Bank"
            upper.contains("KOTAK") -> "Kotak Bank"
            isUpi -> "UPI Payment"
            else -> "Camera / OCR"
        }
    }

    private fun detectCurrency(text: String): String {
        return when {
            text.contains("$") || text.contains("USD") -> "USD"
            text.contains("€") || text.contains("EUR") || text.contains("TVA") -> "EUR"
            text.contains("£") || text.contains("GBP") -> "GBP"
            text.contains("AED") || text.contains("Dirham") -> "AED"
            text.contains("S$") || text.contains("SGD") -> "SGD"
            text.contains("C$") || text.contains("CAD") -> "CAD"
            text.contains("¥") || text.contains("JPY") -> "JPY"
            text.contains("₹") || text.contains("INR") || text.contains("Rs") -> "INR"
            else -> "INR"
        }
    }

    private fun autoCategorizeReceipt(merchant: String, fullText: String): String {
        val combined = (merchant + " " + fullText).uppercase()
        return when {
            combined.contains("ZOMATO") || combined.contains("SWIGGY") || combined.contains("BLINKIT") ||
                    combined.contains("ZEPTO") || combined.contains("INSTAMART") || combined.contains("STARBUCKS") ||
                    combined.contains("COFFEE") || combined.contains("CAFE") || combined.contains("RESTAURANT") ||
                    combined.contains("FOOD") || combined.contains("BAKERY") || combined.contains("PIZZA") ||
                    combined.contains("BURGER") || combined.contains("MCDONALD") || combined.contains("KFC") ||
                    combined.contains("CHAI") || combined.contains("SWEETS") || combined.contains("DINING") -> "Food"

            combined.contains("AMAZON") || combined.contains("FLIPKART") || combined.contains("MYNTRA") ||
                    combined.contains("AJIO") || combined.contains("ZARA") || combined.contains("H&M") ||
                    combined.contains("STORE") || combined.contains("MALL") || combined.contains("RETAIL") ||
                    combined.contains("APPLE") || combined.contains("ELECTRONICS") || combined.contains("CLOTHING") -> "Shopping"

            combined.contains("UBER") || combined.contains("OLA") || combined.contains("RAPIDO") ||
                    combined.contains("PETROL") || combined.contains("FUEL") || combined.contains("INDIAN OIL") ||
                    combined.contains("HPCL") || combined.contains("BPCL") || combined.contains("METRO") ||
                    combined.contains("IRCTC") || combined.contains("FLIGHT") || combined.contains("AIRWAYS") ||
                    combined.contains("PARKING") || combined.contains("TOLL") || combined.contains("FASTAG") -> "Travel"

            combined.contains("ELECTRICITY") || combined.contains("BESCOM") || combined.contains("BILL") ||
                    combined.contains("AIRTEL") || combined.contains("JIO") || combined.contains("VI") ||
                    combined.contains("BROADBAND") || combined.contains("RECHARGE") || combined.contains("WATER") ||
                    combined.contains("GAS") || combined.contains("CYLINDER") -> "Utilities"

            combined.contains("NETFLIX") || combined.contains("SPOTIFY") || combined.contains("HOTSTAR") ||
                    combined.contains("PRIME VIDEO") || combined.contains("CINEMA") || combined.contains("PVR") ||
                    combined.contains("INOX") || combined.contains("BOOKMYSHOW") || combined.contains("MOVIE") -> "Entertainment"

            combined.contains("APOLLO") || combined.contains("PHARMACY") || combined.contains("1MG") ||
                    combined.contains("NETMEDS") || combined.contains("MEDPLUS") || combined.contains("HOSPITAL") ||
                    combined.contains("CLINIC") || combined.contains("DOCTOR") || combined.contains("MEDICINE") -> "Health"

            combined.contains("SALARY") || combined.contains("PAYROLL") || combined.contains("STIPEND") -> "Salary"

            else -> "Shopping"
        }
    }
}
