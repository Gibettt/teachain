package com.example.teh.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.teh.data.remote.api.ApiClient
import com.example.teh.data.remote.api.TraceabilityApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class DashboardNotificationViewModel : ViewModel() {

    private val _incoming = MutableStateFlow<List<TraceabilityApi.IncomingTransfer>>(emptyList())
    val incoming: StateFlow<List<TraceabilityApi.IncomingTransfer>> = _incoming

    fun startPolling(address: String?) {
        if (address == null) return

        viewModelScope.launch {
            while (true) {
                try {
                    val res = ApiClient.api.getIncomingTransfers(address)
                    _incoming.value = res.incoming
                } catch (_: Exception) {
                    // ignore error
                }
                delay(3000) // cek tiap 3 detik
            }
        }
    }
}
