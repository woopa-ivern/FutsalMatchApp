package com.futsalmatch.app.util

import java.security.MessageDigest

/**
 * Utilitas keamanan untuk mengubah password teks biasa menjadi hash SHA-256
 * sebelum disimpan atau dibandingkan dengan tabel `users` di Supabase.
 */
object SecurityUtil {
    fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
