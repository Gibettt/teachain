package com.example.teh.onchain

import java.util.UUID

// Implementasi sementara, supaya alur ViewModel -> on-chain sudah terbentuk.
// Sekarang masih generate txHash palsu.
object OnchainGatewayStub : OnchainGateway {

    override suspend fun createBatch(
        cid: String?
    ): String {
        val fakeHash = generateFakeTxHash()
        log("createBatch(cid=$cid) -> $fakeHash")
        return fakeHash
    }

    override suspend fun addStep(
        batchId: String,
        stepType: String,
        cid: String?,
        ts: Long
    ): String {
        val fakeHash = generateFakeTxHash()
        log("addStep(batchId=$batchId, stepType=$stepType, cid=$cid, ts=$ts) -> $fakeHash")
        return fakeHash
    }

    private fun generateFakeTxHash(): String {
        // bikin string 0x + random 64 hex char
        val raw = UUID.randomUUID().toString().replace("-", "")
        val hex = raw + raw // biar cukup panjang, nanti di-take(64)
        return "0x" + hex.take(64)
    }

    private fun log(msg: String) {
        // di module non-Android, pakai println saja
        println("OnchainGatewayStub: $msg")
    }
}