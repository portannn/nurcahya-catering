package com.uts.nurcahyacatering.utils

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Memberi padding sebesar status bar / navigation bar pada view ini,
 * supaya isi layar tidak tertimpa bar sistem (Android 15+ selalu edge-to-edge).
 * Panggil setelah enableEdgeToEdge() di onCreate: binding.root.applySystemBarsPadding()
 */
fun View.applySystemBarsPadding() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
        v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        insets
    }
}
