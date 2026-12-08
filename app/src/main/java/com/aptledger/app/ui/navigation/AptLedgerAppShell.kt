package com.aptledger.app.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aptledger.app.di.AppContainer
import com.aptledger.app.ui.billing.BillingScreen
import com.aptledger.app.ui.billing.BillingTab
import com.aptledger.app.ui.billing.BillingViewModel
import com.aptledger.app.ui.dashboard.DashboardScreen
import com.aptledger.app.ui.dashboard.DashboardViewModel
import com.aptledger.app.ui.expenses.ExpensesAndReportsScreen
import com.aptledger.app.ui.expenses.ExpensesReportsViewModel
import com.aptledger.app.ui.expenses.ExpensesTab
import com.aptledger.app.ui.properties.PropertiesViewModel
import com.aptledger.app.ui.properties.PropertyListScreen
import com.aptledger.app.ui.properties.RoomDetailScreen
import com.aptledger.app.ui.settings.SettingsBackupScreen
import com.aptledger.app.ui.settings.SettingsBackupViewModel
import kotlinx.coroutines.launch

private data class BottomNavTab(
    val routeBase: String,
    val defaultRoute: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    BottomNavTab(
        routeBase = NavRoutes.DASHBOARD,
        defaultRoute = NavRoutes.DASHBOARD,
        label = "看板",
        icon = Icons.Default.Dashboard,
        testTag = "nav_tab_dashboard"
    ),
    BottomNavTab(
        routeBase = NavRoutes.PROPERTIES,
        defaultRoute = NavRoutes.PROPERTIES,
        label = "房源",
        icon = Icons.Default.Apartment,
        testTag = "nav_tab_properties"
    ),
    BottomNavTab(
        routeBase = NavRoutes.BILLING_PATTERN,
        defaultRoute = NavRoutes.billing("bills"),
        label = "账单",
        icon = Icons.AutoMirrored.Filled.ReceiptLong,
        testTag = "nav_tab_billing"
    ),
    BottomNavTab(
        routeBase = NavRoutes.EXPENSES_PATTERN,
        defaultRoute = NavRoutes.expenses("expenses", false),
        label = "收支",
        icon = Icons.Default.AccountBalanceWallet,
        testTag = "nav_tab_expenses"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AptLedgerAppShell(
    container: AppContainer,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val showMessage: (String) -> Unit = remember(snackbarHostState, coroutineScope) {
        { msg ->
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoutePattern = currentDestination?.route

    val showBottomBar = currentRoutePattern in setOf(
        NavRoutes.DASHBOARD,
        NavRoutes.PROPERTIES,
        NavRoutes.BILLING_PATTERN,
        NavRoutes.EXPENSES_PATTERN
    )

    val topTitle = when (currentRoutePattern) {
        NavRoutes.DASHBOARD -> "公寓记账 · 经营看板"
        NavRoutes.PROPERTIES -> "房源与租约"
        NavRoutes.BILLING_PATTERN -> "账单与抄表"
        NavRoutes.EXPENSES_PATTERN -> "支出与报表"
        NavRoutes.ROOM_DETAIL_PATTERN -> "房间详情"
        NavRoutes.SETTINGS_BACKUP -> "设置与备份"
        else -> "公寓记账"
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = false
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = topTitle,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    if (!showBottomBar) {
                        IconButton(
                            onClick = { navController.popBackStack() },
                            modifier = Modifier.testTag("nav_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回"
                            )
                        }
                    }
                },
                actions = {
                    if (currentRoutePattern != NavRoutes.SETTINGS_BACKUP) {
                        IconButton(
                            onClick = { navController.navigate(NavRoutes.SETTINGS_BACKUP) },
                            modifier = Modifier.testTag("nav_settings")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "设置与备份"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == tab.routeBase
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopTab(tab.defaultRoute) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, fontWeight = FontWeight.Medium) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavRoutes.DASHBOARD,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavRoutes.DASHBOARD) {
                val vm: DashboardViewModel = viewModel(
                    factory = DashboardViewModel.factory(
                        repository = container.apartmentRepository,
                        clockProvider = container.clockProvider
                    )
                )
                DashboardScreen(
                    viewModel = vm,
                    onNavigateToRoom = { roomId ->
                        navController.navigate(NavRoutes.roomDetail(roomId))
                    },
                    onNavigateToProperties = {
                        navigateTopTab(NavRoutes.PROPERTIES)
                    },
                    onNavigateToBatchMeter = {
                        navigateTopTab(NavRoutes.billing("meter"))
                    },
                    onNavigateToAddExpense = {
                        navigateTopTab(NavRoutes.expenses("expenses", openAdd = true))
                    },
                    onNavigateToSettingsBackup = {
                        navController.navigate(NavRoutes.SETTINGS_BACKUP)
                    },
                    onShowMessage = showMessage
                )
            }

            composable(NavRoutes.PROPERTIES) {
                val vm: PropertiesViewModel = viewModel(
                    factory = PropertiesViewModel.factory(
                        repository = container.apartmentRepository,
                        clockProvider = container.clockProvider,
                        checkoutSettlementEngine = container.checkoutSettlementEngine
                    )
                )
                PropertyListScreen(
                    viewModel = vm,
                    onNavigateToRoom = { roomId ->
                        navController.navigate(NavRoutes.roomDetail(roomId))
                    },
                    onShowMessage = showMessage
                )
            }

            composable(
                route = NavRoutes.ROOM_DETAIL_PATTERN,
                arguments = listOf(navArgument("roomId") { type = NavType.LongType })
            ) { entry ->
                val roomId = entry.arguments?.getLong("roomId") ?: 0L
                val vm: PropertiesViewModel = viewModel(
                    factory = PropertiesViewModel.factory(
                        repository = container.apartmentRepository,
                        clockProvider = container.clockProvider,
                        checkoutSettlementEngine = container.checkoutSettlementEngine
                    )
                )
                RoomDetailScreen(
                    roomId = roomId,
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() },
                    onShowMessage = showMessage
                )
            }

            composable(
                route = NavRoutes.BILLING_PATTERN,
                arguments = listOf(
                    navArgument("tab") {
                        type = NavType.StringType
                        defaultValue = "bills"
                    }
                )
            ) { entry ->
                val tabArg = entry.arguments?.getString("tab")
                val initialTab = if (tabArg == "meter") BillingTab.BATCH_METER else BillingTab.BILLS
                val vm: BillingViewModel = viewModel(
                    key = "billing_$tabArg",
                    factory = BillingViewModel.factory(
                        repository = container.apartmentRepository,
                        clockProvider = container.clockProvider,
                        billTextFormatter = container.billTextFormatter,
                        billImageGenerator = container.billImageGenerator,
                        shareHelper = container.shareHelper,
                        initialTab = initialTab
                    )
                )
                BillingScreen(
                    viewModel = vm,
                    onShowMessage = showMessage
                )
            }

            composable(
                route = NavRoutes.EXPENSES_PATTERN,
                arguments = listOf(
                    navArgument("tab") {
                        type = NavType.StringType
                        defaultValue = "expenses"
                    },
                    navArgument("openAdd") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { entry ->
                val tabArg = entry.arguments?.getString("tab")
                val openAdd = entry.arguments?.getBoolean("openAdd") ?: false
                val initialTab = if (tabArg == "reports") ExpensesTab.REPORTS else ExpensesTab.EXPENSES
                val vm: ExpensesReportsViewModel = viewModel(
                    key = "expenses_${tabArg}_$openAdd",
                    factory = ExpensesReportsViewModel.factory(
                        repository = container.apartmentRepository,
                        clockProvider = container.clockProvider,
                        initialTab = initialTab
                    )
                )
                ExpensesAndReportsScreen(
                    viewModel = vm,
                    openAddExpenseInitially = openAdd,
                    onShowMessage = showMessage
                )
            }

            composable(NavRoutes.SETTINGS_BACKUP) {
                val vm: SettingsBackupViewModel = viewModel(
                    factory = SettingsBackupViewModel.factory(
                        appContext = container.appContext,
                        exportCoordinator = container.exportCoordinator,
                        backupManager = container.backupManager,
                        shareHelper = container.shareHelper,
                        clockProvider = container.clockProvider
                    )
                )
                SettingsBackupScreen(
                    viewModel = vm,
                    onShowMessage = showMessage
                )
            }
        }
    }
}
