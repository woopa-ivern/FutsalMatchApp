package com.futsalmatch.app.util

import com.futsalmatch.app.data.model.Match
import com.futsalmatch.app.data.model.Review
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Utilitas pemformatan tanggal Indonesia, perhitungan rata-rata rating,
 * status hasil pertandingan (Menang/Seri/Kalah), dan format nomor WhatsApp.
 */
object FormatUtil {
    private val indoLocale = Locale("id", "ID")

    // Format tanggal lengkap (contoh: 8 Okt 2026)
    fun formatDateFull(millis: Long): String {
        return SimpleDateFormat("d MMM yyyy", indoLocale).format(Date(millis))
    }

    // Format tanggal beserta nama hari (contoh: Kamis, 8 Okt 2026)
    fun formatDateWithDay(millis: Long): String {
        return SimpleDateFormat("EEEE, d MMM yyyy", indoLocale).format(Date(millis))
    }

    // Format tanggal singkat untuk daftar 5 match terakhir (contoh: 27 Sep)
    fun formatDateShort(millis: Long): String {
        return SimpleDateFormat("dd MMM", indoLocale).format(Date(millis))
    }

    // Memformat angka rating 1 desimal, atau menampilkan "Baru" jika belum ada review
    fun formatRating(rating: Double): String {
        return if (rating <= 0.0) "Baru" else String.format(Locale.US, "%.1f", rating)
    }

    // Menghitung rata-rata gabungan 3 aspek rating dari daftar review yang diterima tim
    fun computeAverageRating(reviews: List<Review>): Double {
        if (reviews.isEmpty()) return 0.0
        val total = reviews.sumOf {
            (it.ratingSportivitas + it.ratingKetepatanWaktu + it.ratingSkillMatch) / 3.0
        }
        return total / reviews.size
    }

    // Menghitung rata-rata 3 aspek untuk satu buah review
    fun computeSingleReviewAverage(review: Review): Double {
        return (review.ratingSportivitas + review.ratingKetepatanWaktu + review.ratingSkillMatch) / 3.0
    }

    // Menentukan kode hasil pertandingan ("M", "S", atau "K") dari sudut pandang teamId tertentu
    fun getMatchResultForTeam(match: Match, teamId: Int): String {
        val myScore = if (match.teamHomeId == teamId) match.skorHome else match.skorAway
        val oppScore = if (match.teamHomeId == teamId) match.skorAway else match.skorHome
        return when {
            myScore > oppScore -> "M"
            myScore < oppScore -> "K"
            else -> "S"
        }
    }

    // Menentukan kata hasil pertandingan ("Menang", "Seri", atau "Kalah")
    fun getMatchResultWordForTeam(match: Match, teamId: Int): String {
        return when (getMatchResultForTeam(match, teamId)) {
            "M" -> "Menang"
            "K" -> "Kalah"
            else -> "Seri"
        }
    }

    // Mengubah format nomor lokal Indonesia (08xx) menjadi kode negara 628xx untuk tautan wa.me
    fun formatWhatsappNumberForUrl(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.startsWith("0") -> "62" + digits.substring(1)
            digits.startsWith("62") -> digits
            else -> "62$digits"
        }
    }

    // Mengambil maksimal 2 huruf inisial nama tim sebagai avatar placeholder
    fun getInitials(name: String): String {
        val parts = name.trim().split(" ").filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "FM"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0][0]}${parts[1][0]}".uppercase()
        }
    }
}
