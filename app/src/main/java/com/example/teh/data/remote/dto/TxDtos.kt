package com.example.teh.data.remote.dto

data class CreateBatchRequest(
    val lotId: String,
    val quantity: Long,
    val cid: String?,
    val parentIds: List<String>
)

data class AddStepRequest(
    val stepType: String,
    val cid: String?,
    val ts: Long? = null,
    val newLotId: String? = null,
    val quantity: String? = null,      // tambahkan = null di sini
    val isFinalStep: Boolean? = null,
)

data class TxDataDto(
    val txHash: String
)