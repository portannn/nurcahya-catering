package com.uts.nurcahyacatering.ui.auth

import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.getSystemService
import androidx.core.view.isVisible
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.data.model.User
import com.uts.nurcahyacatering.databinding.ActivityProfileBinding
import com.uts.nurcahyacatering.utils.Navigator
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.applySystemBarsPadding
import com.uts.nurcahyacatering.utils.toTanggalIndonesia

/**
 * Layar Akun Saya:
 * - Saat dibuka menampilkan ringkasan informasi user dari GET /api/auth/me (mode lihat).
 * - Tombol "Ubah Profil & Password" membuka form edit untuk menyimpan perubahan lewat PUT /api/auth/me.
 */
class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private val sessionViewModel: SessionViewModel by viewModels { SessionViewModel.Factory }
    private val viewModel: ProfileViewModel by viewModels { ProfileViewModel.Factory }
    private var currentUser: User? = null

    private val backFromEditCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            cancelEdit()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        onBackPressedDispatcher.addCallback(this, backFromEditCallback)

        binding.btnBack.setOnClickListener {
            if (viewModel.isEditMode.value == true) {
                cancelEdit()
            } else {
                finish()
            }
        }
        binding.btnRetry.setOnClickListener { viewModel.loadProfile() }
        binding.btnEditProfile.setOnClickListener { startEdit() }
        binding.btnCancelEdit.setOnClickListener { cancelEdit() }
        binding.btnSave.setOnClickListener { submit() }
        binding.btnLogout.setOnClickListener { sessionViewModel.logout() }
        binding.etConfirmNewPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit()
                true
            } else false
        }

        observeViewModel()
        viewModel.loadIfNeeded()
    }

    private fun startEdit() {
        currentUser?.let { bindUserToInputs(it) }
        clearPasswordInputs()
        viewModel.enterEditMode()
    }

    private fun cancelEdit() {
        hideKeyboard()
        currentUser?.let { bindUserToInputs(it) }
        clearPasswordInputs()
        viewModel.cancelEditMode()
    }

    private fun submit() {
        hideKeyboard()
        viewModel.saveProfile(
            name = binding.etName.text?.toString().orEmpty(),
            email = binding.etEmail.text?.toString().orEmpty(),
            phone = binding.etPhone.text?.toString().orEmpty(),
            currentPassword = binding.etCurrentPassword.text?.toString().orEmpty(),
            newPassword = binding.etNewPassword.text?.toString().orEmpty(),
            confirmNewPassword = binding.etConfirmNewPassword.text?.toString().orEmpty()
        )
    }

    private fun observeViewModel() {
        sessionViewModel.session.observe(this) { session ->
            if (session == null) {
                Navigator.toLogin(this)
            }
        }

        viewModel.profile.observe(this) { state ->
            binding.progressLoad.isVisible = state is Resource.Loading
            binding.layoutLoadError.isVisible = state is Resource.Error
            binding.scrollContent.isVisible = state is Resource.Success

            when (state) {
                is Resource.Success -> {
                    currentUser = state.data
                    bindUserToSummary(state.data)
                    applyRoleInputRules(state.data)
                }
                is Resource.Error -> binding.tvLoadError.text = state.message
                Resource.Loading -> Unit
            }
        }

        viewModel.isEditMode.observe(this) { editing ->
            backFromEditCallback.isEnabled = editing
            binding.layoutViewProfile.isVisible = !editing
            binding.layoutEditProfile.isVisible = editing
            binding.tvTitle.text = getString(
                if (editing) R.string.profile_edit_title else R.string.profile_title
            )
            binding.scrollContent.scrollTo(0, 0)
        }

        viewModel.formErrors.observe(this) { errors ->
            binding.tilName.error = errors.name
            binding.tilEmail.error = errors.email
            binding.tilPhone.error = errors.phone
            binding.tilCurrentPassword.error = errors.currentPassword
            binding.tilNewPassword.error = errors.newPassword
            binding.tilConfirmNewPassword.error = errors.confirmNewPassword
        }

        viewModel.saveState.observe(this) { state ->
            val saving = state is Resource.Loading
            binding.progressSave.isVisible = saving
            binding.btnSave.isEnabled = !saving
            binding.btnCancelEdit.isEnabled = !saving
            binding.tvSaveError.isVisible = state is Resource.Error

            when (state) {
                is Resource.Error -> binding.tvSaveError.text = state.message
                is Resource.Success -> {
                    clearPasswordInputs()
                    val msgRes = if (viewModel.lastSaveChangedPassword) {
                        R.string.profile_password_saved
                    } else {
                        R.string.profile_saved
                    }
                    Toast.makeText(this, msgRes, Toast.LENGTH_SHORT).show()
                    viewModel.clearSaveState()
                }
                Resource.Loading, null -> Unit
            }
        }
    }

    private fun bindUserToSummary(user: User) {
        val roleText = getString(
            if (user.isAdmin) R.string.profile_role_admin else R.string.profile_role_customer
        )
        binding.tvRoleBadge.text = roleText
        binding.tvViewName.text = user.name
        binding.tvViewRole.text = getString(R.string.profile_role_label, roleText)
        binding.tvViewEmail.text = user.email
        binding.tvViewPhone.text = user.phone?.takeIf { it.isNotBlank() }
            ?: getString(R.string.profile_phone_empty)

        val joinedDate = user.createdAt?.take(10)?.takeIf { it.length == 10 }?.toTanggalIndonesia()
        binding.layoutViewJoined.isVisible = joinedDate != null
        if (joinedDate != null) {
            binding.tvViewJoined.text = joinedDate
        }
    }

    private fun applyRoleInputRules(user: User) {
        binding.etEmail.isEnabled = !user.isAdmin
        binding.tilEmail.helperText = if (user.isAdmin) {
            getString(R.string.profile_admin_email_locked)
        } else {
            null
        }
    }

    private fun bindUserToInputs(user: User) {
        binding.etName.setText(user.name)
        binding.etEmail.setText(user.email)
        binding.etPhone.setText(user.phone.orEmpty())
    }

    private fun clearPasswordInputs() {
        binding.etCurrentPassword.text?.clear()
        binding.etNewPassword.text?.clear()
        binding.etConfirmNewPassword.text?.clear()
    }

    private fun hideKeyboard() {
        val imm = getSystemService<InputMethodManager>()
        currentFocus?.windowToken?.let { token ->
            imm?.hideSoftInputFromWindow(token, 0)
        }
    }
}
