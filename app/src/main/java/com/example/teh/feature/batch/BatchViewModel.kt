package com.example.teh.feature.batch

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.teh.data.model.ProposeTransferRequest
import com.example.teh.data.model.ScanResponse
import com.example.teh.data.remote.api.TraceabilityApi
import com.example.teh.data.remote.dto.AddStepRequest
import com.example.teh.data.remote.dto.CreateBatchRequest
import com.example.teh.onchain.ReownOnchainGateway
import com.example.teh.util.uriToMultipart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// ======================= UI STATE UNTUK STEP / SCAN =======================

data class BatchUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null,
    val scanResult: ScanResponse? = null,
)

// ======================= UI STATE UNTUK CREATE BATCH =======================

data class TransferUiState(
    val isLoading: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null,
)

sealed class CreateBatchUiState {
    object Idle : CreateBatchUiState()
    object Loading : CreateBatchUiState()
    data class Success(val txHash: String) : CreateBatchUiState()
    data class Error(val message: String) : CreateBatchUiState()
}

// ======================= VIEWMODEL =======================

class BatchViewModel(
    private val api: TraceabilityApi,
    private val onchainGateway: ReownOnchainGateway
) : ViewModel() {

    private val _uiState = MutableStateFlow(BatchUiState())
    val uiState: StateFlow<BatchUiState> = _uiState

    var createState by mutableStateOf<CreateBatchUiState>(CreateBatchUiState.Idle)
        private set

    var transferState by mutableStateOf(TransferUiState())
        private set

    // CREATE LOT/BATCH
    fun createBatch(
        lotId: String,
        cid: String?,
        quantityText: String,
        parentIdsText: String
    ) {
        viewModelScope.launch {
            createState = CreateBatchUiState.Loading

            try {
                // quantity dari TextField → Long, default 1
                val quantity = quantityText.toLongOrNull() ?: 1L

                // parentIds dari text, dipisah koma
                val parentIds = parentIdsText
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }

                val body = CreateBatchRequest(
                    lotId = lotId,
                    quantity = quantity,
                    cid = cid,
                    parentIds = parentIds
                )

                val resp = api.createBatch(body)

                if (resp.success != true) {
                    throw IllegalStateException(resp.message ?: "Gagal membuat lot")
                }

                val txHash = resp.data?.txHash ?: "-"
                createState = CreateBatchUiState.Success(txHash)
            } catch (e: Exception) {
                createState = CreateBatchUiState.Error(
                    e.message ?: "Terjadi kesalahan saat create lot"
                )
            }
        }
    }

    //ProcessLot
    fun processLotManual(
        oldLotId: String,
        processName: String,
        newLotId: String?,
        quantityText: String,
        ipfsHash: String?,
        isFinalStep: Boolean
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                error = null,
                successMessage = null
            )

            try {
                if (oldLotId.isBlank()) {
                    throw IllegalArgumentException("Old lot ID wajib diisi")
                }
                if (processName.isBlank()) {
                    throw IllegalArgumentException("Nama proses wajib diisi")
                }

                val quantity = quantityText.toLongOrNull() ?: 1L

                val body = AddStepRequest(
                    stepType = processName,
                    cid = ipfsHash,
                    ts = System.currentTimeMillis(),
                    newLotId = newLotId,
                    quantity = quantity.toString(),   // diubah ke String
                    isFinalStep = isFinalStep,
                )

                val resp = api.addStep(oldLotId, body)
                val txHash = resp.data?.txHash ?: "-"

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    successMessage = "Berhasil processLot. Tx: $txHash"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Terjadi kesalahan"
                )
            }
        }
    }



    // ADD STEP (masih sama seperti sebelumnya)
    fun addStep(
        context: Context,
        batchId: String,
        stepType: String,
        ts: Long,
        imageUri: Uri?
    ) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(
                    isLoading = true,
                    error = null,
                    successMessage = null
                )

                var cid: String? = null
                if (imageUri != null) {
                    val part = uriToMultipart(context, imageUri)
                    val res = api.pinToIpfs(part)
                    cid = res.cid
                }

                val body = AddStepRequest(
                    stepType = stepType,
                    cid = cid,
                    ts = ts
                )

                val response = api.addStep(batchId, body)
                val txHash = response.data?.txHash ?: "-"

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    successMessage = "Step berhasil ditambahkan, tx: $txHash"
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Terjadi kesalahan"
                )
            }
        }
    }



    //Transferrr
    fun proposeTransfer(
        transferId: String,
        lotId: String,
        to: String
    ) {
        viewModelScope.launch {
            transferState = transferState.copy(
                isLoading = true,
                errorMessage = null,
                successMessage = null
            )

            try {
                val body = ProposeTransferRequest(
                    transferId = transferId,
                    lotId = lotId,
                    to = to
                )

                val resp = api.proposeTransfer(body)

                if (resp.success != true) {
                    throw IllegalStateException(resp.message ?: "Gagal propose transfer")
                }

                val txHash = resp.data?.txHash ?: "-"

                transferState = transferState.copy(
                    isLoading = false,
                    successMessage = "Transfer berhasil diusulkan. Tx: $txHash"
                )
            } catch (e: Exception) {
                transferState = transferState.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Terjadi kesalahan"
                )
            }
        }
    }

    // SCAN BATCH (kalau ScanViewModel sudah dipakai penuh, ini boleh dihapus nanti)
    fun scanBatch(batchId: String) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(
                    isLoading = true,
                    error = null,
                    scanResult = null
                )

                val response = api.scanBatch(batchId)
                val result = response.data

                if (result != null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        scanResult = result
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Data scan kosong"
                    )
                }

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Gagal mengambil data scan"
                )
            }
        }
    }
}
