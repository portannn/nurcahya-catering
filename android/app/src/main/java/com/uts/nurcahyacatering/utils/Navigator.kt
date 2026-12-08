package com.uts.nurcahyacatering.utils

import android.content.Context
import android.content.Intent
import com.uts.nurcahyacatering.data.model.User
import com.uts.nurcahyacatering.ui.admin.AdminDashboardActivity
import com.uts.nurcahyacatering.ui.auth.LoginActivity
import com.uts.nurcahyacatering.ui.customer.CustomerHomeActivity

/**
 * Perpindahan layar yang menghapus tumpukan layar sebelumnya
 * (supaya tombol Back dari beranda tidak kembali ke Login/Splash, dan sebaliknya).
 */
object Navigator {

    /** Buka beranda sesuai role: admin -> dashboard admin, selain itu -> beranda pelanggan. */
    fun toHome(context: Context, role: String) {
        val target = if (role == User.ROLE_ADMIN) AdminDashboardActivity::class.java
        else CustomerHomeActivity::class.java
        context.startActivity(clearTask(Intent(context, target)))
    }

    fun toLogin(context: Context) {
        context.startActivity(clearTask(Intent(context, LoginActivity::class.java)))
    }

    private fun clearTask(intent: Intent) =
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
}
