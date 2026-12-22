package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.InvoicesAndCustomersScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.RafidPosTheme
import com.example.ui.viewmodel.PosViewModel
import kotlinx.coroutines.flow.collectLatest

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val AppDestinations = listOf(
    NavDestination("pos", "الكاشير", Icons.Filled.PointOfSale, Icons.Outlined.PointOfSale),
    NavDestination("inventory", "المخزون", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    NavDestination("reports", "التقارير", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    NavDestination("invoices", "الفواتير", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    NavDestination("settings", "الإعدادات", Icons.Filled.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RafidPosTheme {
                RafidPosApp()
            }
        }
    }
}

@Composable
fun RafidPosApp(viewModel: PosViewModel = viewModel()) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "pos"

    val products by viewModel.products.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val sales by viewModel.sales.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val movements by viewModel.movements.collectAsStateWithLifecycle()
    val activeShift by viewModel.activeShift.collectAsStateWithLifecycle()
    val allShifts by viewModel.allShifts.collectAsStateWithLifecycle()
    val heldCarts by viewModel.heldCarts.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val cartSummary by viewModel.cartSummary.collectAsStateWithLifecycle()
    val inventoryStats by viewModel.inventoryStats.collectAsStateWithLifecycle()
    val reportSummary by viewModel.reportSummary.collectAsStateWithLifecycle()
    val receiptToPreview by viewModel.receiptToPreview.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showPosScanner by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 740.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AppDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = "pos",
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable("pos") {
                            PosScreen(
                                products = products,
                                customers = customers,
                                heldCarts = heldCarts,
                                activeShift = activeShift,
                                cartSummary = cartSummary,
                                settings = settings,
                                onAddToCart = viewModel::addToCart,
                                onRemoveFromCart = viewModel::removeFromCart,
                                onClearCart = viewModel::clearCart,
                                onDiscountChange = viewModel::setCartDiscount,
                                onSelectCustomer = viewModel::selectCustomer,
                                onHoldCart = viewModel::holdCurrentCart,
                                onResumeHeldCart = viewModel::resumeHeldCart,
                                onDeleteHeldCart = viewModel::deleteHeldCart,
                                onCheckout = viewModel::checkout,
                                onOpenScanner = { showPosScanner = true },
                                onGoToInventory = { navigateTo("inventory") },
                                onLoadDemoCatalog = viewModel::loadDemoCatalog
                            )
                        }

                        composable("inventory") {
                            InventoryScreen(
                                products = products,
                                movements = movements,
                                stats = inventoryStats,
                                settings = settings,
                                onSaveProduct = viewModel::saveProduct,
                                onAdjustStock = viewModel::adjustStock,
                                onDeleteProduct = viewModel::deleteProduct
                            )
                        }

                        composable("reports") {
                            ReportsScreen(
                                report = reportSummary,
                                expenses = expenses,
                                activeShift = activeShift,
                                allShifts = allShifts,
                                settings = settings,
                                onSelectPeriod = viewModel::setReportPeriod,
                                onAddExpense = viewModel::addExpense,
                                onDeleteExpense = viewModel::deleteExpense,
                                onOpenShift = viewModel::openShift,
                                onCloseShift = viewModel::closeShift
                            )
                        }

                        composable("invoices") {
                            InvoicesAndCustomersScreen(
                                sales = sales,
                                customers = customers,
                                settings = settings,
                                onPreviewReceipt = viewModel::openReceiptPreview,
                                onRefundSale = viewModel::refundSale,
                                onSaveCustomer = viewModel::saveCustomer,
                                onPayCustomerDebt = viewModel::payCustomerDebt,
                                onDeleteCustomer = viewModel::deleteCustomer
                            )
                        }

                        composable("settings") {
                            SettingsScreen(
                                settings = settings,
                                onSaveSettings = viewModel::saveSettings,
                                onLoadDemoCatalog = viewModel::loadDemoCatalog
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPosScanner) {
        BarcodeScannerDialog(
            title = "مسح باركود للإضافة للسلة",
            onBarcodeScanned = { code -> viewModel.handleScannedBarcodeInPos(code) },
            onDismiss = { showPosScanner = false }
        )
    }

    receiptToPreview?.let { saleWithItems ->
        ReceiptPreviewDialog(
            saleWithItems = saleWithItems,
            settings = settings,
            onFeedback = viewModel::showMessage,
            onDismiss = viewModel::closeReceiptPreview
        )
    }
}
