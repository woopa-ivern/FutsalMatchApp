package com.futsalmatch.app.auth

import android.content.Intent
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
import com.bumptech.glide.Glide
import com.futsalmatch.app.BaseActivity
import com.futsalmatch.app.R
import com.futsalmatch.app.data.SkillLevel
import com.futsalmatch.app.data.supabase.SupabaseRepository
import com.futsalmatch.app.databinding.ActivityRegisterBinding
import com.futsalmatch.app.util.ImageStorageUtil
import com.futsalmatch.app.util.SecurityUtil
import com.futsalmatch.app.util.SessionManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * Wizard pendaftaran tim baru 3 langkah:
 * 1. Akun kapten -> 2. Data tim (dengan validasi real-time nama tim unik & foto opsional)
 * -> 3. Minimal 5 pemain (dengan tombol hapus baris) -> Simpan ke Supabase & auto-login.
 */
class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding

    private var currentStep = 1
    private var selectedPhotoPath: String? = null
    private val playerRowViews = mutableListOf<View>()

    // Job coroutine untuk debounce pengecekan real-time nama tim ganda saat mengetik
    private var teamNameCheckJob: Job? = null
    private var isTeamNameDuplicate = false

    private val kotaOptions = listOf(
        "Pekanbaru", "Surabaya", "Malang", "Jakarta", "Bandung",
        "Medan", "Yogyakarta", "Semarang", "Makassar", "Palembang"
    )

    // Launcher galeri foto tim + pembersihan otomatis file foto sebelumnya jika diganti
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val savedPath = ImageStorageUtil.copyUriToFilesDir(this, uri)
            if (savedPath != null) {
                // Hapus foto lama yang sebelumnya sempat dipilih agar tidak menumpuk di memori
                ImageStorageUtil.deletePhotoFile(this, selectedPhotoPath)
                selectedPhotoPath = savedPath
                binding.ivPreviewFoto.imageTintList = null
                Glide.with(this)
                    .load(File(savedPath))
                    .circleCrop()
                    .into(binding.ivPreviewFoto)
                binding.tvUploadTitle.text = "Foto tim dipilih"
                binding.tvUploadSubtitle.text = "Ketuk lagi untuk mengganti"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Tombol kembali di Toolbar bergerak mundur per langkah wizard
        binding.toolbar.setNavigationOnClickListener {
            handleBackStep()
        }

        // Menyiapkan dropdown pilihan kota pada Langkah 2
        val kotaAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, kotaOptions)
        binding.actvKota.setAdapter(kotaAdapter)

        // Menambahkan 5 baris input pemain awal (syarat minimal 5 pemain inti)
        repeat(5) {
            addPlayerInputRow()
        }

        // Mengaktifkan validasi real-time nama tim ganda saat pengguna mengetik
        setupRealtimeTeamNameValidation()

        // Menyiapkan listener tombol pada masing-masing langkah
        binding.btnUploadFoto.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }
        binding.btnNextToStep2.setOnClickListener {
            validateStep1()
        }
        binding.btnNextToStep3.setOnClickListener {
            validateStep2()
        }
        binding.btnAddPlayerRow.setOnClickListener {
            addPlayerInputRow()
        }
        binding.btnFinishRegister.setOnClickListener {
            validateAndSubmit()
        }

        updateStepUI()
    }

    // Validasi real-time nama tim unik dengan debounce 400 ms ke Supabase
    private fun setupRealtimeTeamNameValidation() {
        binding.etNamaTim.addTextChangedListener { editable ->
            val inputName = editable?.toString()?.trim().orEmpty()
            teamNameCheckJob?.cancel()
            isTeamNameDuplicate = false
            binding.tilNamaTim.error = null

            if (inputName.length < 2) return@addTextChangedListener

            teamNameCheckJob = lifecycleScope.launch {
                delay(400)
                try {
                    val existing = SupabaseRepository.findTeamByNama(inputName)
                    if (existing != null) {
                        isTeamNameDuplicate = true
                        binding.tilNamaTim.error = "Nama tim sudah dipakai. Coba nama lain."
                    } else {
                        isTeamNameDuplicate = false
                        binding.tilNamaTim.error = null
                    }
                } catch (_: Exception) {
                    // Jika offline/error jaringan, validasi ulang akan dijalankan saat tombol Lanjut ditekan
                }
            }
        }
    }

    // Navigasi mundur antar step atau menutup halaman jika di step 1
    private fun handleBackStep() {
        when (currentStep) {
            1 -> finish()
            2 -> {
                currentStep = 1
                updateStepUI()
            }
            3 -> {
                currentStep = 2
                updateStepUI()
            }
        }
    }

    // Menambahkan satu baris input pemain lengkap dengan tombol hapus baris
    private fun addPlayerInputRow() {
        val row = LayoutInflater.from(this)
            .inflate(R.layout.item_player_input, binding.containerPlayers, false)
        val btnRemove = row.findViewById<ImageButton>(R.id.btnRemovePlayer)

        btnRemove.setOnClickListener {
            if (playerRowViews.size <= 5) {
                Toast.makeText(this, "Minimal 5 baris pemain inti harus ada.", Toast.LENGTH_SHORT).show()
            } else {
                binding.containerPlayers.removeView(row)
                playerRowViews.remove(row)
                refreshPlayerHints()
            }
        }

        binding.containerPlayers.addView(row)
        playerRowViews.add(row)
        refreshPlayerHints()
    }

    // Memperbarui nomor urut hint ("Pemain 1", "Pemain 2", dst.) setelah tambah/hapus baris
    private fun refreshPlayerHints() {
        playerRowViews.forEachIndexed { index, row ->
            row.findViewById<EditText>(R.id.etPlayerName).hint = "Pemain ${index + 1}"
        }
    }

    // Memperbarui tampilan stepper 1-2-3 dan visibilitas panel langkah aktif
    private fun updateStepUI() {
        binding.layoutStep1.visibility = if (currentStep == 1) View.VISIBLE else View.GONE
        binding.layoutStep2.visibility = if (currentStep == 2) View.VISIBLE else View.GONE
        binding.layoutStep3.visibility = if (currentStep == 3) View.VISIBLE else View.GONE

        binding.tvStep1Circle.setBackgroundResource(
            if (currentStep >= 1) R.drawable.bg_step_active else R.drawable.bg_step_inactive
        )
        binding.tvStep1Circle.setTextColor(getColor(R.color.putih))
        binding.tvStep1Circle.text = if (currentStep > 1) "✓" else "1"

        binding.lineStep12.setBackgroundColor(
            getColor(if (currentStep >= 2) R.color.lapangan else R.color.garis)
        )

        binding.tvStep2Circle.setBackgroundResource(
            if (currentStep >= 2) R.drawable.bg_step_active else R.drawable.bg_step_inactive
        )
        binding.tvStep2Circle.setTextColor(
            getColor(if (currentStep >= 2) R.color.putih else R.color.abu_teks)
        )
        binding.tvStep2Circle.text = if (currentStep > 2) "✓" else "2"

        binding.lineStep23.setBackgroundColor(
            getColor(if (currentStep >= 3) R.color.lapangan else R.color.garis)
        )

        binding.tvStep3Circle.setBackgroundResource(
            if (currentStep >= 3) R.drawable.bg_step_active else R.drawable.bg_step_inactive
        )
        binding.tvStep3Circle.setTextColor(
            getColor(if (currentStep >= 3) R.color.putih else R.color.abu_teks)
        )
    }

    // Validasi Langkah 1: format username, password minimal 6 karakter, dan cek keunikan username ke Supabase
    private fun validateStep1() {
        val username = binding.etRegUsername.text.toString().trim()
        val password = binding.etRegPassword.text.toString()
        val confirm = binding.etRegConfirmPassword.text.toString()

        binding.tilRegUsername.error = null
        binding.tilRegPassword.error = null
        binding.tilRegConfirmPassword.error = null

        if (username.length < 3) {
            binding.tilRegUsername.error = "Username minimal 3 karakter."
            return
        }
        if (username.contains(" ")) {
            binding.tilRegUsername.error = "Username tidak boleh mengandung spasi."
            return
        }
        if (password.length < 6) {
            binding.tilRegPassword.error = "Password minimal 6 karakter."
            return
        }
        if (password != confirm) {
            binding.tilRegConfirmPassword.error = "Konfirmasi password tidak cocok."
            return
        }

        binding.btnNextToStep2.isEnabled = false
        lifecycleScope.launch {
            try {
                val existing = SupabaseRepository.findUserByUsername(username)
                binding.btnNextToStep2.isEnabled = true
                if (existing != null) {
                    binding.tilRegUsername.error = "Username sudah dipakai. Coba username lain."
                } else {
                    currentStep = 2
                    updateStepUI()
                }
            } catch (e: Exception) {
                binding.btnNextToStep2.isEnabled = true
                Toast.makeText(this@RegisterActivity, "Gagal memeriksa username: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Validasi Langkah 2: data tim wajib terisi dan nama tim unik
    private fun validateStep2() {
        val namaTim = binding.etNamaTim.text.toString().trim()
        val kota = binding.actvKota.text.toString().trim()
        val noWa = binding.etNoWa.text.toString().trim()
        val deskripsi = binding.etDeskripsi.text.toString().trim()

        binding.tilNamaTim.error = null
        binding.tilKota.error = null
        binding.tilNoWa.error = null
        binding.tilDeskripsi.error = null

        if (namaTim.isEmpty()) {
            binding.tilNamaTim.error = "Nama tim wajib diisi."
            return
        }
        if (isTeamNameDuplicate) {
            binding.tilNamaTim.error = "Nama tim sudah dipakai. Coba nama lain."
            return
        }
        if (kota.isEmpty()) {
            binding.tilKota.error = "Kota wajib diisi."
            return
        }
        if (noWa.filter { it.isDigit() }.length < 9) {
            binding.tilNoWa.error = "Masukkan nomor WhatsApp yang valid."
            return
        }
        if (deskripsi.isEmpty()) {
            binding.tilDeskripsi.error = "Deskripsi singkat tim wajib diisi."
            return
        }

        binding.btnNextToStep3.isEnabled = false
        lifecycleScope.launch {
            try {
                val existingTeam = SupabaseRepository.findTeamByNama(namaTim)
                binding.btnNextToStep3.isEnabled = true
                if (existingTeam != null) {
                    isTeamNameDuplicate = true
                    binding.tilNamaTim.error = "Nama tim sudah dipakai. Coba nama lain."
                } else {
                    currentStep = 3
                    updateStepUI()
                }
            } catch (e: Exception) {
                binding.btnNextToStep3.isEnabled = true
                Toast.makeText(this@RegisterActivity, "Gagal memeriksa nama tim: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Membaca tombol skill yang sedang aktif di MaterialButtonToggleGroup
    private fun getSelectedSkill(): SkillLevel {
        return when (binding.toggleSkill.checkedButtonId) {
            R.id.btnSkillJago -> SkillLevel.JAGO
            R.id.btnSkillPemula -> SkillLevel.PEMULA
            else -> SkillLevel.SEDANG
        }
    }

    // Validasi Langkah 3 (minimal 5 pemain) lalu simpan tim, user, dan pemain ke Supabase + auto-login
    private fun validateAndSubmit() {
        val players = mutableListOf<Pair<String, String?>>()
        for (row in playerRowViews) {
            val name = row.findViewById<EditText>(R.id.etPlayerName).text.toString().trim()
            val pos = row.findViewById<EditText>(R.id.etPlayerPosition).text.toString().trim()
            if (name.isNotEmpty()) {
                players.add(name to pos.ifEmpty { null })
            }
        }

        if (players.size < 5) {
            Toast.makeText(this, "Minimal 5 nama pemain wajib diisi.", Toast.LENGTH_SHORT).show()
            return
        }

        val username = binding.etRegUsername.text.toString().trim()
        val password = binding.etRegPassword.text.toString()
        val namaTim = binding.etNamaTim.text.toString().trim()
        val kota = binding.actvKota.text.toString().trim()
        val noWa = binding.etNoWa.text.toString().trim()
        val deskripsi = binding.etDeskripsi.text.toString().trim()
        val skill = getSelectedSkill()

        binding.btnFinishRegister.isEnabled = false

        lifecycleScope.launch {
            try {
                // 1. Insert tim baru ke tabel teams
                val createdTeam = SupabaseRepository.insertTeam(
                    namaTim = namaTim,
                    kota = kota,
                    skillLevel = skill,
                    noWhatsapp = noWa,
                    deskripsiSingkat = deskripsi,
                    fotoPath = selectedPhotoPath
                )

                // 2. Insert akun kapten ke tabel users dengan password SHA-256
                val createdUser = SupabaseRepository.insertUser(
                    username = username,
                    passwordHash = SecurityUtil.sha256(password),
                    teamId = createdTeam.id
                )

                // 3. Insert daftar pemain ke tabel players
                SupabaseRepository.insertPlayers(createdTeam.id, players)

                // 4. Auto-login dengan menyimpan sesi ke SharedPreferences
                SessionManager.saveSession(this@RegisterActivity, createdUser.id, createdTeam.id, username)

                Toast.makeText(this@RegisterActivity, "Tim $namaTim berhasil didaftarkan!", Toast.LENGTH_SHORT).show()
                val intent = Intent(this@RegisterActivity, BaseActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            } catch (e: Exception) {
                binding.btnFinishRegister.isEnabled = true
                Toast.makeText(this@RegisterActivity, "Gagal mendaftarkan tim: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
