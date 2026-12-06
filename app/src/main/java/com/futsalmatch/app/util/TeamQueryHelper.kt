package com.futsalmatch.app.util

import com.futsalmatch.app.data.model.Team
import com.futsalmatch.app.data.supabase.SupabaseRepository
import com.futsalmatch.app.model.TeamSummary

/**
 * Helper untuk merangkum data tim dari Supabase menjadi objek TeamSummary
 * yang siap ditampilkan di Beranda, Daftar Tim, dan Cari Lawan.
 */
object TeamQueryHelper {
    // Membangun ringkasan satu tim: rata-rata rating, jumlah review, dan 5 hasil pertandingan terakhir
    suspend fun buildTeamSummary(
        team: Team,
        matchLabel: String? = null
    ): TeamSummary {
        val reviews = SupabaseRepository.getReviewsReceivedByTeam(team.id)
        val avgRating = FormatUtil.computeAverageRating(reviews)
        val recentMatches = SupabaseRepository.getRecent5MatchesForTeam(team.id)
        val form = recentMatches.map { FormatUtil.getMatchResultForTeam(it, team.id) }
        return TeamSummary(
            team = team,
            averageRating = avgRating,
            reviewCount = reviews.size,
            recentForm = form,
            matchLabel = matchLabel
        )
    }

    // Mengambil seluruh tim dari Supabase beserta ringkasan rating dan performanya
    suspend fun getAllTeamSummaries(): List<TeamSummary> {
        val teams = SupabaseRepository.getAllTeams()
        return teams.map { buildTeamSummary(it) }
    }
}
