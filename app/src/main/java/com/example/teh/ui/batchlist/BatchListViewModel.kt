package com.example.teh.ui.batchlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.teh.data.model.BatchDto
import com.example.teh.data.repository.TraceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BatchListUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val batches: List<BatchListItemUi> = emptyList()
)

class BatchListViewModel(
    private val repository: TraceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BatchListUiState())
    val uiState: StateFlow<BatchListUiState> = _uiState

    init {
        loadBatches()
    }

    fun loadBatches() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null
                )
            }

            try {
                val list: List<BatchDto> = repository.getBatches()

                val mapped = list.map { dto ->
                    BatchListItemUi(
                        id = dto.id,
                        code = dto.id.takeLast(6).uppercase(),
                        status = dto.status ?: "Unknown",
                        origin = dto.owner ?: "-",
                        lastUpdated = "Block #${dto.createdBlock ?: "-"}"
                    )
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        batches = mapped
                    )
                }

            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Gagal memuat data"
                    )
                }
            }
        }
    }
}
