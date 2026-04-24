package com.example.teh.wallet

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import kotlin.collections.mapOf
import kotlin.collections.listOf

// ⚠️ enum ChainOption PINDAHKAN ke file ini ATAU import dari AdminHomeScreen
import com.example.teh.ui.admin.ChainOption
import com.google.android.gms.common.util.CollectionUtils.listOf

suspend fun switchNetworkMetaMask(
    client: OkHttpClient,
    rpcUrl: String,
    chain: ChainOption
): Result<Unit> = withContext(Dispatchers.IO) {
    try {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "wallet_switchEthereumChain")
            put(
                "params",
                listOf(mapOf("chainId" to chain.chainIdHex))
            )
        }

        val body = payload
            .toString()
            .toRequestBody("application/json".toMediaType())

        val req = Request.Builder()
            .url(rpcUrl)
            .post(body)
            .build()

        val resp = client.newCall(req).execute()

        if (resp.isSuccessful) {
            Result.success(Unit)
        } else {
            Result.failure(Exception("Gagal switch network"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun addNetworkMetaMask(
    client: OkHttpClient,
    rpcUrl: String,
    chain: ChainOption
) = withContext(Dispatchers.IO) {
    val payload = JSONObject().apply {
        put("jsonrpc", "2.0")
        put("id", 1)
        put("method", "wallet_addEthereumChain")
        put(
            "params",
            listOf(
                mapOf(
                    "chainId" to chain.chainIdHex,
                    "chainName" to chain.label,
                    "rpcUrls" to listOf(rpcUrl),
                    "nativeCurrency" to mapOf(
                        "name" to chain.symbol,
                        "symbol" to chain.symbol,
                        "decimals" to 18
                    ),
                    "blockExplorerUrls" to listOf(
                        if (chain == ChainOption.SEPOLIA)
                            "https://sepolia.etherscan.io"
                        else
                            "https://etherscan.io"
                    )
                )
            )
        )
    }

    val body = payload
        .toString()
        .toRequestBody("application/json".toMediaType())

    val req = Request.Builder()
        .url(rpcUrl)
        .post(body)
        .build()

    client.newCall(req).execute()
}
