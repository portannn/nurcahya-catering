package com.uts.nurcahyacatering.ui.customer

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.databinding.ActivityCustomerHomeBinding
import com.uts.nurcahyacatering.ui.auth.SessionViewModel
import com.uts.nurcahyacatering.utils.Navigator
import com.uts.nurcahyacatering.utils.applySystemBarsPadding

/**
 * PLACEHOLDER beranda pelanggan: baru menampilkan nama user + tombol Logout.
 * Tugas anggota kelompok: ganti dengan daftar menu + search (ViewModel + Repository sendiri).
 */
class CustomerHomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerHomeBinding
    private val sessionViewModel: SessionViewModel by viewModels { SessionViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityCustomerHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        binding.btnLogout.setOnClickListener { sessionViewModel.logout() }

        sessionViewModel.session.observe(this) { session ->
            if (session == null) {
                Navigator.toLogin(this) // sesi hilang (logout) -> kembali ke Login
            } else {
                binding.tvWelcome.text = getString(R.string.welcome_user, session.name)
            }
        }
    }
}
