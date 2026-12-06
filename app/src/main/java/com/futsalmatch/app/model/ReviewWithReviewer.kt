package com.futsalmatch.app.model

import com.futsalmatch.app.data.model.Review

/**
 * Model gabungan untuk menampilkan daftar komentar review beserta nama tim penilai
 * pada halaman DetailTimActivity.
 */
data class ReviewWithReviewer(
    val review: Review,
    val reviewerTeamName: String
)
