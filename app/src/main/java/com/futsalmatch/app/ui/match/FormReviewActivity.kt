package com.futsalmatch.app.ui.match

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.futsalmatch.app.data.model.Match
import com.futsalmatch.app.data.model.Team
import com.futsalmatch.app.data.supabase.SupabaseRepository
import com.futsalmatch.app.databinding.ActivityFormReviewBinding
import com.futsalmatch.app.util.AvatarHelper
import com.futsalmatch.app.util.FormatUtil
import com.futsalmatch.app.util.SessionManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/**
 * Layar pengisian review untuk tim lawan setelah pertandingan selesai.
 * Menerapkan 4 aturan validasi dan mengunci review permanen di Supabase.
 */
class FormReviewActivity : AppCompatActivity() {
    private lateinit var binding: ActivityFormReviewBinding

    private var matchId: Int = -1
    private var currentMatch: Match? = null
    private var opponentTeam: Team? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFormReviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        matchId = intent.getIntExtra(EXTRA_MATCH_ID, -1)
        binding.toolbar.setNavigationOnClickListener { finish() }

        if (matchId == -1 || !SessionManager.isLoggedIn(this)) {
            finish()
            return
        }

        // Listener RatingBar agar nilai bintang minimal 1 dan label angka (x/5) selalu sinkron
        binding.rbSportivitas.setOnRatingBarChangeListener { _, rating, _ ->
            val value = rating.toInt().coerceAtLeast(1)
            if (rating < 1f) binding.rbSportivitas.rating = 1f
            binding.tvRatingSportivitas.text = "$value/5"
        }
        binding.rbKetepatan.setOnRatingBarChangeListener { _, rating, _ ->
            val value = rating.toInt().coerceAtLeast(1)
            if (rating < 1f) binding.rbKetepatan.rating = 1f
            binding.tvRatingKetepatan.text = "$value/5"
        }
        binding.rbSkill.setOnRatingBarChangeListener { _, rating, _ ->
            val value = rating.toInt().coerceAtLeast(1)
            if (rating < 1f) binding.rbSkill.rating = 1f
            binding.tvRatingSkill.text = "$value/5"
        }

        // Tombol kirim menampilkan dialog konfirmasi kunci permanen terlebih dahulu
        binding.btnKirimReview.setOnClickListener {
            confirmAndSubmit()
        }

        loadContext()
    }

    // Memuat konteks pertandingan dan memverifikasi bahwa match masih terbuka untuk direview
    private fun loadContext() {
        val myTeamId = SessionManager.getTeamId(this)
        lifecycleScope.launch {
            try {
                val match = SupabaseRepository.getMatchById(matchId) ?: run {
                    finish()
                    return@launch
                }
                val homeTeam = SupabaseRepository.getTeamById(match.teamHomeId) ?: return@launch
                val awayTeam = SupabaseRepository.getTeamById(match.teamAwayId) ?: return@launch

                val isParticipant = myTeamId == homeTeam.id || myTeamId == awayTeam.id
                val existingReview = SupabaseRepository.getReviewByMatchId(match.id)
                if (!isParticipant || match.sudahDiReview || existingReview != null) {
                    Toast.makeText(
                        this@FormReviewActivity,
                        "Review tidak tersedia atau sudah terkunci.",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                    return@launch
                }

                currentMatch = match
                val target = if (myTeamId == homeTeam.id) awayTeam else homeTeam
                opponentTeam = target

                AvatarHelper.bindTeamAvatar(
                    this@FormReviewActivity,
                    target.id,
                    target.namaTim,
                    target.fotoPath,
                    binding.ivTargetAvatar,
                    binding.tvTargetInitials
                )
                binding.tvTargetTeamName.text = target.namaTim
                binding.tvTargetMatchInfo.text =
                    "${homeTeam.namaTim} ${match.skorHome} - ${match.skorAway} ${awayTeam.namaTim} · ${FormatUtil.formatDateShort(match.tanggal)}"
            } catch (e: Exception) {
                Toast.makeText(this@FormReviewActivity, "Gagal memuat data match: ${e.message}", Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    // Dialog konfirmasi sebelum mengunci review secara permanen
    private fun confirmAndSubmit() {
        val targetName = opponentTeam?.namaTim ?: "tim lawan"
        val catatan = binding.etCatatanReview.text.toString().trim()
        if (catatan.isEmpty()) {
            binding.tilCatatanReview.error = "Tuliskan catatan singkat tentang pertandingan."
            return
        }
        binding.tilCatatanReview.error = null

        MaterialAlertDialogBuilder(this)
            .setTitle("Kirim review sekarang?")
            .setMessage("Review untuk $targetName tidak bisa diubah setelah dikirim.")
            .setNegativeButton("Periksa lagi", null)
            .setPositiveButton("Kirim") { _, _ ->
                submitReview()
            }
            .show()
    }

    // Menjalankan 4 validasi blueprint lalu menyimpan review terkunci ke Supabase
    private fun submitReview() {
        val match = currentMatch ?: return
        val target = opponentTeam ?: return
        val myTeamId = SessionManager.getTeamId(this)

        // Validasi 1-3: peserta match, bukan mereview tim sendiri, dan skor sudah terisi
        val isParticipant = myTeamId == match.teamHomeId || myTeamId == match.teamAwayId
        val isNotSelfReview = myTeamId != target.id
        val scoreFilled = match.skorHome >= 0 && match.skorAway >= 0

        if (!isParticipant || !isNotSelfReview || !scoreFilled) {
            Toast.makeText(this, "Validasi review gagal.", Toast.LENGTH_SHORT).show()
            return
        }

        val rSport = binding.rbSportivitas.rating.toInt().coerceIn(1, 5)
        val rTime = binding.rbKetepatan.rating.toInt().coerceIn(1, 5)
        val rSkill = binding.rbSkill.rating.toInt().coerceIn(1, 5)
        val catatan = binding.etCatatanReview.text.toString().trim()

        binding.btnKirimReview.isEnabled = false
        lifecycleScope.launch {
            try {
                // Validasi 4: memastikan match belum pernah direview (UNIQUE match_id)
                val existing = SupabaseRepository.getReviewByMatchId(match.id)
                if (existing != null || match.sudahDiReview) {
                    Toast.makeText(this@FormReviewActivity, "Review sudah terkunci sebelumnya.", Toast.LENGTH_SHORT).show()
                    finish()
                    return@launch
                }

                // Menyimpan review terkunci lalu menandai match sudah direview di Supabase
                SupabaseRepository.insertReview(
                    matchId = match.id,
                    reviewerTeamId = myTeamId,
                    ratingSportivitas = rSport,
                    ratingKetepatanWaktu = rTime,
                    ratingSkillMatch = rSkill,
                    catatanTeks = catatan,
                    tanggalSubmit = System.currentTimeMillis()
                )
                SupabaseRepository.markMatchReviewed(match.id)

                Toast.makeText(this@FormReviewActivity, "Review terkirim dan terkunci!", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                binding.btnKirimReview.isEnabled = true
                Toast.makeText(this@FormReviewActivity, "Gagal mengirim review: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object {
        const val EXTRA_MATCH_ID = "extra_match_id"
    }
}
