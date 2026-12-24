package com.uts.nurcahyacatering.ui.customer

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.data.model.Category
import com.uts.nurcahyacatering.databinding.ActivityCustomerHomeBinding
import com.uts.nurcahyacatering.ui.auth.ProfileActivity
import com.uts.nurcahyacatering.ui.auth.SessionViewModel
import com.uts.nurcahyacatering.ui.order.OrderListActivity
import com.uts.nurcahyacatering.utils.Navigator
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.applySystemBarsPadding

/**
 * Beranda pelanggan: daftar menu per kategori + pencarian (bagian Orang B).
 */
class CustomerHomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerHomeBinding
    private val sessionViewModel: SessionViewModel by viewModels { SessionViewModel.Factory }
    private val viewModel: CustomerHomeViewModel by viewModels { CustomerHomeViewModel.Factory }
    private lateinit var adapter: MenuCustomerAdapter
    private var updatingChips = false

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

        binding.btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        binding.btnMyOrders.setOnClickListener {
            startActivity(Intent(this, OrderListActivity::class.java))
        }
        binding.btnLogout.setOnClickListener { sessionViewModel.logout() }
        binding.btnRetry.setOnClickListener { viewModel.refresh() }

        binding.etSearch.doAfterTextChanged { text ->
            viewModel.onSearchQueryChanged(text?.toString().orEmpty())
        }
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                viewModel.submitSearch(binding.etSearch.text?.toString().orEmpty())
                true
            } else false
        }

        binding.chipGroupCategories.setOnCheckedStateChangeListener { group, checkedIds ->
            if (updatingChips) return@setOnCheckedStateChangeListener
            val checkedId = checkedIds.firstOrNull() ?: View.NO_ID
            val chip = if (checkedId != View.NO_ID) group.findViewById<Chip>(checkedId) else null
            val categoryId = chip?.tag as? Int
            viewModel.selectCategory(categoryId)
        }

        sessionViewModel.session.observe(this) { session ->
            if (session == null) {
                Navigator.toLogin(this)
            } else {
                binding.tvWelcome.text = getString(R.string.welcome_user, session.name)
            }
        }

        viewModel.categories.observe(this) { categories ->
            renderCategoryChips(categories)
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
    }

    // Muat data di onResume (termasuk saat pertama kali layar tampil dan saat kembali dari detail)
    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun renderCategoryChips(categories: List<Category>) {
        binding.scrollCategories.isVisible = categories.isNotEmpty()
        if (categories.isEmpty()) return

        updatingChips = true
        val group = binding.chipGroupCategories
        group.removeAllViews()

        val selectedId = viewModel.selectedCategoryId
        val allChip = createCategoryChip(getString(R.string.menu_category_all), null)
        group.addView(allChip)
        var chipToCheck = allChip.id

        for (cat in categories) {
            val chip = createCategoryChip(cat.name, cat.id)
            group.addView(chip)
            if (cat.id == selectedId) {
                chipToCheck = chip.id
            }
        }

        group.check(chipToCheck)
        updatingChips = false
    }

    private fun createCategoryChip(label: String, categoryId: Int?): Chip {
        val chip = layoutInflater.inflate(
            R.layout.item_category_chip,
            binding.chipGroupCategories,
            false
        ) as Chip
        chip.id = View.generateViewId()
        chip.text = label
        chip.tag = categoryId
        return chip
    }
}
