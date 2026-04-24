package com.example.teh

import android.app.Application
import android.util.Log
import com.reown.android.Core
import com.reown.android.CoreClient
import com.reown.android.relay.ConnectionType
import com.reown.appkit.client.AppKit
import com.reown.appkit.client.Modal
import com.reown.appkit.presets.AppKitChainsPresets
import com.reown.appkit.utils.EthUtils

class   TehApp : Application() {
    override fun onCreate() {
        super.onCreate()

        val appMetaData = Core.Model.AppMetaData(
            name = "Tea Traceability",
            description = "Mobile traceability teh berbasis blockchain",
            url = "https://kotlin.teatrace.app", // HARUS PAKAI https://
            icons = listOf("https://kotlin.teatrace.app/icon.png"),
            redirect = BuildConfig.APPKIT_REDIRECT
        )

        CoreClient.initialize(
            application = this,
            projectId = BuildConfig.REOWN_PROJECT_ID,
            metaData = appMetaData,
            connectionType = ConnectionType.MANUAL,
            onError = { err -> Log.e("ReownCore", "Core init error: $err") }
        )

        AppKit.initialize(
            init = Modal.Params.Init(CoreClient),
            onSuccess = { },
            onError = { err -> Log.e("TehApp", "AppKit init error: $err") }
        )

        val preset = AppKitChainsPresets.ethChains   // keys: "1","137","42161",dst (TIDAK ada sepolia)
        Log.d("TehApp", "Available chain keys: ${preset.keys}")
        Log.d("TehApp", "BuildConfig.CHAIN_ID=${BuildConfig.CHAIN_ID}, REDIRECT=${BuildConfig.APPKIT_REDIRECT}")

        // ✅ Custom chain Sepolia
        // Kunci sukses: JANGAN paksakan requiredMethods jika tidak perlu, biarkan di optional.
        // Jika kita memaksa requiredMethods tertentu, MetaMask akan me-reject sesi otomatis (popup langsung tertutup).
        val sepolia = Modal.Model.Chain(
            chainName = "Sepolia",
            chainNamespace = "eip155",
            chainReference = "11155111",
            requiredMethods = listOf(), 
            optionalMethods = listOf(
                "eth_sendTransaction", 
                "personal_sign",
                "eth_signTypedData", 
                "eth_signTypedData_v4", 
                "eth_sign", 
                "wallet_switchEthereumChain", 
                "wallet_addEthereumChain"
            ) + EthUtils.ethRequiredMethods + EthUtils.ethOptionalMethods,
            events = listOf("chainChanged", "accountsChanged") + EthUtils.ethEvents,
            token = AppKitChainsPresets.ethToken,
            rpcUrl = BuildConfig.RPC_URL, // pastikan RPC ini HTTPS yang valid
            blockExplorerUrl = "https://sepolia.etherscan.io"
        )

        val defaultRef = BuildConfig.CHAIN_ID.trim() // "11155111" atau "1"

        // Karena bug URL HTTPS sudah teratasi, kita bisa langsung menggunakan Sepolia
        // sebagai satu-satunya chain. Dengan begini, semua transaksi otomatis menggunakan Sepolia.
        val chains = listOf(sepolia)

        AppKit.setChains(chains)

        AppKit.setDelegate(object : AppKit.ModalDelegate {
            override fun onSessionApproved(approvedSession: Modal.Model.ApprovedSession) {
                Log.d("TehApp", "AppKit onSessionApproved: $approvedSession")
            }
            override fun onSessionRejected(rejectedSession: Modal.Model.RejectedSession) {
                Log.d("TehApp", "AppKit onSessionRejected: $rejectedSession")
            }
            override fun onSessionUpdate(updatedSession: Modal.Model.UpdatedSession) {
                Log.d("TehApp", "AppKit onSessionUpdate: $updatedSession")
            }
            override fun onSessionEvent(sessionEvent: Modal.Model.SessionEvent) {
                Log.d("TehApp", "AppKit onSessionEvent: ${sessionEvent.name}")
            }
            override fun onSessionExtend(session: Modal.Model.Session) {
                Log.d("TehApp", "AppKit onSessionExtend: $session")
            }
            override fun onSessionDelete(deletedSession: Modal.Model.DeletedSession) {
                Log.d("TehApp", "AppKit onSessionDelete: $deletedSession")
            }
            override fun onSessionRequestResponse(response: Modal.Model.SessionRequestResponse) {
                Log.d("TehApp", "AppKit onSessionRequestResponse: $response")
                // Extract transaction hash from JSON RPC result using Regex
                val resultStr = response.result.toString()
                val hashRegex = Regex("0x[a-fA-F0-9]{64}")
                val match = hashRegex.find(resultStr)
                if (match != null) {
                    val txHash = match.value
                    Log.d("TehApp", "Captured TxHash: $txHash")
                    com.example.teh.onchain.AppKitTx.emitTxHash(txHash)
                }
            }
            override fun onSessionAuthenticateResponse(sessionAuthenticateResponse: Modal.Model.SessionAuthenticateResponse) {
                Log.d("TehApp", "AppKit onSessionAuthenticateResponse")
            }
            override fun onProposalExpired(proposal: Modal.Model.ExpiredProposal) {
                Log.d("TehApp", "AppKit onProposalExpired")
            }
            override fun onRequestExpired(request: Modal.Model.ExpiredRequest) {
                Log.d("TehApp", "AppKit onRequestExpired")
            }
            override fun onConnectionStateChange(state: Modal.Model.ConnectionState) {
                Log.d("TehApp", "AppKit onConnectionStateChange: isAvailable=${state.isAvailable}")
            }
            override fun onError(error: Modal.Model.Error) {
                Log.e("TehApp", "AppKit error in delegate: ${error.throwable.message}")
            }
            override fun onSIWEAuthenticationResponse(response: Modal.Model.SIWEAuthenticateResponse) {
                Log.d("TehApp", "AppKit onSIWEAuthenticationResponse")
            }
        })

        Log.d("TehApp", "Chains set: ${chains.map { it.id }}")
    }
}
