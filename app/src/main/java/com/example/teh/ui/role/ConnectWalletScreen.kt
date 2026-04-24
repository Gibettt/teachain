package com.example.teh.ui.role

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reown.appkit.client.AppKit
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectWalletScreen(
    mode: String,
    errorMessage: String? = null,
    onConnected: (String) -> Unit,
    onBack: () -> Unit,
    onOpenAppKit: () -> Unit
) {
    val title = if (mode == "admin") "Connect Admin Wallet" else "Connect Web3 Wallet"

    var address by remember { mutableStateOf<String?>(null) }
    var hasAutoContinued by remember { mutableStateOf(false) }
    var waitingAfterOpen by remember { mutableStateOf(false) }
    var connectionTimedOut by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Polling alamat wallet setiap 400ms
    LaunchedEffect(Unit) {
        while (isActive) {
            val currentAddress = AppKit.getAccount()?.address
            if (address != currentAddress) {
                address = currentAddress
            }
            delay(400)
        }
    }

    // Deteksi timeout: jika loading > 20 detik tanpa hasil, tampilkan opsi Coba Lagi
    LaunchedEffect(waitingAfterOpen) {
        if (waitingAfterOpen) {
            connectionTimedOut = false
            delay(20_000L) // 20 detik batas waktu
            if (waitingAfterOpen) {
                waitingAfterOpen = false
                connectionTimedOut = true
            }
        }
    }

    var previousAddress by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(waitingAfterOpen, address) {
        if (waitingAfterOpen && !address.isNullOrBlank() && !hasAutoContinued) {
            if (previousAddress.isNullOrBlank() || previousAddress != address) {
                hasAutoContinued = true
                waitingAfterOpen = false
                onConnected(address!!)
            }
        }
    }

    val canProceed = !address.isNullOrBlank()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Icon
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                modifier = Modifier.size(96.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(24.dp).fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Hubungkan dompet kripto Anda untuk berinteraksi dengan smart contract.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Wallet Status Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (canProceed) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Dompet Terhubung",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = address ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            text = "Status: Belum Terhubung",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Pesan error timeout
            if (connectionTimedOut) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Koneksi ke MetaMask memakan waktu terlalu lama.\nPastikan MetaMask terbuka & coba lagi.",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Pesan error dari luar (validasi role, dll)
            if (!errorMessage.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Tombol Connect / Coba Lagi
            Button(
                onClick = {
                    connectionTimedOut = false
                    previousAddress = address
                    hasAutoContinued = false
                    waitingAfterOpen = true
                    onOpenAppKit()
                },
                enabled = !waitingAfterOpen,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                if (waitingAfterOpen) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Menunggu MetaMask...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Text(
                        text = when {
                            connectionTimedOut -> "🔄 Coba Lagi"
                            canProceed -> "Ganti Dompet"
                            else -> "Connect Wallet"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (canProceed) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { onConnected(address!!) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(text = "Lanjutkan", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
