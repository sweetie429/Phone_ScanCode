package com.smartscan.ime.history

import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.smartscan.ime.R
import com.smartscan.ime.appContainer
import com.smartscan.ime.databinding.ActivityHistoryBinding
import com.smartscan.ime.util.TimeFormatter
import java.io.OutputStreamWriter
import kotlinx.coroutines.launch

class HistoryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHistoryBinding
    private lateinit var adapter: HistoryAdapter
    private var currentItems: List<HistoryEntity> = emptyList()

    private val viewModel: HistoryViewModel by viewModels {
        HistoryViewModel.Factory(appContainer.historyRepository, appContainer.settingsRepository)
    }

    private val exportDocument = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            writeCsv(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = HistoryAdapter { item -> viewModel.delete(item) }
        binding.historyList.layoutManager = LinearLayoutManager(this)
        binding.historyList.adapter = adapter

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_export_csv -> {
                    exportDocument.launch("smart_scan_history.csv")
                    true
                }
                R.id.action_clear_all -> {
                    confirmClear()
                    true
                }
                else -> false
            }
        }
        binding.searchInput.doAfterTextChanged {
            viewModel.setQuery(it.toString())
        }

        observeState()
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    currentItems = state.items
                    adapter.submitList(state.items)
                    binding.emptyText.alpha = if (state.items.isEmpty()) 1f else 0f
                }
            }
        }
    }

    private fun confirmClear() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.clear_history)
            .setMessage(R.string.clear_history_message)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.clear) { _, _ -> viewModel.clear() }
            .show()
    }

    private fun writeCsv(uri: Uri) {
        contentResolver.openOutputStream(uri)?.use { stream ->
            OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
                writer.appendLine("content,format,time")
                currentItems.forEach { item ->
                    writer.appendLine(
                        listOf(
                            item.content,
                            item.format,
                            TimeFormatter.format(item.timestamp)
                        ).joinToString(",") { it.csvEscaped() }
                    )
                }
            }
        }
        Snackbar.make(binding.root, R.string.export_complete, Snackbar.LENGTH_SHORT).show()
    }

    private fun String.csvEscaped(): String {
        return "\"" + replace("\"", "\"\"") + "\""
    }
}
