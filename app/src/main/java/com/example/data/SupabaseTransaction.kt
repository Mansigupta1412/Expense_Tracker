package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SupabaseTransaction(
    val id: Long? = null,
    val title: String,
    val amount: Double,
    val type: String,
    val category: String,
    val date: String,
    val bank: String
)
