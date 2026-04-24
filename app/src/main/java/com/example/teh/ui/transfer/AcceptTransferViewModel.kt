package com.example.teh.ui.transfer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.teh.data.model.AcceptTransferRequest
import com.example.teh.data.remote.api.ApiClient
import com.example.teh.data.remote.api.TraceabilityApi
import kotlinx.coroutines.launch

class AcceptTransferViewModel(
    private val api: TraceabilityApi = ApiClient.api
) : ViewModel() {

    var loading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)
    var successMessage by mutableStateOf<String?>(null)
    var incoming by mutableStateOf<List<TraceabilityApi.IncomingTransfer>>(emptyList())
        private set

    fun loadTransfers(address: String) {
        viewModelScope.launch {
            loading = true
            errorMessage = null
            try {
                val res = api.getIncomingTransfers(address)
                incoming = res.incoming
            } catch (e: Exception) {
                errorMessage = e.message ?: "Gagal ambil transfer masuk"
            } finally {
                loading = false
            }
        }
    }

    fun acceptTransfer(
        transferId: String,
        onAccepted: () -> Unit
    ) {
        viewModelScope.launch {
            loading = true
            errorMessage = null
            successMessage = null
            try {
                val body = AcceptTransferRequest(transferId = transferId)
                val res = api.acceptTransfer(body)

                if (res.success) {
                    successMessage = "Transfer berhasil diterima"

                    // hapus dari list lokal supaya notifnya hilang
                    incoming = incoming.filter { it.transferId != transferId }

                    onAccepted()
                } else {
                    errorMessage = res.message ?: "Gagal terima transfer"
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "Gagal terima transfer"
            } finally {
                loading = false
            }
        }
    }
}

