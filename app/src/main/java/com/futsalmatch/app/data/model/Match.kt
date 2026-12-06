package com.futsalmatch.app.data.model

import com.google.gson.annotations.SerializedName

/**
 * Model data tabel `matches` di Supabase untuk riwayat skor pertandingan.
 */
data class Match(
    @SerializedName("id")
    val id: Int = 0,
    @SerializedName("team_home_id")
    val teamHomeId: Int = 0,
    @SerializedName("team_away_id")
    val teamAwayId: Int = 0,
    @SerializedName("skor_home")
    val skorHome: Int = 0,
    @SerializedName("skor_away")
    val skorAway: Int = 0,
    @SerializedName("tanggal")
    val tanggal: Long = 0L,
    @SerializedName("lokasi")
    val lokasi: String = "",
    @SerializedName("sudah_di_review")
    val sudahDiReview: Boolean = false
)
