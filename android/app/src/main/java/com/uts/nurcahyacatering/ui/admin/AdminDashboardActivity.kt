package com.uts.nurcahyacatering.ui.admin

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.databinding.ActivityAdminDashboardBinding
import com.uts.nurcahyacatering.ui.auth.SessionViewModel
import com.uts.nurcahyacatering.utils.Navigator
import com.uts.nurcahyacatering.utils.applySystemBarsPadding

/**
 * PLACEHOLDER dashboard admin: baru menampilkan nama user + tombol Logout.
 * Tugas anggota kelompok: ganti dengan ringkasan, jadwal acara, kelola menu & pesanan.
 */
class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminDashboardBinding
    private val sessionViewModel: SessionViewModel by viewModels { SessionViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        binding.btnLogout.setOnClickListener { sessionViewModel.logout() }

        sessionViewModel.session.observe(this) { session ->
            if (session == null) {
                Navigator.toLogin(this)
            } else {
                binding.tvWelcome.text = getString(R.string.welcome_user, session.name)
            }
        }
    }
}
