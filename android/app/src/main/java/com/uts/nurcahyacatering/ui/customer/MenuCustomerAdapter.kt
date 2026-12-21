package com.uts.nurcahyacatering.ui.customer

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.data.model.Menu
import com.uts.nurcahyacatering.utils.toFullImageUrl
import java.text.NumberFormat
import java.util.Locale

class MenuCustomerAdapter(
    private val onClick: (Menu) -> Unit
) : ListAdapter<Menu, MenuCustomerAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_menu_customer, parent, false)
        return VH(view, onClick)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    class VH(itemView: View, private val onClick: (Menu) -> Unit) : RecyclerView.ViewHolder(itemView) {
        private val img: ImageView = itemView.findViewById(R.id.imgMenu)
        private val tvName: TextView = itemView.findViewById(R.id.tvName)
        private val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private var current: Menu? = null

        init {
            itemView.setOnClickListener { current?.let(onClick) }
        }

        fun bind(item: Menu) {
            current = item
            tvName.text = item.name
            tvCategory.text = item.categoryName ?: "-"
            val price = NumberFormat.getInstance(Locale("id", "ID")).format(item.pricePerPortion)
            tvPrice.text = itemView.context.getString(R.string.menu_price_format, price)
            tvStatus.text = if (item.available) "" else itemView.context.getString(R.string.menu_unavailable)
            tvStatus.visibility = if (item.available) View.GONE else View.VISIBLE

            val url = item.imageUrl.toFullImageUrl()
            if (url != null) {
                Glide.with(img)
                    .load(url)
                    .centerCrop()
                    .placeholder(R.drawable.ic_launcher_background)
                    .error(R.drawable.ic_launcher_background)
                    .into(img)
            } else {
                Glide.with(img).clear(img)
                img.setImageResource(R.drawable.ic_launcher_background)
            }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Menu>() {
            override fun areItemsTheSame(oldItem: Menu, newItem: Menu) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Menu, newItem: Menu) = oldItem == newItem
        }
    }
}
