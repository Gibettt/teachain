package com.example.teh.ui.scan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.teh.data.model.ScanResponse
import com.example.teh.data.repository.TraceRepository
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.net.UnknownHostException

sealed class ScanUiState {
    object Idle : ScanUiState()
    object Loading : ScanUiState()
    data class Success(
        val data: ScanResponse,
        val fromCache: Boolean
    ) : ScanUiState()
    data class Error(val message: String) : ScanUiState()
}

class ScanViewModel(
    private val repository: TraceRepository
) : ViewModel() {

    var uiState: ScanUiState by mutableStateOf<ScanUiState>(ScanUiState.Idle)
        private set

    fun scan(batchId: String) {
        if (batchId.isBlank()) return

        viewModelScope.launch {
            uiState = ScanUiState.Loading
            try {
                val result = repository.scanBatchWithSource(batchId)

                uiState = ScanUiState.Success(
                    data = result.data,
                    fromCache = result.fromCache
                )
            } catch (e: Exception) {
                val msg = when (e) {
                    is UnknownHostException,
                    is IOException -> "Tidak dapat terhubung ke server. Periksa koneksi internet, lalu coba lagi."
                    is HttpException -> when (e.code()) {
                        404 -> "Batch dengan ID $batchId tidak ditemukan."
                        else -> "Server error (${e.code()}). Coba lagi nanti."
                    }
                    is IllegalStateException -> e.message ?: "Terjadi kesalahan saat memuat data."
                    else -> "Terjadi kesalahan: ${e.message ?: "tidak diketahui"}"
                }

                uiState = ScanUiState.Error(msg)
            }
        }
    }
}
