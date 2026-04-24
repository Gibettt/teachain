package com.example.teh.onchain // <-- Sesuaikan package name ini

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.web3j.protocol.Web3j
import org.web3j.protocol.http.HttpService

class BlockchainService {

    private var rpcUrl: String? = null

    // Dipanggil dari MainActivity
    fun initialize(rpcUrl: String) {
        this.rpcUrl = rpcUrl
        // Nanti kalau mau, di sini bisa ditambah log atau setup client
    }

    // Dipanggil dari BlockchainStatusScreen
    // Sekarang dummy dulu, yang penting compile dan jalan
    suspend fun getLatestBlockNumber(): String {
        // TODO: implementasikan panggilan RPC beneran
        return "0"
    }
}