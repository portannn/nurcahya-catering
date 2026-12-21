package com.uts.nurcahyacatering.ui.admin

import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.bumptech.glide.Glide
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.data.model.Category
import com.uts.nurcahyacatering.data.model.Menu
import com.uts.nurcahyacatering.databinding.ActivityMenuFormBinding
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.applySystemBarsPadding
import com.uts.nurcahyacatering.utils.toFullImageUrl
import java.io.File

class MenuFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMenuFormBinding
    private val viewModel: MenuFormViewModel by viewModels { MenuFormViewModel.Factory }

    private var menuId: Int? = null
    private var categories: List<Category> = emptyList()
    private var selectedImageUri: Uri? = null
    private var existingMenu: Menu? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            binding.imgPreview.setImageURI(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMenuFormBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        val id = intent.getIntExtra(EXTRA_MENU_ID, -1)
        menuId = if (id == -1) null else id

        binding.tvTitle.text = if (menuId == null) getString(R.string.menu_add) else getString(R.string.menu_edit)
        binding.btnBack.setOnClickListener { finish() }
        binding.btnPickImage.setOnClickListener { pickImage.launch("image/*") }
        binding.btnSave.setOnClickListener { submit() }

        viewModel.categories.observe(this) { state ->
            when (state) {
                is Resource.Success -> {
                    categories = state.data
                    val names = state.data.map { it.name }
                    binding.spCategory.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
                    // kalau edit dan data menu sudah ada, set selection
                    existingMenu?.let { selectCategory(it.categoryId) }
                }
                is Resource.Error -> Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                Resource.Loading -> Unit
            }
        }

        viewModel.menu.observe(this) { state ->
            when (state) {
                is Resource.Loading -> binding.progress.isVisible = true
                is Resource.Error -> {
                    binding.progress.isVisible = false
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                }
                is Resource.Success -> {
                    binding.progress.isVisible = false
                    bindMenu(state.data)
                }
            }
        }

        viewModel.saveResult.observe(this) { state ->
            binding.progress.isVisible = state is Resource.Loading
            binding.btnSave.isEnabled = state !is Resource.Loading
            when (state) {
                is Resource.Success -> {
                    Toast.makeText(this, R.string.menu_saved, Toast.LENGTH_SHORT).show()
                    finish()
                }
                is Resource.Error -> Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                Resource.Loading -> Unit
            }
        }

        viewModel.loadCategories()
        menuId?.let { viewModel.loadMenu(it) }
    }

    private fun bindMenu(menu: Menu) {
        existingMenu = menu
        binding.etName.setText(menu.name)
        binding.etPrice.setText(menu.pricePerPortion.toString())
        binding.etDescription.setText(menu.description ?: "")
        binding.swAvailable.isChecked = menu.available
        val url = menu.imageUrl.toFullImageUrl()
        if (url != null) {
            Glide.with(this).load(url).centerCrop().placeholder(R.drawable.ic_launcher_background).into(binding.imgPreview)
        }
        selectCategory(menu.categoryId)
    }

    private fun selectCategory(categoryId: Int) {
        val idx = categories.indexOfFirst { it.id == categoryId }
        if (idx >= 0) binding.spCategory.setSelection(idx)
    }

    private fun submit() {
        val name = binding.etName.text?.toString()?.trim().orEmpty()
        val priceStr = binding.etPrice.text?.toString()?.trim().orEmpty()
        val desc = binding.etDescription.text?.toString()?.trim()
        val available = binding.swAvailable.isChecked

        if (name.isBlank()) { binding.etName.error = "Nama menu wajib diisi"; return }
        val price = priceStr.toIntOrNull()
        if (price == null || price < 0) { binding.etPrice.error = "Harga tidak valid"; return }
        if (categories.isEmpty()) { Toast.makeText(this, "Kategori belum dimuat", Toast.LENGTH_SHORT).show(); return }

        val categoryId = categories[binding.spCategory.selectedItemPosition].id
        val imageFile = selectedImageUri?.let { uriToFile(it) }

        viewModel.save(menuId, name, categoryId, price, desc, available, imageFile)
    }

    private fun uriToFile(uri: Uri): File? {
        return try {
            val input = contentResolver.openInputStream(uri) ?: return null
            val ext = (contentResolver.getType(uri)?.substringAfterLast('/') ?: "jpg").let {
                if (it == "jpeg") "jpg" else it
            }
            val file = File(cacheDir, "upload_${System.currentTimeMillis()}.$ext")
            file.outputStream().use { out -> input.copyTo(out) }
            input.close()
            file
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal membaca gambar", Toast.LENGTH_SHORT).show()
            null
        }
    }

    companion object {
        const val EXTRA_MENU_ID = "menu_id"
    }
}
