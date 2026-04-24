package com.example.teh.onchain

import com.example.teh.data.model.RoleCheckRequest
import com.example.teh.data.remote.api.ApiClient
import com.example.teh.data.remote.api.TraceabilityApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

class ReownOnchainGateway(
    private val contractAddress: String,
    private val fromAddressProvider: () -> String?
) : OnchainGateway {

    // cek role via backend (yang terhubung ke smart contract)
    suspend fun hasRole(address: String, role: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val resp = ApiClient.api.checkRole(
                RoleCheckRequest(
                    address = address,
                    role = "Admin"
                )
            )
            resp.allowed
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun createBatch(
        cid: String?
    ): String = withContext(Dispatchers.IO) {
        delay(300)
        "0xDUMMY_CREATE_BATCH"
    }

    override suspend fun addStep(
        batchId: String,
        stepType: String,
        cid: String?,
        ts: Long
    ): String = withContext(Dispatchers.IO) {
        delay(300)
        "0xDUMMY_ADD_STEP"
    }
}
