package com.uts.nurcahyacatering.ui.customer

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.data.model.CreateOrderRequest
import com.uts.nurcahyacatering.data.model.Menu
import com.uts.nurcahyacatering.data.model.Order
import com.uts.nurcahyacatering.data.model.OrderItemRequest
import com.uts.nurcahyacatering.data.model.Payment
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
 * - Mode ubah: hanya menampilkan menu utama yang ada pada pesanan tersebut + pilihan add-ons.
 * - Jenis layanan & add-ons menyesuaikan kategori menu (add-ons khusus Paket Nasi Kotak).
 */
class OrderFormActivity : AppCompatActivity() {

    private data class SelectedMenuRow(
        val menuId: Int,
        val name: String,
        val pricePerPortion: Int,
        val categoryName: String? = null
    )

    private lateinit var binding: ActivityOrderFormBinding
    private val viewModel: OrderFormViewModel by viewModels { OrderFormViewModel.Factory }

    private var orderId: Int? = null
    private var initialMenuId: Int? = null
    private var serviceOptions: List<Pair<String, String>> = OrderRules.SERVICE_OPTIONS
    private var selectedServiceType: String = Order.SERVICE_NASI_KOTAK
    private var isNasiKotakMenu: Boolean = false
    private var selectedDate: String = ""
    private var selectedTime: String = ""
    private var displayedItems: List<SelectedMenuRow> = emptyList()
    private val qtyByMenuId = mutableMapOf<Int, Int>()
    private var availableAddons: List<Menu> = emptyList()
    private val selectedAddonIds = mutableSetOf<Int>()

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

        setupServiceSpinner(OrderRules.SERVICE_OPTIONS, selectedServiceType)
        updateRuleHint()
        updateSummary()

        viewModel.selectedMenu.observe(this) { state ->
            binding.progressMenus.isVisible = state is Resource.Loading
            when (state) {
                is Resource.Success -> {
                    val menu = state.data
                    displayedItems = listOf(
                        SelectedMenuRow(menu.id, menu.name, menu.pricePerPortion, menu.categoryName)
                    )
                    applyMenuCategoryRules(menu.categoryName)
                    if (!qtyByMenuId.containsKey(menu.id)) {
                        qtyByMenuId[menu.id] = OrderRules.ruleFor(selectedServiceType).minPortions
                    }
                    renderMenuInputs()
                    renderAddonCheckboxes()
                    updateRuleHint()
                    updateSummary()
                }
                is Resource.Error -> showError(state.message)
                Resource.Loading -> Unit
            }
        }

        viewModel.addons.observe(this) { addons ->
            availableAddons = addons
            renderAddonCheckboxes()
            updateSummary()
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

        viewModel.loadAddons()
        if (orderId != null) {
            viewModel.loadOrder(orderId!!)
        } else {
            viewModel.loadSelectedMenu(initialMenuId!!)
        }
    }

    private fun applyMenuCategoryRules(categoryName: String?, preferredServiceType: String? = null) {
        val cat = categoryName.orEmpty().lowercase(Locale.ROOT)
        val options = when {
            cat.contains("nasi kotak") -> {
                isNasiKotakMenu = true
                OrderRules.SERVICE_OPTIONS.filter { it.first == Order.SERVICE_NASI_KOTAK }
            }
            cat.contains("prasmanan") -> {
                isNasiKotakMenu = false
                selectedAddonIds.clear()
                OrderRules.SERVICE_OPTIONS.filter { it.first != Order.SERVICE_NASI_KOTAK }
            }
            else -> {
                isNasiKotakMenu = preferredServiceType == Order.SERVICE_NASI_KOTAK
                if (!isNasiKotakMenu) selectedAddonIds.clear()
                OrderRules.SERVICE_OPTIONS
            }
        }
        val target = preferredServiceType?.takeIf { pref -> options.any { it.first == pref } }
            ?: options.first().first
        setupServiceSpinner(options, target)
    }

    private fun setupServiceSpinner(options: List<Pair<String, String>>, defaultValue: String) {
        serviceOptions = options
        selectedServiceType = defaultValue
        val labels = options.map { it.second }
        binding.spServiceType.onItemSelectedListener = null
        binding.spServiceType.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            labels
        )
        val idx = options.indexOfFirst { it.first == defaultValue }.coerceAtLeast(0)
        binding.spServiceType.setSelection(idx)
        binding.spServiceType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, pos: Int, id: Long) {
                selectedServiceType = serviceOptions[pos].first
                if (selectedServiceType != Order.SERVICE_NASI_KOTAK) {
                    selectedAddonIds.clear()
                }
                updateRuleHint()
                renderAddonCheckboxes()
                updateSummary()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun bindExistingOrder(order: Order) {
        val allItems = order.items.orEmpty()
        val mainItems = allItems.filterNot { it.isAddon }
        val addonItems = allItems.filter { it.isAddon }

        displayedItems = mainItems.map {
            SelectedMenuRow(
                menuId = it.menuId,
                name = it.menuName ?: "Menu #${it.menuId}",
                pricePerPortion = it.price,
                categoryName = it.categoryName
            )
        }
        applyMenuCategoryRules(mainItems.firstOrNull()?.categoryName, order.serviceType)

        binding.etEventName.setText(order.eventName.orEmpty())
        selectedDate = order.eventDate
        binding.btnPickDate.text = selectedDate.toTanggalIndonesia()
        selectedTime = order.eventTime.toJam()
        binding.btnPickTime.text = selectedTime
        binding.etAddress.setText(order.address)
        binding.etNotes.setText(order.notes.orEmpty())
        binding.swTesFood.isChecked = order.wantsTesFood
        if (order.paymentMethod == Payment.METHOD_CASH) {
            binding.rbCash.isChecked = true
        } else {
            binding.rbTransfer.isChecked = true
        }

        qtyByMenuId.clear()
        mainItems.forEach { qtyByMenuId[it.menuId] = it.qty }
        selectedAddonIds.clear()
        if (isNasiKotakMenu) {
            addonItems.forEach { selectedAddonIds.add(it.menuId) }
        }

        renderMenuInputs()
        renderAddonCheckboxes()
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

    private fun renderAddonCheckboxes() {
        val showAddons = isNasiKotakMenu &&
            selectedServiceType == Order.SERVICE_NASI_KOTAK &&
            availableAddons.isNotEmpty()
        binding.layoutAddons.isVisible = showAddons
        binding.containerAddons.removeAllViews()
        if (!showAddons) return

        for (addon in availableAddons) {
            val cb = CheckBox(this).apply {
                text = "${addon.name} (+${addon.pricePerPortion.toLong().toRupiah()} / porsi)"
                isChecked = selectedAddonIds.contains(addon.id)
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selectedAddonIds.add(addon.id)
                    else selectedAddonIds.remove(addon.id)
                    updateSummary()
                }
            }
            binding.containerAddons.addView(cb)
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

        if (isNasiKotakMenu && selectedServiceType == Order.SERVICE_NASI_KOTAK && totalPortions > 0) {
            val addonPerPortion = availableAddons
                .filter { selectedAddonIds.contains(it.id) }
                .sumOf { it.pricePerPortion.toLong() }
            totalPrice += addonPerPortion * totalPortions.toLong()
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
        val mainItems = qtyByMenuId.entries
            .filter { it.value > 0 }
            .map { OrderItemRequest(menuId = it.key, qty = it.value) }
        val totalPortions = mainItems.sumOf { it.qty }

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

        val allItems = buildList {
            addAll(mainItems)
            if (isNasiKotakMenu && selectedServiceType == Order.SERVICE_NASI_KOTAK) {
                for (addon in availableAddons) {
                    if (selectedAddonIds.contains(addon.id)) {
                        add(OrderItemRequest(menuId = addon.id, qty = totalPortions))
                    }
                }
            }
        }

        val paymentMethod = if (binding.rbCash.isChecked) Payment.METHOD_CASH else Payment.METHOD_TRANSFER
        binding.tvError.isVisible = false
        val request = CreateOrderRequest(
            serviceType = selectedServiceType,
            eventName = eventName,
            eventDate = selectedDate,
            eventTime = selectedTime,
            address = address,
            notes = notes,
            tesFood = if (binding.swTesFood.isChecked) 1 else 0,
            paymentMethod = paymentMethod,
            items = allItems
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
