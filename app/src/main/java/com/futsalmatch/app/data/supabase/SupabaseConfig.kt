package com.futsalmatch.app.data.supabase

/**
 * Konfigurasi koneksi ke project Supabase.
 * Ganti SUPABASE_URL dan SUPABASE_ANON_KEY dengan kredensial dari:
 * Supabase Dashboard -> Project Settings -> API.
 */
object SupabaseConfig {
    // Contoh: "https://abcdefghijklmno.supabase.co"
    const val SUPABASE_URL = "https://YOUR_PROJECT_ID.supabase.co"

    // Public anon key dari Supabase Dashboard
    const val SUPABASE_ANON_KEY = "YOUR_SUPABASE_ANON_KEY"

    // Endpoint dasar PostgREST Supabase
    val restBaseUrl: String
        get() = "${SUPABASE_URL.trimEnd('/')}/rest/v1"

    // Mengecek apakah kredensial Supabase sudah diisi oleh developer
    fun isConfigured(): Boolean {
        return !SUPABASE_URL.contains("YOUR_PROJECT_ID") &&
            !SUPABASE_ANON_KEY.contains("YOUR_SUPABASE_ANON_KEY") &&
            SUPABASE_URL.startsWith("https://")
    }
}
