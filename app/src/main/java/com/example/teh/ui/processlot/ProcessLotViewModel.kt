package com.example.teh.ui.processlot

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.teh.data.remote.api.ApiClient
import com.example.teh.data.remote.api.TraceabilityApi
import com.example.teh.data.remote.dto.AddStepRequest
import com.example.teh.data.remote.dto.ApiResponseDto
import com.example.teh.data.remote.dto.TxDataDto
import com.example.teh.data.model.ProposeTransferRequest
import kotlinx.coroutines.launch

class ProcessLotViewModel(
    private val api: TraceabilityApi = ApiClient.api
) : ViewModel() {

    var loading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var txHash by mutableStateOf<String?>(null)
        private set

    // lot hasil processLot terakhir (dipakai untuk propose transfer)
    var lastProcessedLotId by mutableStateOf<String?>(null)
        private set
    // tx hash untuk transfer
    var transferTxHash by mutableStateOf<String?>(null)
        private set

    fun processLot(
        processName: String,
        oldLotIdsRaw: String,
        newLotIdInput: String,
        newQuantity: String,
        ipfsHash: String?,
        isFinal: Boolean
    ) {
        viewModelScope.launch {
            try {
                loading = true
                errorMessage = null
                txHash = null
                transferTxHash = null

                // pecah oldLotIds
                val oldLotIds = oldLotIdsRaw.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }

                if (oldLotIds.isEmpty()) {
                    errorMessage = "oldLotIds wajib diisi (contoh: LLOT-1 atau L1,L2)"
                    return@launch
                }

                val mainLotId = oldLotIds.first()
                val finalNewLotId =
                    if (newLotIdInput.isBlank()) mainLotId else newLotIdInput

                val qtyLong = newQuantity.toLongOrNull()
                if (qtyLong == null) {
                    errorMessage = "Quantity harus berupa angka"
                    return@launch
                }

                val body = AddStepRequest(
                    stepType = processName,
                    cid = ipfsHash?.takeIf { it.isNotBlank() },
                    ts = null,
                    newLotId = finalNewLotId,
                    quantity = qtyLong.toString(),    // backend terima String
                    isFinalStep = isFinal
                )

                val res: ApiResponseDto<TxDataDto> = api.addStep(
                    batchId = mainLotId,
                    body = body
                )

                if (res.success) {
                    txHash = res.data?.txHash

                    // Simpan lot hasil proses
                    lastProcessedLotId = if (newLotIdInput.isNotBlank()) {
                        newLotIdInput
                    } else {
                        mainLotId
                    }
                } else {
                    errorMessage = res.message ?: "Gagal proses lot"
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "Gagal proses lot"
            } finally {
                loading = false
            }
        }
    }

    fun proposeTransferFromWithering(
        transferId: String,
        toAddress: String
    ) {
        viewModelScope.launch {
            try {
                loading = true
                errorMessage = null

                val lotId = lastProcessedLotId
                if (lotId.isNullOrBlank()) {
                    errorMessage = "Belum ada lot hasil proses untuk ditransfer"
                    return@launch
                }

                val body = ProposeTransferRequest(
                    transferId = transferId,
                    lotId = lotId,
                    to = toAddress
                )

                val res: ApiResponseDto<TxDataDto> = api.proposeTransfer(body)

                if (res.success) {
                    transferTxHash = res.data?.txHash
                } else {
                    errorMessage = res.message ?: "Gagal propose transfer"
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "Gagal propose transfer"
            } finally {
                loading = false
            }
        }
    }
}