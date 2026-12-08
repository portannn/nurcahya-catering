package com.uts.nurcahyacatering.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.uts.nurcahyacatering.databinding.ActivityLoginBinding
import com.uts.nurcahyacatering.utils.Navigator
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.applySystemBarsPadding

/**
 * CONTOH POLA MVVM (View): Activity hanya
 *  1) meneruskan aksi user ke ViewModel (klik tombol -> viewModel.login(...)),
 *  2) mengamati LiveData dari ViewModel lalu menampilkan hasilnya (loading / error / pindah layar).
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: LoginViewModel by viewModels { LoginViewModel.Factory }

    // Setelah kembali dari Register: bersihkan error & password lama dari percobaan login sebelumnya.
    // Kalau register berhasil, RegisterActivity mengirim balik email -> langsung diisikan ke form.
    private val registerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        viewModel.resetState()
        binding.etPassword.text?.clear()
        result.data?.getStringExtra(RegisterActivity.EXTRA_EMAIL)?.let { email ->
            binding.etEmail.setText(email)
            binding.etPassword.requestFocus()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        binding.btnLogin.setOnClickListener { submit() }
        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { submit(); true } else false
        }
        binding.btnToRegister.setOnClickListener {
            registerLauncher.launch(Intent(this, RegisterActivity::class.java))
        }

        observeViewModel()
    }

    private fun submit() {
        viewModel.login(
            email = binding.etEmail.text.toString(),
            password = binding.etPassword.text.toString()
        )
    }

    private fun observeViewModel() {
        // Pesan error validasi di bawah tiap kolom
        viewModel.formErrors.observe(this) { errors ->
            binding.tilEmail.error = errors.email
            binding.tilPassword.error = errors.password
        }

        // Status proses login: Loading / Success / Error
        viewModel.loginState.observe(this) { state ->
            val loading = state is Resource.Loading
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnLogin.isEnabled = !loading
            binding.btnToRegister.isEnabled = !loading

            if (state is Resource.Error) {
                binding.tvError.text = state.message // pesan dari API, mis. "Email atau password salah"
                binding.tvError.visibility = View.VISIBLE
            } else {
                binding.tvError.visibility = View.GONE
            }

            if (state is Resource.Success) {
                Navigator.toHome(this, state.data.role)
            }
        }
    }
}
