package com.example.teh.onchain

import android.util.Log
import com.example.teh.data.remote.api.ApiClient
import kotlinx.coroutines.delay
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.math.BigDecimal

data class TxReceiptResult(
    val isConfirmed: Boolean,
    val isSuccess: Boolean,
    val gasFeeEth: String
)

object EthRpcClient {

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    suspend fun pollTxReceipt(txHash: String, rpcUrl: String, maxAttempts: Int = 60, delayMs: Long = 4000): TxReceiptResult? {
        val client = ApiClient.httpClient

        val payload = """
            {
              "jsonrpc": "2.0",
              "method": "eth_getTransactionReceipt",
              "params": [
                "$txHash"
              ],
              "id": 1
            }
        """.trimIndent()

        repeat(maxAttempts) { attempt ->
            try {
                val req = Request.Builder()
                    .url(rpcUrl)
                    .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                val res = client.newCall(req).execute()
                if (res.isSuccessful) {
                    val bodyString = res.body?.string()
                    if (bodyString != null) {
                        val json = JSONObject(bodyString)
                        if (!json.isNull("result")) {
                            val resultObj = json.getJSONObject("result")
                            val statusHex = resultObj.optString("status", "")
                            
                            val isSuccess = statusHex.equals("0x1", ignoreCase = true) || statusHex == "1"
                            
                            // Calculate fee
                            val gasUsedHex = resultObj.optString("gasUsed", "0x0").removePrefix("0x")
                            val effectiveGasPriceHex = resultObj.optString("effectiveGasPrice", "0x0").removePrefix("0x")
                            
                            val gasUsed = gasUsedHex.toBigIntegerOrNull(16) ?: java.math.BigInteger.ZERO
                            val effectiveGasPrice = effectiveGasPriceHex.toBigIntegerOrNull(16) ?: java.math.BigInteger.ZERO
                            
                            val feeWei = gasUsed.multiply(effectiveGasPrice)
                            val feeEth = BigDecimal(feeWei).divide(BigDecimal("1000000000000000000"))
                                .stripTrailingZeros()
                                .toPlainString()

                            return TxReceiptResult(
                                isConfirmed = true,
                                isSuccess = isSuccess,
                                gasFeeEth = feeEth
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("EthRpcClient", "Error polling receipt: ${e.message}")
            }
            delay(delayMs)
        }
        return null // Timeout
    }
}
