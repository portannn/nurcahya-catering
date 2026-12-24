package com.uts.nurcahyacatering.ui.order

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.bumptech.glide.Glide
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.data.model.Order
import com.uts.nurcahyacatering.data.model.Payment
import com.uts.nurcahyacatering.data.model.User
import com.uts.nurcahyacatering.databinding.ActivityOrderDetailBinding
import com.uts.nurcahyacatering.databinding.ItemOrderDetailItemBinding
import com.uts.nurcahyacatering.ui.auth.SessionViewModel
import com.uts.nurcahyacatering.ui.customer.OrderFormActivity
import com.uts.nurcahyacatering.utils.OrderRules
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.applySystemBarsPadding
import com.uts.nurcahyacatering.utils.toFullImageUrl
import com.uts.nurcahyacatering.utils.toJam
import com.uts.nurcahyacatering.utils.toLabel
import com.uts.nurcahyacatering.utils.toRupiah
import com.uts.nurcahyacatering.utils.toTanggalIndonesia
import java.io.File

/**
 * Detail pesanan untuk Pelanggan (ubah/batalkan, upload bukti transfer)
 * dan Admin (ubah status bertahap / batalkan, verifikasi pembayaran / catat cash).
 */
class OrderDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderDetailBinding
    private val sessionViewModel: SessionViewModel by viewModels { SessionViewModel.Factory }
    private val viewModel: OrderDetailViewModel by viewModels { OrderDetailViewModel.Factory }

    private var orderId: Int = -1
    private var isAdmin = false
    private var currentOrder: Order? = null
    private var currentPayments: List<Payment> = emptyList()
    private var selectedProofUri: Uri? = null

    private val pickProofImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            selectedProofUri = uri
            binding.imgSelectedProof.setImageURI(uri)
            binding.imgSelectedProof.isVisible = true
            binding.btnUploadProof.isVisible = true
        }
    }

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

        binding.btnPickProof.setOnClickListener { pickProofImage.launch("image/*") }
        binding.btnUploadProof.setOnClickListener {
            val uri = selectedProofUri ?: return@setOnClickListener
            val file = uriToFile(uri) ?: return@setOnClickListener
            viewModel.uploadTransferProof(orderId, file)
        }
        binding.btnRecordCash.setOnClickListener {
            val order = currentOrder ?: return@setOnClickListener
            AlertDialog.Builder(this)
                .setMessage(getString(R.string.payment_cash_confirm, order.totalPrice.toLong().toRupiah()))
                .setPositiveButton("Ya") { _, _ -> viewModel.recordCashPayment(orderId) }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
        }
        binding.btnAcceptPayment.setOnClickListener {
            val pending = currentPayments.firstOrNull { it.isPending } ?: return@setOnClickListener
            AlertDialog.Builder(this)
                .setMessage(R.string.payment_accept_confirm)
                .setPositiveButton(R.string.payment_accept) { _, _ ->
                    viewModel.verifyPayment(pending.id, Payment.STATUS_DITERIMA)
                }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
        }
        binding.btnRejectPayment.setOnClickListener {
            val pending = currentPayments.firstOrNull { it.isPending } ?: return@setOnClickListener
            AlertDialog.Builder(this)
                .setMessage(R.string.payment_reject_confirm)
                .setPositiveButton(R.string.payment_reject) { _, _ ->
                    viewModel.verifyPayment(pending.id, Payment.STATUS_DITOLAK)
                }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
        }

        sessionViewModel.session.observe(this) { session ->
            isAdmin = session?.role == User.ROLE_ADMIN
            currentOrder?.let(::bindOrder)
            renderPayments()
        }

        viewModel.order.observe(this) { state ->
            binding.progress.isVisible = state is Resource.Loading
            binding.layoutError.isVisible = state is Resource.Error
            binding.content.isVisible = state is Resource.Success

            when (state) {
                is Resource.Success -> {
                    currentOrder = state.data
                    bindOrder(state.data)
                    renderPayments()
                }
                is Resource.Error -> binding.tvError.text = state.message
                Resource.Loading -> Unit
            }
        }

        viewModel.payments.observe(this) { state ->
            if (state is Resource.Success) {
                currentPayments = state.data
                renderPayments()
            } else if (state is Resource.Error) {
                binding.tvPaymentInfo.text = state.message
            }
        }

        viewModel.paymentActionResult.observe(this) { state ->
            when (state) {
                is Resource.Loading -> binding.progress.isVisible = true
                is Resource.Success -> {
                    binding.progress.isVisible = false
                    selectedProofUri = null
                    binding.imgSelectedProof.isVisible = false
                    binding.btnUploadProof.isVisible = false
                    val msg = when {
                        state.data.method == Payment.METHOD_CASH -> R.string.payment_cash_recorded
                        state.data.isAccepted -> R.string.payment_accepted
                        state.data.isRejected -> R.string.payment_rejected
                        else -> R.string.payment_uploaded
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    viewModel.clearPaymentActionResult()
                    viewModel.loadPayments(orderId)
                }
                is Resource.Error -> {
                    binding.progress.isVisible = false
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                    viewModel.clearPaymentActionResult()
                }
                null -> Unit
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

    private fun renderPayments() = with(binding) {
        val order = currentOrder ?: return@with
        val latest = currentPayments.firstOrNull()
        val hasAccepted = currentPayments.any { it.isAccepted }
        val pending = currentPayments.firstOrNull { it.isPending }
        val isCancelled = order.status == Order.STATUS_DIBATALKAN
        val chosenMethod = order.paymentMethod.ifBlank { Payment.METHOD_TRANSFER }
        val isTransferChosen = chosenMethod == Payment.METHOD_TRANSFER

        if (latest == null) {
            val methodLabel = if (isTransferChosen) getString(R.string.payment_method_transfer)
            else getString(R.string.payment_method_cash)
            tvPaymentInfo.text = "Metode pilihan: $methodLabel\nStatus: ${getString(R.string.payment_empty)}"
            imgPaymentProof.isVisible = false
            Glide.with(imgPaymentProof).clear(imgPaymentProof)
        } else {
            val lines = buildList {
                add("Status: ${latest.status.toLabel()}")
                add("Metode: ${latest.method.toLabel()}")
                add("Nominal: ${latest.amount.toLong().toRupiah()}")
                latest.verifiedByName?.let { add("Diverifikasi oleh: $it") }
                if (latest.isPending && !isAdmin) {
                    add(getString(R.string.payment_waiting_verification))
                }
            }
            tvPaymentInfo.text = lines.joinToString("\n")

            val url = latest.proofImageUrl.toFullImageUrl()
            if (url != null) {
                imgPaymentProof.isVisible = true
                Glide.with(imgPaymentProof)
                    .load(url)
                    .centerCrop()
                    .placeholder(R.drawable.ic_launcher_background)
                    .error(R.drawable.ic_launcher_background)
                    .into(imgPaymentProof)
            } else {
                imgPaymentProof.isVisible = false
                Glide.with(imgPaymentProof).clear(imgPaymentProof)
            }
        }

        val showInstruction = !isCancelled && !hasAccepted && pending == null
        tvPaymentInstruction.isVisible = showInstruction
        if (showInstruction) {
            val totalStr = order.totalPrice.toLong().toRupiah()
            tvPaymentInstruction.text = if (isTransferChosen) {
                getString(R.string.payment_instruction_transfer, totalStr)
            } else {
                getString(R.string.payment_instruction_cash, totalStr)
            }
        }

        layoutUploadProof.isVisible = !isAdmin && isTransferChosen && !isCancelled && !hasAccepted && pending == null
        layoutVerifyPayment.isVisible = isAdmin && pending != null
        btnRecordCash.isVisible = isAdmin && !isCancelled && !hasAccepted && pending == null
    }

    private fun confirmCancel() {
        val code = currentOrder?.orderCode.orEmpty()
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.order_cancel_confirm, code))
            .setPositiveButton(R.string.order_cancel) { _, _ -> viewModel.cancel(orderId) }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun uriToFile(uri: Uri): File? {
        return try {
            val input = contentResolver.openInputStream(uri) ?: return null
            val ext = (contentResolver.getType(uri)?.substringAfterLast('/') ?: "jpg").let {
                if (it == "jpeg") "jpg" else it
            }
            val file = File(cacheDir, "proof_${System.currentTimeMillis()}.$ext")
            file.outputStream().use { out -> input.copyTo(out) }
            input.close()
            file
        } catch (_: Exception) {
            Toast.makeText(this, "Gagal membaca gambar", Toast.LENGTH_SHORT).show()
            null
        }
    }

    companion object {
        const val EXTRA_ORDER_ID = "order_id"
    }
}
