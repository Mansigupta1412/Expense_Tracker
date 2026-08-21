package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

enum class TransactionType {
    EXPENSE,
    INCOME
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val merchant: String,
    val amount: Double, // in INR
    val type: TransactionType,
    val category: String,
    val date: String, // e.g. "2026-08-20" or "20 Aug 2026"
    val timestamp: Long = System.currentTimeMillis(),
    val bank: String = "Bank",
    val rawSms: String = "",
    val isAnomaly: Boolean = false,
    val originalCurrency: String = "INR",
    val originalAmount: Double = 0.0,
    val notes: String = ""
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey
    val category: String,
    val monthlyLimit: Double,
    val iconName: String = "category"
)

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val amount: Double,
    val billingCycle: String = "Monthly", // "Monthly" or "Yearly"
    val category: String,
    val nextDueDate: String, // e.g. "2026-08-28"
    val isActive: Boolean = true,
    val serviceUrl: String = ""
)

data class SplitMember(
    val id: String,
    val name: String,
    val phone: String = "",
    val upiId: String = "",
    val shareAmount: Double,
    val isSettled: Boolean = false,
    val settledDate: String = ""
)

@Entity(tableName = "split_bills")
data class SplitBillEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val totalAmount: Double,
    val payerName: String = "You",
    val myUpiId: String = "8960512890@upi",
    val dueDate: String, // e.g. "2026-08-25" or "25 Aug 2026"
    val membersJson: String = "[]",
    val category: String = "Dining / Friends",
    val notes: String = "",
    val createdDate: String = "",
    val isFullySettled: Boolean = false
) {
    fun getMembers(): List<SplitMember> {
        val result = mutableListOf<SplitMember>()
        try {
            val array = JSONArray(membersJson)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                result.add(
                    SplitMember(
                        id = obj.optString("id", i.toString()),
                        name = obj.optString("name", "Member"),
                        phone = obj.optString("phone", ""),
                        upiId = obj.optString("upiId", ""),
                        shareAmount = obj.optDouble("shareAmount", 0.0),
                        isSettled = obj.optBoolean("isSettled", false),
                        settledDate = obj.optString("settledDate", "")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return result
    }

    companion object {
        fun createMembersJson(members: List<SplitMember>): String {
            return try {
                val array = JSONArray()
                for (m in members) {
                    val obj = JSONObject()
                    obj.put("id", m.id)
                    obj.put("name", m.name)
                    obj.put("phone", m.phone)
                    obj.put("upiId", m.upiId)
                    obj.put("shareAmount", m.shareAmount)
                    obj.put("isSettled", m.isSettled)
                    obj.put("settledDate", m.settledDate)
                    array.put(obj)
                }
                array.toString()
            } catch (e: Exception) {
                "[]"
            }
        }
    }
}
