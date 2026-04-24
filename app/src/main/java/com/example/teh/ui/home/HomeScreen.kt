package com.example.teh.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(
    walletAddress: String,
    activeRole: String,
    onProcessLot: () -> Unit,
    onAcceptTransfer: () -> Unit,
    onProposeTransfer: () -> Unit,   // tombol baru
    onOpenBatchList: () -> Unit,
    onScanTimeline: () -> Unit,
    onLogout: () -> Unit,
) {
    val bgColor = Color(0xFF050816)
    val cardColor = Color(0xFF15192A)
    val accent = Color(0xFF8E88FF)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Text(
            text = "Tea Traceability",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White
        )

        // Kartu wallet + role
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Wallet Address",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB0B6D6)
                )
                Text(
                    text = shortenAddress(walletAddress),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Role Aktif",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB0B6D6)
                )
                Text(
                    text = activeRole,
                    style = MaterialTheme.typography.bodyLarge,
                    color = accent
                )
            }
        }

        // Grid menu 2x3 (Process, Accept, Propose, Daftar Batch, Scan Timeline)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeMenuCard(
                    title = "Process Lot",
                    icon = Icons.Default.PlayArrow,
                    onClick = onProcessLot,
                    cardColor = cardColor,
                    accent = accent
                )
                HomeMenuCard(
                    title = "Accept Transfer",
                    icon = Icons.Default.Schedule,
                    onClick = onAcceptTransfer,
                    cardColor = cardColor,
                    accent = accent
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeMenuCard(
                    title = "Propose Transfer",
                    icon = Icons.Default.SwapHoriz,
                    onClick = onProposeTransfer,        // panggil callback ke screen propose
                    cardColor = cardColor,
                    accent = accent
                )
                HomeMenuCard(
                    title = "Daftar Batch",
                    icon = Icons.AutoMirrored.Filled.List,
                    onClick = onOpenBatchList,
                    cardColor = cardColor,
                    accent = accent
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeMenuCard(
                    title = "Scan Timeline",
                    icon = Icons.Default.Schedule,
                    onClick = onScanTimeline,
                    cardColor = cardColor,
                    accent = accent
                )

                // kartu dummy biar grid tetap 2 kolom
                Spacer(
                    modifier = Modifier
                        .weight(1f)
                        .height(0.dp)
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text("Logout")
        }
    }
}

@Composable
private fun HomeMenuCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    cardColor: Color,
    accent: Color,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent
            )
            Text(
                text = title,
                color = Color.White,
            )
        }
    }
}


private fun shortenAddress(addr: String): String {
    if (addr.length <= 10) return addr
    return addr.take(6) + "..." + addr.takeLast(4)
}
