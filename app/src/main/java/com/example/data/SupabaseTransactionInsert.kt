package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SupabaseTransactionInsert(
    val title: String,
    val amount: Double,
    val type: String,
    val category: String,
    val date: String,
    val bank: String
)
