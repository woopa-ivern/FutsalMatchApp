package com.futsalmatch.app.data

/**
 * Enum kategori level skill tim futsal.
 * Nilai rank dipakai untuk mencocokkan lawan selevel atau level berdekatan.
 */
enum class SkillLevel(val label: String, val rank: Int) {
    JAGO("Jago", 3),
    SEDANG("Sedang", 2),
    PEMULA("Pemula", 1);

    // Mengecek apakah level lawan sama atau hanya terpaut 1 tingkat
    fun isSameOrAdjacent(other: SkillLevel): Boolean {
        return kotlin.math.abs(this.rank - other.rank) <= 1
    }

    // Menghasilkan teks informasi filter level berdekatan di halaman Cari Lawan
    fun adjacentDescription(): String {
        return when (this) {
            JAGO -> "Termasuk level berdekatan (Sedang)"
            SEDANG -> "Termasuk level berdekatan (Jago dan Pemula)"
            PEMULA -> "Termasuk level berdekatan (Sedang)"
        }
    }

    companion object {
        // Mengonversi teks dari database Supabase (JAGO/SEDANG/PEMULA) menjadi enum SkillLevel
        fun fromRaw(raw: String?): SkillLevel {
            return entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            } ?: SEDANG
        }
    }
}
