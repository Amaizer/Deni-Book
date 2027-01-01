package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppLanguage
import com.example.domain.DateUtils
import com.example.ui.components.CustomerFormDialog
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HowToUseScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen

enum class MainTab {
    HOME,
    REPORTS,
    SETTINGS,
}

@Composable
fun DeniBookApp(
    viewModel: DeniBookViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { stringsFor(uiState.language) }
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var showGuideOverlay by remember { mutableStateOf(false) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackupFromUri(uri)
        }
    }

    val launchExport = {
        val (y, m, d) = DateUtils.ymdFromEpochDay(uiState.todayEpochDay)
        val fileName = "deni-book-backup-$y-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}.json"
        exportLauncher.launch(fileName)
    }

    val launchImport = {
        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            when (message) {
                is UiMessage.Text -> snackbarHostState.showSnackbar(message.value)
            }
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        // Pending backup restore confirmation dialog
        uiState.pendingRestorePayload?.let { payload ->
            AlertDialog(
                onDismissRequest = { viewModel.dismissPendingRestore() },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                title = { Text(strings.confirmRestoreTitle) },
                text = {
                    Text(
                        strings.confirmRestoreBody(
                            payload.customers.size,
                            payload.debts.size,
                            payload.payments.size,
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.confirmPendingRestore() },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("confirm_restore_button"),
                    ) {
                        Text(strings.restoreConfirmButton)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.dismissPendingRestore() },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(strings.cancel)
                    }
                },
            )
        }

        if (showAddCustomerDialog) {
            CustomerFormDialog(
                onDismiss = { showAddCustomerDialog = false },
                onSave = { name, phone, notes ->
                    showAddCustomerDialog = false
                    viewModel.addCustomer(name, phone, notes)
                },
            )
        }

        // First-launch onboarding guide or manually reopened guide
        if (!uiState.hasSeenGuide || showGuideOverlay) {
            if (showGuideOverlay) {
                BackHandler { showGuideOverlay = false }
            }
            HowToUseScreen(
                currentLanguage = uiState.language,
                onLanguageChange = { viewModel.setLanguage(it) },
                onStart = {
                    viewModel.markGuideSeen()
                    showGuideOverlay = false
                },
            )
            return@CompositionLocalProvider
        }

        // Customer detail secondary screen
        val selectedSummary = selectedCustomerId?.let { id ->
            uiState.dashboard.customerSummaries.find { it.customer.id == id }
        }
        if (selectedSummary != null) {
            BackHandler { selectedCustomerId = null }
            CustomerDetailScreen(
                summary = selectedSummary,
                todayEpochDay = uiState.todayEpochDay,
                onBack = { selectedCustomerId = null },
                onUpdateCustomer = { c, name, phone, notes ->
                    viewModel.updateCustomer(c, name, phone, notes)
                },
                onDeleteCustomer = { c ->
                    viewModel.deleteCustomer(c) {
                        selectedCustomerId = null
                    }
                },
                onAddDebt = { amount, item, date, due ->
                    viewModel.addDebt(selectedSummary.customer.id, amount, item, date, due)
                },
                onDeleteDebt = { debt -> viewModel.deleteDebt(debt) },
                onAddPayment = { amount, note, date ->
                    viewModel.addPayment(
                        customerId = selectedSummary.customer.id,
                        amountCents = amount,
                        currentBalanceCents = selectedSummary.balanceCents,
                        note = note,
                        dateEpochDay = date,
                    )
                },
                onDeletePayment = { payment -> viewModel.deletePayment(payment) },
                onShowMessage = { msg -> viewModel.showMessage(msg) },
                snackbarHostState = snackbarHostState,
            )
            return@CompositionLocalProvider
        }

        // If a non-home tab is active, back returns to Home tab cleanly
        if (activeTab != MainTab.HOME) {
            BackHandler { activeTab = MainTab.HOME }
        }

        val navItems = listOf(
            NavItem(MainTab.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            NavItem(MainTab.REPORTS, strings.navReports, Icons.Rounded.Assessment, Icons.Outlined.Assessment, "nav_reports"),
            NavItem(MainTab.SETTINGS, strings.navSettings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            navItems.forEach { item ->
                                val selected = activeTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = item.tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1) },
                                    modifier = Modifier.testTag(item.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            Spacer(modifier = Modifier.size(16.dp))
                            navItems.forEach { item ->
                                val selected = activeTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { activeTab = item.tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label,
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1) },
                                    modifier = Modifier.testTag(item.testTag),
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (activeTab) {
                            MainTab.HOME -> HomeScreen(
                                uiState = uiState,
                                onSearchChange = { viewModel.setSearchQuery(it) },
                                onFilterChange = { viewModel.setActiveFilter(it) },
                                onAddCustomerClick = { showAddCustomerDialog = true },
                                onCustomerClick = { id -> selectedCustomerId = id },
                                onHelpClick = { showGuideOverlay = true },
                                onBackupClick = { activeTab = MainTab.SETTINGS },
                                onToggleLanguage = {
                                    val next = if (uiState.language == AppLanguage.EN) AppLanguage.SW else AppLanguage.EN
                                    viewModel.setLanguage(next)
                                },
                            )
                            MainTab.REPORTS -> ReportsScreen(
                                uiState = uiState,
                                onCustomerClick = { id -> selectedCustomerId = id },
                            )
                            MainTab.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                onLanguageChange = { viewModel.setLanguage(it) },
                                onExportBackup = launchExport,
                                onImportBackup = launchImport,
                                onOpenGuide = { showGuideOverlay = true },
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class NavItem(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)
