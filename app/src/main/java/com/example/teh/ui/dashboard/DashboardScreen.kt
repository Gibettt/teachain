package com.example.teh.ui.dashboard

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.teh.data.remote.api.TraceabilityApi
import com.example.teh.ui.batchdetail.BatchDetailScreen
import com.example.teh.ui.batchdetail.BatchDetailViewModel
import com.example.teh.ui.batchlist.BatchListScreen
import com.example.teh.ui.batchlist.BatchListViewModel
import com.example.teh.ui.profile.ProfileScreen
import com.example.teh.ui.scan.ScanScreen
import com.example.teh.ui.scan.ScanViewModel

enum class BottomMenu(val label: String, val icon: ImageVector, val route: String) {
    Home("Home", Icons.Default.Menu, "home"),
    Activity("Batch", Icons.AutoMirrored.Filled.List, "batch_graph"),
    Scan("Scan", Icons.Default.Camera, "scan"),
    Profile("Profile", Icons.Default.Settings, "profile")
}

@Composable
fun glowAnimation(): Float {
    val infinite = rememberInfiniteTransition(label = "glow")
    return infinite.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1600, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "glowValue"
    ).value
}

@Composable
fun PremiumBottomBar(
    selectedRoute: String?,
    notice: Int,
    onSelect: (BottomMenu) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        BottomMenu.values().forEach { menu ->
            val isSelected = when (menu) {
                BottomMenu.Activity -> selectedRoute?.startsWith("batch_") == true
                else -> selectedRoute == menu.route
            }

            NavigationBarItem(
                selected = isSelected,
                onClick = { onSelect(menu) },
                icon = {
                    Box {
                        Icon(
                            imageVector = menu.icon,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (menu == BottomMenu.Activity && notice > 0) {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.error,
                                modifier = Modifier.offset(x = 12.dp, y = (-6).dp)
                            ) {
                                Text(notice.toString())
                            }
                        }
                    }
                },
                label = { 
                    Text(
                        menu.label, 
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    ) 
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    roleName: String?,
    address: String?,
    notificationCount: Int,
    isWalletConnected: Boolean,
    repository: com.example.teh.data.repository.TraceRepository,
    onOpenBatchDetail: (String) -> Unit = {},
    onOpenCreateBatch: () -> Unit,
    onScanTimeline: () -> Unit,
    onLogout: () -> Unit,
    onOpenCreateLot: () -> Unit,
    onOpenProposeTransfer: () -> Unit,
    onOpenProcessLot: () -> Unit,
    onOpenAcceptTransfer: () -> Unit,
    onOpenGrantRole: () -> Unit,
    onOpenAddStep: (String) -> Unit,
    incomingTransfers: List<TraceabilityApi.IncomingTransfer>,
    onGrantRole: (String) -> Unit = {},
    onRevokeRole: (String) -> Unit = {},
    onHasRole: (String) -> Unit = {},
    onGetValidSteps: (String) -> Unit = {},
    onTransferOwnership: (String) -> Unit = {}
) {
    val dashboardNavController = rememberNavController()
    val navBackStackEntry by dashboardNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val batchListVm = remember { BatchListViewModel(repository) }
    val scanVm = remember { ScanViewModel(repository) }

    val snackbarHostState = remember { SnackbarHostState() }
    var lastCount by remember { mutableStateOf(0) }
    var showNotificationPopup by remember { mutableStateOf(false) }

    LaunchedEffect(notificationCount) {
        if (notificationCount > lastCount) {
            val diff = notificationCount - lastCount
            snackbarHostState.showSnackbar(
                message = "Ada $diff transfer baru ke role kamu"
            )
        }
        lastCount = notificationCount
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (currentRoute == BottomMenu.Home.route) {
                TopAppBar(
                    title = { 
                        Text(
                            "Tea Traceability", 
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        ) 
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    actions = {
                        Box {
                            IconButton(onClick = { showNotificationPopup = !showNotificationPopup }) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            if (notificationCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(8.dp)
                                )
                            }

                            if (showNotificationPopup) {
                                Popup(
                                    alignment = Alignment.TopEnd,
                                    onDismissRequest = { showNotificationPopup = false }
                                ) {
                                    Card(
                                        modifier = Modifier
                                            .padding(top = 48.dp, end = 8.dp)
                                            .width(320.dp)
                                            .heightIn(max = 400.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(
                                                text = "Notifikasi",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            
                                            if (incomingTransfers.isEmpty()) {
                                                Box(
                                                    modifier = Modifier.fillMaxWidth().height(100.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "Belum ada notifikasi baru",
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        style = MaterialTheme.typography.bodyMedium
                                                    )
                                                }
                                            } else {
                                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    items(incomingTransfers) { transfer ->
                                                        Card(
                                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                                                            shape = RoundedCornerShape(12.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Column(modifier = Modifier.padding(12.dp)) {
                                                                Text(
                                                                    text = "Transfer Masuk",
                                                                    color = MaterialTheme.colorScheme.secondary,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                                Text(
                                                                    text = "Lot ID: ${transfer.lotId}",
                                                                    color = MaterialTheme.colorScheme.onBackground,
                                                                    style = MaterialTheme.typography.bodyMedium
                                                                )
                                                                Text(
                                                                    text = "Dari: ${transfer.from.take(6)}...${transfer.from.takeLast(4)}",
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    style = MaterialTheme.typography.bodySmall
                                                                )
                                                                Spacer(modifier = Modifier.height(8.dp))
                                                                Button(
                                                                    onClick = {
                                                                        showNotificationPopup = false
                                                                        onOpenAcceptTransfer()
                                                                    },
                                                                    modifier = Modifier.fillMaxWidth().height(36.dp),
                                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                                                    contentPadding = PaddingValues(0.dp)
                                                                ) {
                                                                    Text("Tinjau", fontSize = 12.sp)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            PremiumBottomBar(
                selectedRoute = currentRoute,
                notice = notificationCount,
                onSelect = { menu ->
                    val targetRoute = if (menu == BottomMenu.Activity) "batch_list" else menu.route
                    dashboardNavController.navigate(targetRoute) {
                        popUpTo(dashboardNavController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        },
        floatingActionButton = {
            if (currentRoute == BottomMenu.Home.route) {
                FloatingActionButton(
                    onClick = { 
                         dashboardNavController.navigate(BottomMenu.Scan.route) {
                             popUpTo(dashboardNavController.graph.findStartDestination().id) { saveState = true }
                             launchSingleTop = true
                             restoreState = true
                         }
                    }, 
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Camera, null)
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(bottom = padding.calculateBottomPadding())) {
            NavHost(
                navController = dashboardNavController,
                startDestination = BottomMenu.Home.route
            ) {
                composable(BottomMenu.Home.route) {
                    HomePremiumContent(
                        padding = PaddingValues(top = padding.calculateTopPadding()), 
                        roleName = roleName,
                        address = address,
                        notificationCount = notificationCount,
                        onOpenCreateLot = onOpenCreateLot,
                        onOpenProposeTransfer = onOpenProposeTransfer,
                        onOpenProcessLot = onOpenProcessLot,
                        onOpenAcceptTransfer = onOpenAcceptTransfer,
                        onOpenBatchList = { 
                            dashboardNavController.navigate("batch_list") {
                                popUpTo(dashboardNavController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            } 
                        },
                        onOpenScan = { 
                            dashboardNavController.navigate(BottomMenu.Scan.route) {
                                popUpTo(dashboardNavController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenGrantRole = onOpenGrantRole,
                        onLogout = onLogout
                    )
                }

                composable("batch_list") {
                    BatchListScreen(
                        viewModel = batchListVm,
                        onBatchClick = { batchId -> dashboardNavController.navigate("batch_detail/$batchId") },
                        onCreateBatch = onOpenCreateBatch,
                        onScanTimeline = onScanTimeline
                    )
                }

                composable(
                    "batch_detail/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { backStack ->
                    val id = backStack.arguments?.getString("id") ?: ""
                    val detailVm = remember(id) { BatchDetailViewModel(repository) }
                    
                    BatchDetailScreen(
                        batchId = id,
                        viewModel = detailVm,
                        onBack = { dashboardNavController.popBackStack() },
                        onAddStep = { onOpenAddStep(id) }
                    )
                }

                composable(BottomMenu.Scan.route) {
                    ScanScreen(
                        viewModel = scanVm,
                        onOpenCamera = onScanTimeline
                    )
                }

                composable(BottomMenu.Profile.route) {
                    ProfileScreen(
                        roleName = roleName,
                        address = address,
                        onBack = { 
                            dashboardNavController.navigate(BottomMenu.Home.route) {
                                popUpTo(dashboardNavController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onLogout = onLogout
                    )
                }
            }
        }
    }
}

@Composable
fun HomePremiumContent(
    padding: PaddingValues,
    roleName: String?,
    address: String?,
    notificationCount: Int,
    onOpenCreateLot: () -> Unit,
    onOpenProposeTransfer: () -> Unit,
    onOpenProcessLot: () -> Unit,
    onOpenAcceptTransfer: () -> Unit,
    onOpenBatchList: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenGrantRole: () -> Unit,
    onLogout: () -> Unit
) {
    val role = roleName ?: "Guest"

    val shortAddress = address?.let {
        if (it.length > 12) it.take(6) + "..." + it.takeLast(4)
        else it
    } ?: "-"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {

        // CARD WALLET
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(26.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.15f), Color.Transparent),
                            radius = 400f
                        )
                    )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text("Wallet Address", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
                    Text(
                        shortAddress,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("Role Aktif", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
                    Text(role, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }

        // NOTIFIKASI TRANSFER MASUK
        if (notificationCount > 0) {
            NotificationCard(
                count = notificationCount,
                onClick = onOpenAcceptTransfer
            )
        }

        // QUICK BUTTONS
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PremiumActionButton(
                label = if (role == "Plucking") "Daftar Batch" else "Proses Batch",
                icon = Icons.AutoMirrored.Filled.List,
                onClick = if (role == "Plucking") onOpenCreateLot else onOpenProcessLot,
                modifier = Modifier.weight(1f)
            )
            PremiumActionButton(
                label = if (role == "Plucking") "Transfer" else "Terima",
                icon = Icons.AutoMirrored.Filled.Send,
                onClick = if (role == "Plucking") onOpenProposeTransfer else onOpenAcceptTransfer,
                modifier = Modifier.weight(1f)
            )
        }

        // MENU LAIN
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PremiumChip(
                label = "Daftar Riwayat",
                icon = Icons.AutoMirrored.Filled.List,
                onClick = onOpenBatchList,
                modifier = Modifier.weight(1f)
            )
            PremiumChip(
                label = "Scan QR",
                icon = Icons.Filled.Camera,
                onClick = onOpenScan,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.weight(1f))

        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
        ) {
            Text("Logout", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun PremiumActionButton(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(85.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                label, 
                color = MaterialTheme.colorScheme.onSurface, 
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PremiumChip(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(56.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(12.dp))
            Text(
                label, 
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun NotificationCard(count: Int, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Transfer Baru", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text("$count transfer menunggu penerimaan", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        }
    }
}
