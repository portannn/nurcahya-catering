package com.uts.nurcahyacatering.ui.admin

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.databinding.ActivityAdminDashboardBinding
import com.uts.nurcahyacatering.ui.auth.ProfileActivity
import com.uts.nurcahyacatering.ui.auth.SessionViewModel
import com.uts.nurcahyacatering.ui.order.OrderListActivity
import com.uts.nurcahyacatering.utils.Navigator
import com.uts.nurcahyacatering.utils.applySystemBarsPadding

/**
 * Dashboard admin: ringkasan (pesanan baru, pembayaran menunggu, acara minggu ini, pendapatan)
 * dan jadwal acara per tanggal dengan tanda bentrok.
 * Alur: Activity -> DashboardViewModel -> DashboardRepository -> ApiService.
 * Sesi berakhir (401) sudah ditangani terpusat, jadi tidak perlu dicek di sini.
 */
class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminDashboardBinding
    private val sessionViewModel: SessionViewModel by viewModels { SessionViewModel.Factory }
    private val viewModel: DashboardViewModel by viewModels { DashboardViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        val adapter = DashboardAdapter(
            onPreviousMonth = viewModel::previousMonth,
            onNextMonth = viewModel::nextMonth,
            onRetry = viewModel::refresh
        )
        binding.rvDashboard.layoutManager = LinearLayoutManager(this)
        binding.rvDashboard.adapter = adapter
        viewModel.items.observe(this) { adapter.submitList(it) }

        binding.btnManageMenu.setOnClickListener {
            startActivity(Intent(this, MenuManageActivity::class.java))
        }
        binding.btnManageOrders.setOnClickListener {
            startActivity(Intent(this, OrderListActivity::class.java))
        }
        binding.btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        binding.btnLogout.setOnClickListener { sessionViewModel.logout() }
        sessionViewModel.session.observe(this) { session ->
            if (session == null) {
                Navigator.toLogin(this)
            } else {
                binding.tvWelcome.text = getString(R.string.welcome_user, session.name)
            }
        }
    }

    // Ambil data setiap layar tampil, supaya pesanan baru langsung kelihatan saat kembali ke sini
    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }
}
