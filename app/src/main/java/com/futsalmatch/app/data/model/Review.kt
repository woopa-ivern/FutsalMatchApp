package com.futsalmatch.app.data.model

import com.google.gson.annotations.SerializedName

/**
 * Model data tabel `reviews` di Supabase.
 * Setiap match hanya memiliki 1 review terkunci permanen (is_locked = true).
 */
data class Review(
    @SerializedName("id")
    val id: Int = 0,
    @SerializedName("match_id")
    val matchId: Int = 0,
    @SerializedName("reviewer_team_id")
    val reviewerTeamId: Int = 0,
    @SerializedName("rating_sportivitas")
    val ratingSportivitas: Int = 5,
    @SerializedName("rating_ketepatan_waktu")
    val ratingKetepatanWaktu: Int = 5,
    @SerializedName("rating_skill_match")
    val ratingSkillMatch: Int = 5,
    @SerializedName("catatan_teks")
    val catatanTeks: String = "",
    @SerializedName("tanggal_submit")
    val tanggalSubmit: Long = 0L,
    @SerializedName("is_locked")
    val isLocked: Boolean = true
)
