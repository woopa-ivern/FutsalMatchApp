package com.futsalmatch.app.data.model

import com.futsalmatch.app.data.SkillLevel
import com.google.gson.annotations.SerializedName

/**
 * Model data tabel `teams` di Supabase.
 * Anotasi @SerializedName memetakan nama kolom snake_case PostgreSQL ke properti Kotlin.
 */
data class Team(
    @SerializedName("id")
    val id: Int = 0,
    @SerializedName("nama_tim")
    val namaTim: String = "",
    @SerializedName("kota")
    val kota: String = "",
    @SerializedName("skill_level")
    val skillLevelRaw: String = SkillLevel.SEDANG.name,
    @SerializedName("no_whatsapp")
    val noWhatsapp: String = "",
    @SerializedName("deskripsi_singkat")
    val deskripsiSingkat: String = "",
    @SerializedName("foto_path")
    val fotoPath: String? = null
) {
    // Properti bantu untuk membaca level skill dalam bentuk enum SkillLevel
    val skillLevel: SkillLevel
        get() = SkillLevel.fromRaw(skillLevelRaw)
}
