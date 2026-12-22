package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.CashShiftEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.HeldCartEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.StoreSettingsEntity
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorContainer
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.viewmodel.CartSummaryUi
import com.example.utils.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    products: List<ProductEntity>,
    customers: List<CustomerEntity>,
    heldCarts: List<HeldCartEntity>,
    activeShift: CashShiftEntity?,
    cartSummary: CartSummaryUi,
    settings: StoreSettingsEntity,
    onAddToCart: (ProductEntity, Double) -> Unit,
    onRemoveFromCart: (Long) -> Unit,
    onClearCart: () -> Unit,
    onDiscountChange: (Double) -> Unit,
    onSelectCustomer: (Long?) -> Unit,
    onHoldCart: (String) -> Unit,
    onResumeHeldCart: (HeldCartEntity) -> Unit,
    onDeleteHeldCart: (HeldCartEntity) -> Unit,
    onCheckout: (paymentMethod: String, amountPaid: Double, notes: String, onDone: () -> Unit) -> Unit,
    onOpenScanner: () -> Unit,
    onGoToInventory: () -> Unit,
    onLoadDemoCatalog: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var showCartSheet by remember { mutableStateOf(false) }
    var showHeldCartsDialog by remember { mutableStateOf(false) }
    var showHoldLabelDialog by remember { mutableStateOf(false) }

    val categories = remember(products) {
        listOf("الكل") + products.map { it.category.ifBlank { "عام" } }.distinct()
    }

    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { p ->
            val matchesCat = selectedCategory == "الكل" || p.category == selectedCategory
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                p.name.contains(q, ignoreCase = true) ||
                p.barcode.contains(q, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    val cartQtyById = remember(cartSummary.lines) {
        cartSummary.lines.associate { it.product.id to it.quantity }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 740.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Left / Main Product Catalog Pane
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header Bar
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = settings.storeName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (activeShift != null) ProfitGreen else WarningAmber)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (activeShift != null) "وردية مفتوحة • ${activeShift.cashierName}" else "نقطة البيع المباشرة",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { showHeldCartsDialog = true },
                                        modifier = Modifier.testTag("held_carts_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (heldCarts.isNotEmpty()) {
                                                    Badge { Text(heldCarts.size.toString()) }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PauseCircleOutline,
                                                contentDescription = "الفواتير المعلقة"
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = onOpenScanner,
                                        modifier = Modifier.testTag("pos_scan_barcode_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.QrCodeScanner,
                                            contentDescription = "مسح الباركود بالكاميرا",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("ابحث باسم المنتج أو الباركود...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "مسح البحث")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pos_search_input")
                            )

                            if (categories.size > 1) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(categories) { category ->
                                        FilterChip(
                                            selected = selectedCategory == category,
                                            onClick = { selectedCategory = category },
                                            label = { Text(category) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Products Grid or Empty State
                    if (products.isEmpty()) {
                        EmptyCatalogOnboarding(
                            onAddFirstProduct = onGoToInventory,
                            onLoadDemoCatalog = onLoadDemoCatalog
                        )
                    } else if (filteredProducts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "لا توجد منتجات مطابقة لبحثك",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 156.dp),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 14.dp,
                                bottom = if (!isWide && cartSummary.lines.isNotEmpty()) 96.dp else 18.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredProducts, key = { it.id }) { product ->
                                PosProductCard(
                                    product = product,
                                    currency = settings.currencySymbol,
                                    qtyInCart = cartQtyById[product.id] ?: 0.0,
                                    onClick = { onAddToCart(product, 1.0) }
                                )
                            }
                        }
                    }
                }

                // Bottom Floating Cart Bar on Compact Phones
                if (!isWide) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = cartSummary.lines.isNotEmpty(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCartSheet = true }
                                .testTag("open_cart_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondary
                                    ) {
                                        Text(
                                            text = Formatters.qty(cartSummary.totalItemsCount),
                                            color = MaterialTheme.colorScheme.onSecondary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "عرض السلة والدفع",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "ربح متوقع: ${Formatters.money(cartSummary.estimatedProfit, settings.currencySymbol)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = Formatters.money(cartSummary.grandTotal, settings.currencySymbol),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.ShoppingCartCheckout,
                                        contentDescription = "إتمام البيع",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Wide / Tablet Side-by-Side Cart Panel
            if (isWide) {
                Surface(
                    modifier = Modifier
                        .width(370.dp)
                        .fillMaxHeight(),
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    CartCheckoutContent(
                        cartSummary = cartSummary,
                        customers = customers,
                        currency = settings.currencySymbol,
                        onAddToCart = onAddToCart,
                        onRemoveFromCart = onRemoveFromCart,
                        onClearCart = onClearCart,
                        onDiscountChange = onDiscountChange,
                        onSelectCustomer = onSelectCustomer,
                        onRequestHold = { showHoldLabelDialog = true },
                        onCheckout = { method, paid, notes ->
                            onCheckout(method, paid, notes) {}
                        }
                    )
                }
            }
        }
    }

    if (showCartSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = sheetState
        ) {
            CartCheckoutContent(
                cartSummary = cartSummary,
                customers = customers,
                currency = settings.currencySymbol,
                onAddToCart = onAddToCart,
                onRemoveFromCart = onRemoveFromCart,
                onClearCart = {
                    onClearCart()
                    showCartSheet = false
                },
                onDiscountChange = onDiscountChange,
                onSelectCustomer = onSelectCustomer,
                onRequestHold = {
                    showCartSheet = false
                    showHoldLabelDialog = true
                },
                onCheckout = { method, paid, notes ->
                    onCheckout(method, paid, notes) {
                        showCartSheet = false
                    }
                },
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }
    }

    if (showHoldLabelDialog) {
        var label by remember { mutableStateOf("عميل #${heldCarts.size + 1}") }
        AlertDialog(
            onDismissRequest = { showHoldLabelDialog = false },
            title = { Text("تعليق الفاتورة مؤقتاً") },
            text = {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("اسم أو مرجع الفاتورة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onHoldCart(label)
                    showHoldLabelDialog = false
                }) {
                    Text("حفظ وتعليق")
                }
            },
            dismissButton = {
                TextButton(onClick = { showHoldLabelDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showHeldCartsDialog) {
        AlertDialog(
            onDismissRequest = { showHeldCartsDialog = false },
            title = { Text("الفواتير المعلقة (${heldCarts.size})") },
            text = {
                if (heldCarts.isEmpty()) {
                    Text("لا توجد فواتير معلقة حالياً.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(260.dp)
                    ) {
                        items(heldCarts, key = { it.id }) { held ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(held.label, fontWeight = FontWeight.Bold)
                                        Text(
                                            Formatters.dateTime(held.createdAt),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = {
                                        onResumeHeldCart(held)
                                        showHeldCartsDialog = false
                                    }) {
                                        Text("استرجاع")
                                    }
                                    IconButton(onClick = { onDeleteHeldCart(held) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الفاتورة المعلقة")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHeldCartsDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }
}

@Composable
private fun EmptyCatalogOnboarding(
    onAddFirstProduct: () -> Unit,
    onLoadDemoCatalog: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_pos_hero),
            contentDescription = "رسم توضيحي لنقطة البيع",
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(MaterialTheme.shapes.large),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "مرحباً بك في رفيد كاشير",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "قاعدة البيانات المحلية جاهزة. أضف منتجات متجرك بأسعار التكلفة والبيع لتبدأ إصدار الفواتير وتتبع الأرباح بدقة.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onAddFirstProduct,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("empty_add_product_button")
        ) {
            Icon(Icons.Default.Inventory2, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("الانتقال لإضافة المنتجات")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onLoadDemoCatalog,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("load_demo_catalog_button")
        ) {
            Text("تعبئة أصناف تجريبية للمعاينة السريعة")
        }
    }
}

@Composable
private fun PosProductCard(
    product: ProductEntity,
    currency: String,
    qtyInCart: Double,
    onClick: () -> Unit
) {
    val outOfStock = product.stockQuantity <= 0.0
    val lowStock = !outOfStock && product.stockQuantity <= product.minStockAlert

    Card(
        onClick = onClick,
        enabled = !outOfStock,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (qtyInCart > 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (qtyInCart > 0) 1.5.dp else 1.dp,
            color = if (qtyInCart > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pos_product_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = product.category.ifBlank { "عام" },
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (qtyInCart > 0) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "${Formatters.qty(qtyInCart)}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = Formatters.money(product.salePrice, currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "لكل ${product.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val stockBg = when {
                    outOfStock -> CoralErrorContainer
                    lowStock -> WarningAmberContainer
                    else -> ProfitGreenContainer
                }
                val stockFg = when {
                    outOfStock -> CoralError
                    lowStock -> WarningAmber
                    else -> ProfitGreen
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = stockBg
                ) {
                    Text(
                        text = if (outOfStock) "نفد" else "متاح: ${Formatters.qty(product.stockQuantity)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = stockFg,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CartCheckoutContent(
    cartSummary: CartSummaryUi,
    customers: List<CustomerEntity>,
    currency: String,
    onAddToCart: (ProductEntity, Double) -> Unit,
    onRemoveFromCart: (Long) -> Unit,
    onClearCart: () -> Unit,
    onDiscountChange: (Double) -> Unit,
    onSelectCustomer: (Long?) -> Unit,
    onRequestHold: () -> Unit,
    onCheckout: (paymentMethod: String, amountPaid: Double, notes: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var paymentMethod by remember { mutableStateOf("CASH") }
    var discountInput by remember(cartSummary.discountAmount) {
        mutableStateOf(if (cartSummary.discountAmount > 0) Formatters.qty(cartSummary.discountAmount) else "")
    }
    var cashPaidInput by remember(cartSummary.grandTotal) { mutableStateOf("") }
    var showCustomerPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PointOfSale, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "سلة المبيعات",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            if (cartSummary.lines.isNotEmpty()) {
                Row {
                    TextButton(onClick = onRequestHold) {
                        Text("تعليق")
                    }
                    TextButton(onClick = onClearCart) {
                        Text("إفراغ", color = CoralError)
                    }
                }
            }
        }

        if (cartSummary.lines.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "اضغط على أي منتج لإضافته للفاتورة",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            return
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(cartSummary.lines, key = { it.product.id }) { line ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = line.product.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${Formatters.money(line.product.salePrice, currency)} • الإجمالي: ${Formatters.money(line.lineTotal, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(onClick = { onAddToCart(line.product, -1.0) }) {
                            Icon(Icons.Default.Remove, contentDescription = "إنقاص الكمية")
                        }
                        Text(
                            text = Formatters.qty(line.quantity),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(onClick = { onAddToCart(line.product, 1.0) }) {
                            Icon(Icons.Default.Add, contentDescription = "زيادة الكمية")
                        }
                        IconButton(onClick = { onRemoveFromCart(line.product.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الصنف", tint = CoralError)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(8.dp))

        // Customer & Discount Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { showCustomerPicker = true },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = cartSummary.selectedCustomer?.name ?: "عميل نقدي",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedTextField(
                value = discountInput,
                onValueChange = { raw ->
                    discountInput = raw
                    onDiscountChange(raw.toDoubleOrNull() ?: 0.0)
                },
                label = { Text("خصم ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(0.9f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Payment Method Selector
        val methods = listOf(
            "CASH" to "نقدي",
            "CARD" to "بطاقة",
            "CREDIT" to "آجل",
            "TRANSFER" to "تحويل"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            methods.forEach { (code, label) ->
                FilterChip(
                    selected = paymentMethod == code,
                    onClick = { paymentMethod = code },
                    label = { Text(label) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (paymentMethod == "CASH") {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = cashPaidInput,
                    onValueChange = { cashPaidInput = it },
                    label = { Text("المبلغ المستلم") },
                    placeholder = { Text(Formatters.number(cartSummary.grandTotal)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                val paidVal = cashPaidInput.toDoubleOrNull() ?: cartSummary.grandTotal
                val change = (paidVal - cartSummary.grandTotal).coerceAtLeast(0.0)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("الباقي", style = MaterialTheme.typography.labelSmall)
                        Text(
                            Formatters.money(change, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Totals Summary Box
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SummaryLine("المجموع الفرعي", Formatters.money(cartSummary.subtotal, currency))
                if (cartSummary.discountAmount > 0.0) {
                    SummaryLine("الخصم", "- ${Formatters.money(cartSummary.discountAmount, currency)}")
                }
                SummaryLine("الضريبة", Formatters.money(cartSummary.taxAmount, currency))
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الإجمالي النهائي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        Formatters.money(cartSummary.grandTotal, currency),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "صافي الربح المحقق من الفاتورة: ${Formatters.money(cartSummary.estimatedProfit, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ProfitGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                val paid = if (paymentMethod == "CASH") {
                    cashPaidInput.toDoubleOrNull() ?: cartSummary.grandTotal
                } else if (paymentMethod == "CREDIT") {
                    0.0
                } else {
                    cartSummary.grandTotal
                }
                onCheckout(paymentMethod, paid, "")
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("checkout_confirm_button")
        ) {
            Icon(Icons.Default.ShoppingCartCheckout, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "إتمام البيع وإصدار الفاتورة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (showCustomerPicker) {
        AlertDialog(
            onDismissRequest = { showCustomerPicker = false },
            title = { Text("اختيار العميل") },
            text = {
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    item {
                        ListSelectionRow(
                            title = "عميل نقدي (افتراضي)",
                            subtitle = "بيع مباشر بدون تسجيل ذمم",
                            selected = cartSummary.selectedCustomer == null,
                            onClick = {
                                onSelectCustomer(null)
                                showCustomerPicker = false
                            }
                        )
                    }
                    items(customers, key = { it.id }) { c ->
                        ListSelectionRow(
                            title = c.name,
                            subtitle = if (c.balanceDue > 0) "ذمم سابقة: ${Formatters.money(c.balanceDue, currency)}" else c.phone,
                            selected = cartSummary.selectedCustomer?.id == c.id,
                            onClick = {
                                onSelectCustomer(c.id)
                                showCustomerPicker = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomerPicker = false }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun ListSelectionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
