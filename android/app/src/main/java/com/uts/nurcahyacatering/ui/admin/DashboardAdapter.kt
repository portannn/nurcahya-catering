package com.uts.nurcahyacatering.ui.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import com.google.android.material.color.MaterialColors
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.databinding.ItemDashboardSummaryBinding
import com.uts.nurcahyacatering.databinding.ItemDayHeaderBinding
import com.uts.nurcahyacatering.databinding.ItemEventBinding
import com.uts.nurcahyacatering.databinding.ItemMessageBinding
import com.uts.nurcahyacatering.databinding.ItemMonthNavBinding
import com.uts.nurcahyacatering.utils.toJam
import com.uts.nurcahyacatering.utils.toLabel
import com.uts.nurcahyacatering.utils.toRupiah
import com.uts.nurcahyacatering.utils.toTanggalIndonesia

/**
 * Menampilkan daftar DashboardItem. Tiap jenis baris punya layout sendiri (viewType = id layout).
 * Aksi tombol diteruskan ke Activity lewat lambda.
 */
class DashboardAdapter(
    private val onPreviousMonth: () -> Unit,
    private val onNextMonth: () -> Unit,
    private val onRetry: () -> Unit
) : ListAdapter<DashboardItem, DashboardAdapter.Holder>(Diff) {

    class Holder(val binding: ViewBinding) : RecyclerView.ViewHolder(binding.root)

    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is DashboardItem.Summary -> R.layout.item_dashboard_summary
        is DashboardItem.MonthNav -> R.layout.item_month_nav
        is DashboardItem.DayHeader -> R.layout.item_day_header
        is DashboardItem.Event -> R.layout.item_event
        is DashboardItem.Loading, is DashboardItem.Error, DashboardItem.Empty -> R.layout.item_message
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = when (viewType) {
            R.layout.item_dashboard_summary -> ItemDashboardSummaryBinding.inflate(inflater, parent, false)
            R.layout.item_month_nav -> ItemMonthNavBinding.inflate(inflater, parent, false)
            R.layout.item_day_header -> ItemDayHeaderBinding.inflate(inflater, parent, false)
            R.layout.item_event -> ItemEventBinding.inflate(inflater, parent, false)
            else -> ItemMessageBinding.inflate(inflater, parent, false)
        }
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        when (val item = getItem(position)) {
            is DashboardItem.Summary -> bindSummary(holder.binding as ItemDashboardSummaryBinding, item)
            is DashboardItem.MonthNav -> (holder.binding as ItemMonthNavBinding).apply {
                tvMonth.text = item.month.toLabel()
                btnPrevious.setOnClickListener { onPreviousMonth() }
                btnNext.setOnClickListener { onNextMonth() }
            }
            is DashboardItem.DayHeader -> bindDayHeader(holder.binding as ItemDayHeaderBinding, item)
            is DashboardItem.Event -> bindEvent(holder.binding as ItemEventBinding, item)
            is DashboardItem.Loading -> bindMessage(holder.binding as ItemMessageBinding, loading = true)
            is DashboardItem.Error -> bindMessage(holder.binding as ItemMessageBinding, text = item.message, retry = true)
            DashboardItem.Empty -> (holder.binding as ItemMessageBinding).let {
                bindMessage(it, text = it.root.context.getString(R.string.schedule_empty))
            }
        }
    }

    private fun bindSummary(binding: ItemDashboardSummaryBinding, item: DashboardItem.Summary) = with(binding) {
        val data = item.data
        tvNewOrders.text = data.newOrders.toString()
        tvPendingPayments.text = data.pendingPayments.toString()
        tvEventsThisWeek.text = data.eventsThisWeek.toString()
        tvIncome.text = data.incomeThisMonth.toRupiah()

        // Peringatan bentrok hanya muncul kalau ada tanggal mendatang dengan lebih dari 1 acara
        tvConflictWarning.visibility = if (data.conflictDates.isEmpty()) View.GONE else View.VISIBLE
        tvConflictWarning.text = root.context.getString(
            R.string.conflict_warning,
            data.conflictDates.joinToString("\n") { "• " + it.toTanggalIndonesia() }
        )
    }

    private fun bindDayHeader(binding: ItemDayHeaderBinding, item: DashboardItem.DayHeader) = with(binding) {
        tvDate.text = item.date.toTanggalIndonesia()
        tvCount.text = root.context.getString(
            if (item.hasConflict) R.string.day_conflict else R.string.day_count,
            item.totalEvents
        )
        // Warna teks mengikuti tema (aman untuk mode gelap): merah kalau bentrok
        val colorAttr = if (item.hasConflict) androidx.appcompat.R.attr.colorError
        else com.google.android.material.R.attr.colorOnSurfaceVariant
        tvCount.setTextColor(MaterialColors.getColor(tvCount, colorAttr))
    }

    private fun bindEvent(binding: ItemEventBinding, item: DashboardItem.Event) = with(binding) {
        val event = item.event
        val context = root.context
        tvTime.text = context.getString(R.string.event_time, event.eventTime.toJam(), event.session.toLabel())
        tvStatus.text = event.status.toLabel()
        tvEventName.text = event.eventName?.takeIf { it.isNotBlank() } ?: context.getString(R.string.event_no_name)
        tvCustomer.text = listOfNotNull(event.customerName, event.customerPhone).joinToString(" · ")
        tvService.text = context.getString(R.string.event_service, event.serviceType.toLabel(), event.totalPortions)
        tvMenu.text = event.menuSummary
        tvMenu.visibility = if (event.menuSummary.isNullOrBlank()) View.GONE else View.VISIBLE
        tvAddress.text = event.address
        tvOrderCode.text = event.orderCode
    }

    private fun bindMessage(
        binding: ItemMessageBinding,
        text: String? = null,
        loading: Boolean = false,
        retry: Boolean = false
    ) = with(binding) {
        progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        tvMessage.visibility = if (text == null) View.GONE else View.VISIBLE
        tvMessage.text = text
        btnRetry.visibility = if (retry) View.VISIBLE else View.GONE
        btnRetry.setOnClickListener { onRetry() }
    }

    private object Diff : DiffUtil.ItemCallback<DashboardItem>() {
        override fun areItemsTheSame(oldItem: DashboardItem, newItem: DashboardItem) = oldItem.key == newItem.key
        override fun areContentsTheSame(oldItem: DashboardItem, newItem: DashboardItem) = oldItem == newItem
    }
}
