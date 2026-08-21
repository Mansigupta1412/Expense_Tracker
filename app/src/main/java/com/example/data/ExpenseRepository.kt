package com.example.data

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExpenseRepository(private val database: AppDatabase) {

    val allTransactions: Flow<List<TransactionEntity>> = database.transactionDao().getAllTransactions()
    val allBudgets: Flow<List<BudgetEntity>> = database.budgetDao().getAllBudgets()
    val allSubscriptions: Flow<List<SubscriptionEntity>> = database.subscriptionDao().getAllSubscriptions()
    val allSplitBills: Flow<List<SplitBillEntity>> = database.splitBillDao().getAllSplitBills()
    val anomalyTransactions: Flow<List<TransactionEntity>> = database.transactionDao().getAnomalies()

    suspend fun addTransaction(transaction: TransactionEntity): Long {
        val id = database.transactionDao().insertTransaction(transaction)
        try {
            SupabaseSyncWorker.pushTransaction(transaction)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return id
    }

    suspend fun updateTransaction(transaction: TransactionEntity) {
        database.transactionDao().updateTransaction(transaction)
    }

    suspend fun deleteTransaction(id: Long) {
        database.transactionDao().deleteById(id)
    }

    suspend fun saveBudget(budget: BudgetEntity) {
        database.budgetDao().insertOrUpdateBudget(budget)
    }

    suspend fun addSubscription(subscription: SubscriptionEntity) {
        database.subscriptionDao().insertSubscription(subscription)
    }

    suspend fun updateSubscription(subscription: SubscriptionEntity) {
        database.subscriptionDao().updateSubscription(subscription)
    }

    suspend fun deleteSubscription(subscription: SubscriptionEntity) {
        database.subscriptionDao().deleteSubscription(subscription)
    }

    // Split Bills Operations
    suspend fun addSplitBill(splitBill: SplitBillEntity): Long {
        return database.splitBillDao().insertSplitBill(splitBill)
    }

    suspend fun updateSplitBill(splitBill: SplitBillEntity) {
        database.splitBillDao().updateSplitBill(splitBill)
    }

    suspend fun deleteSplitBill(splitBill: SplitBillEntity) {
        database.splitBillDao().deleteSplitBill(splitBill)
    }

    suspend fun toggleMemberSettlement(splitBillId: Long, memberId: String) {
        val all = database.splitBillDao().getAllSplitBills().first()
        val bill = all.find { it.id == splitBillId } ?: return
        val currentMembers = bill.getMembers().toMutableList()
        val idx = currentMembers.indexOfFirst { it.id == memberId }
        if (idx != -1) {
            val m = currentMembers[idx]
            val df = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            val newSettled = !m.isSettled
            currentMembers[idx] = m.copy(
                isSettled = newSettled,
                settledDate = if (newSettled) df.format(Date()) else ""
            )
            val allSettled = currentMembers.all { it.isSettled }
            val updatedBill = bill.copy(
                membersJson = SplitBillEntity.createMembersJson(currentMembers),
                isFullySettled = allSettled
            )
            database.splitBillDao().updateSplitBill(updatedBill)
        }
    }

    suspend fun syncInboxSms(context: Context): Int {
        var addedCount = 0
        try {
            val contentResolver = context.contentResolver
            val uri = android.provider.Telephony.Sms.Inbox.CONTENT_URI
            val projection = arrayOf(
                android.provider.Telephony.Sms.Inbox.BODY,
                android.provider.Telephony.Sms.Inbox.ADDRESS,
                android.provider.Telephony.Sms.Inbox.DATE
            )
            val cursor = contentResolver.query(uri, projection, null, null, "date DESC LIMIT 100")
            cursor?.use {
                val existing = database.transactionDao().getAllTransactions().first()
                val existingSmsSet = existing.mapNotNull { it.rawSms }.toSet()

                val bodyIndex = it.getColumnIndexOrThrow(android.provider.Telephony.Sms.Inbox.BODY)
                val dateIndex = it.getColumnIndexOrThrow(android.provider.Telephony.Sms.Inbox.DATE)

                while (it.moveToNext()) {
                    val body = it.getString(bodyIndex) ?: continue
                    val smsTimestamp = it.getLong(dateIndex)

                    if (existingSmsSet.contains(body)) continue

                    val parsed = com.example.engine.SmsParserEngine.parseSms(body)
                    if (parsed.isValid && parsed.amount > 0) {
                        val entity = TransactionEntity(
                            title = parsed.title,
                            merchant = parsed.merchant,
                            amount = parsed.amount,
                            type = parsed.type,
                            category = parsed.category,
                            date = parsed.date,
                            timestamp = if (smsTimestamp > 0) smsTimestamp else System.currentTimeMillis(),
                            bank = parsed.bank,
                            rawSms = body,
                            isAnomaly = parsed.isAnomaly
                        )
                        database.transactionDao().insertTransaction(entity)
                        addedCount++
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return addedCount
    }

    suspend fun seedInitialDataIfEmpty() {
        val existing = database.transactionDao().getAllTransactions().first()
        if (existing.isEmpty()) {
            val now = System.currentTimeMillis()
            val dayMillis = 86400000L

            val initialTransactions = listOf(
                TransactionEntity(
                    title = "Salary Credited",
                    merchant = "Google Tech India",
                    amount = 145000.0,
                    type = TransactionType.INCOME,
                    category = "Salary",
                    date = "2026-08-01",
                    timestamp = now - (19 * dayMillis),
                    bank = "HDFC Bank",
                    rawSms = "Rs 145,000.00 credited to HDFC Bank A/c XX4821 on 01-Aug-26 by Salary Google Tech. Avl Bal: Rs 192,400.00."
                ),
                TransactionEntity(
                    title = "Amazon Online Shopping",
                    merchant = "Amazon India",
                    amount = 4599.0,
                    type = TransactionType.EXPENSE,
                    category = "Shopping",
                    date = "2026-08-19",
                    timestamp = now - (1 * dayMillis),
                    bank = "SBI Bank",
                    rawSms = "Your SBI A/c XX3910 debited by Rs 4,599.00 on 19Aug26 via UPI/AmazonPay. Ref: 4239810294. Bal: Rs 34,200.00."
                ),
                TransactionEntity(
                    title = "Swiggy Gourmet Dinner",
                    merchant = "Swiggy Bangalore",
                    amount = 840.0,
                    type = TransactionType.EXPENSE,
                    category = "Food",
                    date = "2026-08-18",
                    timestamp = now - (2 * dayMillis),
                    bank = "HDFC Bank",
                    rawSms = "Rs 840.00 paid to Swiggy from HDFC Bank A/c XX4821 on 18-Aug-26 via UPI ref 429183021. Bal: Rs 140,561.00."
                ),
                TransactionEntity(
                    title = "Indian Oil Petrol Pump",
                    merchant = "Indian Oil Indiranagar",
                    amount = 2500.0,
                    type = TransactionType.EXPENSE,
                    category = "Travel",
                    date = "2026-08-17",
                    timestamp = now - (3 * dayMillis),
                    bank = "ICICI Bank",
                    rawSms = "ICICI Bank Acct XX9012 debited for Rs 2,500.00 on 17-Aug-26 at INDIAN OIL FUEL. UPI Ref 41098231."
                ),
                TransactionEntity(
                    title = "Croma Electronics - Noise ANC",
                    merchant = "Croma Store",
                    amount = 14999.0,
                    type = TransactionType.EXPENSE,
                    category = "Shopping",
                    date = "2026-08-15",
                    timestamp = now - (5 * dayMillis),
                    bank = "HDFC Bank",
                    rawSms = "Alert! High-value transaction Rs 14,999.00 debited on HDFC Credit Card XX8819 at CROMA on 15-Aug-26.",
                    isAnomaly = true
                ),
                TransactionEntity(
                    title = "Zomato Cafe Coffee",
                    merchant = "Third Wave Coffee",
                    amount = 420.0,
                    type = TransactionType.EXPENSE,
                    category = "Food",
                    date = "2026-08-14",
                    timestamp = now - (6 * dayMillis),
                    bank = "SBI Bank",
                    rawSms = "Rs 420.00 debited from SBI A/c XX3910 for Zomato order on 14-Aug-26."
                ),
                TransactionEntity(
                    title = "Electricity BESCOM Bill",
                    merchant = "BESCOM Bangalore",
                    amount = 2150.0,
                    type = TransactionType.EXPENSE,
                    category = "Utilities",
                    date = "2026-08-10",
                    timestamp = now - (10 * dayMillis),
                    bank = "HDFC Bank",
                    rawSms = "BESCOM bill payment of Rs 2,150.00 successful from HDFC A/c XX4821 on 10-Aug-26."
                ),
                TransactionEntity(
                    title = "Freelance Consulting",
                    merchant = "FinTech Labs USA",
                    amount = 55000.0,
                    type = TransactionType.INCOME,
                    category = "Investments",
                    date = "2026-08-08",
                    timestamp = now - (12 * dayMillis),
                    bank = "ICICI Bank",
                    rawSms = "Inward Remittance received Rs 55,000.00 from FinTech Labs in ICICI A/c XX9012 on 08-Aug-26."
                )
            )

            val initialBudgets = listOf(
                BudgetEntity("Food", 15000.0, "restaurant"),
                BudgetEntity("Shopping", 20000.0, "shopping_cart"),
                BudgetEntity("Travel", 10000.0, "directions_car"),
                BudgetEntity("Utilities", 8000.0, "bolt"),
                BudgetEntity("Entertainment", 6000.0, "movie"),
                BudgetEntity("Health", 5000.0, "favorite"),
                BudgetEntity("Others", 10000.0, "category")
            )

            val initialSubscriptions = listOf(
                SubscriptionEntity(
                    name = "Netflix Premium 4K",
                    amount = 649.0,
                    billingCycle = "Monthly",
                    category = "Entertainment",
                    nextDueDate = "2026-08-25",
                    isActive = true
                ),
                SubscriptionEntity(
                    name = "Spotify Family Duo",
                    amount = 179.0,
                    billingCycle = "Monthly",
                    category = "Entertainment",
                    nextDueDate = "2026-08-28",
                    isActive = true
                ),
                SubscriptionEntity(
                    name = "Airtel Xstream Fiber 300 Mbps",
                    amount = 1179.0,
                    billingCycle = "Monthly",
                    category = "Utilities",
                    nextDueDate = "2026-08-22",
                    isActive = true
                ),
                SubscriptionEntity(
                    name = "Cult.fit Fitness Pro Gym",
                    amount = 1750.0,
                    billingCycle = "Monthly",
                    category = "Health",
                    nextDueDate = "2026-09-01",
                    isActive = true
                ),
                SubscriptionEntity(
                    name = "AWS Cloud Infrastructure",
                    amount = 3200.0,
                    billingCycle = "Monthly",
                    category = "Utilities",
                    nextDueDate = "2026-09-05",
                    isActive = true
                )
            )

            val initialSplitBills = listOf(
                SplitBillEntity(
                    title = "Goa Trip Villa & Rental Cars",
                    totalAmount = 18000.0,
                    payerName = "You",
                    myUpiId = "8960512890@upi",
                    dueDate = "2026-08-25",
                    category = "Travel",
                    notes = "Split equally among 4 friends. Due before departure.",
                    createdDate = "20 Aug 2026",
                    isFullySettled = false,
                    membersJson = SplitBillEntity.createMembersJson(
                        listOf(
                            SplitMember("m1", "You", "", "", 4500.0, true, "20 Aug 2026"),
                            SplitMember("m2", "Rohit Sharma", "9876543210", "rohit@okaxis", 4500.0, false),
                            SplitMember("m3", "Priya Verma", "9812345678", "priya@okhdfcbank", 4500.0, false),
                            SplitMember("m4", "Amit Patel", "9900112233", "amit@paytm", 4500.0, true, "19 Aug 2026")
                        )
                    )
                ),
                SplitBillEntity(
                    title = "Flat 302 Wifi & Electricity Bill",
                    totalAmount = 3600.0,
                    payerName = "You",
                    myUpiId = "8960512890@upi",
                    dueDate = "2026-08-22",
                    category = "Utilities",
                    notes = "Monthly flat bills split between 3 roommates",
                    createdDate = "18 Aug 2026",
                    isFullySettled = false,
                    membersJson = SplitBillEntity.createMembersJson(
                        listOf(
                            SplitMember("f1", "You", "", "", 1200.0, true, "18 Aug 2026"),
                            SplitMember("f2", "Vikas Dubey", "9871122334", "vikas@upi", 1200.0, false),
                            SplitMember("f3", "Sameer Khan", "9823456789", "sameer@ibl", 1200.0, false)
                        )
                    )
                )
            )

            database.transactionDao().insertAll(initialTransactions)
            database.budgetDao().insertAll(initialBudgets)
            database.subscriptionDao().insertAll(initialSubscriptions)
            database.splitBillDao().insertAll(initialSplitBills)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: ExpenseRepository? = null

        fun getInstance(context: Context): ExpenseRepository {
            return INSTANCE ?: synchronized(this) {
                val db = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "expenses.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                val repo = ExpenseRepository(db)
                INSTANCE = repo
                // Seed asynchronously
                CoroutineScope(Dispatchers.IO).launch {
                    repo.seedInitialDataIfEmpty()
                    try {
                        SupabaseSyncWorker.fetchAllTransactions(db)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                repo
            }
        }
    }
}
