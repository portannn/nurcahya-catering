package com.uts.nurcahyacatering.ui.customer

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.bumptech.glide.Glide
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.databinding.ActivityMenuDetailBinding
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.applySystemBarsPadding
import com.uts.nurcahyacatering.utils.toFullImageUrl
import java.text.NumberFormat
import java.util.Locale

class MenuDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMenuDetailBinding
    private val viewModel: MenuDetailViewModel by viewModels { MenuDetailViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMenuDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        val id = intent.getIntExtra(EXTRA_MENU_ID, -1)
        if (id == -1) {
            finish()
            return
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.btnRetry.setOnClickListener { viewModel.load(id) }

        viewModel.menu.observe(this) { state ->
            binding.progress.isVisible = state is Resource.Loading
            binding.layoutError.isVisible = state is Resource.Error
            binding.content.isVisible = state is Resource.Success

            when (state) {
                is Resource.Success -> {
                    val menu = state.data
                    binding.tvName.text = menu.name
                    binding.tvCategory.text = menu.categoryName ?: "-"
                    val price = NumberFormat.getInstance(Locale("id", "ID")).format(menu.pricePerPortion)
                    binding.tvPrice.text = getString(R.string.menu_price_format, price)
                    binding.tvDescription.text = menu.description?.ifBlank { "-" } ?: "-"
                    binding.tvStatus.text = if (menu.available) getString(R.string.menu_form_available) else getString(R.string.menu_unavailable)
                    binding.btnOrderThisMenu.isVisible = menu.available
                    binding.btnOrderThisMenu.setOnClickListener {
                        val intent = Intent(this, OrderFormActivity::class.java)
                        intent.putExtra(OrderFormActivity.EXTRA_INITIAL_MENU_ID, menu.id)
                        startActivity(intent)
                    }
                    val url = menu.imageUrl.toFullImageUrl()
                    if (url != null) {
                        Glide.with(this).load(url).centerCrop().placeholder(R.drawable.ic_launcher_background).into(binding.imgMenu)
                    } else {
                        binding.imgMenu.setImageResource(R.drawable.ic_launcher_background)
                    }
                }
                is Resource.Error -> binding.tvError.text = state.message
                Resource.Loading -> Unit
            }
        }

        viewModel.load(id)
    }

    companion object {
        const val EXTRA_MENU_ID = "menu_id"
    }
}
