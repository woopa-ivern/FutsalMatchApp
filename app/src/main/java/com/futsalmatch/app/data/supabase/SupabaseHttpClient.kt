package com.futsalmatch.app.data.supabase

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * HTTP client ringan berbasis OkHttp untuk memanggil REST API (PostgREST) Supabase.
 * Semua operasi jaringan dijalankan di Dispatchers.IO agar UI thread tidak terblokir.
 */
object SupabaseHttpClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    // Inisialisasi instance OkHttpClient tunggal dengan timeout 15 detik
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    // Membuat builder request standar dengan header autentikasi apikey & Bearer token Supabase
    private fun baseRequest(endpointPath: String): Request.Builder {
        if (!SupabaseConfig.isConfigured()) {
            throw IllegalStateException("Konfigurasi SUPABASE_URL dan SUPABASE_ANON_KEY di SupabaseConfig.kt belum diisi.")
        }
        val url = "${SupabaseConfig.restBaseUrl}/$endpointPath"
        return Request.Builder()
            .url(url)
            .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
            .addHeader("Authorization", "Bearer ${SupabaseConfig.SUPABASE_ANON_KEY}")
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
    }

    // Menjalankan HTTP GET untuk membaca data dari tabel Supabase
    suspend fun get(endpointPath: String): String = withContext(Dispatchers.IO) {
        val request = baseRequest(endpointPath).get().build()
        execute(request)
    }

    // Menjalankan HTTP POST untuk menambah baris baru (Prefer: return=representation mengembalikan data hasil insert)
    suspend fun post(endpointPath: String, jsonBody: String): String = withContext(Dispatchers.IO) {
        val body = jsonBody.toRequestBody(jsonMediaType)
        val request = baseRequest(endpointPath)
            .addHeader("Prefer", "return=representation")
            .post(body)
            .build()
        execute(request)
    }

    // Menjalankan HTTP PATCH untuk memperbarui kolom tertentu pada tabel Supabase
    suspend fun patch(endpointPath: String, jsonBody: String): String = withContext(Dispatchers.IO) {
        val body = jsonBody.toRequestBody(jsonMediaType)
        val request = baseRequest(endpointPath)
            .addHeader("Prefer", "return=representation")
            .patch(body)
            .build()
        execute(request)
    }

    // Menjalankan HTTP DELETE untuk menghapus baris sesuai filter query
    suspend fun delete(endpointPath: String): String = withContext(Dispatchers.IO) {
        val request = baseRequest(endpointPath).delete().build()
        execute(request)
    }

    // Eksekusi request OkHttp dan validasi kode status HTTP
    private fun execute(request: Request): String {
        client.newCall(request).execute().use { response ->
            val responseText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Supabase error (${response.code}): $responseText")
            }
            return responseText
        }
    }
}
