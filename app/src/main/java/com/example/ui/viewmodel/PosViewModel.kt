package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PosDatabase
import com.example.data.local.entity.CashShiftEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.HeldCartEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.SaleWithItems
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.StoreSettingsEntity
import com.example.data.repository.CartCheckoutLine
import com.example.data.repository.PosRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReportPeriod(val label: String) {
    TODAY("اليوم"),
    WEEK("7 أيام"),
    MONTH("هذا الشهر"),
    ALL("الإجمالي")
}

data class CartLineUi(
    val product: ProductEntity,
    val quantity: Double,
    val lineSubtotal: Double,
    val lineTax: Double,
    val lineTotal: Double,
    val lineProfit: Double
)

data class CartSummaryUi(
    val lines: List<CartLineUi> = emptyList(),
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val totalCost: Double = 0.0,
    val estimatedProfit: Double = 0.0,
    val totalItemsCount: Double = 0.0,
    val selectedCustomer: CustomerEntity? = null
)

data class DailyChartPoint(
    val label: String,
    val sales: Double,
    val profit: Double
)

data class TopProductStat(
    val productName: String,
    val quantitySold: Double,
    val revenue: Double,
    val profit: Double
)

data class ReportSummaryUi(
    val period: ReportPeriod = ReportPeriod.TODAY,
    val totalSales: Double = 0.0,
    val totalCostOfGoods: Double = 0.0,
    val grossSalesProfit: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val netStoreProfit: Double = 0.0,
    val profitMarginPercent: Double = 0.0,
    val completedCount: Int = 0,
    val refundedCount: Int = 0,
    val refundedAmount: Double = 0.0,
    val averageTicket: Double = 0.0,
    val cashSales: Double = 0.0,
    val cardSales: Double = 0.0,
    val creditSales: Double = 0.0,
    val transferSales: Double = 0.0,
    val chartPoints: List<DailyChartPoint> = emptyList(),
    val topProducts: List<TopProductStat> = emptyList()
)

data class InventoryStatsUi(
    val totalProducts: Int = 0,
    val lowStockCount: Int = 0,
    val outOfStockCount: Int = 0,
    val totalCostValue: Double = 0.0,
    val totalRetailValue: Double = 0.0
)

class PosViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PosDatabase.getInstance(application)
    private val repository = PosRepository(db)

    val products: StateFlow<List<ProductEntity>> = repository.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sales: StateFlow<List<SaleWithItems>> = repository.salesWithItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = repository.expenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movements: StateFlow<List<StockMovementEntity>> = repository.recentMovements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeShift: StateFlow<CashShiftEntity?> = repository.activeShift
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allShifts: StateFlow<List<CashShiftEntity>> = repository.allShifts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val heldCarts: StateFlow<List<HeldCartEntity>> = repository.heldCarts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<StoreSettingsEntity> = repository.storeSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoreSettingsEntity())

    private val _cartQuantities = MutableStateFlow<Map<Long, Double>>(emptyMap())
    private val _cartDiscount = MutableStateFlow(0.0)
    private val _selectedCustomerId = MutableStateFlow<Long?>(null)
    private val _reportPeriod = MutableStateFlow(ReportPeriod.TODAY)

    private val _receiptToPreview = MutableStateFlow<SaleWithItems?>(null)
    val receiptToPreview: StateFlow<SaleWithItems?> = _receiptToPreview.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultSettings()
        }
    }

    val cartSummary: StateFlow<CartSummaryUi> = combine(
        products,
        customers,
        _cartQuantities,
        _cartDiscount,
        _selectedCustomerId
    ) { allProducts, allCustomers, qtyMap, discount, customerId ->
        val productMap = allProducts.associateBy { it.id }
        val lines = qtyMap.entries.mapNotNull { (pid, qty) ->
            val p = productMap[pid] ?: return@mapNotNull null
            if (qty <= 0.0) return@mapNotNull null
            val lineBase = p.salePrice * qty
            val tax = lineBase * (p.taxRate.coerceAtLeast(0.0) / 100.0)
            val total = lineBase + tax
            val profit = lineBase - (p.costPrice * qty)
            CartLineUi(
                product = p,
                quantity = qty,
                lineSubtotal = lineBase,
                lineTax = tax,
                lineTotal = total,
                lineProfit = profit
            )
        }
        val subtotal = lines.sumOf { it.lineSubtotal }
        val totalTax = lines.sumOf { it.lineTax }
        val totalCost = lines.sumOf { it.product.costPrice * it.quantity }
        val safeDiscount = discount.coerceIn(0.0, subtotal)
        val factor = if (subtotal > 0.0) (subtotal - safeDiscount) / subtotal else 1.0
        val adjustedTax = totalTax * factor
        val grandTotal = (subtotal - safeDiscount) + adjustedTax
        val estProfit = (subtotal - safeDiscount) - totalCost
        val selectedCust = customerId?.let { cid -> allCustomers.firstOrNull { it.id == cid } }

        CartSummaryUi(
            lines = lines,
            subtotal = subtotal,
            discountAmount = safeDiscount,
            taxAmount = adjustedTax,
            grandTotal = grandTotal,
            totalCost = totalCost,
            estimatedProfit = estProfit,
            totalItemsCount = lines.sumOf { it.quantity },
            selectedCustomer = selectedCust
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CartSummaryUi())

    val inventoryStats: StateFlow<InventoryStatsUi> = combine(products) { (list) ->
        InventoryStatsUi(
            totalProducts = list.size,
            lowStockCount = list.count { it.stockQuantity > 0 && it.stockQuantity <= it.minStockAlert },
            outOfStockCount = list.count { it.stockQuantity <= 0.0 },
            totalCostValue = list.sumOf { it.costPrice * it.stockQuantity.coerceAtLeast(0.0) },
            totalRetailValue = list.sumOf { it.salePrice * it.stockQuantity.coerceAtLeast(0.0) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), InventoryStatsUi())

    val reportSummary: StateFlow<ReportSummaryUi> = combine(
        sales,
        expenses,
        _reportPeriod
    ) { allSales, allExpenses, period ->
        val startMillis = periodStartMillis(period)
        val periodSales = allSales.filter { it.sale.createdAt >= startMillis }
        val completed = periodSales.filter { it.sale.status == "COMPLETED" }
        val refunded = periodSales.filter { it.sale.status == "REFUNDED" }
        val periodExpenses = allExpenses.filter { it.createdAt >= startMillis }

        val totalSales = completed.sumOf { it.sale.totalAmount }
        val totalCogs = completed.sumOf { it.sale.totalCost }
        val grossProfit = completed.sumOf { it.sale.netProfit }
        val expTotal = periodExpenses.sumOf { it.amount }
        val netStoreProfit = grossProfit - expTotal
        val revenueExTax = completed.sumOf { (it.sale.subtotal - it.sale.discountAmount) }
        val margin = if (revenueExTax > 0.0) (netStoreProfit / revenueExTax) * 100.0 else 0.0

        val chartPoints = buildLast7DaysChart(allSales)

        val productAgg = mutableMapOf<String, Triple<Double, Double, Double>>()
        for (saleWithItems in completed) {
            for (item in saleWithItems.items) {
                val prev = productAgg[item.productName] ?: Triple(0.0, 0.0, 0.0)
                productAgg[item.productName] = Triple(
                    prev.first + item.quantity,
                    prev.second + item.lineTotal,
                    prev.third + item.lineProfit
                )
            }
        }
        val topProducts = productAgg.entries
            .map { TopProductStat(it.key, it.value.first, it.value.second, it.value.third) }
            .sortedByDescending { it.profit }
            .take(5)

        ReportSummaryUi(
            period = period,
            totalSales = totalSales,
            totalCostOfGoods = totalCogs,
            grossSalesProfit = grossProfit,
            totalExpenses = expTotal,
            netStoreProfit = netStoreProfit,
            profitMarginPercent = margin,
            completedCount = completed.size,
            refundedCount = refunded.size,
            refundedAmount = refunded.sumOf { it.sale.totalAmount },
            averageTicket = if (completed.isNotEmpty()) totalSales / completed.size else 0.0,
            cashSales = completed.filter { it.sale.paymentMethod == "CASH" }.sumOf { it.sale.totalAmount },
            cardSales = completed.filter { it.sale.paymentMethod == "CARD" }.sumOf { it.sale.totalAmount },
            creditSales = completed.filter { it.sale.paymentMethod == "CREDIT" }.sumOf { it.sale.totalAmount },
            transferSales = completed.filter { it.sale.paymentMethod == "TRANSFER" }.sumOf { it.sale.totalAmount },
            chartPoints = chartPoints,
            topProducts = topProducts
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportSummaryUi())

    private fun periodStartMillis(period: ReportPeriod): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return when (period) {
            ReportPeriod.TODAY -> cal.timeInMillis
            ReportPeriod.WEEK -> {
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.timeInMillis
            }
            ReportPeriod.MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis
            }
            ReportPeriod.ALL -> 0L
        }
    }

    private fun buildLast7DaysChart(allSales: List<SaleWithItems>): List<DailyChartPoint> {
        val dayFormat = SimpleDateFormat("EE", Locale("ar"))
        val completed = allSales.filter { it.sale.status == "COMPLETED" }
        val result = mutableListOf<DailyChartPoint>()
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, -6)

        for (i in 0..6) {
            val dayStart = cal.timeInMillis
            val dayEnd = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
            val daySales = completed.filter { it.sale.createdAt in dayStart until dayEnd }
            result.add(
                DailyChartPoint(
                    label = dayFormat.format(Date(dayStart)),
                    sales = daySales.sumOf { it.sale.totalAmount },
                    profit = daySales.sumOf { it.sale.netProfit }
                )
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }

    fun setReportPeriod(period: ReportPeriod) {
        _reportPeriod.value = period
    }

    fun addToCart(product: ProductEntity, delta: Double = 1.0) {
        if (product.stockQuantity <= 0.0) {
            _snackbarMessage.tryEmit("المنتج «${product.name}» نفد من المخزون")
            return
        }
        val current = _cartQuantities.value.toMutableMap()
        val existing = current[product.id] ?: 0.0
        val next = existing + delta
        if (next > product.stockQuantity) {
            _snackbarMessage.tryEmit("الكمية المطلوبة تتجاوز المتاح بالمخزون (${product.stockQuantity})")
            return
        }
        if (next <= 0.0) {
            current.remove(product.id)
        } else {
            current[product.id] = next
        }
        _cartQuantities.value = current
    }

    fun removeFromCart(productId: Long) {
        val current = _cartQuantities.value.toMutableMap()
        current.remove(productId)
        _cartQuantities.value = current
    }

    fun clearCart() {
        _cartQuantities.value = emptyMap()
        _cartDiscount.value = 0.0
        _selectedCustomerId.value = null
    }

    fun setCartDiscount(amount: Double) {
        _cartDiscount.value = amount.coerceAtLeast(0.0)
    }

    fun selectCustomer(customerId: Long?) {
        _selectedCustomerId.value = customerId
    }

    fun handleScannedBarcodeInPos(barcode: String) {
        viewModelScope.launch {
            val product = repository.findProductByBarcode(barcode)
            if (product != null) {
                addToCart(product, 1.0)
                _snackbarMessage.emit("تمت إضافة: ${product.name}")
            } else {
                _snackbarMessage.emit("لم يتم العثور على منتج بالباركود: $barcode")
            }
        }
    }

    fun holdCurrentCart(label: String) {
        val summary = cartSummary.value
        if (summary.lines.isEmpty()) return
        viewModelScope.launch {
            repository.holdCart(
                label = label.ifBlank { "فاتورة معلقة" },
                lines = summary.lines.map { CartCheckoutLine(it.product, it.quantity) },
                discountAmount = summary.discountAmount,
                customerId = summary.selectedCustomer?.id
            )
            clearCart()
            _snackbarMessage.emit("تم تعليق الفاتورة مؤقتاً")
        }
    }

    fun resumeHeldCart(held: HeldCartEntity) {
        viewModelScope.launch {
            val map = mutableMapOf<Long, Double>()
            held.itemsJson.split(";").forEach { token ->
                val parts = token.split(":")
                if (parts.size == 2) {
                    val pid = parts[0].toLongOrNull()
                    val qty = parts[1].toDoubleOrNull()
                    if (pid != null && qty != null && qty > 0) {
                        map[pid] = qty
                    }
                }
            }
            _cartQuantities.value = map
            _cartDiscount.value = held.discountAmount
            _selectedCustomerId.value = held.customerId
            repository.deleteHeldCart(held)
            _snackbarMessage.emit("تم استرجاع الفاتورة المعلقة")
        }
    }

    fun deleteHeldCart(held: HeldCartEntity) {
        viewModelScope.launch {
            repository.deleteHeldCart(held)
        }
    }

    fun checkout(
        paymentMethod: String,
        amountPaid: Double,
        notes: String = "",
        onDone: () -> Unit = {}
    ) {
        val summary = cartSummary.value
        if (summary.lines.isEmpty()) return
        if (paymentMethod == "CREDIT" && summary.selectedCustomer == null) {
            _snackbarMessage.tryEmit("يرجى اختيار عميل مسجل لإتمام البيع الآجل")
            return
        }
        viewModelScope.launch {
            val completedSale = try {
                repository.completeSale(
                    lines = summary.lines.map { CartCheckoutLine(it.product, it.quantity) },
                    discountAmount = summary.discountAmount,
                    paymentMethod = paymentMethod,
                    amountPaid = amountPaid,
                    customer = summary.selectedCustomer,
                    notes = notes
                )
            } catch (e: Exception) {
                _snackbarMessage.emit(e.message ?: "تعذر إتمام عملية البيع")
                return@launch
            }
            clearCart()
            _receiptToPreview.value = completedSale
            _snackbarMessage.emit("تم إصدار الفاتورة ${completedSale.sale.invoiceNumber}")
            onDone()
        }
    }

    fun openReceiptPreview(saleWithItems: SaleWithItems) {
        _receiptToPreview.value = saleWithItems
    }

    fun closeReceiptPreview() {
        _receiptToPreview.value = null
    }

    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.saveProduct(product)
            _snackbarMessage.emit("تم حفظ المنتج «${product.name}»")
        }
    }

    fun adjustStock(product: ProductEntity, delta: Double, reason: String) {
        viewModelScope.launch {
            repository.adjustProductStock(product, delta, reason)
            _snackbarMessage.emit("تم تحديث مخزون «${product.name}»")
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(product.id)
            _snackbarMessage.emit("تم حذف المنتج «${product.name}»")
        }
    }

    fun saveCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.saveCustomer(customer)
            _snackbarMessage.emit("تم حفظ بيانات العميل «${customer.name}»")
        }
    }

    fun payCustomerDebt(customer: CustomerEntity, amount: Double) {
        viewModelScope.launch {
            repository.recordCustomerPayment(customer, amount)
            _snackbarMessage.emit("تم تسجيل سداد للعميل «${customer.name}»")
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            _snackbarMessage.emit("تم حذف العميل")
        }
    }

    fun refundSale(saleWithItems: SaleWithItems) {
        viewModelScope.launch {
            repository.refundSale(saleWithItems)
            _snackbarMessage.emit("تم إرجاع الفاتورة ${saleWithItems.sale.invoiceNumber} وإعادة المخزون")
        }
    }

    fun addExpense(title: String, category: String, amount: Double, notes: String) {
        viewModelScope.launch {
            repository.addExpense(
                ExpenseEntity(title = title, category = category, amount = amount, notes = notes)
            )
            _snackbarMessage.emit("تم تسجيل المصروف")
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            _snackbarMessage.emit("تم حذف المصروف")
        }
    }

    fun openShift(cashierName: String, openingCash: Double) {
        viewModelScope.launch {
            repository.openShift(cashierName, openingCash)
            _snackbarMessage.emit("تم فتح الوردية بنجاح")
        }
    }

    fun closeShift(shift: CashShiftEntity, actualCash: Double) {
        viewModelScope.launch {
            repository.closeShift(shift, actualCash)
            _snackbarMessage.emit("تم إغلاق الوردية وتسجيل الجرد")
        }
    }

    fun saveSettings(settings: StoreSettingsEntity) {
        viewModelScope.launch {
            repository.saveSettings(settings)
            _snackbarMessage.emit("تم حفظ إعدادات المتجر والفاتورة")
        }
    }

    fun loadDemoCatalog() {
        viewModelScope.launch {
            repository.insertDemoCatalog()
            _snackbarMessage.emit("تمت إضافة 8 منتجات تجريبية بنجاح")
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }
}
