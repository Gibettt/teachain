package com.example.teh.ui.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.teh.BuildConfig
import com.example.teh.data.model.AcceptTransferRequest
import com.example.teh.data.model.HasRoleRequest
import com.example.teh.data.remote.api.TraceabilityApi
import com.example.teh.data.remote.dto.BuildGrantRoleTxRequest
import com.example.teh.data.remote.dto.BuildRevokeRoleTxRequest
import com.example.teh.data.remote.dto.BuildTransferOwnershipTxRequest
import com.example.teh.onchain.AppKitTx
import com.example.teh.onchain.EthRpcClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

enum class AdminTxType { GRANT_ROLE, REVOKE_ROLE, TRANSFER_OWNERSHIP, HAS_ROLE, GET_VALID_STEPS }
enum class AdminTxStatus { SUBMITTED, CONFIRMED, FAILED }

data class AdminTxActivity(
    val id: String = UUID.randomUUID().toString(),
    val type: AdminTxType,
    val chainIdDec: String,
    val symbol: String,
    val amountText: String = "0",
    val status: AdminTxStatus = AdminTxStatus.CONFIRMED,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val txHash: String? = null,
    
    // New fields for Detail View
    val fromAddress: String? = null,
    val targetAddress: String? = null,
    val roleName: String? = null,
    val details: String? = null
)

data class GrantRoleUiState(
    val isLoading: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null,
    val hasRoleResult: Boolean? = null,
    val validSteps: List<com.example.teh.data.remote.dto.ValidStepDto> = emptyList(),

    // ✅ tambahan: log aktivitas
    val activities: List<AdminTxActivity> = emptyList()
)

class AdminViewModel(
    private val api: TraceabilityApi
) : ViewModel() {

    private fun rpcFor(chainIdDec: String): String {
        return if (chainIdDec == "1") BuildConfig.RPC_URL_MAINNET else BuildConfig.RPC_URL
    }

    private fun symbolFor(chainIdDec: String): String {
        return if (chainIdDec == "1") "ETH" else "SepoliaETH"
    }

    var uiState by mutableStateOf(GrantRoleUiState())
        private set

    fun clearMessages() {
        uiState = uiState.copy(successMessage = null, errorMessage = null)
    }

    private fun pushActivity(
        type: AdminTxType,
        chainIdDec: String,
        txHash: String? = null,
        status: AdminTxStatus = AdminTxStatus.CONFIRMED,
        itemFrom: String? = null,
        itemTarget: String? = null,
        itemRole: String? = null,
        itemDetails: String? = null
    ): String {
        val itemId = UUID.randomUUID().toString()
        val item = AdminTxActivity(
            id = itemId,
            type = type,
            chainIdDec = chainIdDec,
            symbol = symbolFor(chainIdDec),
            txHash = txHash,
            status = status,
            fromAddress = itemFrom,
            targetAddress = itemTarget,
            roleName = itemRole,
            details = itemDetails
        )
        uiState = uiState.copy(activities = listOf(item) + uiState.activities)
        return itemId
    }

    private fun updateActivityStatus(id: String, newStatus: AdminTxStatus, amountText: String? = null) {
        val updated = uiState.activities.map {
            if (it.id == id) {
                if (amountText != null) {
                    it.copy(status = newStatus, amountText = amountText)
                } else {
                    it.copy(status = newStatus)
                }
            } else it
        }
        uiState = uiState.copy(activities = updated)
    }

    fun grantRoleViaWallet(
        caller: String,
        account: String,
        roleName: String,
        chainId: String
    ) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, successMessage = null)

            try {
                val resp = api.buildGrantRoleTx(
                    BuildGrantRoleTxRequest(
                        caller = caller,
                        account = account,
                        roleName = roleName
                    )
                )

                if (resp.success != true || resp.data == null) {
                    throw IllegalStateException(resp.message ?: "Gagal build tx")
                }

                val tx = resp.data!!

                val ensure = AppKitTx.ensureChain(
                    chainIdDec = chainId,
                    rpcUrl = rpcFor(chainId)
                )
                if (ensure.isFailure) {
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = "Gagal switch network: ${ensure.exceptionOrNull()?.message}"
                    )
                    return@launch
                }

                val result = AppKitTx.sendTransaction(
                    from = caller,
                    to = tx.to,
                    data = tx.data,
                    value = tx.value.ifBlank { "0x0" },
                    chainIdDec = chainId
                )

                result.fold(
                    onSuccess = { any ->
                        // ✅ catat activity (AppKit sendTransaction tidak langsung mereturn txHash. Cegah invalid URL di Etherscan)
                        val txStr = any?.toString()
                        val directHash = if (txStr?.startsWith("0x") == true) txStr else null
                        
                        val activityId = pushActivity(
                            type = AdminTxType.GRANT_ROLE,
                            chainIdDec = chainId,
                            txHash = directHash,
                            status = AdminTxStatus.SUBMITTED,
                            itemFrom = caller,
                            itemTarget = account,
                            itemRole = roleName
                        )

                        viewModelScope.launch {
                            // Tunggu balasan hash selama maksimal 5 menit (jika user lama approve di MetaMask)
                            val txHash = directHash ?: kotlinx.coroutines.withTimeoutOrNull(300_000) {
                                AppKitTx.transactionHashes.first()
                            }
                            
                            if (txHash != null) {
                                // Apabila txHash kosong sebelumnya, perbarui log dengan Hash yang ditangkap
                                uiState = uiState.copy(
                                    activities = uiState.activities.map { act ->
                                        if (act.id == activityId) act.copy(txHash = txHash) else act
                                    }
                                )
                                
                                val receipt = EthRpcClient.pollTxReceipt(txHash, rpcFor(chainId))
                                if (receipt != null) {
                                    val newStatus = if (receipt.isSuccess) AdminTxStatus.CONFIRMED else AdminTxStatus.FAILED
                                    updateActivityStatus(activityId, newStatus, receipt.gasFeeEth)
                                } else {
                                    updateActivityStatus(activityId, AdminTxStatus.FAILED)
                                }
                            } else {
                                // Timeout user tidak merespon / gagal tangkap hash
                                updateActivityStatus(activityId, AdminTxStatus.FAILED)
                            }
                        }

                        uiState = uiState.copy(
                            isLoading = false,
                            successMessage = "Permintaan terkirim ke MetaMask. Cek MetaMask > Activity/Notifikasi."
                        )
                    },
                    onFailure = { e ->
                        pushActivity(
                            type = AdminTxType.GRANT_ROLE,
                            chainIdDec = chainId,
                            status = AdminTxStatus.FAILED,
                            itemFrom = caller,
                            itemTarget = account,
                            itemRole = roleName
                        )
                        uiState = uiState.copy(
                            isLoading = false,
                            errorMessage = "Gagal kirim tx: ${e.message}"
                        )
                    }
                )

            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Terjadi kesalahan"
                )
            }
        }
    }

    fun revokeRoleViaWallet(
        caller: String,
        account: String,
        roleName: String,
        chainId: String = BuildConfig.CHAIN_ID
    ) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, successMessage = null, errorMessage = null)

            try {
                val resp = api.buildRevokeRoleTx(
                    BuildRevokeRoleTxRequest(
                        caller = caller,
                        account = account,
                        roleName = roleName
                    )
                )
                if (resp.success != true || resp.data == null) {
                    throw IllegalStateException(resp.message ?: "Gagal build tx revokeRole")
                }

                val tx = resp.data!!

                val ensure = AppKitTx.ensureChain(
                    chainIdDec = chainId,
                    rpcUrl = rpcFor(chainId)
                )
                if (ensure.isFailure) {
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = "Gagal switch network: ${ensure.exceptionOrNull()?.message}"
                    )
                    return@launch
                }

                val result = AppKitTx.sendTransaction(
                    from = caller,
                    to = tx.to,
                    data = tx.data,
                    value = tx.value.ifBlank { "0x0" },
                    chainIdDec = chainId
                )

                result.fold(
                    onSuccess = { any ->
                        val txStr = any?.toString()
                        val directHash = if (txStr?.startsWith("0x") == true) txStr else null
                        
                        val activityId = pushActivity(
                            type = AdminTxType.REVOKE_ROLE,
                            chainIdDec = chainId,
                            txHash = directHash,
                            status = AdminTxStatus.SUBMITTED,
                            itemFrom = caller,
                            itemTarget = account,
                            itemRole = roleName
                        )

                        viewModelScope.launch {
                            val txHash = directHash ?: kotlinx.coroutines.withTimeoutOrNull(120_000) {
                                AppKitTx.transactionHashes.first()
                            }
                            
                            if (txHash != null) {
                                uiState = uiState.copy(
                                    activities = uiState.activities.map { act ->
                                        if (act.id == activityId) act.copy(txHash = txHash) else act
                                    }
                                )
                                
                                val receipt = EthRpcClient.pollTxReceipt(txHash, rpcFor(chainId))
                                if (receipt != null) {
                                    val newStatus = if (receipt.isSuccess) AdminTxStatus.CONFIRMED else AdminTxStatus.FAILED
                                    updateActivityStatus(activityId, newStatus, receipt.gasFeeEth)
                                } else {
                                    updateActivityStatus(activityId, AdminTxStatus.FAILED)
                                }
                            } else {
                                updateActivityStatus(activityId, AdminTxStatus.FAILED)
                            }
                        }

                        uiState = uiState.copy(
                            isLoading = false,
                            successMessage = "Permintaan revoke role terkirim. Cek MetaMask Activity/Notifikasi."
                        )
                    },
                    onFailure = { e ->
                        pushActivity(
                            type = AdminTxType.REVOKE_ROLE,
                            chainIdDec = chainId,
                            status = AdminTxStatus.FAILED,
                            itemFrom = caller,
                            itemTarget = account,
                            itemRole = roleName
                        )
                        uiState = uiState.copy(
                            isLoading = false,
                            errorMessage = "Gagal kirim tx: ${e.message}"
                        )
                    }
                )
            } catch (e: Exception) {
                uiState = uiState.copy(isLoading = false, errorMessage = e.message ?: "Terjadi kesalahan")
            }
        }
    }

    fun transferOwnershipViaWallet(
        caller: String,
        newOwner: String,
        chainId: String = BuildConfig.CHAIN_ID
    ) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, successMessage = null, errorMessage = null)

            try {
                val resp = api.buildTransferOwnershipTx(
                    BuildTransferOwnershipTxRequest(
                        caller = caller,
                        newOwner = newOwner
                    )
                )
                if (resp.success != true || resp.data == null) {
                    throw IllegalStateException(resp.message ?: "Gagal build tx transferOwnership")
                }

                val tx = resp.data!!

                val ensure = AppKitTx.ensureChain(
                    chainIdDec = chainId,
                    rpcUrl = rpcFor(chainId)
                )
                if (ensure.isFailure) {
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = "Gagal switch network: ${ensure.exceptionOrNull()?.message}"
                    )
                    return@launch
                }

                val result = AppKitTx.sendTransaction(
                    from = caller,
                    to = tx.to,
                    data = tx.data,
                    value = tx.value.ifBlank { "0x0" },
                    chainIdDec = chainId
                )

                result.fold(
                    onSuccess = { any ->
                        val txStr = any?.toString()
                        val directHash = if (txStr?.startsWith("0x") == true) txStr else null
                        
                        val activityId = pushActivity(
                            type = AdminTxType.TRANSFER_OWNERSHIP,
                            chainIdDec = chainId,
                            txHash = directHash,
                            status = AdminTxStatus.SUBMITTED,
                            itemFrom = caller,
                            itemTarget = newOwner
                        )

                        viewModelScope.launch {
                            val txHash = directHash ?: kotlinx.coroutines.withTimeoutOrNull(120_000) {
                                AppKitTx.transactionHashes.first()
                            }
                            
                            if (txHash != null) {
                                uiState = uiState.copy(
                                    activities = uiState.activities.map { act ->
                                        if (act.id == activityId) act.copy(txHash = txHash) else act
                                    }
                                )
                                
                                val receipt = EthRpcClient.pollTxReceipt(txHash, rpcFor(chainId))
                                if (receipt != null) {
                                    val newStatus = if (receipt.isSuccess) AdminTxStatus.CONFIRMED else AdminTxStatus.FAILED
                                    updateActivityStatus(activityId, newStatus, receipt.gasFeeEth)
                                } else {
                                    updateActivityStatus(activityId, AdminTxStatus.FAILED)
                                }
                            } else {
                                updateActivityStatus(activityId, AdminTxStatus.FAILED)
                            }
                        }

                        uiState = uiState.copy(
                            isLoading = false,
                            successMessage = "Permintaan transfer ownership terkirim. Cek MetaMask Activity/Notifikasi."
                        )
                    },
                    onFailure = { e ->
                        pushActivity(
                            type = AdminTxType.TRANSFER_OWNERSHIP,
                            chainIdDec = chainId,
                            status = AdminTxStatus.FAILED,
                            itemFrom = caller,
                            itemTarget = newOwner
                        )
                        uiState = uiState.copy(
                            isLoading = false,
                            errorMessage = "Gagal kirim tx: ${e.message}"
                        )
                    }
                )
            } catch (e: Exception) {
                uiState = uiState.copy(isLoading = false, errorMessage = e.message ?: "Terjadi kesalahan")
            }
        }
    }

    fun checkHasRole(address: String, roleName: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, successMessage = null, hasRoleResult = null)
            try {
                // 1) Cek via API (Read-only)
                // Fix: HasRoleRequest uses 'address' not 'account'
                val resp = api.hasRoleTx(HasRoleRequest(address = address, roleName = roleName))
                
                // 2) Update state
                if (resp.success && resp.data != null) {
                    val hasRole = resp.data.has
                    uiState = uiState.copy(
                        isLoading = false,
                        hasRoleResult = hasRole,
                        successMessage = if (hasRole) "User punya role $roleName" else "User TIDAK punya role $roleName"
                    )

                    // 3) Log activity
                    pushActivity(
                        type = AdminTxType.HAS_ROLE,
                        chainIdDec = BuildConfig.CHAIN_ID,
                        status = AdminTxStatus.CONFIRMED,
                        itemTarget = address,
                        itemRole = roleName,
                        itemDetails = if (hasRole) "Result: TRUE" else "Result: FALSE"
                    )
                } else {
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = resp.message ?: "Gagal mengecek role"
                    )
                }

            } catch (e: Exception) {
                uiState = uiState.copy(isLoading = false, errorMessage = "Gagal checkRole: ${e.message}")
            }
        }
    }

    fun resetHasRoleState() {
        uiState = uiState.copy(
            hasRoleResult = null,
            successMessage = null,
            errorMessage = null,
            isLoading = false
        )
    }

    fun fetchValidSteps() {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            try {
                val resp = api.getValidStepsTx() // Pastikan API ini benar. Jika API return String list, sesuaikan.
                // Jika getValidStepsTx mengembalikan ApiResponseDto<List<ValidStepDto>>
                
                if (resp.success == true && resp.data != null) {
                    val steps = resp.data
                    uiState = uiState.copy(
                        isLoading = false,
                        validSteps = steps,
                        successMessage = "Berhasil ambil ${steps.size} steps"
                    )
                    
                    pushActivity(
                        type = AdminTxType.GET_VALID_STEPS,
                        chainIdDec = BuildConfig.CHAIN_ID,
                        status = AdminTxStatus.CONFIRMED,
                        itemDetails = "Found ${steps.size} steps"
                    )
                } else {
                    uiState = uiState.copy(isLoading = false, errorMessage = resp.message ?: "Gagal ambil steps")
                }
            } catch (e: Exception) {
                uiState = uiState.copy(isLoading = false, errorMessage = "Error: ${e.message}")
            }
        }
    }

    fun acceptTransfer(transferId: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, successMessage = null)
            try {
                val req = AcceptTransferRequest(transferId = transferId)
                val resp = api.acceptTransfer(req)

                if (resp.success == true) {
                    uiState = uiState.copy(isLoading = false, successMessage = "Transfer accepted!")
                    
                    // Log activity
                     pushActivity(
                        type = AdminTxType.TRANSFER_OWNERSHIP, // Or maybe a new type for ACCEPT_TRANSFER? Re-using TRANSFER for now or generic
                        chainIdDec = BuildConfig.CHAIN_ID,
                        status = AdminTxStatus.SUBMITTED,
                        itemDetails = "Accept Transfer ID: $transferId"
                    )
                } else {
                    uiState = uiState.copy(isLoading = false, errorMessage = resp.message ?: "Failed accept transfer")
                }
            } catch (e: Exception) {
                uiState = uiState.copy(isLoading = false, errorMessage = "Error: ${e.message}")
            }
        }
    }
}
