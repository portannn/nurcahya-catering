package com.uts.nurcahyacatering.ui.auth

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.data.model.User
import com.uts.nurcahyacatering.utils.Navigator

/**
 * Layar pertama (launcher). Tidak ada logika di sini: Activity hanya menunggu
 * SplashViewModel menentukan tujuan, lalu berpindah layar.
 */
class SplashActivity : AppCompatActivity() {

    private val viewModel: SplashViewModel by viewModels { SplashViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_splash)

        viewModel.destination.observe(this) { destination ->
            when (destination) {
                SplashDestination.LOGIN -> Navigator.toLogin(this)
                SplashDestination.CUSTOMER_HOME -> Navigator.toHome(this, User.ROLE_PELANGGAN)
                SplashDestination.ADMIN_DASHBOARD -> Navigator.toHome(this, User.ROLE_ADMIN)
            }
        }
    }
}
