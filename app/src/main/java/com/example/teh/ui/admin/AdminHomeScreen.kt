package com.example.teh.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request as OkRequest
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

private data class AdminMenuItem(
    val title: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

/**
 * ✅ JANGAN private, karena dipakai sebagai parameter di public function AdminHomeScreen
 */
enum class ChainOption(
    val label: String,
    val chainIdDec: String,
    val chainIdHex: String,
    val symbol: String
) {
    SEPOLIA("Sepolia", "11155111", "0xaa36a7", "SepoliaETH"),
    MAINNET("Ethereum", "1", "0x1", "ETH")
}

// ... (imports remain the same, ensure you have ModalBottomSheet)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHomeScreen(
    viewModel: AdminViewModel,
    onGrantRole: (ChainOption) -> Unit,
    onRevokeRole: (ChainOption) -> Unit,
    onHasRole: (ChainOption) -> Unit,
    onGetValidSteps: (ChainOption) -> Unit,
    onTransferOwnership: (ChainOption) -> Unit,
    adminAddress: String? = null,
    rpcUrlSepolia: String,
    rpcUrlMainnet: String
) {
    val scroll = rememberScrollState()
    val clipboard = LocalClipboardManager.current
    val client = remember { OkHttpClient() }
    val context = androidx.compose.ui.platform.LocalContext.current

    var selectedChain by remember { mutableStateOf(ChainOption.SEPOLIA) }
    var chainExpanded by remember { mutableStateOf(false) }
    var hideBalance by remember { mutableStateOf(false) }
    
    // DETAIL SHEET STATE
    var selectedActivity by remember { mutableStateOf<AdminTxActivity?>(null) }
    var showDetailSheet by remember { mutableStateOf(false) }

    val activeRpc = remember(selectedChain, rpcUrlSepolia, rpcUrlMainnet) {
        if (selectedChain == ChainOption.SEPOLIA) rpcUrlSepolia else rpcUrlMainnet
    }

    // ... (balance logic same as before) ...
    val activities = viewModel.uiState.activities
    val filteredActivities = remember(activities, selectedChain) {
        activities.filter { it.chainIdDec == selectedChain.chainIdDec }
    }

    val balanceState by produceState<BalanceState>(
        initialValue = BalanceState.Loading,
        key1 = adminAddress,
        key2 = activeRpc,
        key3 = selectedChain.chainIdDec
    ) {
        value = if (adminAddress.isNullOrBlank()) {
            BalanceState.Empty("Wallet belum connect")
        } else if (activeRpc.isBlank()) {
            BalanceState.Error("RPC ${selectedChain.label} masih kosong")
        } else {
            fetchNativeBalance(
                client = client,
                rpcUrl = activeRpc,
                address = adminAddress,
                symbol = selectedChain.symbol
            )
        }
    }

    val menuUtama = listOf(
        AdminMenuItem("Grant", Icons.Outlined.Key) { onGrantRole(selectedChain) },
        AdminMenuItem("Revoke", Icons.Outlined.LockReset) { onRevokeRole(selectedChain) },
        AdminMenuItem("hasRole", Icons.AutoMirrored.Outlined.Rule) { onHasRole(selectedChain) },
        AdminMenuItem("Steps", Icons.Outlined.AdminPanelSettings) { onGetValidSteps(selectedChain) }
    )

    if (showDetailSheet && selectedActivity != null) {
        ModalBottomSheet(
            onDismissRequest = { showDetailSheet = false },
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            TransactionDetailSheet(
                activity = selectedActivity!!,
                onViewInExplorer = { url ->
                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                    context.startActivity(intent)
                }
            )
        }
    }

    Scaffold(topBar = {}) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // ... (Top Row, Balance, Address, Grid Menu same as before) ...
            
            // ===== Top row =====
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Admin",
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(Modifier.width(10.dp))

                Box {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable { chainExpanded = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                selectedChain.label,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("▼", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f))
                        }
                    }

                    DropdownMenu(
                        expanded = chainExpanded,
                        onDismissRequest = { chainExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Sepolia") },
                            onClick = {
                                selectedChain = ChainOption.SEPOLIA
                                chainExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Ethereum") },
                            onClick = {
                                selectedChain = ChainOption.MAINNET
                                chainExpanded = false
                            }
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                if (!adminAddress.isNullOrBlank()) {
                    IconButton(onClick = { clipboard.setText(AnnotatedString(adminAddress)) }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            val balanceText = when (val s = balanceState) {
                is BalanceState.Loading -> "Loading..."
                is BalanceState.Empty -> "-"
                is BalanceState.Error -> "Error"
                is BalanceState.Success -> s.pretty
            }

            Text(
                text = if (hideBalance) "••••••" else balanceText,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold
            )

            if (balanceState is BalanceState.Error) {
                Spacer(Modifier.height(6.dp))
                Text(
                    (balanceState as BalanceState.Error).message,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = adminAddress?.let { shortAddr(it) } ?: "Wallet belum connect",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.70f),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { hideBalance = !hideBalance }) {
                    Icon(
                        if (hideBalance) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = "Toggle",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                userScrollEnabled = false,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                items(menuUtama) { item ->
                    ActionTile(title = item.title, icon = item.icon, onClick = item.onClick)
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                "Token",
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(10.dp))

            // ... Token & Transfer Ownership Card ...
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            selectedChain.symbol.take(1),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(Modifier.weight(1f)) {
                        Text(
                            selectedChain.symbol,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (hideBalance) "••••••" else balanceText,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTransferOwnership(selectedChain) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Transfer Ownership", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Pindahkan kepemilikan kontrak",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            // ...

            Spacer(Modifier.height(18.dp))

            Text(
                "Aktivitas",
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(10.dp))

            if (filteredActivities.isEmpty()) {
                Text(
                    "Belum ada aktivitas.",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.60f),
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filteredActivities.forEachIndexed { idx, item ->
                        ActivityItemCard(
                            index = idx,
                            item = item,
                            onClick = {
                                selectedActivity = item
                                showDetailSheet = true
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ... ActionTile same as before ... 
@Composable
private fun ActionTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun ActivityItemCard(
    index: Int,
    item: AdminTxActivity,
    onClick: () -> Unit
) {
    val subtitle = when (item.type) {
        AdminTxType.GRANT_ROLE -> "Grant Role"
        AdminTxType.REVOKE_ROLE -> "Revoke Role"
        AdminTxType.TRANSFER_OWNERSHIP -> "Transfer Ownership"
        AdminTxType.HAS_ROLE -> "Check Role"
        AdminTxType.GET_VALID_STEPS -> "Get Valid Steps"
    }

    val statusText = when (item.status) {
        AdminTxStatus.SUBMITTED -> "Diproses"
        AdminTxStatus.CONFIRMED -> "Dikonfirmasi"
        AdminTxStatus.FAILED -> "Gagal"
    }

    val statusColor = when (item.status) {
        AdminTxStatus.SUBMITTED -> Color(0xFFF59E0B) // Amber
        AdminTxStatus.CONFIRMED -> MaterialTheme.colorScheme.primary
        AdminTxStatus.FAILED -> MaterialTheme.colorScheme.error
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alphaAnim by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val currentStatusColor = if (item.status == AdminTxStatus.SUBMITTED) {
        statusColor.copy(alpha = alphaAnim)
    } else statusColor

    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text("⇄", color = MaterialTheme.colorScheme.primary)
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text("Interaksi kontrak cerdas", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    if (item.txHash != null) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "• " + shortAddr(item.txHash),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.status == AdminTxStatus.SUBMITTED) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(currentStatusColor)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(statusText, color = currentStatusColor, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text("${item.amountText} ${item.symbol}", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                // Using createdAt to show time would be better, but simplified for now
                Text("#${index + 1}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun TransactionDetailSheet(
    activity: AdminTxActivity,
    onViewInExplorer: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .padding(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Handle Drag Handle
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
        )
        
        Spacer(Modifier.height(24.dp))
        
        Text(
            text = "Interaksi kontrak cerdas",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        
        Spacer(Modifier.height(32.dp))
        
        // Status & Date Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Status", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                val statusColor = when (activity.status) {
                    AdminTxStatus.SUBMITTED -> Color(0xFFF59E0B)
                    AdminTxStatus.CONFIRMED -> MaterialTheme.colorScheme.primary
                    AdminTxStatus.FAILED -> MaterialTheme.colorScheme.error
                }
                Text(activity.status.name, color = statusColor, fontWeight = FontWeight.Bold)
            }
            
            Column(horizontalAlignment = Alignment.End) {
                Text("Tanggal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                val date = java.text.SimpleDateFormat("MMM d, h:mm a", java.util.Locale.getDefault()).format(java.util.Date(activity.createdAtMillis))
                Text(date, color = MaterialTheme.colorScheme.onBackground)
            }
        }

        Spacer(Modifier.height(24.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))
        Spacer(Modifier.height(24.dp))

        // From -> To
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // From
            Column(modifier = Modifier.weight(1f)) {
                Text("Dari", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Avatar placeholder
                    Box(modifier = Modifier.size(24.dp).background(MaterialTheme.colorScheme.primary, CircleShape)) 
                    Spacer(Modifier.width(8.dp))
                    Text(
                        shortAddr(activity.fromAddress ?: "Unknown"), 
                        color = MaterialTheme.colorScheme.onBackground, 
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            
            // To
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text("Ke", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                     Box(modifier = Modifier.size(24.dp).background(MaterialTheme.colorScheme.secondary, CircleShape))
                     Spacer(Modifier.width(8.dp))
                     Text(
                         shortAddr(activity.targetAddress ?: "Contract"), 
                         color = MaterialTheme.colorScheme.onBackground, 
                         fontWeight = FontWeight.Medium
                     )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))
        Spacer(Modifier.height(24.dp))
        
        // Fee / Details
        Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)).padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Tipe", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(activity.type.name, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (activity.roleName != null) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Role", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(activity.roleName, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
             if (activity.details != null) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Details", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(activity.details, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f))
            Spacer(Modifier.height(8.dp))
             Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total Biaya", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text("${activity.amountText} ${activity.symbol}", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(32.dp))
        
        // View in Explorer Button
        if (activity.txHash != null) {
            Button(
                onClick = {
                    val baseUrl = if (activity.chainIdDec == "1") "https://etherscan.io/tx/" else "https://sepolia.etherscan.io/tx/"
                    onViewInExplorer(baseUrl + activity.txHash)
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Lihat di ${if (activity.chainIdDec == "1") "Ethereum" else "Sepolia"}", color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}
// ... Balance funcs ...

/* ===================== BALANCE FETCH ===================== */

private sealed class BalanceState {
    data object Loading : BalanceState()
    data class Success(val pretty: String) : BalanceState()
    data class Empty(val reason: String) : BalanceState()
    data class Error(val message: String) : BalanceState()
}

private suspend fun fetchNativeBalance(
    client: OkHttpClient,
    rpcUrl: String,
    address: String,
    symbol: String
): BalanceState = withContext(Dispatchers.IO) {
    return@withContext try {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "eth_getBalance")
            put("params", listOf(address, "latest"))
        }.toString()

        val body = payload.toRequestBody("application/json".toMediaType())

        val req = OkRequest.Builder()
            .url(rpcUrl)
            .post(body)
            .build()

        val resp = client.newCall(req).execute()
        val raw = resp.body?.string().orEmpty()

        if (!resp.isSuccessful) {
            return@withContext BalanceState.Error("RPC error: HTTP ${resp.code}")
        }

        val json = JSONObject(raw)
        val hex = json.optString("result", "0x0")
        val wei = hexToBigInt(hex)

        val pretty = weiToEthPretty(wei, symbol)
        BalanceState.Success(pretty)
    } catch (e: Exception) {
        BalanceState.Error(e.message ?: "Unknown error")
    }
}

private fun hexToBigInt(hex: String): BigInteger {
    val cleaned = hex.removePrefix("0x").ifBlank { "0" }
    return cleaned.toBigInteger(16)
}

private fun weiToEthPretty(wei: BigInteger, symbol: String): String {
    val denom = BigDecimal("1000000000000000000")
    val eth = BigDecimal(wei).divide(denom, 6, RoundingMode.DOWN)
    val num = eth.stripTrailingZeros().toPlainString()
    return "$num $symbol"
}

private fun shortAddr(addr: String): String {
    val a = addr.trim()
    if (a.length < 12) return a
    return a.take(6) + "…" + a.takeLast(4)
}