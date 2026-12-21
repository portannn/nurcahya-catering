package com.uts.nurcahyacatering.ui.customer

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.databinding.ActivityCustomerHomeBinding
import com.uts.nurcahyacatering.ui.auth.SessionViewModel
import com.uts.nurcahyacatering.utils.Navigator
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.applySystemBarsPadding

/**
 * Beranda pelanggan: daftar menu + pencarian (bagian Orang B).
 */
class CustomerHomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerHomeBinding
    private val sessionViewModel: SessionViewModel by viewModels { SessionViewModel.Factory }
    private val viewModel: CustomerHomeViewModel by viewModels { CustomerHomeViewModel.Factory }
    private lateinit var adapter: MenuCustomerAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityCustomerHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        adapter = MenuCustomerAdapter { menu ->
            val intent = Intent(this, MenuDetailActivity::class.java)
            intent.putExtra(MenuDetailActivity.EXTRA_MENU_ID, menu.id)
            startActivity(intent)
        }
        binding.rvMenus.layoutManager = LinearLayoutManager(this)
        binding.rvMenus.adapter = adapter

        binding.btnLogout.setOnClickListener { sessionViewModel.logout() }
        binding.btnRetry.setOnClickListener { viewModel.refresh() }

        binding.etSearch.doAfterTextChanged { text ->
            viewModel.load(text?.toString().orEmpty())
        }
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                viewModel.load(binding.etSearch.text?.toString().orEmpty())
                true
            } else false
        }

        sessionViewModel.session.observe(this) { session ->
            if (session == null) {
                Navigator.toLogin(this)
            } else {
                binding.tvWelcome.text = getString(R.string.welcome_user, session.name)
            }
        }

        viewModel.menus.observe(this) { state ->
            binding.progress.isVisible = state is Resource.Loading
            binding.layoutError.isVisible = state is Resource.Error
            binding.rvMenus.isVisible = state is Resource.Success
            binding.tvEmpty.isVisible = state is Resource.Success && state.data.isEmpty()

            when (state) {
                is Resource.Success -> adapter.submitList(state.data)
                is Resource.Error -> binding.tvError.text = state.message
                Resource.Loading -> Unit
            }
        }

        viewModel.load()
    }

    override fun onResume() {
        super.onResume()
        // refresh saat kembali dari detail (jaga-jaga ada perubahan)
        if (::binding.isInitialized) viewModel.refresh()
    }
}
