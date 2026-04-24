package com.example.teh

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.teh.data.local.db.TraceDatabase
import com.example.teh.data.remote.api.ApiClient
import com.example.teh.data.repository.TraceRepository
import com.example.teh.feature.batch.BatchViewModel
import com.example.teh.onchain.ReownOnchainGateway
import com.example.teh.ui.theme.TehTheme
import com.reown.android.Core
import com.reown.android.CoreClient
import timber.log.Timber

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = TraceDatabase.getInstance(applicationContext)
        val repository = TraceRepository(ApiClient.api, db.traceDao())

        val onchain = ReownOnchainGateway(
            contractAddress = "0xbD80772c5996b2f2a79Bc3C47c933782482040d4",
            fromAddressProvider = { "" }
        )
        val batchVm = BatchViewModel(ApiClient.api, onchain)

        setContent {
            TehTheme {
                TehAppRoot(
                    repository = repository,
                    batchVm = batchVm
                )
            }
        }

        // Karena kita menggunakan ConnectionType.MANUAL, kita harus menyalakan koneksi secara eksplisit
        // dan koneksi ini tidak akan mati otomatis saat app ke background, sehingga proses approve di MetaMask lebih aman.
        try {
            CoreClient.Relay.connect(onError = { error: Core.Model.Error ->
                Timber.tag("MainActivity").w("Initial relay connect error: $error")
            })
        } catch (e: Exception) {
            Timber.tag("MainActivity").e("Failed to connect relay: ${e.message}")
        }
    }

    /**
     * Dipanggil setiap kali Activity kembali ke foreground (misalnya setelah user
     * menutup MetaMask lalu kembali ke aplikasi ini).
     *
     * CATATAN: onPause() TIDAK perlu memanggil disconnect() karena hal itu justru
     * akan memutus koneksi WalletConnect saat user berpindah ke MetaMask untuk
     * menyetujui transaksi. CoreClient dengan ConnectionType.AUTOMATIC sudah
     * mengelola lifecycle koneksi relay-nya sendiri.
     *
     * onResume() di sini hanya sebagai jaring pengaman jika relay terputus
     * karena alasan lain (misalnya device sleep lama).
     */
    override fun onResume() {
        super.onResume()
        try {
            CoreClient.Relay.connect(onError = { error: Core.Model.Error ->
                Log.w("MainActivity", "onResume relay connect error (normal jika sudah terhubung): $error")
            })
        } catch (e: Exception) {
            // Normal — error ini muncul bila relay sudah aktif terhubung
            Log.d("MainActivity", "onResume relay: ${e.message}")
        }
    }

    // ❌ onPause() SENGAJA TIDAK DIIMPLEMENTASIKAN.
    // Memanggil CoreClient.Relay.disconnect() di onPause() akan memutus koneksi
    // WalletConnect tepat saat user berpindah ke MetaMask untuk approve,
    // sehingga dialog "Connecting to MetaMask..." menjadi stuck selamanya.
    // CoreClient dengan ConnectionType.AUTOMATIC sudah mengelola ini sendiri.
}
