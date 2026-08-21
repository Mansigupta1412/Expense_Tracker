package com.example.engine

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern

data class ParsedVoiceExpense(
    val amount: Double = 0.0,
    val merchant: String = "Voice Expense",
    val category: String = "General",
    val paymentMode: String = "UPI",
    val originalSpeech: String = "",
    val confidence: Float = 0.9f
)

object VoiceExpenseEngine {

    private val amountRegex = Pattern.compile(
        """(?:rs\.?|inr|rupees?|₹|bucks?|dollars?|\$|रुपये|रुपए|रु)\s*([0-9]+(?:[,.][0-9]{1,2})?)|([0-9]+(?:[,.][0-9]{1,2})?)\s*(?:rs\.?|inr|rupees?|₹|bucks?|dollars?|\$|रुपये|रुपए|रु|\bka\b|\bki\b|\bko\b|\bke\b|\bdiye\b|\bdiya\b|\bpaid\b)""",
        Pattern.CASE_INSENSITIVE
    )

    private val plainNumberRegex = Pattern.compile("""\b([0-9]+(?:[.][0-9]{1,2})?)\b""")

    private val wordToNumberMap = mapOf(
        "ek" to 1.0, "do" to 2.0, "teen" to 3.0, "chaar" to 4.0, "paanch" to 5.0,
        "che" to 6.0, "saat" to 7.0, "aath" to 8.0, "nau" to 9.0, "das" to 10.0,
        "gyarah" to 11.0, "barah" to 12.0, "pandrah" to 15.0, "bees" to 20.0,
        "pachees" to 25.0, "tees" to 30.0, "paintis" to 35.0, "chalis" to 40.0,
        "pachas" to 50.0, "saath" to 60.0, "sattar" to 70.0, "assi" to 80.0,
        "nabbe" to 90.0, "sau" to 100.0, "hazar" to 1000.0, "hazaar" to 1000.0,
        "one" to 1.0, "two" to 2.0, "three" to 3.0, "four" to 4.0, "five" to 5.0,
        "ten" to 10.0, "twenty" to 20.0, "thirty" to 30.0, "forty" to 40.0,
        "fifty" to 50.0, "sixty" to 60.0, "seventy" to 70.0, "eighty" to 80.0,
        "ninety" to 90.0, "hundred" to 100.0, "thousand" to 1000.0,
        "पचास" to 50.0, "सौ" to 100.0, "हज़ार" to 1000.0, "बीस" to 20.0, "तीस" to 30.0, "चालीस" to 40.0
    )

    private val categoryMap = mapOf(
        "Food" to listOf("chai", "tea", "coffee", "samosa", "food", "lunch", "dinner", "breakfast", "swiggy", "zomato", "restaurant", "pizza", "burger", "biryani", "dhaba", "cafe", "hotel", "snacks", "nashta", "khana", "mcdonalds", "kfc", "dominos", "चाय", "समोसा", "खाना", "नाश्ता", "कॉफ़ी"),
        "Travel" to listOf("uber", "ola", "rapido", "cab", "auto", "metro", "bus", "train", "flight", "petrol", "diesel", "fuel", "parking", "toll", "ticket", "rickshaw", "scooter", "पेट्रोल", "डीज़ल", "किराया", "ऑटो", "टैक्सी"),
        "Shopping" to listOf("amazon", "flipkart", "myntra", "clothes", "shoes", "mall", "shopping", "shirt", "pant", "jeans", "dress", "zara", "h&m", "mart", "शॉपिंग", "कपड़े", "जूते"),
        "Groceries" to listOf("blinkit", "zepto", "instamart", "grocery", "groceries", "milk", "vegetables", "fruits", "ration", "kirana", "doodh", "sabzi", "atta", "oil", "दूध", "सब्ज़ी", "राशन", "किराना", "फल"),
        "Bills & Utilities" to listOf("electricity", "water", "wifi", "broadband", "recharge", "mobile", "jio", "airtel", "rent", "gas", "cylinder", "bill", "bijli", "बिजली", "रिचार्ज", "किराया", "सिलेंडर"),
        "Entertainment" to listOf("movie", "cinema", "pvr", "inox", "netflix", "prime", "hotstar", "spotify", "concert", "game", "फिल्म", "मूवी"),
        "Healthcare" to listOf("medicine", "doctor", "hospital", "clinic", "pharmacy", "medical", "test", "tablet", "dawai", "दवाई", "डॉक्टर", "अस्पताल"),
        "Education" to listOf("fees", "book", "course", "tuition", "stationery", "pen", "notebook", "school", "college", "किताब", "फीस", "कोर्स")
    )

    fun parseSpokenText(speechText: String): ParsedVoiceExpense {
        val cleanText = speechText.trim()
        if (cleanText.isEmpty()) return ParsedVoiceExpense()

        // 1. Extract Amount
        var detectedAmount = 0.0
        val matcher = amountRegex.matcher(cleanText)
        if (matcher.find()) {
            val group1 = matcher.group(1)
            val group2 = matcher.group(2)
            val amtStr = (group1 ?: group2 ?: "0").replace(",", "")
            detectedAmount = amtStr.toDoubleOrNull() ?: 0.0
        } else {
            val numMatcher = plainNumberRegex.matcher(cleanText)
            if (numMatcher.find()) {
                detectedAmount = numMatcher.group(1)?.toDoubleOrNull() ?: 0.0
            } else {
                // Word based number detection (e.g. "pachas", "sau", "fifty")
                val words = cleanText.lowercase(Locale.ENGLISH).split(" ", ",", "-")
                for (w in words) {
                    if (wordToNumberMap.containsKey(w)) {
                        detectedAmount = wordToNumberMap[w] ?: 0.0
                        break
                    }
                }
            }
        }

        // 2. Extract Category & Merchant Guess
        var detectedCategory = "General"
        var merchantCandidate = ""
        val lowerText = cleanText.lowercase(Locale.ENGLISH)

        for ((category, keywords) in categoryMap) {
            for (keyword in keywords) {
                if (lowerText.contains(keyword.lowercase(Locale.ENGLISH))) {
                    detectedCategory = category
                    if (merchantCandidate.isEmpty()) {
                        merchantCandidate = keyword.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ENGLISH) else it.toString() }
                    }
                    break
                }
            }
        }

        // 3. Payment Mode Detection
        var paymentMode = "UPI"
        when {
            lowerText.contains("cash") || lowerText.contains("nagad") || lowerText.contains("नकद") || lowerText.contains("कैश") -> paymentMode = "Cash"
            lowerText.contains("card") || lowerText.contains("credit") || lowerText.contains("debit") || lowerText.contains("कार्ड") -> paymentMode = "Card"
            lowerText.contains("netbanking") || lowerText.contains("bank") || lowerText.contains("बैंक") -> paymentMode = "NetBanking"
            else -> paymentMode = "UPI"
        }

        if (merchantCandidate.isEmpty()) {
            merchantCandidate = if (cleanText.length > 25) cleanText.take(25) + "..." else cleanText
        }

        return ParsedVoiceExpense(
            amount = detectedAmount,
            merchant = merchantCandidate,
            category = detectedCategory,
            paymentMode = paymentMode,
            originalSpeech = cleanText,
            confidence = if (detectedAmount > 0.0) 0.95f else 0.6f
        )
    }
}
