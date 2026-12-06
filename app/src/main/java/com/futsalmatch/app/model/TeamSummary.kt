package com.futsalmatch.app.model

import com.futsalmatch.app.data.model.Team

/**
 * Model gabungan untuk menampilkan kartu ringkasan tim pada RecyclerView
 * (data tim, rata-rata rating, jumlah review, 5 hasil terakhir, dan label kecocokan level).
 */
data class TeamSummary(
    val team: Team,
    val averageRating: Double,
    val reviewCount: Int,
    val recentForm: List<String>,
    val matchLabel: String? = null
)
