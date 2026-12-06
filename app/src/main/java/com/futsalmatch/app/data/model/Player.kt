package com.futsalmatch.app.data.model

import com.google.gson.annotations.SerializedName

/**
 * Model data tabel `players` di Supabase untuk menyimpan anggota tim (minimal 5 pemain).
 */
data class Player(
    @SerializedName("id")
    val id: Int = 0,
    @SerializedName("team_id")
    val teamId: Int = 0,
    @SerializedName("nama_pemain")
    val namaPemain: String = "",
    @SerializedName("posisi")
    val posisi: String? = null
)
