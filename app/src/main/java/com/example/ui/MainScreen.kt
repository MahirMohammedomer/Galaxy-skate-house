package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppMode
import com.example.model.Rental
import com.example.ui.components.AppTopBar
import com.example.ui.components.ConfirmReturnDialog
import com.example.ui.components.NewRentalDialog
import com.example.ui.components.PinDialog
import com.example.ui.screens.AdminSettingsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryStatsScreen
import com.example.ui.screens.SnackRegisterScreen
import com.example.ui.theme.SkateCyan
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.RentalViewModel
import kotlinx.coroutines.launch

import com.example.ui.screens.AccessGatekeeperScreen

@Composable
fun MainScreen(viewModel: RentalViewModel) {
    val isDeviceUnlocked by viewModel.isDeviceUnlocked.collectAsStateWithLifecycle()
    val unlockError by viewModel.unlockError.collectAsStateWithLifecycle()
    val pinPromptReason by viewModel.pinPromptReason.collectAsStateWithLifecycle()

    val currentMode by viewModel.appMode.collectAsStateWithLifecycle()
    val pinDialogVisible by viewModel.pinDialogVisible.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()
    val currentTime by viewModel.currentTime.collectAsStateWithLifecycle()

    val activeRentals by viewModel.activeRentals.collectAsStateWithLifecycle()
    val historyRentals by viewModel.historyRentals.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    val snackItems by viewModel.snackItems.collectAsStateWithLifecycle()
    val snackSales by viewModel.snackSales.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Active, 1: Snacks, 2: History, 3: Settings
    var isNewRentalDialogOpen by remember { mutableStateOf(false) }
    var rentalToReturn by remember { mutableStateOf<Rental?>(null) }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Security Gatekeeper: Block unauthorized devices from viewing anything
    if (!isDeviceUnlocked) {
        AccessGatekeeperScreen(
            ownerEmail = settings.ownerEmail,
            errorMessage = unlockError,
            onUnlock = { code -> viewModel.unlockDevice(code) }
        )
        return
    }

    Scaffold(
        topBar = {
            AppTopBar(
                currentMode = currentMode,
                syncState = syncState,
                onSwitchToAdmin = { viewModel.requestSwitchToAdmin() },
                onSwitchToStaff = {
                    viewModel.switchToStaff()
                    if (selectedTab == 3 || selectedTab == 2) selectedTab = 0
                },
                onTriggerSync = { viewModel.triggerSync() }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp
            ) {
                // Tab 0: Active Rentals
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                            contentDescription = "Active Rentals"
                        )
                    },
                    label = {
                        Text(
                            text = "Live (${activeRentals.size})",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = SkateCyan,
                        indicatorColor = SkateCyan.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.testTag("nav_active_tab")
                )

                // Tab 1: Snacks & Concessions
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Fastfood,
                            contentDescription = "Snacks"
                        )
                    },
                    label = {
                        Text(
                            text = "Snacks",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = WarningAmber,
                        indicatorColor = WarningAmber.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.testTag("nav_snacks_tab")
                )

                // Tab 2: History & Statistics (Admin PIN Protected)
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = {
                        if (currentMode == AppMode.ADMIN) {
                            selectedTab = 2
                        } else {
                            viewModel.requestSwitchToAdmin("Admin PIN required to access Business Revenue & Totals")
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentMode == AppMode.ADMIN) Icons.Default.BarChart else Icons.Default.Lock,
                            contentDescription = "History & Stats"
                        )
                    },
                    label = {
                        Text(
                            text = if (currentMode == AppMode.ADMIN) "Totals" else "Totals (PIN)",
                            fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = SkateCyan,
                        indicatorColor = SkateCyan.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.testTag("nav_history_tab")
                )

                // Tab 3: Settings
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = {
                        if (currentMode == AppMode.ADMIN) {
                            selectedTab = 3
                        } else {
                            viewModel.requestSwitchToAdmin()
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentMode == AppMode.ADMIN) Icons.Default.Settings else Icons.Default.Lock,
                            contentDescription = "Settings"
                        )
                    },
                    label = {
                        Text(
                            text = if (currentMode == AppMode.ADMIN) "Settings" else "Admin Lock",
                            fontWeight = if (selectedTab == 3) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = SkateCyan,
                        indicatorColor = SkateCyan.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.testTag("nav_settings_tab")
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(targetState = selectedTab, label = "tab_fade") { tab ->
                when (tab) {
                    0 -> DashboardScreen(
                        activeRentals = activeRentals,
                        stats = stats,
                        currentTime = currentTime,
                        currentMode = currentMode,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { viewModel.searchQuery.value = it },
                        onRequestNewRental = { isNewRentalDialogOpen = true },
                        onRequestReturn = { rental -> rentalToReturn = rental },
                        onTogglePause = { rental -> viewModel.togglePauseRental(rental) }
                    )
                    1 -> SnackRegisterScreen(
                        snackItems = snackItems,
                        snackSales = snackSales,
                        cart = cart,
                        currentMode = currentMode,
                        onAddToCart = { viewModel.addToCart(it) },
                        onRemoveFromCart = { viewModel.removeFromCart(it) },
                        onClearCart = { viewModel.clearCart() },
                        onCompleteSale = {
                            viewModel.completeSnackSale { sale ->
                                scope.launch {
                                    snackbarHostState.showSnackbar("Recorded snack sale! (${sale.totalBirr.toInt()} Birr)")
                                }
                            }
                        },
                        onSaveSnackItem = { name, price, category, id ->
                            viewModel.saveSnackItem(name, price, category, id) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Snack item saved!")
                                }
                            }
                        },
                        onDeleteSnackItem = { id ->
                            viewModel.deleteSnackItem(id) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Snack item removed.")
                                }
                            }
                        }
                    )
                    2 -> HistoryStatsScreen(
                        historyRentals = historyRentals,
                        stats = stats
                    )
                    3 -> {
                        if (currentMode == AppMode.ADMIN) {
                            AdminSettingsScreen(
                                settings = settings,
                                syncState = syncState,
                                onSaveSettings = { updated ->
                                    viewModel.updateSettings(updated)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Configuration saved successfully")
                                    }
                                },
                                onTestConnection = { url, key, onResult ->
                                    viewModel.testSupabaseConnection(url, key, onResult)
                                },
                                onTriggerSync = { viewModel.triggerSync() },
                                onDisconnectAllSharedSessions = { onComplete ->
                                    viewModel.disconnectAllSharedSessions { newKey ->
                                        onComplete(newKey)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Disconnected all other shared sessions!")
                                        }
                                    }
                                },
                                onExportBackup = { onResult ->
                                    viewModel.exportBusinessBackup(onResult)
                                },
                                onImportBackup = { json, onResult ->
                                    viewModel.importBusinessBackup(json) { success, count, msg ->
                                        onResult(success, count, msg)
                                    }
                                }
                            )
                        } else {
                            DashboardScreen(
                                activeRentals = activeRentals,
                                stats = stats,
                                currentTime = currentTime,
                                currentMode = currentMode,
                                searchQuery = searchQuery,
                                onSearchQueryChange = { viewModel.searchQuery.value = it },
                                onRequestNewRental = { isNewRentalDialogOpen = true },
                                onRequestReturn = { rental -> rentalToReturn = rental },
                                onTogglePause = { rental -> viewModel.togglePauseRental(rental) }
                            )
                        }
                    }
                }
            }
        }
    }

    // New Rental Dialog
    if (isNewRentalDialogOpen) {
        NewRentalDialog(
            settings = settings,
            isSkateInUse = { skateNum -> viewModel.isSkateNumberInUse(skateNum) },
            onDismiss = { isNewRentalDialogOpen = false },
            onConfirm = { skateNumber, customerName, durationMinutes, priceBirr, photoPath, photoBase64 ->
                viewModel.startRental(
                    skateNumber = skateNumber,
                    customerName = customerName,
                    durationMinutes = durationMinutes,
                    priceBirr = priceBirr,
                    photoPath = photoPath,
                    photoBase64 = photoBase64,
                    onSuccess = {
                        isNewRentalDialogOpen = false
                        scope.launch {
                            val ident = if (!skateNumber.isNullOrBlank()) "#$skateNumber" else (customerName ?: "")
                            snackbarHostState.showSnackbar("Started rental for $ident ($durationMinutes min, ${priceBirr.toInt()} Birr)")
                        }
                    }
                )
            }
        )
    }

    // Confirm Return Dialog
    rentalToReturn?.let { rental ->
        ConfirmReturnDialog(
            rental = rental,
            currentTime = currentTime,
            onDismiss = { rentalToReturn = null },
            onConfirmReturn = {
                viewModel.returnRental(rental.id) {
                    rentalToReturn = null
                    scope.launch {
                        snackbarHostState.showSnackbar("Skate returned successfully! (${rental.priceBirr.toInt()} Birr)")
                    }
                }
            }
        )
    }

    // PIN Entry Dialog for Admin access
    if (pinDialogVisible) {
        PinDialog(
            errorMessage = pinError,
            subtitle = pinPromptReason,
            onDismiss = { viewModel.dismissPinDialog() },
            onConfirmPin = { enteredPin ->
                val wasTotalsRequest = pinPromptReason?.contains("Totals") == true
                val ok = viewModel.verifyPinAndSetAdmin(enteredPin)
                if (ok) {
                    selectedTab = if (wasTotalsRequest) 2 else 3
                    scope.launch {
                        snackbarHostState.showSnackbar("Switched to Admin Mode")
                    }
                }
            }
        )
    }
}
