package com.example.data

import com.squareup.moshi.Moshi
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import com.example.BuildConfig

object SupabaseClient {
    private val moshi = Moshi.Builder().build()
    
    private val retrofit = Retrofit.Builder()
        .baseUrl(if (BuildConfig.SUPABASE_URL.endsWith("/")) BuildConfig.SUPABASE_URL else "${BuildConfig.SUPABASE_URL}/")
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val api: SupabaseApi = retrofit.create(SupabaseApi::class.java)
}
