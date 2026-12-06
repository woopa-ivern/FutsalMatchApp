package com.futsalmatch.app.data.supabase

import com.futsalmatch.app.data.SkillLevel
import com.futsalmatch.app.data.model.Match
import com.futsalmatch.app.data.model.Player
import com.futsalmatch.app.data.model.Review
import com.futsalmatch.app.data.model.Team
import com.futsalmatch.app.data.model.User
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.net.URLEncoder

/**
 * Repository tunggal (Singleton) pengganti Room DAO untuk seluruh operasi CRUD ke Supabase.
 * Setiap fungsi bersifat suspend agar dipanggil aman melalui lifecycleScope.launch.
 */
object SupabaseRepository {
    private val gson = Gson()

    // Fungsi bantu encoding parameter query URL agar aman dari spasi/karakter khusus
    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    // =========================================================================
    // OPERASI TABEL TEAMS
    // =========================================================================

    // Mengambil seluruh daftar tim yang tersimpan di Supabase
    suspend fun getAllTeams(): List<Team> {
        val json = SupabaseHttpClient.get("teams?select=*&order=id.asc")
        val type = object : TypeToken<List<Team>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    // Mengambil satu tim berdasarkan ID
    suspend fun getTeamById(teamId: Int): Team? {
        val json = SupabaseHttpClient.get("teams?select=*&id=eq.$teamId&limit=1")
        val type = object : TypeToken<List<Team>>() {}.type
        val list: List<Team> = gson.fromJson(json, type) ?: emptyList()
        return list.firstOrNull()
    }

    // Mencari tim berdasarkan nama (case-insensitive) untuk validasi nama tim unik secara real-time
    suspend fun findTeamByNama(namaTim: String): Team? {
        val encodedName = encode(namaTim.trim())
        val json = SupabaseHttpClient.get("teams?select=*&nama_tim=ilike.$encodedName&limit=1")
        val type = object : TypeToken<List<Team>>() {}.type
        val list: List<Team> = gson.fromJson(json, type) ?: emptyList()
        return list.firstOrNull()
    }

    // Menambahkan tim baru ke tabel teams dan mengembalikan objek Team beserta ID hasil generate
    suspend fun insertTeam(
        namaTim: String,
        kota: String,
        skillLevel: SkillLevel,
        noWhatsapp: String,
        deskripsiSingkat: String,
        fotoPath: String?
    ): Team {
        val payload = mapOf(
            "nama_tim" to namaTim,
            "kota" to kota,
            "skill_level" to skillLevel.name,
            "no_whatsapp" to noWhatsapp,
            "deskripsi_singkat" to deskripsiSingkat,
            "foto_path" to fotoPath
        )
        val json = SupabaseHttpClient.post("teams", gson.toJson(payload))
        val type = object : TypeToken<List<Team>>() {}.type
        val list: List<Team> = gson.fromJson(json, type) ?: emptyList()
        return list.first()
    }

    // Memperbarui data profil tim yang sudah ada berdasarkan ID
    suspend fun updateTeam(team: Team) {
        val payload = mapOf(
            "nama_tim" to team.namaTim,
            "kota" to team.kota,
            "skill_level" to team.skillLevel.name,
            "no_whatsapp" to team.noWhatsapp,
            "deskripsi_singkat" to team.deskripsiSingkat,
            "foto_path" to team.fotoPath
        )
        SupabaseHttpClient.patch("teams?id=eq.${team.id}", gson.toJson(payload))
    }

    // =========================================================================
    // OPERASI TABEL USERS
    // =========================================================================

    // Mencari akun kapten berdasarkan username (case-insensitive)
    suspend fun findUserByUsername(username: String): User? {
        val encodedUser = encode(username.trim())
        val json = SupabaseHttpClient.get("users?select=*&username=ilike.$encodedUser&limit=1")
        val type = object : TypeToken<List<User>>() {}.type
        val list: List<User> = gson.fromJson(json, type) ?: emptyList()
        return list.firstOrNull()
    }

    // Mendaftarkan akun kapten baru yang terhubung ke 1 team_id
    suspend fun insertUser(username: String, passwordHash: String, teamId: Int): User {
        val payload = mapOf(
            "username" to username,
            "password_hash" to passwordHash,
            "team_id" to teamId
        )
        val json = SupabaseHttpClient.post("users", gson.toJson(payload))
        val type = object : TypeToken<List<User>>() {}.type
        val list: List<User> = gson.fromJson(json, type) ?: emptyList()
        return list.first()
    }

    // =========================================================================
    // OPERASI TABEL PLAYERS
    // =========================================================================

    // Mengambil daftar pemain milik suatu tim berdasarkan team_id
    suspend fun getPlayersByTeamId(teamId: Int): List<Player> {
        val json = SupabaseHttpClient.get("players?select=*&team_id=eq.$teamId&order=id.asc")
        val type = object : TypeToken<List<Player>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    // Menyimpan banyak pemain sekaligus ke tabel players
    suspend fun insertPlayers(teamId: Int, players: List<Pair<String, String?>>) {
        val payloadList = players.map { (name, pos) ->
            mapOf(
                "team_id" to teamId,
                "nama_pemain" to name,
                "posisi" to pos
            )
        }
        SupabaseHttpClient.post("players", gson.toJson(payloadList))
    }

    // Mengganti seluruh daftar pemain tim (hapus daftar lama lalu simpan daftar baru)
    suspend fun replacePlayers(teamId: Int, players: List<Pair<String, String?>>) {
        SupabaseHttpClient.delete("players?team_id=eq.$teamId")
        if (players.isNotEmpty()) {
            insertPlayers(teamId, players)
        }
    }

    // =========================================================================
    // OPERASI TABEL MATCHES
    // =========================================================================

    // Mengambil seluruh riwayat match yang melibatkan tim (sebagai home atau away)
    suspend fun getMatchesForTeam(teamId: Int): List<Match> {
        val filter = "or=(team_home_id.eq.$teamId,team_away_id.eq.$teamId)"
        val json = SupabaseHttpClient.get("matches?select=*&$filter&order=tanggal.desc,id.desc")
        val type = object : TypeToken<List<Match>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    // Mengambil 5 riwayat match terakhir milik suatu tim
    suspend fun getRecent5MatchesForTeam(teamId: Int): List<Match> {
        val filter = "or=(team_home_id.eq.$teamId,team_away_id.eq.$teamId)"
        val json = SupabaseHttpClient.get("matches?select=*&$filter&order=tanggal.desc,id.desc&limit=5")
        val type = object : TypeToken<List<Match>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    // Mengambil detail satu pertandingan berdasarkan matchId
    suspend fun getMatchById(matchId: Int): Match? {
        val json = SupabaseHttpClient.get("matches?select=*&id=eq.$matchId&limit=1")
        val type = object : TypeToken<List<Match>>() {}.type
        val list: List<Match> = gson.fromJson(json, type) ?: emptyList()
        return list.firstOrNull()
    }

    // Mencatat hasil pertandingan baru ke tabel matches
    suspend fun insertMatch(
        teamHomeId: Int,
        teamAwayId: Int,
        skorHome: Int,
        skorAway: Int,
        tanggal: Long,
        lokasi: String
    ): Match {
        val payload = mapOf(
            "team_home_id" to teamHomeId,
            "team_away_id" to teamAwayId,
            "skor_home" to skorHome,
            "skor_away" to skorAway,
            "tanggal" to tanggal,
            "lokasi" to lokasi,
            "sudah_di_review" to false
        )
        val json = SupabaseHttpClient.post("matches", gson.toJson(payload))
        val type = object : TypeToken<List<Match>>() {}.type
        val list: List<Match> = gson.fromJson(json, type) ?: emptyList()
        return list.first()
    }

    // Menandai pertandingan sudah direview agar tidak bisa direview ulang
    suspend fun markMatchReviewed(matchId: Int) {
        val payload = mapOf("sudah_di_review" to true)
        SupabaseHttpClient.patch("matches?id=eq.$matchId", gson.toJson(payload))
    }

    // =========================================================================
    // OPERASI TABEL REVIEWS
    // =========================================================================

    // Mengambil review berdasarkan match_id (untuk cek apakah match sudah direview)
    suspend fun getReviewByMatchId(matchId: Int): Review? {
        val json = SupabaseHttpClient.get("reviews?select=*&match_id=eq.$matchId&limit=1")
        val type = object : TypeToken<List<Review>>() {}.type
        val list: List<Review> = gson.fromJson(json, type) ?: emptyList()
        return list.firstOrNull()
    }

    // Mengambil seluruh review yang diterima oleh suatu tim (dikirim oleh tim lawan)
    suspend fun getReviewsReceivedByTeam(teamId: Int): List<Review> {
        val matches = getMatchesForTeam(teamId)
        if (matches.isEmpty()) return emptyList()
        val matchIds = matches.joinToString(",") { it.id.toString() }
        val json = SupabaseHttpClient.get(
            "reviews?select=*&match_id=in.($matchIds)&reviewer_team_id=neq.$teamId&order=tanggal_submit.desc"
        )
        val type = object : TypeToken<List<Review>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    // Menyimpan review baru yang langsung terkunci permanen (is_locked = true)
    suspend fun insertReview(
        matchId: Int,
        reviewerTeamId: Int,
        ratingSportivitas: Int,
        ratingKetepatanWaktu: Int,
        ratingSkillMatch: Int,
        catatanTeks: String,
        tanggalSubmit: Long
    ): Review {
        val payload = mapOf(
            "match_id" to matchId,
            "reviewer_team_id" to reviewerTeamId,
            "rating_sportivitas" to ratingSportivitas,
            "rating_ketepatan_waktu" to ratingKetepatanWaktu,
            "rating_skill_match" to ratingSkillMatch,
            "catatan_teks" to catatanTeks,
            "tanggal_submit" to tanggalSubmit,
            "is_locked" to true
        )
        val json = SupabaseHttpClient.post("reviews", gson.toJson(payload))
        val type = object : TypeToken<List<Review>>() {}.type
        val list: List<Review> = gson.fromJson(json, type) ?: emptyList()
        return list.first()
    }
}
