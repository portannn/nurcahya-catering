package com.uts.nurcahyacatering

import com.uts.nurcahyacatering.ui.auth.validateProfileForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit test validasi form Akun/Profil & ganti password opsional. */
class ProfileValidationTest {

    @Test
    fun profilValidTanpaGantiPassword_lolos() {
        val err = validateProfileForm(
            name = "Budi Santoso",
            email = "budi@mail.com",
            phone = "081234567890",
            currentPassword = "",
            newPassword = "",
            confirmNewPassword = ""
        )
        assertFalse(err.hasError)
    }

    @Test
    fun teleponKosongTetapValid_teleponSalahDitolak() {
        val emptyPhone = validateProfileForm("Budi", "budi@mail.com", "", "", "", "")
        assertFalse(emptyPhone.hasError)

        val badPhone = validateProfileForm("Budi", "budi@mail.com", "123", "", "", "")
        assertTrue(badPhone.hasError)
        assertEquals("Nomor telepon harus 8-15 digit angka", badPhone.phone)
    }

    @Test
    fun isiPasswordBaruTanpaPasswordLama_ditolak() {
        val err = validateProfileForm("Budi", "budi@mail.com", "", "", "baru123", "baru123")
        assertTrue(err.hasError)
        assertEquals("Password saat ini wajib diisi", err.currentPassword)
        assertNull(err.newPassword)
    }

    @Test
    fun passwordBaruKurangDariEnamAtauKonfirmasiBeda_ditolak() {
        val shortPwd = validateProfileForm("Budi", "budi@mail.com", "", "lama123", "12345", "12345")
        assertEquals("Password baru minimal 6 karakter", shortPwd.newPassword)

        val mismatch = validateProfileForm("Budi", "budi@mail.com", "", "lama123", "baru123", "beda123")
        assertEquals("Konfirmasi password baru tidak sama", mismatch.confirmNewPassword)
    }
}
