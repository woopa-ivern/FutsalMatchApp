package com.futsalmatch.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.futsalmatch.app.databinding.ActivitySplashScreenBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Layar pembuka aplikasi (LAUNCHER).
 * Menampilkan logo FutsalMatch selama 1,2 detik lalu membuka BaseActivity.
 */
class SplashScreenActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySplashScreenBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Inflate layout dengan ViewBinding
        binding = ActivitySplashScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Menunda perpindahan layar memakai coroutine agar UI thread tidak terblokir
        lifecycleScope.launch {
            delay(1200)
            startActivity(Intent(this@SplashScreenActivity, BaseActivity::class.java))
            finish()
        }
    }
}
