package com.example.data.remote

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import java.util.concurrent.TimeUnit

class SupabaseClient(
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(baseUrl: String, apiKey: String): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!isValidConfig(baseUrl, apiKey)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid URL or API Key"))
        }

        try {
            val url = "${baseUrl.trimEnd('/')}/rest/v1/rentals?select=id&limit=1"
            val request = Request.Builder()
                .url(url)
                .header("apikey", apiKey)
                .header("Authorization", "Bearer $apiKey")
                .header("Accept", "application/json")
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    val code = response.code
                    val body = response.body?.string() ?: ""
                    Log.w("SupabaseClient", "Connection test failed: $code $body")
                    Result.failure(Exception("Supabase returned HTTP $code: $body"))
                }
            }
        } catch (e: Exception) {
            Log.e("SupabaseClient", "Connection error", e)
            Result.failure(e)
        }
    }

    suspend fun fetchRentals(
        baseUrl: String,
        apiKey: String,
        sinceTimestamp: Long = 0L
    ): Result<List<SupabaseRentalDto>> = withContext(Dispatchers.IO) {
        if (!isValidConfig(baseUrl, apiKey)) {
            return@withContext Result.failure(IllegalStateException("Supabase configuration missing"))
        }

        try {
            val url = if (sinceTimestamp > 0) {
                "${baseUrl.trimEnd('/')}/rest/v1/rentals?select=*&updated_at=gt.$sinceTimestamp&order=updated_at.desc&limit=1000"
            } else {
                "${baseUrl.trimEnd('/')}/rest/v1/rentals?select=*&order=updated_at.desc&limit=1000"
            }

            val request = Request.Builder()
                .url(url)
                .header("apikey", apiKey)
                .header("Authorization", "Bearer $apiKey")
                .header("Accept", "application/json")
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val error = response.body?.string() ?: "HTTP ${response.code}"
                    return@withContext Result.failure(Exception("Failed to fetch rentals: $error"))
                }

                val body = response.body?.string() ?: "[]"
                val jsonArray = JSONArray(body)
                val dtos = SupabaseRentalDto.fromJsonArray(jsonArray)
                Result.success(dtos)
            }
        } catch (e: Exception) {
            Log.e("SupabaseClient", "fetchRentals error", e)
            Result.failure(e)
        }
    }

    suspend fun upsertRentals(
        baseUrl: String,
        apiKey: String,
        rentals: List<SupabaseRentalDto>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (rentals.isEmpty()) return@withContext Result.success(Unit)
        if (!isValidConfig(baseUrl, apiKey)) {
            return@withContext Result.failure(IllegalStateException("Supabase configuration missing"))
        }

        try {
            val url = "${baseUrl.trimEnd('/')}/rest/v1/rentals"
            val jsonArray = JSONArray()
            for (rental in rentals) {
                jsonArray.put(rental.toJsonObject())
            }

            val body = jsonArray.toString().toRequestBody(jsonMediaType)
            val request = Request.Builder()
                .url(url)
                .header("apikey", apiKey)
                .header("Authorization", "Bearer $apiKey")
                .header("Prefer", "resolution=merge-duplicates")
                .header("Content-Type", "application/json")
                .post(body)
                .build()

            val response = okHttpClient.newCall(request).execute()
            response.use {
                if (response.isSuccessful || response.code == 201 || response.code == 204) {
                    Result.success(Unit)
                } else {
                    val error = response.body?.string() ?: "HTTP ${response.code}"
                    Result.failure(Exception("Upsert failed: $error"))
                }
            }
        } catch (e: Exception) {
            Log.e("SupabaseClient", "upsertRentals error", e)
            Result.failure(e)
        }
    }

    suspend fun fetchSnackSales(
        baseUrl: String,
        apiKey: String,
        sinceTimestamp: Long = 0L
    ): Result<List<com.example.model.SnackSale>> = withContext(Dispatchers.IO) {
        if (!isValidConfig(baseUrl, apiKey)) {
            return@withContext Result.failure(IllegalStateException("Supabase configuration missing"))
        }

        try {
            val url = if (sinceTimestamp > 0) {
                "${baseUrl.trimEnd('/')}/rest/v1/snack_sales?select=*&timestamp=gt.$sinceTimestamp&order=timestamp.desc&limit=1000"
            } else {
                "${baseUrl.trimEnd('/')}/rest/v1/snack_sales?select=*&order=timestamp.desc&limit=1000"
            }

            val request = Request.Builder()
                .url(url)
                .header("apikey", apiKey)
                .header("Authorization", "Bearer $apiKey")
                .header("Accept", "application/json")
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val error = response.body?.string() ?: "HTTP ${response.code}"
                    return@withContext Result.failure(Exception("Failed to fetch snack sales: $error"))
                }

                val body = response.body?.string() ?: "[]"
                val jsonArray = JSONArray(body)
                val sales = mutableListOf<com.example.model.SnackSale>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    sales.add(
                        com.example.model.SnackSale(
                            id = obj.optString("id"),
                            timestamp = obj.optLong("timestamp"),
                            itemsSummary = obj.optString("items_summary"),
                            totalBirr = obj.optDouble("total_birr", 0.0),
                            itemsCount = obj.optInt("items_count", 1),
                            syncStatus = "SYNCED"
                        )
                    )
                }
                Result.success(sales)
            }
        } catch (e: Exception) {
            Log.e("SupabaseClient", "fetchSnackSales error", e)
            Result.failure(e)
        }
    }

    suspend fun upsertSnackSales(
        baseUrl: String,
        apiKey: String,
        sales: List<com.example.model.SnackSale>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (sales.isEmpty()) return@withContext Result.success(Unit)
        if (!isValidConfig(baseUrl, apiKey)) {
            return@withContext Result.failure(IllegalStateException("Supabase configuration missing"))
        }

        try {
            val url = "${baseUrl.trimEnd('/')}/rest/v1/snack_sales"
            val jsonArray = JSONArray()
            for (sale in sales) {
                val obj = org.json.JSONObject().apply {
                    put("id", sale.id)
                    put("timestamp", sale.timestamp)
                    put("items_summary", sale.itemsSummary)
                    put("total_birr", sale.totalBirr)
                    put("items_count", sale.itemsCount)
                }
                jsonArray.put(obj)
            }

            val body = jsonArray.toString().toRequestBody(jsonMediaType)
            val request = Request.Builder()
                .url(url)
                .header("apikey", apiKey)
                .header("Authorization", "Bearer $apiKey")
                .header("Prefer", "resolution=merge-duplicates")
                .header("Content-Type", "application/json")
                .post(body)
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful || response.code == 201 || response.code == 204) {
                    Result.success(Unit)
                } else {
                    val error = response.body?.string() ?: "HTTP ${response.code}"
                    Result.failure(Exception("Snack upsert failed: $error"))
                }
            }
        } catch (e: Exception) {
            Log.e("SupabaseClient", "upsertSnackSales error", e)
            Result.failure(e)
        }
    }

    fun isValidConfig(baseUrl: String, apiKey: String): Boolean {
        val cleanUrl = baseUrl.trim()
        val cleanKey = apiKey.trim()
        return (cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) &&
                cleanKey.isNotBlank() &&
                !cleanUrl.contains("your-project") &&
                !cleanKey.contains("your-anon-publishable-key")
    }
}
