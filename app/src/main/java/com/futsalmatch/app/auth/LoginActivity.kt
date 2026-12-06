package com.futsalmatch.app.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.futsalmatch.app.BaseActivity
import com.futsalmatch.app.data.supabase.SupabaseRepository
import com.futsalmatch.app.databinding.ActivityLoginBinding
import com.futsalmatch.app.util.SecurityUtil
import com.futsalmatch.app.util.SessionManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/**
 * Layar masuk (Login) untuk kapten tim.
 * Memverifikasi username & hash password SHA-256 ke tabel `users` di Supabase.
 */
class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Tombol utama untuk memproses login ke Supabase
        binding.btnMasuk.setOnClickListener {
            attemptLogin()
        }

        // Opsi masuk sebagai tamu (menghapus sesi lama lalu membuka BaseActivity mode Guest)
        binding.btnLanjutTamu.setOnClickListener {
            SessionManager.clearSession(this)
            val intent = Intent(this, BaseActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }

        // Tautan menuju wizard pendaftaran tim baru 3 langkah
        binding.tvDaftarTim.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    // Validasi input form dan pencocokan kredensial ke Supabase
    private fun attemptLogin() {
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString()

        binding.tilUsername.error = null
        binding.tilPassword.error = null

        if (username.isEmpty()) {
            binding.tilUsername.error = "Username tidak boleh kosong."
            return
        }
        if (password.isEmpty()) {
            binding.tilPassword.error = "Password tidak boleh kosong."
            return
        }

        // Nonaktifkan tombol selama request jaringan berlangsung agar tidak double-submit
        binding.btnMasuk.isEnabled = false
        lifecycleScope.launch {
            try {
                val user = SupabaseRepository.findUserByUsername(username)
                val passwordHash = SecurityUtil.sha256(password)

                if (user != null && user.passwordHash == passwordHash) {
                    // Simpan sesi ke SharedPreferences lalu arahkan ke Beranda Member
                    SessionManager.saveSession(
                        context = this@LoginActivity,
                        userId = user.id,
                        teamId = user.teamId,
                        username = user.username
                    )
                    val intent = Intent(this@LoginActivity, BaseActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                } else {
                    binding.btnMasuk.isEnabled = true
                    MaterialAlertDialogBuilder(this@LoginActivity)
                        .setTitle("Login gagal")
                        .setMessage("Username atau password salah. Periksa kembali akun kamu atau daftar tim baru.")
                        .setPositiveButton("OK", null)
                        .show()
                }
            } catch (e: Exception) {
                binding.btnMasuk.isEnabled = true
                Toast.makeText(
                    this@LoginActivity,
                    "Gagal terhubung ke Supabase: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
