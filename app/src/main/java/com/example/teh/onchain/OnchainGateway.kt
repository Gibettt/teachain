package com.example.teh.onchain

interface OnchainGateway {
    suspend fun createBatch(
        cid: String?,
        // param lain: jenisTeh, lokasi, dll
    ): String

    suspend fun addStep(
        batchId: String,
        stepType: String,
        cid: String?,
        ts: Long
    ): String
}
