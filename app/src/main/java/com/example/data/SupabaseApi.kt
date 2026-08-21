package com.example.data

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Header

interface SupabaseApi {
    @GET("rest/v1/transactions?select=*&order=created_at.desc")
    suspend fun getTransactions(
        @Header("apikey") apiKey: String,
        @Header("Authorization") auth: String
    ): List<SupabaseTransaction>

    @POST("rest/v1/transactions")
    suspend fun insertTransaction(
        @Header("apikey") apiKey: String,
        @Header("Authorization") auth: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body transaction: SupabaseTransactionInsert
    ): List<SupabaseTransaction>
}
