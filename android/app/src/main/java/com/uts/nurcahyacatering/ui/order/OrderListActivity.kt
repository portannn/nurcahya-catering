package com.uts.nurcahyacatering.ui.order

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
import com.uts.nurcahyacatering.data.model.User
import com.uts.nurcahyacatering.databinding.ActivityOrderListBinding
import com.uts.nurcahyacatering.ui.auth.SessionViewModel
import com.uts.nurcahyacatering.utils.OrderRules
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.applySystemBarsPadding

/**
 * Daftar pesanan: dipakai bersama oleh Pelanggan ("Pesanan Saya") dan Admin ("Kelola Pesanan").
 * Dilengkapi pencarian kode/nama/acara dan filter chip status.
 */
class OrderListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderListBinding
    private val sessionViewModel: SessionViewModel by viewModels { SessionViewModel.Factory }
    private val viewModel: OrderListViewModel by viewModels { OrderListViewModel.Factory }
    private var adapter: OrderAdapter? = null
    private var isAdmin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityOrderListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        binding.rvOrders.layoutManager = LinearLayoutManager(this)
        binding.btnBack.setOnClickListener { finish() }
        binding.btnRetry.setOnClickListener { viewModel.refresh() }
        binding.btnCreate.isVisible = false

        setupStatusChips()

        binding.etSearch.doAfterTextChanged { text ->
            viewModel.onSearchQueryChanged(text?.toString().orEmpty())
        }
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                viewModel.submitSearch(binding.etSearch.text?.toString().orEmpty())
                true
            } else false
        }

        sessionViewModel.session.observe(this) { session ->
            if (session == null) return@observe
            isAdmin = session.role == User.ROLE_ADMIN
            binding.tvTitle.setText(
                if (isAdmin) R.string.order_list_title_admin else R.string.order_list_title_customer
            )
            if (adapter == null) {
                adapter = OrderAdapter(showCustomer = isAdmin) { order ->
                    val intent = Intent(this, OrderDetailActivity::class.java)
                    intent.putExtra(OrderDetailActivity.EXTRA_ORDER_ID, order.id)
                    startActivity(intent)
                }
                binding.rvOrders.adapter = adapter
                (viewModel.orders.value as? Resource.Success)?.let {
                    adapter?.submitList(it.data)
                }
            }
        }

        viewModel.orders.observe(this) { state ->
            binding.progress.isVisible = state is Resource.Loading
            binding.layoutError.isVisible = state is Resource.Error
            binding.rvOrders.isVisible = state is Resource.Success
            binding.tvEmpty.isVisible = state is Resource.Success && state.data.isEmpty()

            when (state) {
                is Resource.Success -> adapter?.submitList(state.data)
                is Resource.Error -> binding.tvError.text = state.message
                Resource.Loading -> Unit
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun setupStatusChips() {
        val group = binding.chipGroupStatus
        group.removeAllViews()
        var firstId = View.NO_ID
        for ((value, label) in OrderRules.STATUS_FILTERS) {
            val chip = layoutInflater.inflate(
                R.layout.item_category_chip,
                group,
                false
            ) as Chip
            chip.id = View.generateViewId()
            chip.text = label
            chip.tag = value
            group.addView(chip)
            if (firstId == View.NO_ID) firstId = chip.id
        }
        if (firstId != View.NO_ID) group.check(firstId)

        group.setOnCheckedStateChangeListener { grp, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: View.NO_ID
            val chip = if (checkedId != View.NO_ID) grp.findViewById<Chip>(checkedId) else null
            viewModel.selectStatus(chip?.tag as? String)
        }
    }
}
