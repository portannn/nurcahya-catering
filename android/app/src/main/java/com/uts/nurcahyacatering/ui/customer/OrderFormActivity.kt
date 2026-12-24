package com.uts.nurcahyacatering.ui.customer

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.data.model.CreateOrderRequest
import com.uts.nurcahyacatering.data.model.Order
import com.uts.nurcahyacatering.data.model.OrderItemRequest
import com.uts.nurcahyacatering.databinding.ActivityOrderFormBinding
import com.uts.nurcahyacatering.databinding.ItemOrderMenuSelectBinding
import com.uts.nurcahyacatering.ui.order.OrderDetailActivity
import com.uts.nurcahyacatering.utils.OrderRules
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.applySystemBarsPadding
import com.uts.nurcahyacatering.utils.toJam
import com.uts.nurcahyacatering.utils.toRupiah
import com.uts.nurcahyacatering.utils.toTanggalIndonesia
import java.util.Calendar
import java.util.Locale

/**
 * Form buat / ubah pesanan pelanggan:
 * - Mode buat: hanya menampilkan menu yang dipilih dari Detail Menu + input jumlah porsi.
 * - Mode ubah: hanya menampilkan menu yang ada pada pesanan tersebut + input jumlah porsi.
 */
class OrderFormActivity : AppCompatActivity() {

    private data class SelectedMenuRow(
        val menuId: Int,
        val name: String,
        val pricePerPortion: Int
    )

    private lateinit var binding: ActivityOrderFormBinding
    private val viewModel: OrderFormViewModel by viewModels { OrderFormViewModel.Factory }

    private var orderId: Int? = null
    private var initialMenuId: Int? = null
    private var selectedServiceType: String = Order.SERVICE_NASI_KOTAK
    private var selectedDate: String = ""
    private var selectedTime: String = ""
    private var displayedItems: List<SelectedMenuRow> = emptyList()
    private val qtyByMenuId = mutableMapOf<Int, Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityOrderFormBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        val idExtra = intent.getIntExtra(EXTRA_ORDER_ID, -1)
        orderId = if (idExtra == -1) null else idExtra
        val initMenuExtra = intent.getIntExtra(EXTRA_INITIAL_MENU_ID, -1)
        initialMenuId = if (initMenuExtra == -1) null else initMenuExtra

        if (orderId == null && initialMenuId == null) {
            Toast.makeText(this, "Pilih menu terlebih dahulu", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.tvTitle.setText(
            if (orderId == null) R.string.order_form_title_create else R.string.order_form_title_edit
        )
        binding.btnSubmit.setText(
            if (orderId == null) R.string.order_submit_create else R.string.order_submit_edit
        )

        binding.btnBack.setOnClickListener { finish() }
        binding.btnPickDate.setOnClickListener { showDatePicker() }
        binding.btnPickTime.setOnClickListener { showTimePicker() }
        binding.btnSubmit.setOnClickListener { submit() }

        setupServiceSpinner()
        updateRuleHint()
        updateSummary()

        viewModel.selectedMenu.observe(this) { state ->
            binding.progressMenus.isVisible = state is Resource.Loading
            when (state) {
                is Resource.Success -> {
                    val menu = state.data
                    displayedItems = listOf(
                        SelectedMenuRow(menu.id, menu.name, menu.pricePerPortion)
                    )
                    if (!qtyByMenuId.containsKey(menu.id)) {
                        qtyByMenuId[menu.id] = OrderRules.ruleFor(selectedServiceType).minPortions
                    }
                    renderMenuInputs()
                    updateSummary()
                }
                is Resource.Error -> showError(state.message)
                Resource.Loading -> Unit
            }
        }

        viewModel.existingOrder.observe(this) { state ->
            binding.progress.isVisible = state is Resource.Loading
            when (state) {
                is Resource.Success -> bindExistingOrder(state.data)
                is Resource.Error -> showError(state.message)
                Resource.Loading -> Unit
            }
        }

        viewModel.submitResult.observe(this) { state ->
            val loading = state is Resource.Loading
            binding.progress.isVisible = loading
            binding.btnSubmit.isEnabled = !loading
            when (state) {
                is Resource.Success -> {
                    val isCreate = orderId == null
                    Toast.makeText(
                        this,
                        if (isCreate) R.string.order_created else R.string.order_updated,
                        Toast.LENGTH_SHORT
                    ).show()
                    if (isCreate) {
                        val intent = Intent(this, OrderDetailActivity::class.java)
                        intent.putExtra(OrderDetailActivity.EXTRA_ORDER_ID, state.data.id)
                        startActivity(intent)
                    }
                    finish()
                }
                is Resource.Error -> showError(state.message)
                Resource.Loading -> binding.tvError.isVisible = false
            }
        }

        if (orderId != null) {
            viewModel.loadOrder(orderId!!)
        } else {
            viewModel.loadSelectedMenu(initialMenuId!!)
        }
    }

    private fun setupServiceSpinner() {
        val labels = OrderRules.SERVICE_OPTIONS.map { it.second }
        binding.spServiceType.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            labels
        )
        binding.spServiceType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, pos: Int, id: Long) {
                selectedServiceType = OrderRules.SERVICE_OPTIONS[pos].first
                updateRuleHint()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun bindExistingOrder(order: Order) {
        val idx = OrderRules.SERVICE_OPTIONS.indexOfFirst { it.first == order.serviceType }
        if (idx >= 0) binding.spServiceType.setSelection(idx)
        selectedServiceType = order.serviceType
        binding.etEventName.setText(order.eventName.orEmpty())
        selectedDate = order.eventDate
        binding.btnPickDate.text = selectedDate.toTanggalIndonesia()
        selectedTime = order.eventTime.toJam()
        binding.btnPickTime.text = selectedTime
        binding.etAddress.setText(order.address)
        binding.etNotes.setText(order.notes.orEmpty())
        binding.swTesFood.isChecked = order.wantsTesFood

        val items = order.items.orEmpty()
        displayedItems = items.map {
            SelectedMenuRow(
                menuId = it.menuId,
                name = it.menuName ?: "Menu #${it.menuId}",
                pricePerPortion = it.price
            )
        }
        qtyByMenuId.clear()
        items.forEach { qtyByMenuId[it.menuId] = it.qty }
        renderMenuInputs()
        updateRuleHint()
        updateSummary()
    }

    private fun renderMenuInputs() {
        binding.containerMenus.removeAllViews()
        for (item in displayedItems) {
            val row = ItemOrderMenuSelectBinding.inflate(layoutInflater, binding.containerMenus, false)
            row.tvMenuName.text = item.name
            row.tvMenuPrice.text = "${item.pricePerPortion.toLong().toRupiah()} / porsi"
            val currentQty = qtyByMenuId[item.menuId] ?: 0
            row.etQty.setText(currentQty.toString())
            row.etQty.doAfterTextChanged { text ->
                val qty = text?.toString()?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                if (qty > 0) qtyByMenuId[item.menuId] = qty else qtyByMenuId.remove(item.menuId)
                updateSummary()
            }
            binding.containerMenus.addView(row.root)
        }
    }

    private fun updateRuleHint() {
        val rule = OrderRules.ruleFor(selectedServiceType)
        binding.tvRuleHint.text = getString(
            R.string.order_rule_hint,
            rule.minPortions,
            rule.minDaysAhead
        )
    }

    private fun updateSummary() {
        val priceMap = displayedItems.associateBy { it.menuId }
        var totalPortions = 0
        var totalPrice = 0L
        for ((menuId, qty) in qtyByMenuId) {
            val item = priceMap[menuId] ?: continue
            totalPortions += qty
            totalPrice += qty.toLong() * item.pricePerPortion.toLong()
        }
        binding.tvSummary.text = getString(
            R.string.order_total_summary,
            totalPortions,
            totalPrice.toRupiah()
        )
    }

    private fun showDatePicker() {
        val cal = Calendar.getInstance()
        val rule = OrderRules.ruleFor(selectedServiceType)
        cal.add(Calendar.DAY_OF_YEAR, rule.minDaysAhead)
        val minMillis = cal.timeInMillis

        val initial = Calendar.getInstance()
        if (selectedDate.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) {
            val parts = selectedDate.split("-").map { it.toInt() }
            initial.set(parts[0], parts[1] - 1, parts[2])
        } else {
            initial.timeInMillis = minMillis
        }

        val dialog = DatePickerDialog(
            this,
            { _, year, month, day ->
                selectedDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                binding.btnPickDate.text = selectedDate.toTanggalIndonesia()
                binding.tvError.isVisible = false
            },
            initial.get(Calendar.YEAR),
            initial.get(Calendar.MONTH),
            initial.get(Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.minDate = minMillis
        dialog.show()
    }

    private fun showTimePicker() {
        val hour = selectedTime.takeIf { it.length >= 5 }?.substring(0, 2)?.toIntOrNull() ?: 9
        val minute = selectedTime.takeIf { it.length >= 5 }?.substring(3, 5)?.toIntOrNull() ?: 0
        TimePickerDialog(
            this,
            { _, h, m ->
                selectedTime = String.format(Locale.US, "%02d:%02d", h, m)
                binding.btnPickTime.text = selectedTime
                binding.tvError.isVisible = false
            },
            hour,
            minute,
            true
        ).show()
    }

    private fun submit() {
        val address = binding.etAddress.text?.toString()?.trim().orEmpty()
        val eventName = binding.etEventName.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        val notes = binding.etNotes.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        val items = qtyByMenuId.entries
            .filter { it.value > 0 }
            .map { OrderItemRequest(menuId = it.key, qty = it.value) }
        val totalPortions = items.sumOf { it.qty }

        val error = OrderRules.validateOrderForm(
            serviceType = selectedServiceType,
            eventDate = selectedDate,
            eventTime = selectedTime,
            address = address,
            totalPortions = totalPortions
        )
        if (error != null) {
            showError(error)
            return
        }

        binding.tvError.isVisible = false
        val request = CreateOrderRequest(
            serviceType = selectedServiceType,
            eventName = eventName,
            eventDate = selectedDate,
            eventTime = selectedTime,
            address = address,
            notes = notes,
            tesFood = if (binding.swTesFood.isChecked) 1 else 0,
            items = items
        )
        viewModel.submit(orderId, request)
    }

    private fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.isVisible = true
    }

    companion object {
        const val EXTRA_ORDER_ID = "order_id"
        const val EXTRA_INITIAL_MENU_ID = "initial_menu_id"
    }
}
