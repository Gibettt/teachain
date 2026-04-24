package com.example.teh

//noinspection UsingMaterialAndMaterial3Libraries
//noinspection UsingMaterialAndMaterial3Libraries
//noinspection UsingMaterialAndMaterial3Libraries
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.rememberModalBottomSheetState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.teh.data.model.RoleCheckRequest
import com.example.teh.data.remote.api.ApiClient

import com.example.teh.data.repository.TraceRepository
import com.example.teh.feature.batch.AddStepScreen
import com.example.teh.feature.batch.BatchViewModel
import com.example.teh.feature.batch.CreateBatchScreen
import com.example.teh.feature.batch.ProposeTransferScreen
import com.example.teh.ui.admin.AdminHomeScreen
import com.example.teh.ui.admin.AdminViewModel
import com.example.teh.ui.admin.GrantRoleScreen
import com.example.teh.ui.admin.HasRoleScreen
import com.example.teh.ui.admin.RevokeRoleScreen
import com.example.teh.ui.admin.TransferOwnershipScreen
import com.example.teh.ui.admin.ValidStepsScreen
import com.example.teh.ui.dashboard.DashboardScreen
import com.example.teh.ui.dashboard.DashboardViewModel
import com.example.teh.ui.processlot.ProcessLotScreen
import com.example.teh.ui.profile.ProfileScreen
import com.example.teh.ui.role.ConnectWalletScreen
import com.example.teh.ui.role.ModeSelectScreen
import com.example.teh.ui.role.RoleLoginScreen
import com.example.teh.ui.scan.QrScanScreen
import com.example.teh.ui.scan.ScanScreen
import com.example.teh.ui.scan.ScanViewModel
import com.example.teh.ui.transfer.AcceptTransferScreen
import com.google.accompanist.navigation.material.ExperimentalMaterialNavigationApi
import com.google.accompanist.navigation.material.ModalBottomSheetLayout
import com.google.accompanist.navigation.material.rememberBottomSheetNavigator
import com.reown.appkit.client.AppKit
import com.reown.appkit.ui.appKitGraph
import com.reown.appkit.ui.openAppKit
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterialApi::class, ExperimentalMaterialNavigationApi::class)
@Composable
fun TehAppRoot(
    repository: TraceRepository,
    batchVm: BatchViewModel
) {
    val sheetState = rememberModalBottomSheetState(
        initialValue = ModalBottomSheetValue.Hidden,
        skipHalfExpanded = true
    )
    val bottomSheetNavigator = rememberBottomSheetNavigator()

    // IMPORTANT: pakai overload ini (register navigator otomatis)
    val navController = rememberNavController(bottomSheetNavigator)

    // ACTIVE ROLE STATE
    var activeRoleName by remember { mutableStateOf<String?>(null) }
    var activeRoleAddress by remember { mutableStateOf<String?>(null) }

    val scanVm = remember { ScanViewModel(repository) }

    val adminVm = remember { AdminViewModel(ApiClient.api) }

    val dashboardVm: DashboardViewModel = viewModel()
    val notifCount by dashboardVm.notifCount.collectAsState()
    val incoming by dashboardVm.incoming.collectAsState()

    LaunchedEffect(activeRoleAddress) {
        dashboardVm.startPolling(activeRoleAddress)
    }

    ModalBottomSheetLayout(bottomSheetNavigator = bottomSheetNavigator) {

        Scaffold(modifier = Modifier.fillMaxSize()) { padding ->

            NavHost(
                navController = navController,
                startDestination = "mode_select",
                modifier = Modifier.padding(padding)
            ) {
                //Mode Selecttt
                composable("mode_select") {
                    ModeSelectScreen(
                        onSelectAdmin = { navController.navigate("connect_wallet/admin") },
                        onSelectRole  = { navController.navigate("connect_wallet/role") }
                    )
                }

                // 2) CONNECT WALLET
                composable(
                    "connect_wallet/{mode}",
                    arguments = listOf(navArgument("mode") { type = NavType.StringType })
                ) { backStack ->
                    val mode = backStack.arguments?.getString("mode") ?: "role"
                    val scope = rememberCoroutineScope()
                    var connectError by remember { mutableStateOf<String?>(null) }

                    ConnectWalletScreen(
                        mode = mode,
                        errorMessage = connectError,
                        onConnected = { address ->          
                            scope.launch {
                                connectError = null

                                if (mode == "admin") {
                                    try {
                                        // ✅ cek admin (via backend -> smart contract)
                                        val res = ApiClient.api.checkRole(
                                            RoleCheckRequest(
                                                address = address,
                                                role = "Admin"
                                            )
                                        )
                                        if (res.allowed) {
                                            activeRoleAddress = address
                                            activeRoleName = "Admin"
                                            navController.navigate("admin_home") {
                                                popUpTo("mode_select") { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        } else {
                                            connectError = "❌ ${res.message ?: "Wallet ini tidak terdaftar sebagai Admin. Pastikan Anda menggunakan wallet yang benar."}"
                                            activeRoleAddress = null
                                            activeRoleName = null
                                            // Putus sesi agar user bisa mencoba wallet lain dari awal
                                            // tanpa meninggalkan AppKit dalam kondisi limbo
                                            runCatching { AppKit.disconnect(onSuccess = {}, onError = {}) }
                                        }
                                    } catch (e: Exception) {
                                        connectError = "⚠️ Gagal memverifikasi admin: ${e.message}\nPastikan server backend berjalan."
                                    }
                                } else {
                                    // mode role: lanjut pilih role
                                    activeRoleAddress = address
                                    activeRoleName = null

                                    navController.navigate("dashboard") {
                                        popUpTo("mode_select") { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            }

                            
                        },
                        onBack = { navController.popBackStack() },
                        onOpenAppKit = { navController.openAppKit() }
                    )
                }

                // -------------------------
                // ROLE LOGIN
                // -------------------------
                composable("role_login") {
                    val scope = rememberCoroutineScope()
                    var roleError by remember { mutableStateOf<String?>(null) }

                    RoleLoginScreen(
                        prefilledWallet = activeRoleAddress,
                        errorMessage = roleError,
                        onSubmit = { wallet, role ->
                            scope.launch {
                                try {
                                    val res = ApiClient.api.checkRole(
                                        RoleCheckRequest(address = wallet, role = role)
                                    )
                                    if (res.allowed) {
                                        activeRoleAddress = wallet
                                        activeRoleName = role
                                        navController.navigate("role_login") {
                                            popUpTo("mode_select") { inclusive = true }
                                        }
                                    } else {
                                        roleError = res.message ?: "Role belum di-grant untuk wallet ini"
                                    }
                                } catch (e: Exception) {
                                    roleError = "Gagal cek role: ${e.message}"
                                }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                //ADMIN HOME
                composable("admin_home") {
                    AdminHomeScreen(
                        viewModel = adminVm,
                        onGrantRole = { chain -> navController.navigate("grantRole/${chain.chainIdDec}") },
                        onRevokeRole = { chain -> navController.navigate("admin_revoke_role/${chain.chainIdDec}") },
                        onHasRole = { chain -> navController.navigate("admin_has_role/${chain.chainIdDec}") },
                        onGetValidSteps = { chain -> navController.navigate("admin_valid_steps/${chain.chainIdDec}") },
                        onTransferOwnership = { chain -> navController.navigate("admin_transfer_ownership/${chain.chainIdDec}") },
                        adminAddress = activeRoleAddress,
                        rpcUrlSepolia = BuildConfig.RPC_URL,
                        rpcUrlMainnet = BuildConfig.RPC_URL_MAINNET
                    )
                }

                // -------------------------
                // DASHBOARD
                // -------------------------
                composable("dashboard") {
                    DashboardScreen(
                        roleName = activeRoleName,
                        address = activeRoleAddress,
                        notificationCount = notifCount,
                        incomingTransfers = incoming,
                        isWalletConnected = activeRoleAddress != null,
                        repository = repository,
                        // onOpenBatchDetail handles internal navigation now, so we can pass empty or handle deep links
                        onOpenBatchDetail = { /* Handled internally by nested nav */ },
                        onOpenCreateBatch = { navController.navigate("batch_create") },
                        onScanTimeline = { navController.navigate("scan_camera") },
                        onLogout = {
                            activeRoleAddress = null
                            activeRoleName = null

                            // optional: disconnect AppKit (kalau kamu sudah pakai AppKit)
                            try {
                                AppKit.disconnect(
                                    onSuccess = { },
                                    onError = { }
                                )
                            } catch (_: Exception) { }

                            navController.popBackStack("dashboard", true)
                            navController.navigate("mode_select")
                        },
                        onOpenCreateLot = {
                            if (activeRoleAddress.isNullOrBlank()) {
                                navController.navigate("connect_wallet/role")
                            } else if (activeRoleName.isNullOrBlank()) {
                                navController.navigate("role_login")
                            } else {
                                navController.navigate("batch_create")
                            }
                        },
                        onOpenProposeTransfer = { navController.navigate("propose_transfer") },
                        onOpenProcessLot = { navController.navigate("process_lot") },
                        onOpenAcceptTransfer = { navController.navigate("accept_transfer") },
                        onOpenGrantRole = { navController.navigate("admin_grant_role") },
                        onOpenAddStep = { id -> navController.navigate("batch_add_step/$id") }
                    )
                }

                // -------------------------
                // PROFILE - NOTE: This is likely redundant now as it's inside Dashboard, 
                // but if used standalone elsewhere, we can keep it. 
                // However, user request was specific to persist bottom bar, which means we use Dashboard.
                // Keeping it here creates duplicate routes if Dashboard also defines "profile"??
                // Dashboard defines internal "profile". Top level defines "profile".
                // If we navigate to "profile" from here, we get no bottom bar.
                // Dashboard handles its own profile.
                // Removing this TOP LEVEL profile route to encourage using Dashboard's one.
                // -------------------------
                /* 
                composable("profile") {
                    ProfileScreen( ... ) 
                }
                */

                // -------------------------
                // LIST BATCH & DETAIL BATCH REMOVED (NOW IN DASHBOARD)
                // -------------------------

                // -------------------------
                // ADD STEP
                // -------------------------
                composable(
                    "batch_add_step/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) {
                    val id = it.arguments?.getString("id") ?: ""
                    AddStepScreen(
                        batchId = id,
                        viewModel = batchVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                // -------------------------
                // CREATE BATCH
                // -------------------------
                composable("batch_create") {
                    CreateBatchScreen(
                        viewModel = batchVm,
                        onBack = { navController.popBackStack() },
                        onOpenTransfer = { navController.navigate("propose_transfer") }
                    )
                }

                // -------------------------
                // PROPOSE TRANSFER
                // -------------------------
                composable("propose_transfer") {
                    ProposeTransferScreen(
                        viewModel = batchVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                // -------------------------
                // PROCESS LOT
                // -------------------------
                composable("process_lot") {
                    ProcessLotScreen(
                        roleName = activeRoleName,
                        address = activeRoleAddress,
                        onBack = { navController.popBackStack() },
                        onProposeTransfer = { lotId ->
                            // arahkan ke screen ProposeTransfer, kirim lotId
                            navController.navigate("propose_transfer?lotId=$lotId")
                        }
                    )
                }

                // -------------------------
                // ACCEPT TRANSFER
                // -------------------------
                composable("accept_transfer") {
                    AcceptTransferScreen(
                        address = activeRoleAddress,
                        onBack = { navController.popBackStack() },
                        onGoProcessLot = {
                            navController.navigate("process_lot")
                        }
                    )
                }

                // -------------------------
                // SCAN QR (Camera specific, top level)
                // -------------------------
                composable("scan_camera") {
                    QrScanScreen(
                        onResult = {
                            scanVm.scan(it)
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                // -------------------------
                // GRANT ROLE ADMIN
                // -------------------------
                composable(
                    route = "grantRole/{chainId}",
                    arguments = listOf(navArgument("chainId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val chainId = backStackEntry.arguments?.getString("chainId") ?: BuildConfig.CHAIN_ID

                    GrantRoleScreen(
                        viewModel = adminVm,
                        callerAddress = activeRoleAddress,
                        chainId = chainId,
                        onBack = { navController.popBackStack() }
                    )
                }


                composable(
                    route = "admin_revoke_role/{chainId}",
                    arguments = listOf(navArgument("chainId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val chainId = backStackEntry.arguments?.getString("chainId") ?: BuildConfig.CHAIN_ID

                    RevokeRoleScreen(
                        viewModel = adminVm,
                        callerAddress = activeRoleAddress,
                        chainId = chainId,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = "admin_has_role/{chainId}",
                    arguments = listOf(navArgument("chainId") { type = NavType.StringType })
                ) {
                    HasRoleScreen(viewModel = adminVm, onBack = { navController.popBackStack() })
                }

                composable(
                    route = "admin_valid_steps/{chainId}",
                    arguments = listOf(navArgument("chainId") { type = NavType.StringType })
                ) {
                    ValidStepsScreen(viewModel = adminVm, onBack = { navController.popBackStack() })
                }

                composable(
                    route = "admin_transfer_ownership/{chainId}",
                    arguments = listOf(navArgument("chainId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val chainId = backStackEntry.arguments?.getString("chainId") ?: BuildConfig.CHAIN_ID

                    TransferOwnershipScreen(
                        viewModel = adminVm,
                        callerAddress = activeRoleAddress,
                        chainId = chainId,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 3) WAJIB: taruh di DALAM NavHost builder (biasanya paling bawah)
                appKitGraph(navController)
            }
        }
    }
}
