package com.uts.nurcahyacatering.ui.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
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

class MenuAdminAdapter(
    private val onEdit: (Menu) -> Unit,
    private val onDelete: (Menu) -> Unit
) : ListAdapter<Menu, MenuAdminAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_menu_admin, parent, false)
        return VH(view, onEdit, onDelete)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    class VH(itemView: View, private val onEdit: (Menu) -> Unit, private val onDelete: (Menu) -> Unit) : RecyclerView.ViewHolder(itemView) {
        private val img: ImageView = itemView.findViewById(R.id.imgMenu)
        private val tvName: TextView = itemView.findViewById(R.id.tvName)
        private val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val btnEdit: Button = itemView.findViewById(R.id.btnEdit)
        private val btnDelete: Button = itemView.findViewById(R.id.btnDelete)

        fun bind(item: Menu) {
            tvName.text = item.name
            tvCategory.text = item.categoryName ?: "-"
            val price = NumberFormat.getInstance(Locale("id", "ID")).format(item.pricePerPortion)
            tvPrice.text = itemView.context.getString(R.string.menu_price_format, price)
            tvStatus.text = if (item.available) itemView.context.getString(R.string.menu_form_available) else itemView.context.getString(R.string.menu_unavailable)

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

            btnEdit.setOnClickListener { onEdit(item) }
            btnDelete.setOnClickListener { onDelete(item) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Menu>() {
            override fun areItemsTheSame(oldItem: Menu, newItem: Menu) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Menu, newItem: Menu) = oldItem == newItem
        }
    }
}
