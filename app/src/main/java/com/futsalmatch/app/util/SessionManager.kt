package com.futsalmatch.app.util

import android.content.Context

/**
 * Pengelola sesi login lokal berbasis SharedPreferences.
 * Menyimpan status login, userId, teamId, dan username tanpa menyimpan password asli.
 */
object SessionManager {
    private const val PREF_NAME = "futsalmatch_pref"
    private const val KEY_IS_LOGIN = "isLogin"
    private const val KEY_USER_ID = "userId"
    private const val KEY_TEAM_ID = "teamId"
    private const val KEY_USERNAME = "username"

    // Menyimpan sesi setelah login atau pendaftaran tim berhasil
    fun saveSession(context: Context, userId: Int, teamId: Int, username: String) {
        val pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        pref.edit()
            .putBoolean(KEY_IS_LOGIN, true)
            .putInt(KEY_USER_ID, userId)
            .putInt(KEY_TEAM_ID, teamId)
            .putString(KEY_USERNAME, username)
            .apply()
    }

    // Mengecek apakah pengguna sedang masuk sebagai Member (true) atau Guest (false)
    fun isLoggedIn(context: Context): Boolean {
        val pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return pref.getBoolean(KEY_IS_LOGIN, false)
    }

    // Mengambil userId akun kapten yang sedang aktif
    fun getUserId(context: Context): Int {
        val pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return pref.getInt(KEY_USER_ID, -1)
    }

    // Mengambil teamId milik akun yang sedang aktif
    fun getTeamId(context: Context): Int {
        val pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return pref.getInt(KEY_TEAM_ID, -1)
    }

    // Mengambil username kapten untuk ditampilkan di profil
    fun getUsername(context: Context): String {
        val pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return pref.getString(KEY_USERNAME, "") ?: ""
    }

    // Menghapus seluruh sesi saat kapten memilih Keluar (kembali menjadi Guest)
    fun clearSession(context: Context) {
        val pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        pref.edit().clear().apply()
    }
}
