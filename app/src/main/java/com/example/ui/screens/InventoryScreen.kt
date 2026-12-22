package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.StoreSettingsEntity
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorContainer
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.viewmodel.InventoryStatsUi
import com.example.utils.Formatters

@Composable
fun InventoryScreen(
    products: List<ProductEntity>,
    movements: List<StockMovementEntity>,
    stats: InventoryStatsUi,
    settings: StoreSettingsEntity,
    onSaveProduct: (ProductEntity) -> Unit,
    onAdjustStock: (ProductEntity, Double, String) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var stockFilter by remember { mutableStateOf("ALL") } // ALL, LOW, OUT
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var adjustingProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val filteredProducts = remember(products, searchQuery, stockFilter) {
        products.filter { p ->
            val matchesFilter = when (stockFilter) {
                "LOW" -> p.stockQuantity > 0 && p.stockQuantity <= p.minStockAlert
                "OUT" -> p.stockQuantity <= 0.0
                else -> true
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                p.name.contains(q, ignoreCase = true) ||
                p.barcode.contains(q, ignoreCase = true) ||
                p.category.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = {
                        editingProduct = null
                        showAddDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_product_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "إضافة منتج جديد")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top Header & KPI Strip
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "إدارة المخزون والمنتجات",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            InventoryKpiChip("إجمالي الأصناف", "${stats.totalProducts}")
                        }
                        item {
                            InventoryKpiChip(
                                "رأس المال بالمخزون",
                                Formatters.money(stats.totalCostValue, settings.currencySymbol)
                            )
                        }
                        item {
                            InventoryKpiChip(
                                "القيمة البيعية المتوقعة",
                                Formatters.money(stats.totalRetailValue, settings.currencySymbol)
                            )
                        }
                        item {
                            InventoryKpiChip(
                                "نواقص وتنبيهات",
                                "${stats.lowStockCount + stats.outOfStockCount}",
                                isAlert = (stats.lowStockCount + stats.outOfStockCount) > 0
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("المنتجات (${products.size})") }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("حركة المخزون") }
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("بحث بالاسم، التصنيف، أو الباركود...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = stockFilter == "ALL",
                            onClick = { stockFilter = "ALL" },
                            label = { Text("الكل") }
                        )
                        FilterChip(
                            selected = stockFilter == "LOW",
                            onClick = { stockFilter = "LOW" },
                            label = { Text("منخفض (${stats.lowStockCount})") }
                        )
                        FilterChip(
                            selected = stockFilter == "OUT",
                            onClick = { stockFilter = "OUT" },
                            label = { Text("نفد (${stats.outOfStockCount})") }
                        )
                    }
                }

                if (filteredProducts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Inventory2,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "لا توجد أصناف لعرضها. اضغط (+) لإضافة منتج جديد.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredProducts, key = { it.id }) { product ->
                            InventoryProductRow(
                                product = product,
                                currency = settings.currencySymbol,
                                onAdjust = { adjustingProduct = product },
                                onEdit = {
                                    editingProduct = product
                                    showAddDialog = true
                                },
                                onDelete = { onDeleteProduct(product) }
                            )
                        }
                    }
                }
            } else {
                if (movements.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("لا توجد حركات مخزون مسجلة بعد.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(movements, key = { it.id }) { mov ->
                            Card(
                                shape = MaterialTheme.shapes.small,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mov.productName, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${Formatters.movementTypeLabel(mov.type)} • ${mov.reason}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            Formatters.dateTime(mov.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val isPositive = mov.quantityDelta >= 0
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isPositive) ProfitGreenContainer else CoralErrorContainer
                                    ) {
                                        Text(
                                            text = (if (isPositive) "+" else "") + Formatters.qty(mov.quantityDelta),
                                            color = if (isPositive) ProfitGreen else CoralError,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditProductDialog(
            initialProduct = editingProduct,
            defaultTaxRate = settings.defaultTaxRate,
            currency = settings.currencySymbol,
            onDismiss = { showAddDialog = false },
            onSave = { product ->
                onSaveProduct(product)
                showAddDialog = false
            }
        )
    }

    adjustingProduct?.let { product ->
        AdjustStockDialog(
            product = product,
            onDismiss = { adjustingProduct = null },
            onConfirm = { delta, reason ->
                onAdjustStock(product, delta, reason)
                adjustingProduct = null
            }
        )
    }
}

@Composable
private fun InventoryKpiChip(label: String, value: String, isAlert: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isAlert) WarningAmberContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isAlert) WarningAmber else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun InventoryProductRow(
    product: ProductEntity,
    currency: String,
    onAdjust: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val unitProfit = product.salePrice - product.costPrice
    val marginPct = if (product.salePrice > 0) (unitProfit / product.salePrice) * 100.0 else 0.0
    val isLow = product.stockQuantity > 0 && product.stockQuantity <= product.minStockAlert
    val isOut = product.stockQuantity <= 0.0

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(product.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${product.category} • ${if (product.barcode.isNotBlank()) "باركود: ${product.barcode}" else "بدون باركود"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isOut -> CoralErrorContainer
                        isLow -> WarningAmberContainer
                        else -> ProfitGreenContainer
                    }
                ) {
                    Text(
                        text = "${Formatters.qty(product.stockQuantity)} ${product.unit}",
                        color = when {
                            isOut -> CoralError
                            isLow -> WarningAmber
                            else -> ProfitGreen
                        },
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "التكلفة: ${Formatters.money(product.costPrice, currency)}  |  البيع: ${Formatters.money(product.salePrice, currency)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "الربح للوحدة: ${Formatters.money(unitProfit, currency)} (هامش ${Formatters.percent(marginPct)})",
                        style = MaterialTheme.typography.labelMedium,
                        color = ProfitGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onAdjust) {
                        Icon(Icons.Default.SwapVert, contentDescription = "توريد أو تعديل المخزون", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "تعديل المنتج")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف المنتج", tint = CoralError)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddEditProductDialog(
    initialProduct: ProductEntity?,
    defaultTaxRate: Double,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    var name by remember { mutableStateOf(initialProduct?.name ?: "") }
    var barcode by remember { mutableStateOf(initialProduct?.barcode ?: "") }
    var category by remember { mutableStateOf(initialProduct?.category ?: "عام") }
    var costPrice by remember { mutableStateOf(initialProduct?.costPrice?.let { Formatters.qty(it) } ?: "") }
    var salePrice by remember { mutableStateOf(initialProduct?.salePrice?.let { Formatters.qty(it) } ?: "") }
    var stockQty by remember { mutableStateOf(initialProduct?.stockQuantity?.let { Formatters.qty(it) } ?: "10") }
    var minAlert by remember { mutableStateOf(initialProduct?.minStockAlert?.let { Formatters.qty(it) } ?: "5") }
    var unit by remember { mutableStateOf(initialProduct?.unit ?: "قطعة") }
    var taxRate by remember { mutableStateOf(Formatters.qty(initialProduct?.taxRate ?: defaultTaxRate)) }
    var showScanner by remember { mutableStateOf(false) }

    val costNum = costPrice.toDoubleOrNull() ?: 0.0
    val saleNum = salePrice.toDoubleOrNull() ?: 0.0
    val unitProfit = saleNum - costNum
    val margin = if (saleNum > 0.0) (unitProfit / saleNum) * 100.0 else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialProduct == null) "إضافة منتج جديد" else "تعديل بيانات المنتج") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المنتج *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = barcode,
                        onValueChange = { barcode = it },
                        label = { Text("الباركود") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showScanner = true }) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "مسح الباركود")
                    }
                }

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("التصنيف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costPrice,
                        onValueChange = { costPrice = it },
                        label = { Text("سعر التكلفة *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_cost_input")
                    )
                    OutlinedTextField(
                        value = salePrice,
                        onValueChange = { salePrice = it },
                        label = { Text("سعر البيع *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_price_input")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (unitProfit >= 0) ProfitGreenContainer else CoralErrorContainer
                ) {
                    Text(
                        text = "الربح الصافي للقطعة: ${Formatters.money(unitProfit, currency)} (هامش ${Formatters.percent(margin)})",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (unitProfit >= 0) ProfitGreen else CoralError,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockQty,
                        onValueChange = { stockQty = it },
                        label = { Text("الكمية بالمخزون") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minAlert,
                        onValueChange = { minAlert = it },
                        label = { Text("حد التنبيه") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("الوحدة") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = taxRate,
                        onValueChange = { taxRate = it },
                        label = { Text("الضريبة %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && salePrice.toDoubleOrNull() != null,
                onClick = {
                    onSave(
                        ProductEntity(
                            id = initialProduct?.id ?: 0L,
                            name = name.trim(),
                            barcode = barcode.trim(),
                            category = category.trim().ifBlank { "عام" },
                            costPrice = costPrice.toDoubleOrNull() ?: 0.0,
                            salePrice = salePrice.toDoubleOrNull() ?: 0.0,
                            stockQuantity = stockQty.toDoubleOrNull() ?: 0.0,
                            minStockAlert = minAlert.toDoubleOrNull() ?: 5.0,
                            unit = unit.trim().ifBlank { "قطعة" },
                            taxRate = taxRate.toDoubleOrNull() ?: defaultTaxRate
                        )
                    )
                },
                modifier = Modifier.testTag("save_product_button")
            ) {
                Text("حفظ المنتج")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )

    if (showScanner) {
        BarcodeScannerDialog(
            title = "مسح باركود المنتج",
            onBarcodeScanned = { scanned -> barcode = scanned },
            onDismiss = { showScanner = false }
        )
    }
}

@Composable
private fun AdjustStockDialog(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onConfirm: (delta: Double, reason: String) -> Unit
) {
    var deltaStr by remember { mutableStateOf("10") }
    var reason by remember { mutableStateOf("توريد بضاعة جديدة") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("توريد / تعديل مخزون: ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("الرصيد الحالي: ${Formatters.qty(product.stockQuantity)} ${product.unit}")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("+5" to 5.0, "+10" to 10.0, "+25" to 25.0, "-1" to -1.0).forEach { (lbl, valD) ->
                        OutlinedButton(
                            onClick = { deltaStr = Formatters.qty(valD) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(lbl)
                        }
                    }
                }
                OutlinedTextField(
                    value = deltaStr,
                    onValueChange = { deltaStr = it },
                    label = { Text("الكمية (+ للإضافة، - للخصم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("السبب / الملاحظة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = deltaStr.toDoubleOrNull() != null && deltaStr.toDoubleOrNull() != 0.0,
                onClick = {
                    onConfirm(deltaStr.toDoubleOrNull() ?: 0.0, reason)
                }
            ) {
                Text("تحديث المخزون")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
