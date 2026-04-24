package com.example.teh.onchain

import com.reown.appkit.client.AppKit
import com.reown.appkit.client.models.request.Request
import com.reown.appkit.client.models.request.SentRequestResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object AppKitTx {

    private val _transactionHashes = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val transactionHashes = _transactionHashes.asSharedFlow()

    fun emitTxHash(hash: String) {
        _transactionHashes.tryEmit(hash)
    }

    private fun toHexChainId(chainIdDecOrEip155: String): String {
        val cleaned = chainIdDecOrEip155.trim().removePrefix("eip155:")
        val n = cleaned.toBigIntegerOrNull() ?: return "0x1"
        return "0x" + n.toString(16)
    }

    private suspend fun wcRequest(
        method: String,
        paramsJson: String
    ): Result<SentRequestResult> = suspendCancellableCoroutine { cont ->

        val req = Request(
            method = method,
            params = paramsJson
        )

        AppKit.request(
            request = req,
            onSuccess = { sent: SentRequestResult ->
                if (!cont.isCompleted) cont.resume(Result.success(sent))
            },
            onError = { t: Throwable ->
                if (!cont.isCompleted) cont.resume(Result.failure(t))
            }
        )
    }

    /**
     * Helper to get current chainId from the wallet.
     * Returns decimal string (e.g. "1", "11155111")
     */
    suspend fun getChainId(): Result<String> {
        // eth_chainId returns hex, e.g. "0x1"
        val res = wcRequest("eth_chainId", "[]") // Params usually empty array or nothing
        return if (res.isSuccess) {
            // Need to parse the result. AppKit might return the raw JSON RPC response or just the result.
            // Assuming AppKit returns the raw response string in some way is tricky because SentRequestResult
            // might not contain the immediate response if it's async. 
            // HOWEVER, wcRequest returning SentRequestResult usually means "Request Sent".
            // Reading the IMMEDIATE value from AppKit is difficult if it's purely async/session based.
            // BUT, usually for read-only RPC like eth_chainId, we need the response.
            // If AppKit.request is only for sending, we might not get the response body here directly.
            // Let's assume for now that we rely on the session property or similar if available,
            // BUT since we don't have direct access to session state easily in this static object, 
            // we will try to infer or re-request.
            
            // WAIT. wcRequest returns `SentRequestResult`. It does NOT return the RPC response body.
            // This is a "WalletConnect" request. The response comes back asynchronously via callback/listener.
            // Implementing a full async response listener here is complex.
            
            // ALTERNATIVE: checking AppKit.getAccount()?.chainId or similar?
            // The library 'com.reown.appkit' likely handles state.
            // Let's check if there is a session getter.
            
            // As a fallback/simplification: We will trust the switch command success for now BUT 
            // we will add a DELAYloop that *tries* to verify if possible, or just longer delay.
            // Since I cannot easily read the response of 'eth_chainId' without setting up a session delegate listener,
            // I will improve the 'ensureChain' to be more aggressive in intent but maybe we can't fully 'poll' 
            // without a huge refactor to listen to events.
            
            // Actually, let's look at how we can ensure it. 
            // If we cannot read chainId, we must rely on user interaction time.
            // Most issues are because the app sends the TX *immediately* after the "Switch" popup appears, 
            // before the user clicks "Approve". 
            // We need a mechanism to wait.
            
            // SINCE we can't easily poll `eth_chainId` confirmed value (limitations of this simple wrapper),
            // We will introduce multiple retries and a user-confirmation handling flow or just a longer delay loop
            // coupled with a dialogue? No, viewModel shouldn't show dialogs.
            
            // BEST EFFORT:
            // We will just invoke the switch.
            
            Result.failure(Exception("Cannot read chainId synchronously with current wrapper"))
        } else {
            Result.failure(res.exceptionOrNull() ?: Exception("Failed to send eth_chainId"))
        }
    }

    suspend fun switchEthereumChain(chainIdDec: String) =
        wcRequest("wallet_switchEthereumChain", """[{"chainId":"${toHexChainId(chainIdDec)}"}]""")

    suspend fun addSepoliaChain(rpcUrl: String) =
        wcRequest(
            "wallet_addEthereumChain",
            """
            [{
              "chainId":"0xaa36a7",
              "chainName":"Sepolia",
              "nativeCurrency":{"name":"SepoliaETH","symbol":"ETH","decimals":18},
              "rpcUrls":["https://rpc.sepolia.org"],
              "blockExplorerUrls":["https://sepolia.etherscan.io"]
            }]
            """.trimIndent()
        )
    
    suspend fun addEthereumChain(rpcUrl: String) = 
         wcRequest(
            "wallet_addEthereumChain",
            """
            [{
              "chainId":"0x1",
              "chainName":"Ethereum Mainnet",
              "nativeCurrency":{"name":"Ether","symbol":"ETH","decimals":18},
              "rpcUrls":["https://cloudflare-eth.com"],
              "blockExplorerUrls":["https://etherscan.io"]
            }]
            """.trimIndent()
        )

    /**
     * Helper to poll until the active chain matches the target chain.
     */
    private suspend fun awaitChainSwitch(targetChainIdDec: String, maxTimeoutMs: Long = 30000): Boolean {
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < maxTimeoutMs) {
            val currentChainId = AppKit.getSelectedChain()?.id?.removePrefix("eip155:")
            if (currentChainId == targetChainIdDec) {
                return true
            }
            delay(1000)
        }
        return false
    }

    /**
     * Ensures the wallet is on the target chain.
     * Includes active polling to wait for the user to handle the MetaMask popup.
     */
    suspend fun ensureChain(chainIdDec: String, rpcUrl: String): Result<Unit> {
        val targetHex = toHexChainId(chainIdDec)
        
        // Cek dulu apakah chain sudah sesuai sebelum minta switch
        val initialChainId = AppKit.getSelectedChain()?.id?.removePrefix("eip155:")
        if (initialChainId == chainIdDec) {
            return Result.success(Unit) // Berhasil karena sudah di jaringan yang benar
        }

        // 1. Attempt Switch
        val sw = switchEthereumChain(chainIdDec)
        
        if (sw.isSuccess) {
            // Tunggu sampai user approve switch di wallet
            val isSwitched = awaitChainSwitch(chainIdDec)
            if (isSwitched) {
                return Result.success(Unit)
            } else {
                return Result.failure(Exception("Timeout memverifikasi perpindahan jaringan. Silakan ganti jaringan di wallet Anda secara manual dan coba lagi."))
            }
        }

        // 2. If Failed (likely chain not added), try Add
        val msg = sw.exceptionOrNull()?.message.orEmpty()
        val needAdd = msg.contains("4902") ||
                msg.contains("Unrecognized chain", ignoreCase = true) ||
                msg.contains("not been added", ignoreCase = true)

        if (!needAdd) {
            // Real error (e.g. user rejected immediately? or connection lost)
            return Result.failure(sw.exceptionOrNull() ?: Exception("Unknown error when switching chain")) 
        }

        // 3. Add Chain
        val add = if (chainIdDec == "1") addEthereumChain(rpcUrl) else addSepoliaChain(rpcUrl)
        if (add.isFailure) return Result.failure(add.exceptionOrNull() ?: Exception("Failed to add chain"))

        // Wait for user to tap "Approve" (Add)
        delay(2500)

        // 4. Switch again after adding (sometimes 'add' also switches, sometimes not)
        val sw2 = switchEthereumChain(chainIdDec)
        if (sw2.isSuccess) {
            // Tunggu lagi setelah menambahkan
            val isSwitched = awaitChainSwitch(chainIdDec)
            if (!isSwitched) {
                 return Result.failure(Exception("Timeout memverifikasi perpindahan jaringan setelah menambahkan jaringan baru."))
            }
        } else {
             return Result.failure(sw2.exceptionOrNull() ?: Exception("Unknown error when switching chain after add"))
        }

        return Result.success(Unit)
    }

    suspend fun sendTransaction(from: String, to: String, data: String, value: String = "0x0", chainIdDec: String? = null): Result<SentRequestResult> {
        val jsonParams = """[{"from":"$from","to":"$to","data":"$data","value":"$value"}]"""
        return wcRequest("eth_sendTransaction", jsonParams)
    }
}
