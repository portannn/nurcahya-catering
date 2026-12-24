package com.uts.nurcahyacatering.ui.order

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.data.model.Order
import com.uts.nurcahyacatering.data.model.User
import com.uts.nurcahyacatering.databinding.ActivityOrderDetailBinding
import com.uts.nurcahyacatering.databinding.ItemOrderDetailItemBinding
import com.uts.nurcahyacatering.ui.auth.SessionViewModel
import com.uts.nurcahyacatering.ui.customer.OrderFormActivity
import com.uts.nurcahyacatering.utils.OrderRules
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.applySystemBarsPadding
import com.uts.nurcahyacatering.utils.toJam
import com.uts.nurcahyacatering.utils.toLabel
import com.uts.nurcahyacatering.utils.toRupiah
import com.uts.nurcahyacatering.utils.toTanggalIndonesia

/**
 * Detail pesanan untuk Pelanggan (ubah/batalkan selama menunggu konfirmasi)
 * dan Admin (ubah status bertahap / batalkan).
 */
class OrderDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderDetailBinding
    private val sessionViewModel: SessionViewModel by viewModels { SessionViewModel.Factory }
    private val viewModel: OrderDetailViewModel by viewModels { OrderDetailViewModel.Factory }

    private var orderId: Int = -1
    private var isAdmin = false
    private var currentOrder: Order? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityOrderDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        orderId = intent.getIntExtra(EXTRA_ORDER_ID, -1)
        if (orderId == -1) {
            finish()
            return
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.btnRetry.setOnClickListener { viewModel.load(orderId) }

        binding.btnEdit.setOnClickListener {
            val intent = Intent(this, OrderFormActivity::class.java)
            intent.putExtra(OrderFormActivity.EXTRA_ORDER_ID, orderId)
            startActivity(intent)
        }
        binding.btnCancelCustomer.setOnClickListener { confirmCancel() }
        binding.btnCancelAdmin.setOnClickListener { confirmCancel() }
        binding.btnNextStatus.setOnClickListener {
            val order = currentOrder ?: return@setOnClickListener
            val next = OrderRules.nextAdminStatus(order.status) ?: return@setOnClickListener
            AlertDialog.Builder(this)
                .setMessage(getString(R.string.order_status_confirm, next.toLabel()))
                .setPositiveButton("Ya") { _, _ -> viewModel.updateStatus(orderId, next) }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
        }

        sessionViewModel.session.observe(this) { session ->
            isAdmin = session?.role == User.ROLE_ADMIN
            currentOrder?.let(::bindOrder)
        }

        viewModel.order.observe(this) { state ->
            binding.progress.isVisible = state is Resource.Loading
            binding.layoutError.isVisible = state is Resource.Error
            binding.content.isVisible = state is Resource.Success

            when (state) {
                is Resource.Success -> {
                    currentOrder = state.data
                    bindOrder(state.data)
                }
                is Resource.Error -> binding.tvError.text = state.message
                Resource.Loading -> Unit
            }
        }

        viewModel.cancelResult.observe(this) { state ->
            when (state) {
                is Resource.Loading -> binding.progress.isVisible = true
                is Resource.Success -> {
                    binding.progress.isVisible = false
                    Toast.makeText(this, R.string.order_cancelled, Toast.LENGTH_SHORT).show()
                    viewModel.clearCancelResult()
                    viewModel.load(orderId)
                }
                is Resource.Error -> {
                    binding.progress.isVisible = false
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                    viewModel.clearCancelResult()
                }
                null -> Unit
            }
        }

        viewModel.statusResult.observe(this) { state ->
            when (state) {
                is Resource.Loading -> binding.progress.isVisible = true
                is Resource.Success -> {
                    binding.progress.isVisible = false
                    Toast.makeText(this, R.string.order_status_updated, Toast.LENGTH_SHORT).show()
                    currentOrder = state.data
                    bindOrder(state.data)
                    viewModel.clearStatusResult()
                }
                is Resource.Error -> {
                    binding.progress.isVisible = false
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                    viewModel.clearStatusResult()
                }
                null -> Unit
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.load(orderId)
    }

    private fun bindOrder(order: Order) = with(binding) {
        tvOrderCode.text = order.orderCode
        tvStatus.text = order.status.toLabel()
        tvEventName.text = order.eventName?.takeIf { it.isNotBlank() }
            ?: getString(R.string.event_no_name)

        cardCustomer.isVisible = isAdmin
        if (isAdmin) {
            tvCustomerInfo.text = listOfNotNull(
                order.customerName,
                order.customerPhone,
                order.customerEmail
            ).joinToString("\n")
        }

        tvServiceType.text = "Layanan: ${order.serviceType.toLabel()}"
        tvSchedule.text = "Jadwal: ${order.eventDate.toTanggalIndonesia()} · ${order.eventTime.toJam()}"
        tvAddress.text = "Alamat: ${order.address}"
        tvTesFood.text = "Tes food: ${
            if (order.wantsTesFood) getString(R.string.order_tes_food_yes)
            else getString(R.string.order_tes_food_no)
        }"
        tvNotes.isVisible = !order.notes.isNullOrBlank()
        tvNotes.text = "Catatan: ${order.notes.orEmpty()}"

        containerItems.removeAllViews()
        order.items.orEmpty().forEach { item ->
            val itemBinding = ItemOrderDetailItemBinding.inflate(layoutInflater, containerItems, false)
            itemBinding.tvItemName.text = item.menuName ?: "Menu #${item.menuId}"
            itemBinding.tvItemMeta.text = getString(
                R.string.order_item_qty_price,
                item.qty,
                item.price.toLong().toRupiah()
            )
            itemBinding.tvItemSubtotal.text = (item.qty.toLong() * item.price.toLong()).toRupiah()
            containerItems.addView(itemBinding.root)
        }

        tvTotalSummary.text = getString(
            R.string.order_total_summary,
            order.totalPortions,
            order.totalPrice.toLong().toRupiah()
        )

        layoutCustomerActions.isVisible = !isAdmin && order.canEditOrCancelByCustomer

        val nextStatus = OrderRules.nextAdminStatus(order.status)
        val canAdminCancel = OrderRules.canAdminCancel(order.status)
        layoutAdminActions.isVisible = isAdmin && (nextStatus != null || canAdminCancel)
        btnNextStatus.isVisible = nextStatus != null
        if (nextStatus != null) {
            btnNextStatus.text = "Ubah ke: ${nextStatus.toLabel()}"
        }
        btnCancelAdmin.isVisible = canAdminCancel
    }

    private fun confirmCancel() {
        val code = currentOrder?.orderCode.orEmpty()
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.order_cancel_confirm, code))
            .setPositiveButton(R.string.order_cancel) { _, _ -> viewModel.cancel(orderId) }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    companion object {
        const val EXTRA_ORDER_ID = "order_id"
    }
}
