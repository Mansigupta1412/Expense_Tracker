package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.engine.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MetricSummary(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netBalance: Double = 0.0,
    val totalBudgetLimit: Double = 0.0,
    val budgetSpendPercent: Float = 0f,
    val activeSubscriptionsCount: Int = 0,
    val monthlySubscriptionCost: Double = 0.0,
    val anomalyCount: Int = 0,
    val anomalyTotalAmount: Double = 0.0
)

data class CategorySpend(
    val category: String,
    val totalSpent: Double,
    val budgetLimit: Double,
    val percent: Float
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ExpenseRepository.getInstance(application)

    val transactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = repository.allBudgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptions: StateFlow<List<SubscriptionEntity>> = repository.allSubscriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val splitBills: StateFlow<List<SplitBillEntity>> = repository.allSplitBills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search and Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow("All")
    val selectedCategoryFilter: StateFlow<String> = _selectedCategoryFilter.asStateFlow()

    private val _selectedTypeFilter = MutableStateFlow("All") // "All", "EXPENSE", "INCOME"
    val selectedTypeFilter: StateFlow<String> = _selectedTypeFilter.asStateFlow()

    private val _showOnlyAnomalies = MutableStateFlow(false)
    val showOnlyAnomalies: StateFlow<Boolean> = _showOnlyAnomalies.asStateFlow()

    // Filtered Transactions
    val filteredTransactions: StateFlow<List<TransactionEntity>> = combine(
        transactions,
        _searchQuery,
        _selectedCategoryFilter,
        _selectedTypeFilter,
        _showOnlyAnomalies
    ) { txList, query, catFilter, typeFilter, anomalyOnly ->
        txList.filter { tx ->
            val matchesQuery = query.isBlank() ||
                    tx.title.contains(query, ignoreCase = true) ||
                    tx.merchant.contains(query, ignoreCase = true) ||
                    tx.category.contains(query, ignoreCase = true) ||
                    tx.bank.contains(query, ignoreCase = true)

            val matchesCat = catFilter == "All" || tx.category.equals(catFilter, ignoreCase = true)
            val matchesType = typeFilter == "All" || tx.type.name.equals(typeFilter, ignoreCase = true)
            val matchesAnomaly = !anomalyOnly || tx.isAnomaly

            matchesQuery && matchesCat && matchesType && matchesAnomaly
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Computed Dashboard Metrics
    val dashboardMetrics: StateFlow<MetricSummary> = combine(
        transactions,
        budgets,
        subscriptions
    ) { txList, budgetList, subList ->
        var income = 0.0
        var expense = 0.0
        var anomalyCount = 0
        var anomalyTotal = 0.0

        for (tx in txList) {
            if (tx.type == TransactionType.INCOME) {
                income += tx.amount
            } else {
                expense += tx.amount
            }
            if (tx.isAnomaly) {
                anomalyCount++
                anomalyTotal += tx.amount
            }
        }

        val totalBudget = budgetList.sumOf { it.monthlyLimit }
        val spendPercent = if (totalBudget > 0) (expense / totalBudget).toFloat().coerceIn(0f, 1.5f) else 0f

        val activeSubs = subList.filter { it.isActive }
        val monthlySubCost = activeSubs.sumOf { sub ->
            if (sub.billingCycle.equals("Yearly", ignoreCase = true)) sub.amount / 12.0 else sub.amount
        }

        MetricSummary(
            totalIncome = income,
            totalExpense = expense,
            netBalance = income - expense,
            totalBudgetLimit = totalBudget,
            budgetSpendPercent = spendPercent,
            activeSubscriptionsCount = activeSubs.size,
            monthlySubscriptionCost = monthlySubCost,
            anomalyCount = anomalyCount,
            anomalyTotalAmount = anomalyTotal
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MetricSummary())

    // Category Spend Breakdown
    val categorySpendList: StateFlow<List<CategorySpend>> = combine(
        transactions,
        budgets
    ) { txList, budgetList ->
        val expenseTx = txList.filter { it.type == TransactionType.EXPENSE }
        val spendMap = expenseTx.groupBy { it.category }.mapValues { entry -> entry.value.sumOf { it.amount } }

        val categories = listOf("Food", "Shopping", "Travel", "Utilities", "Subscriptions", "Health", "Entertainment", "Others")
        categories.map { cat ->
            val spent = spendMap[cat] ?: 0.0
            val budget = budgetList.find { it.category.equals(cat, ignoreCase = true) }?.monthlyLimit ?: 10000.0
            val percent = if (budget > 0) (spent / budget).toFloat() else 0f
            CategorySpend(category = cat, totalSpent = spent, budgetLimit = budget, percent = percent)
        }.filter { it.totalSpent > 0 || budgetList.any { b -> b.category == it.category } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Actions
    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun setCategoryFilter(c: String) { _selectedCategoryFilter.value = c }
    fun setTypeFilter(t: String) { _selectedTypeFilter.value = t }
    fun toggleAnomalyOnly() { _showOnlyAnomalies.value = !_showOnlyAnomalies.value }

    fun addManualTransaction(
        title: String,
        merchant: String,
        amount: Double,
        type: TransactionType,
        category: String,
        date: String = "",
        bank: String = "Manual Entry",
        notes: String = ""
    ) {
        viewModelScope.launch {
            val df = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            val finalDate = if (date.isBlank()) df.format(Date()) else date
            val isAnomaly = amount >= 10000.0 && type == TransactionType.EXPENSE
            val tx = TransactionEntity(
                title = title.ifBlank { if (type == TransactionType.INCOME) "Income" else "Expense" },
                merchant = merchant.ifBlank { "Direct" },
                amount = amount,
                type = type,
                category = category.ifBlank { "Others" },
                date = finalDate,
                bank = bank,
                isAnomaly = isAnomaly,
                notes = notes
            )
            repository.addTransaction(tx)
        }
    }

    fun addParsedSmsTransaction(result: ParsedSmsResult, rawSms: String) {
        viewModelScope.launch {
            val tx = TransactionEntity(
                title = result.title,
                merchant = result.merchant,
                amount = result.amount,
                type = result.type,
                category = result.category,
                date = result.date,
                bank = result.bank,
                rawSms = rawSms,
                isAnomaly = result.isAnomaly
            )
            repository.addTransaction(tx)
        }
    }

    fun addReceiptTransaction(result: ReceiptScanResult, customTitle: String? = null) {
        viewModelScope.launch {
            val txType = if (result.isExpense) TransactionType.EXPENSE else TransactionType.INCOME
            val tx = TransactionEntity(
                title = customTitle ?: "${if (result.isExpense) "Kharcha" else "Aamdani"}: ${result.merchantName}",
                merchant = result.merchantName,
                amount = result.convertedAmountInr,
                type = txType,
                category = result.category,
                date = result.date,
                bank = result.paymentSource.ifBlank { "OCR Scan" },
                rawSms = result.rawOcrText,
                isAnomaly = result.convertedAmountInr >= 10000.0 && txType == TransactionType.EXPENSE,
                originalCurrency = result.originalCurrency,
                originalAmount = result.totalAmount
            )
            repository.addTransaction(tx)
        }
    }

    fun addVoiceTransaction(
        merchant: String,
        amount: Double,
        category: String,
        paymentMode: String,
        spokenText: String
    ) {
        viewModelScope.launch {
            val df = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            val date = df.format(Date())
            val tx = TransactionEntity(
                title = "Voice: $merchant",
                merchant = merchant.ifBlank { "Voice Entry" },
                amount = amount,
                type = TransactionType.EXPENSE,
                category = category.ifBlank { "General" },
                date = date,
                bank = "Voice ($paymentMode)",
                rawSms = "Spoken: $spokenText",
                isAnomaly = amount >= 10000.0
            )
            repository.addTransaction(tx)
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    fun saveBudget(category: String, limit: Double) {
        viewModelScope.launch {
            repository.saveBudget(BudgetEntity(category = category, monthlyLimit = limit))
        }
    }

    fun addSubscription(name: String, amount: Double, cycle: String, category: String, dueDate: String) {
        viewModelScope.launch {
            repository.addSubscription(
                SubscriptionEntity(
                    name = name,
                    amount = amount,
                    billingCycle = cycle,
                    category = category,
                    nextDueDate = dueDate,
                    isActive = true
                )
            )
        }
    }

    fun toggleSubscriptionActive(sub: SubscriptionEntity) {
        viewModelScope.launch {
            repository.updateSubscription(sub.copy(isActive = !sub.isActive))
        }
    }

    fun deleteSubscription(sub: SubscriptionEntity) {
        viewModelScope.launch {
            repository.deleteSubscription(sub)
        }
    }

    fun syncInboxSms(context: Context, onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val count = repository.syncInboxSms(context)
            onComplete(count)
        }
    }

    fun recordSentMoney(
        recipientName: String,
        amount: Double,
        paymentApp: String = "PhonePe",
        category: String = "Transfer",
        note: String = ""
    ) {
        recordQuickTransaction(
            type = TransactionType.EXPENSE,
            partyName = recipientName,
            amount = amount,
            paymentApp = paymentApp,
            category = category.ifBlank { "Transfer" },
            note = note
        )
    }

    fun recordReceivedMoney(
        senderName: String,
        amount: Double,
        paymentApp: String = "PhonePe",
        category: String = "Income",
        note: String = ""
    ) {
        recordQuickTransaction(
            type = TransactionType.INCOME,
            partyName = senderName,
            amount = amount,
            paymentApp = paymentApp,
            category = category.ifBlank { "Income" },
            note = note
        )
    }

    fun recordQuickTransaction(
        type: TransactionType,
        partyName: String,
        amount: Double,
        paymentApp: String = "PhonePe",
        category: String = "Transfer",
        note: String = ""
    ) {
        viewModelScope.launch {
            val df = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            val date = df.format(Date())
            val title = if (type == TransactionType.INCOME) {
                "Received via $paymentApp from ${partyName.ifBlank { "Sender" }}"
            } else {
                "Sent via $paymentApp to ${partyName.ifBlank { "Recipient" }}"
            }
            val rawLog = if (type == TransactionType.INCOME) {
                "Received Rs. $amount from $partyName via $paymentApp on $date. $note".trim()
            } else {
                "Paid Rs. $amount to $partyName via $paymentApp on $date. $note".trim()
            }
            val tx = TransactionEntity(
                title = title,
                merchant = partyName.ifBlank { if (type == TransactionType.INCOME) "UPI Sender" else "UPI Recipient" },
                amount = amount,
                type = type,
                category = category.ifBlank { if (type == TransactionType.INCOME) "Income" else "Transfer" },
                date = date,
                bank = "$paymentApp UPI",
                rawSms = rawLog,
                isAnomaly = amount >= 10000.0,
                notes = note
            )
            repository.addTransaction(tx)
        }
    }

    fun generateCsvReport(): String {
        val currentTx = transactions.value
        val sb = StringBuilder()
        sb.append("ID,Date,Title,Merchant,Category,Type,Amount (INR),Bank,Anomaly,Original Currency,Original Amount\n")
        currentTx.forEach { tx ->
            sb.append("${tx.id},\"${tx.date}\",\"${tx.title}\",\"${tx.merchant}\",\"${tx.category}\",${tx.type.name},${tx.amount},\"${tx.bank}\",${tx.isAnomaly},\"${tx.originalCurrency}\",${tx.originalAmount}\n")
        }
        return sb.toString()
    }

    fun generateTextStatement(): String {
        val metrics = dashboardMetrics.value
        val currentTx = transactions.value
        val sb = StringBuilder()
        sb.append("========================================\n")
        sb.append(" SMART AI EXPENSE TRACKER - MONTHLY REPORT \n")
        sb.append(" Generated: ${SimpleDateFormat("dd MMM yyyy HH:mm", Locale.ENGLISH).format(Date())}\n")
        sb.append("========================================\n\n")
        sb.append("FINANCIAL OVERVIEW:\n")
        sb.append("• Total Income:   ₹${String.format(Locale.ENGLISH, "%,.2f", metrics.totalIncome)}\n")
        sb.append("• Total Expenses: ₹${String.format(Locale.ENGLISH, "%,.2f", metrics.totalExpense)}\n")
        sb.append("• Net Balance:    ₹${String.format(Locale.ENGLISH, "%,.2f", metrics.netBalance)}\n")
        sb.append("• Budget Spend:   ${(metrics.budgetSpendPercent * 100).toInt()}% of ₹${String.format(Locale.ENGLISH, "%,.2f", metrics.totalBudgetLimit)}\n")
        sb.append("• Active Subs:    ${metrics.activeSubscriptionsCount} (Monthly ₹${String.format(Locale.ENGLISH, "%,.2f", metrics.monthlySubscriptionCost)})\n")
        sb.append("• Anomalies:      ${metrics.anomalyCount} High-Value Txns (Total ₹${String.format(Locale.ENGLISH, "%,.2f", metrics.anomalyTotalAmount)})\n\n")
        sb.append("RECENT TRANSACTIONS (${currentTx.size}):\n")
        sb.append("----------------------------------------\n")
        currentTx.take(20).forEach { tx ->
            val sign = if (tx.type == TransactionType.INCOME) "+" else "-"
            val flag = if (tx.isAnomaly) " [⚠️ HIGH VALUE]" else ""
            sb.append("${tx.date} | ${tx.title} | ${tx.category} | $sign₹${String.format(Locale.ENGLISH, "%,.2f", tx.amount)}$flag\n")
        }
        sb.append("========================================\n")
        return sb.toString()
    }

    fun addSplitBill(
        title: String,
        totalAmount: Double,
        dueDate: String,
        members: List<SplitMember>,
        myUpiId: String = "8960512890@upi",
        category: String = "Dining / Friends",
        notes: String = ""
    ) {
        viewModelScope.launch {
            val df = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            val split = SplitBillEntity(
                title = title,
                totalAmount = totalAmount,
                payerName = "You",
                myUpiId = myUpiId.ifBlank { "8960512890@upi" },
                dueDate = dueDate,
                membersJson = SplitBillEntity.createMembersJson(members),
                category = category,
                notes = notes,
                createdDate = df.format(Date()),
                isFullySettled = members.all { it.isSettled }
            )
            repository.addSplitBill(split)
        }
    }

    fun updateSplitBill(splitBill: SplitBillEntity) {
        viewModelScope.launch {
            repository.updateSplitBill(splitBill)
        }
    }

    fun deleteSplitBill(splitBill: SplitBillEntity) {
        viewModelScope.launch {
            repository.deleteSplitBill(splitBill)
        }
    }



    fun toggleMemberSettlement(billId: Long, memberId: String) {
        viewModelScope.launch {
            val bill = repository.allSplitBills.first().find { it.id == billId } ?: return@launch
            val members = bill.getMembers().map {
                if (it.id == memberId) {
                    it.copy(
                        isSettled = !it.isSettled,
                        settledDate = if (!it.isSettled) SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()) else ""
                    )
                } else it
            }
            val updatedBill = bill.copy(
                membersJson = SplitBillEntity.createMembersJson(members),
                isFullySettled = members.all { m -> m.isSettled }
            )
            repository.updateSplitBill(updatedBill)
        }
    }

}
