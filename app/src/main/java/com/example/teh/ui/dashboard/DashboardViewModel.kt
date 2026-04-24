package com.example.teh.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.teh.data.remote.api.ApiClient
import com.example.teh.data.remote.api.TraceabilityApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel : ViewModel() {

    // list transfer yang masuk ke wallet / role ini
    private val _incoming = MutableStateFlow<List<TraceabilityApi.IncomingTransfer>>(emptyList())
    val incoming: StateFlow<List<TraceabilityApi.IncomingTransfer>> = _incoming

    // jumlah notif (badge + snackbar + kartu di home)
    val notifCount: StateFlow<Int> = incoming
        .map { it.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = 0
        )

    private var currentAddress: String? = null

    fun startPolling(address: String?) {
        if (address.isNullOrBlank()) return

        // kalau address sama, tidak usah start loop baru
        if (currentAddress == address) return
        currentAddress = address

        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                try {
                    // panggil API baru
                    val res = ApiClient.api.getIncomingTransfers(address)
                    // simpan list transfernya saja
                    _incoming.value = res.incoming
                } catch (e: Exception) {
                    // boleh di-log kalau mau
                    // Log.e("DashboardVM", "Error getIncomingTransfers", e)
                }

                delay(3000) // polling tiap 3 detik
            }
        }
    }
}
