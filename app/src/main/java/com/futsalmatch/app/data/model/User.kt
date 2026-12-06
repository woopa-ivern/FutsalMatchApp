package com.futsalmatch.app.data.model

import com.google.gson.annotations.SerializedName

/**
 * Model data tabel `users` di Supabase (1 akun kapten terhubung ke 1 tim).
 */
data class User(
    @SerializedName("id")
    val id: Int = 0,
    @SerializedName("username")
    val username: String = "",
    @SerializedName("password_hash")
    val passwordHash: String = "",
    @SerializedName("team_id")
    val teamId: Int = 0
)
