package com.uts.nurcahyacatering.ui.admin

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.uts.nurcahyacatering.R
import com.uts.nurcahyacatering.databinding.ActivityMenuManageBinding
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.applySystemBarsPadding

class MenuManageActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMenuManageBinding
    private val viewModel: MenuManageViewModel by viewModels { MenuManageViewModel.Factory }
    private lateinit var adapter: MenuAdminAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMenuManageBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        adapter = MenuAdminAdapter(
            onEdit = { menu ->
                val intent = Intent(this, MenuFormActivity::class.java)
                intent.putExtra(MenuFormActivity.EXTRA_MENU_ID, menu.id)
                startActivity(intent)
            },
            onDelete = { menu -> confirmDelete(menu.id, menu.name) }
        )
        binding.rvMenus.layoutManager = LinearLayoutManager(this)
        binding.rvMenus.adapter = adapter

        binding.btnBack.setOnClickListener { finish() }
        binding.btnAdd.setOnClickListener {
            startActivity(Intent(this, MenuFormActivity::class.java))
        }
        binding.btnRetry.setOnClickListener { viewModel.load() }

        viewModel.menus.observe(this) { state ->
            binding.progress.isVisible = state is Resource.Loading
            binding.layoutError.isVisible = state is Resource.Error
            binding.rvMenus.isVisible = state is Resource.Success
            binding.tvEmpty.isVisible = state is Resource.Success && state.data.isEmpty()
            when (state) {
                is Resource.Success -> {
                    val prevList = adapter.currentList
                    val prevFirstId = prevList.firstOrNull()?.id
                    val prevSize = prevList.size
                    adapter.submitList(state.data) {
                        val newFirstId = state.data.firstOrNull()?.id
                        if (prevSize > 0 && state.data.size > prevSize && newFirstId != prevFirstId) {
                            binding.rvMenus.scrollToPosition(0)
                        }
                    }
                }
                is Resource.Error -> binding.tvError.text = state.message
                Resource.Loading -> Unit
            }
        }

        viewModel.deleteResult.observe(this) { state ->
            when (state) {
                is Resource.Loading -> binding.progress.isVisible = true
                is Resource.Success -> {
                    binding.progress.isVisible = false
                    Toast.makeText(this, R.string.menu_deleted, Toast.LENGTH_SHORT).show()
                    viewModel.clearDeleteResult()
                    viewModel.load()
                }
                is Resource.Error -> {
                    binding.progress.isVisible = false
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                    viewModel.clearDeleteResult()
                }
                null -> Unit
            }
        }
    }

    // Muat daftar saat layar dibuka maupun saat kembali dari form tambah/ubah menu
    override fun onResume() {
        super.onResume()
        viewModel.load()
    }

    private fun confirmDelete(id: Int, name: String) {
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.menu_delete_confirm, name))
            .setPositiveButton(R.string.menu_delete) { _, _ -> viewModel.delete(id) }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }
}
