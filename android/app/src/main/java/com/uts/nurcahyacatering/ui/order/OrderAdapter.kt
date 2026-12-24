package com.uts.nurcahyacatering.ui.order

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.data.model.Order
import com.uts.nurcahyacatering.databinding.ItemOrderBinding
import com.uts.nurcahyacatering.utils.toJam
import com.uts.nurcahyacatering.utils.toLabel
import com.uts.nurcahyacatering.utils.toRupiah
import com.uts.nurcahyacatering.utils.toTanggalIndonesia

class OrderAdapter(
    private val showCustomer: Boolean,
    private val onClick: (Order) -> Unit
) : ListAdapter<Order, OrderAdapter.VH>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding, showCustomer, onClick)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    class VH(
        private val binding: ItemOrderBinding,
        private val showCustomer: Boolean,
        private val onClick: (Order) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        private var current: Order? = null

        init {
            binding.root.setOnClickListener { current?.let(onClick) }
        }

        fun bind(order: Order) = with(binding) {
            current = order
            val ctx = root.context
            tvOrderCode.text = order.orderCode
            tvStatus.text = order.status.toLabel()
            tvEventName.text = order.eventName?.takeIf { it.isNotBlank() }
                ?: ctx.getString(R.string.event_no_name)

            tvCustomer.isVisible = showCustomer && !order.customerName.isNullOrBlank()
            tvCustomer.text = listOfNotNull(order.customerName, order.customerPhone)
                .joinToString(" · ")

            tvSchedule.text = "${order.eventDate.toTanggalIndonesia()} · ${order.eventTime.toJam()}"
            tvMenuSummary.isVisible = !order.menuSummary.isNullOrBlank()
            tvMenuSummary.text = order.menuSummary.orEmpty()
            tvServicePortions.text = ctx.getString(
                R.string.event_service,
                order.serviceType.toLabel(),
                order.totalPortions
            )
            tvTotalPrice.text = order.totalPrice.toLong().toRupiah()
        }
    }

    private object Diff : DiffUtil.ItemCallback<Order>() {
        override fun areItemsTheSame(oldItem: Order, newItem: Order) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Order, newItem: Order) = oldItem == newItem
    }
}
