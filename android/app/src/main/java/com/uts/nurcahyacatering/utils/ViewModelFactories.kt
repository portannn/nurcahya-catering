package com.uts.nurcahyacatering.utils

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.uts.nurcahyacatering.CateringApp

/** Mengambil Application (CateringApp) dari dalam Factory ViewModel, untuk mengakses Repository. */
val CreationExtras.cateringApp: CateringApp
    get() = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as CateringApp
