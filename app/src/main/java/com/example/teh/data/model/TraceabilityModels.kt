package com.example.teh.data.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.time.delay
import kotlinx.coroutines.delay
import retrofit2.http.GET
import retrofit2.http.Query



data class IpfsPinResponse(
    val cid: String
)

data class PendingTransferResponse(
    val count: Int
)

interface TraceApi {
    @GET("pending-transfers")
    suspend fun getPendingTransfers(
        @Query("role") role: String
    ): PendingTransferResponse
}


data class BatchDto(
    val id: String,
    val owner: String?,
    val cid: String?,
    val status: String?,
    val createdTx: String?,
    val createdBlock: Long?,
    val createdAt: String?
)

data class StepDto(
    val id: String,
    val batchId: String,
    val stepType: String,
    val actor: String?,
    val ts: String?,
    val cid: String?,
    val txHash: String?,
    val blockNum: Long?,
    val blockTime: String?
)

data class ScanResponse(
    val batch: BatchDto?,
    val steps: List<StepDto>
)

data class GrantRoleRequest(
    val account: String,
    val roleName: String,
)

data class ProposeTransferRequest(
    val transferId: String,
    val lotId: String,
    val to: String,
)

data class AcceptTransferRequest(
    val transferId: String
)

data class TransferDto(
    val transferId: String,
    val lotId: String,
    val from: String
)


