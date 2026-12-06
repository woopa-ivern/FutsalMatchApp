package com.futsalmatch.app.ui.match

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.futsalmatch.app.data.model.Team
import com.futsalmatch.app.data.supabase.SupabaseRepository
import com.futsalmatch.app.databinding.ActivityTambahMatchBinding
import com.futsalmatch.app.util.FormatUtil
import com.futsalmatch.app.util.SessionManager
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Layar form pencatatan hasil pertandingan baru ke tabel `matches` di Supabase.
 */
class TambahMatchActivity : AppCompatActivity() {
    private lateinit var binding: ActivityTambahMatchBinding

    private var myTeam: Team? = null
    private var opponents: List<Team> = emptyList()
    private var selectedOpponent: Team? = null
    private var selectedDateMillis: Long = System.currentTimeMillis()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTambahMatchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup tombol kembali, tanggal default hari ini, dan listener tombol simpan
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.tvTanggalTerpilih.text = FormatUtil.formatDateFull(selectedDateMillis)
        binding.btnPilihTanggal.setOnClickListener { showDatePicker() }
        binding.btnSimpanMatch.setOnClickListener { saveMatch() }

        loadTeams()
    }

    // Memuat data tim sendiri dan daftar calon lawan untuk Spinner dari Supabase
    private fun loadTeams() {
        val myTeamId = SessionManager.getTeamId(this)
        lifecycleScope.launch {
            try {
                myTeam = SupabaseRepository.getTeamById(myTeamId)
                val allTeams = SupabaseRepository.getAllTeams()
                opponents = allTeams.filter { it.id != myTeamId }

                binding.tvSkorHomeLabel.text = myTeam?.namaTim ?: "Tim Saya"

                val names = opponents.map { "${it.namaTim} (${it.kota} · ${it.skillLevel.label})" }
                val adapter = ArrayAdapter(
                    this@TambahMatchActivity,
                    android.R.layout.simple_spinner_item,
                    names
                ).apply {
                    setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                }
                binding.spinnerTimLawan.adapter = adapter
                binding.spinnerTimLawan.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                        if (position in opponents.indices) {
                            selectedOpponent = opponents[position]
                            binding.tvSkorAwayLabel.text = selectedOpponent?.namaTim ?: "Tim Lawan"
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>?) {}
                }
            } catch (e: Exception) {
                Toast.makeText(this@TambahMatchActivity, "Gagal memuat daftar tim: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Menampilkan dialog pemilih tanggal pertandingan
    private fun showDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val picked = Calendar.getInstance()
                picked.set(year, month, dayOfMonth, 19, 0, 0)
                selectedDateMillis = picked.timeInMillis
                binding.tvTanggalTerpilih.text = FormatUtil.formatDateFull(selectedDateMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // Validasi skor & lokasi lalu menyimpan record match baru ke Supabase
    private fun saveMatch() {
        val home = myTeam
        val away = selectedOpponent
        if (home == null || away == null) {
            Toast.makeText(this, "Pilih tim lawan terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }

        val skorHome = binding.etSkorHome.text.toString().trim().toIntOrNull()
        val skorAway = binding.etSkorAway.text.toString().trim().toIntOrNull()
        val lokasi = binding.etLokasiMatch.text.toString().trim()

        binding.tilLokasiMatch.error = null

        if (skorHome == null || skorAway == null) {
            Toast.makeText(this, "Isi skor kedua tim terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }
        if (lokasi.isEmpty()) {
            binding.tilLokasiMatch.error = "Lokasi lapangan wajib diisi."
            return
        }

        binding.btnSimpanMatch.isEnabled = false
        lifecycleScope.launch {
            try {
                SupabaseRepository.insertMatch(
                    teamHomeId = home.id,
                    teamAwayId = away.id,
                    skorHome = skorHome,
                    skorAway = skorAway,
                    tanggal = selectedDateMillis,
                    lokasi = lokasi
                )
                Toast.makeText(this@TambahMatchActivity, "Match berhasil dicatat!", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                binding.btnSimpanMatch.isEnabled = true
                Toast.makeText(this@TambahMatchActivity, "Gagal menyimpan match: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
