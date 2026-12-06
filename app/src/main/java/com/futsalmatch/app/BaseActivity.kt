package com.futsalmatch.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.futsalmatch.app.auth.LoginActivity
import com.futsalmatch.app.data.SkillLevel
import com.futsalmatch.app.databinding.ActivityBaseBinding
import com.futsalmatch.app.ui.home.HomeFragment
import com.futsalmatch.app.ui.match.RiwayatFragment
import com.futsalmatch.app.ui.profile.ProfilTimSayaFragment
import com.futsalmatch.app.ui.team.CariLawanFragment
import com.futsalmatch.app.ui.team.DaftarTimFragment
import com.futsalmatch.app.util.SessionManager

/**
 * Activity induk yang menampung BottomNavigationView dan FrameLayout container Fragment.
 * Menu navigasi otomatis menyesuaikan status login: Guest (4 tab) atau Member (5 tab).
 */
class BaseActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBaseBinding
    private var pendingSkillFilter: SkillLevel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBaseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Menyesuaikan padding status bar atas, sedangkan bottom = 0 agar BottomNav tidak terangkat
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        // Memilih menu BottomNavigationView sesuai hak akses Guest atau Member
        val isMember = SessionManager.isLoggedIn(this)
        binding.bottomNavView.menu.clear()
        if (isMember) {
            binding.bottomNavView.inflateMenu(R.menu.bottom_nav_member)
        } else {
            binding.bottomNavView.inflateMenu(R.menu.bottom_nav_guest)
        }

        // Menampilkan HomeFragment sebagai halaman awal saat Activity pertama kali dibuat
        if (savedInstanceState == null) {
            replaceFragment(HomeFragment())
        }

        // Menangani perpindahan Fragment saat item menu bawah dipilih
        binding.bottomNavView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    replaceFragment(HomeFragment())
                    true
                }
                R.id.nav_tim -> {
                    replaceFragment(DaftarTimFragment())
                    true
                }
                R.id.nav_cari -> {
                    val filter = pendingSkillFilter
                    pendingSkillFilter = null
                    replaceFragment(CariLawanFragment.newInstance(filter))
                    true
                }
                R.id.nav_riwayat -> {
                    if (SessionManager.isLoggedIn(this)) {
                        replaceFragment(RiwayatFragment())
                        true
                    } else {
                        startActivity(Intent(this, LoginActivity::class.java))
                        false
                    }
                }
                R.id.nav_profil -> {
                    if (SessionManager.isLoggedIn(this)) {
                        replaceFragment(ProfilTimSayaFragment())
                        true
                    } else {
                        startActivity(Intent(this, LoginActivity::class.java))
                        false
                    }
                }
                R.id.nav_masuk -> {
                    startActivity(Intent(this, LoginActivity::class.java))
                    false
                }
                else -> false
            }
        }
    }

    // Mengganti isi fragmentContainer tanpa menumpuk back stack agar tombol back langsung keluar
    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(binding.fragmentContainer.id, fragment)
            .commit()
    }

    // Helper publik bagi Fragment untuk berpindah tab secara terprogram
    fun openTab(menuItemId: Int) {
        binding.bottomNavView.selectedItemId = menuItemId
    }

    // Helper publik untuk membuka tab Cari Lawan dengan filter level skill tertentu
    fun openCariLawanWithSkill(skill: SkillLevel?) {
        pendingSkillFilter = skill
        binding.bottomNavView.selectedItemId = R.id.nav_cari
    }
}
