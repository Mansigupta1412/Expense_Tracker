package com.example.data

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first

object SupabaseSyncWorker {
    private const val TAG = "SupabaseSync"

    suspend fun pushTransaction(t: TransactionEntity) {
        if (BuildConfig.SUPABASE_URL == "DEFAULT_URL" || BuildConfig.SUPABASE_KEY == "DEFAULT_KEY") {
            Log.w(TAG, "Supabase keys not configured.")
            return
        }
        try {
            withContext(Dispatchers.IO) {
                val supabaseTx = SupabaseTransactionInsert(
                    title = t.title,
                    amount = t.amount,
                    type = t.type.name,
                    category = t.category,
                    date = t.date,
                    bank = t.bank
                )
                SupabaseClient.api.insertTransaction(
                    apiKey = BuildConfig.SUPABASE_KEY,
                    auth = "Bearer ${BuildConfig.SUPABASE_KEY}",
                    transaction = supabaseTx
                )
                Log.d(TAG, "Successfully pushed transaction to Supabase")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to push transaction to Supabase: ${e.message}", e)
        }
    }

    suspend fun fetchAllTransactions(database: AppDatabase) {
        if (BuildConfig.SUPABASE_URL == "DEFAULT_URL" || BuildConfig.SUPABASE_KEY == "DEFAULT_KEY") {
            return
        }
        try {
            withContext(Dispatchers.IO) {
                // To avoid duplicates on every launch, let's only fetch if local is empty
                val currentLocal = database.transactionDao().getAllTransactions().first()
                if (currentLocal.isNotEmpty()) {
                    Log.d(TAG, "Local DB not empty, skipping initial fetch from Supabase to avoid duplicates.")
                    return@withContext
                }

                val records = SupabaseClient.api.getTransactions(
                    apiKey = BuildConfig.SUPABASE_KEY,
                    auth = "Bearer ${BuildConfig.SUPABASE_KEY}"
                )
                
                records.forEach { record ->
                    val type = if (record.type == "INCOME") TransactionType.INCOME else TransactionType.EXPENSE
                    val entity = TransactionEntity(
                        title = record.title,
                        merchant = "",
                        amount = record.amount,
                        type = type,
                        category = record.category,
                        date = record.date,
                        bank = record.bank,
                        timestamp = System.currentTimeMillis()
                    )
                    database.transactionDao().insertTransaction(entity)
                }
                Log.d(TAG, "Successfully fetched ${records.size} transactions from Supabase")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch transactions from Supabase: ${e.message}", e)
        }
    }
}
