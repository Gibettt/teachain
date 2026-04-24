package com.example.teh.ui.batchdetail

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.teh.data.model.BatchDto
import com.example.teh.data.model.StepDto
import com.example.teh.data.repository.TraceRepository
import kotlinx.coroutines.launch

data class BatchDetailUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val batch: BatchDto? = null,
    val steps: List<StepDto> = emptyList()
)

class BatchDetailViewModel(
    private val repository: TraceRepository
) : ViewModel() {

    var uiState: BatchDetailUiState by mutableStateOf(BatchDetailUiState())
        private set

    fun load(batchId: String) {
        viewModelScope.launch {
            // Mulai loading
            uiState = uiState.copy(
                loading = true,
                error = null
            )

            try {
                // Ambil data dari /scan/{id} lewat repository
                val scanResult = repository.scanBatch(batchId)

                val batch = scanResult.batch
                val steps = scanResult.steps

                uiState = uiState.copy(
                    loading = false,
                    batch = batch,
                    steps = steps
                )
            } catch (e: Exception) {
                Log.e("BatchDetailViewModel", "Error loading batch detail", e)
                uiState = uiState.copy(
                    loading = false,
                    error = e.message ?: "Terjadi kesalahan saat memuat detail batch"
                )
            }
        }
    }
}
