package com.futsalmatch.app.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import com.futsalmatch.app.R
import com.futsalmatch.app.data.SkillLevel
import com.futsalmatch.app.data.model.Team
import com.futsalmatch.app.data.supabase.SupabaseRepository
import com.futsalmatch.app.databinding.ActivityEditTimBinding
import com.futsalmatch.app.util.AvatarHelper
import com.futsalmatch.app.util.ImageStorageUtil
import com.futsalmatch.app.util.SessionManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Layar Edit Profil Tim.
 * Mendukung ganti foto (dengan pembersihan file foto lama otomatis), validasi real-time nama tim ganda,
 * tombol hapus baris pemain, dan penyimpanan perubahan langsung ke Supabase.
 */
class EditTimActivity : AppCompatActivity() {
    private lateinit var binding: ActivityEditTimBinding

    private var currentTeam: Team? = null
    private var originalPhotoPath: String? = null
    private var selectedPhotoPath: String? = null
    private val playerRowViews = mutableListOf<View>()
    private var playersExpanded = false

    // Job coroutine untuk debounce pengecekan real-time nama tim unik saat mengetik
    private var teamNameCheckJob: Job? = null
    private var isTeamNameDuplicate = false
    private var isInitialLoadDone = false

    private val kotaOptions = listOf(
        "Pekanbaru", "Surabaya", "Malang", "Jakarta", "Bandung",
        "Medan", "Yogyakarta", "Semarang", "Makassar", "Palembang"
    )

    // Launcher galeri foto + hapus foto temporer jika user memilih berkali-kali sebelum menekan Simpan
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val savedPath = ImageStorageUtil.copyUriToFilesDir(this, uri)
            if (savedPath != null) {
                // Jika sebelumnya sudah memilih foto baru selain foto asli, hapus file temporer tersebut
                if (selectedPhotoPath != null && selectedPhotoPath != originalPhotoPath) {
                    ImageStorageUtil.deletePhotoFile(this, selectedPhotoPath)
                }
                selectedPhotoPath = savedPath
                val team = currentTeam
                if (team != null) {
                    AvatarHelper.bindTeamAvatar(
                        this,
                        team.id,
                        team.namaTim,
                        selectedPhotoPath,
                        binding.ivEditAvatar,
                        binding.tvEditInitials
                    )
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditTimBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        // Dropdown pilihan kota
        val kotaAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, kotaOptions)
        binding.actvEditKota.setAdapter(kotaAdapter)

        // Mengaktifkan validasi real-time nama tim ganda saat pengguna mengubah nama tim
        setupRealtimeTeamNameValidation()

        // Listener aksi klik foto, buka/tutup daftar anggota, tambah pemain, dan simpan
        binding.btnGantiFoto.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }
        binding.btnToggleEditPlayers.setOnClickListener {
            playersExpanded = !playersExpanded
            binding.layoutEditPlayersWrapper.visibility =
                if (playersExpanded) View.VISIBLE else View.GONE
        }
        binding.btnEditAddPlayer.setOnClickListener {
            addPlayerRow("", "")
        }

        val saveAction = View.OnClickListener { saveChanges() }
        binding.tvSimpanTop.setOnClickListener(saveAction)
        binding.btnSimpanEditTim.setOnClickListener(saveAction)

        loadTeam()
    }

    // Validasi real-time nama tim unik (mengecualikan ID tim sendiri) dengan debounce 400 ms
    private fun setupRealtimeTeamNameValidation() {
        binding.etEditNamaTim.addTextChangedListener { editable ->
            if (!isInitialLoadDone) return@addTextChangedListener
            val inputName = editable?.toString()?.trim().orEmpty()
            val myId = currentTeam?.id ?: -1

            teamNameCheckJob?.cancel()
            isTeamNameDuplicate = false
            binding.tilEditNamaTim.error = null

            if (inputName.length < 2) return@addTextChangedListener

            teamNameCheckJob = lifecycleScope.launch {
                delay(400)
                try {
                    val duplicate = SupabaseRepository.findTeamByNama(inputName)
                    if (duplicate != null && duplicate.id != myId) {
                        isTeamNameDuplicate = true
                        binding.tilEditNamaTim.error = "Nama tim sudah dipakai. Coba nama lain."
                    } else {
                        isTeamNameDuplicate = false
                        binding.tilEditNamaTim.error = null
                    }
                } catch (_: Exception) {
                    // Validasi akhir tetap berjalan saat tombol Simpan ditekan
                }
            }
        }
    }

    // Menambahkan satu baris pemain beserta tombol hapus baris (menjaga minimal 5 pemain)
    private fun addPlayerRow(name: String, position: String) {
        val row = LayoutInflater.from(this)
            .inflate(R.layout.item_player_input, binding.containerEditPlayers, false)
        row.findViewById<EditText>(R.id.etPlayerName).setText(name)
        row.findViewById<EditText>(R.id.etPlayerPosition).setText(position)

        val btnRemove = row.findViewById<ImageButton>(R.id.btnRemovePlayer)
        btnRemove.setOnClickListener {
            if (playerRowViews.size <= 5) {
                Toast.makeText(this, "Minimal 5 pemain inti harus dipertahankan.", Toast.LENGTH_SHORT).show()
            } else {
                binding.containerEditPlayers.removeView(row)
                playerRowViews.remove(row)
                binding.tvEditAnggotaLabel.text = "Ubah anggota (${playerRowViews.size})"
            }
        }

        binding.containerEditPlayers.addView(row)
        playerRowViews.add(row)
        binding.tvEditAnggotaLabel.text = "Ubah anggota (${playerRowViews.size})"
    }

    // Memuat data tim dan daftar pemain saat ini dari Supabase
    private fun loadTeam() {
        val myTeamId = SessionManager.getTeamId(this)
        lifecycleScope.launch {
            try {
                val team = SupabaseRepository.getTeamById(myTeamId) ?: return@launch
                val players = SupabaseRepository.getPlayersByTeamId(myTeamId)

                currentTeam = team
                originalPhotoPath = team.fotoPath
                selectedPhotoPath = team.fotoPath

                AvatarHelper.bindTeamAvatar(
                    this@EditTimActivity,
                    team.id,
                    team.namaTim,
                    team.fotoPath,
                    binding.ivEditAvatar,
                    binding.tvEditInitials
                )

                binding.etEditNamaTim.setText(team.namaTim)
                binding.actvEditKota.setText(team.kota, false)
                binding.etEditWa.setText(team.noWhatsapp)
                binding.etEditDeskripsi.setText(team.deskripsiSingkat)

                val checkId = when (team.skillLevel) {
                    SkillLevel.JAGO -> R.id.btnEditSkillJago
                    SkillLevel.PEMULA -> R.id.btnEditSkillPemula
                    SkillLevel.SEDANG -> R.id.btnEditSkillSedang
                }
                binding.toggleEditSkill.check(checkId)

                binding.containerEditPlayers.removeAllViews()
                playerRowViews.clear()
                for (p in players) {
                    addPlayerRow(p.namaPemain, p.posisi ?: "")
                }
                binding.tvEditAnggotaLabel.text = "Ubah anggota (${players.size})"
                isInitialLoadDone = true
            } catch (e: Exception) {
                Toast.makeText(this@EditTimActivity, "Gagal memuat data tim: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Membaca level skill yang sedang dipilih
    private fun getSelectedSkill(): SkillLevel {
        return when (binding.toggleEditSkill.checkedButtonId) {
            R.id.btnEditSkillJago -> SkillLevel.JAGO
            R.id.btnEditSkillPemula -> SkillLevel.PEMULA
            else -> SkillLevel.SEDANG
        }
    }

    // Validasi perubahan lalu update tabel teams & players di Supabase serta bersihkan file foto lama
    private fun saveChanges() {
        val team = currentTeam ?: return
        val namaTim = binding.etEditNamaTim.text.toString().trim()
        val kota = binding.actvEditKota.text.toString().trim()
        val noWa = binding.etEditWa.text.toString().trim()
        val deskripsi = binding.etEditDeskripsi.text.toString().trim()
        val skill = getSelectedSkill()

        binding.tilEditNamaTim.error = null
        binding.tilEditKota.error = null
        binding.tilEditWa.error = null

        if (namaTim.isEmpty()) {
            binding.tilEditNamaTim.error = "Nama tim wajib diisi."
            return
        }
        if (isTeamNameDuplicate) {
            binding.tilEditNamaTim.error = "Nama tim sudah dipakai. Coba nama lain."
            return
        }
        if (kota.isEmpty()) {
            binding.tilEditKota.error = "Kota wajib diisi."
            return
        }
        if (noWa.filter { it.isDigit() }.length < 9) {
            binding.tilEditWa.error = "Masukkan nomor WhatsApp yang valid."
            return
        }

        val players = mutableListOf<Pair<String, String?>>()
        for (row in playerRowViews) {
            val name = row.findViewById<EditText>(R.id.etPlayerName).text.toString().trim()
            val pos = row.findViewById<EditText>(R.id.etPlayerPosition).text.toString().trim()
            if (name.isNotEmpty()) {
                players.add(name to pos.ifEmpty { null })
            }
        }

        if (players.size < 5) {
            Toast.makeText(this, "Minimal 5 nama pemain harus terisi.", Toast.LENGTH_SHORT).show()
            playersExpanded = true
            binding.layoutEditPlayersWrapper.visibility = View.VISIBLE
            return
        }

        binding.btnSimpanEditTim.isEnabled = false
        lifecycleScope.launch {
            try {
                // Validasi akhir nama tim ganda ke Supabase
                val duplicate = SupabaseRepository.findTeamByNama(namaTim)
                if (duplicate != null && duplicate.id != team.id) {
                    binding.btnSimpanEditTim.isEnabled = true
                    isTeamNameDuplicate = true
                    binding.tilEditNamaTim.error = "Nama tim sudah dipakai. Coba nama lain."
                    return@launch
                }

                // Update data profil tim dan daftar pemain di Supabase
                val updated = team.copy(
                    namaTim = namaTim,
                    kota = kota,
                    skillLevelRaw = skill.name,
                    noWhatsapp = noWa,
                    deskripsiSingkat = deskripsi,
                    fotoPath = selectedPhotoPath
                )
                SupabaseRepository.updateTeam(updated)
                SupabaseRepository.replacePlayers(team.id, players)

                // Pembersihan otomatis file foto lama jika pengguna mengganti foto tim
                if (originalPhotoPath != null && originalPhotoPath != selectedPhotoPath) {
                    ImageStorageUtil.deletePhotoFile(this@EditTimActivity, originalPhotoPath)
                }

                Toast.makeText(this@EditTimActivity, "Perubahan tim disimpan!", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                binding.btnSimpanEditTim.isEnabled = true
                Toast.makeText(this@EditTimActivity, "Gagal menyimpan perubahan: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
