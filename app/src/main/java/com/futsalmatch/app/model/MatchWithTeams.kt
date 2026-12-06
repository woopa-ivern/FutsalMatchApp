package com.futsalmatch.app.model

import com.futsalmatch.app.data.model.Match
import com.futsalmatch.app.data.model.Team

/**
 * Model gabungan satu pertandingan lengkap dengan objek tim tuan rumah dan tim tamu.
 */
data class MatchWithTeams(
    val match: Match,
    val homeTeam: Team,
    val awayTeam: Team
)
