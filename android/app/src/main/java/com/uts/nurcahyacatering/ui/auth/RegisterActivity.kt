package com.uts.nurcahyacatering.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.databinding.ActivityRegisterBinding
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.applySystemBarsPadding

/**
 * Layar registrasi pelanggan. Polanya sama dengan LoginActivity:
 * Activity -> RegisterViewModel (validasi + state) -> AuthRepository -> ApiService.
 */
class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val viewModel: RegisterViewModel by viewModels { RegisterViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        binding.btnRegister.setOnClickListener { submit() }
        binding.etConfirmPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { submit(); true } else false
        }
        binding.btnToLogin.setOnClickListener { finish() } // kembali ke Login

        observeViewModel()
    }

    private fun submit() {
        viewModel.register(
            name = binding.etName.text.toString(),
            email = binding.etEmail.text.toString(),
            phone = binding.etPhone.text.toString(),
            password = binding.etPassword.text.toString(),
            confirmPassword = binding.etConfirmPassword.text.toString()
        )
    }

    private fun observeViewModel() {
        viewModel.formErrors.observe(this) { errors ->
            binding.tilName.error = errors.name
            binding.tilEmail.error = errors.email
            binding.tilPhone.error = errors.phone
            binding.tilPassword.error = errors.password
            binding.tilConfirmPassword.error = errors.confirmPassword
        }

        viewModel.registerState.observe(this) { state ->
            val loading = state is Resource.Loading
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnRegister.isEnabled = !loading
            binding.btnToLogin.isEnabled = !loading

            if (state is Resource.Error) {
                binding.tvError.text = state.message // mis. "Email sudah terdaftar"
                binding.tvError.visibility = View.VISIBLE
            } else {
                binding.tvError.visibility = View.GONE
            }

            if (state is Resource.Success) {
                Toast.makeText(this, R.string.register_success, Toast.LENGTH_LONG).show()
                // Kirim email balik ke Login supaya kolom email langsung terisi
                setResult(RESULT_OK, Intent().putExtra(EXTRA_EMAIL, state.data.email))
                finish()
            }
        }
    }

    companion object {
        const val EXTRA_EMAIL = "extra_email"
    }
}
