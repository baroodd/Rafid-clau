package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.PosDatabase
import com.example.data.local.entity.CashShiftEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.HeldCartEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.SaleEntity
import com.example.data.local.entity.SaleItemEntity
import com.example.data.local.entity.SaleWithItems
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.StoreSettingsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CartCheckoutLine(
    val product: ProductEntity,
    val quantity: Double
)

class PosRepository(private val db: PosDatabase) {
    private val productDao = db.productDao()
    private val customerDao = db.customerDao()
    private val saleDao = db.saleDao()
    private val expenseDao = db.expenseDao()
    private val movementDao = db.stockMovementDao()
    private val shiftDao = db.cashShiftDao()
    private val settingsDao = db.storeSettingsDao()
    private val heldCartDao = db.heldCartDao()

    val products: Flow<List<ProductEntity>> = productDao.getAllProducts()
    val customers: Flow<List<CustomerEntity>> = customerDao.getAllCustomers()
    val salesWithItems: Flow<List<SaleWithItems>> = saleDao.getAllSalesWithItems()
    val expenses: Flow<List<ExpenseEntity>> = expenseDao.getAllExpenses()
    val recentMovements: Flow<List<StockMovementEntity>> = movementDao.getRecentMovements()
    val activeShift: Flow<CashShiftEntity?> = shiftDao.getActiveShift()
    val allShifts: Flow<List<CashShiftEntity>> = shiftDao.getAllShifts()
    val heldCarts: Flow<List<HeldCartEntity>> = heldCartDao.getAllHeldCarts()
    val storeSettings: Flow<StoreSettingsEntity> = settingsDao.observeSettings().map {
        it ?: StoreSettingsEntity()
    }

    suspend fun ensureDefaultSettings() {
        if (settingsDao.getSettingsSync() == null) {
            settingsDao.upsertSettings(StoreSettingsEntity())
        }
    }

    suspend fun saveSettings(settings: StoreSettingsEntity) {
        settingsDao.upsertSettings(settings)
    }

    suspend fun saveProduct(product: ProductEntity): Long {
        return db.withTransaction {
            val isNew = product.id == 0L
            val id = productDao.insertProduct(product.copy(updatedAt = System.currentTimeMillis()))
            if (isNew && product.stockQuantity != 0.0) {
                movementDao.insertMovement(
                    StockMovementEntity(
                        productId = id,
                        productName = product.name,
                        type = "IN",
                        quantityDelta = product.stockQuantity,
                        reason = "رصيد افتتاحي للمنتج"
                    )
                )
            }
            id
        }
    }

    suspend fun adjustProductStock(product: ProductEntity, delta: Double, reason: String) {
        db.withTransaction {
            productDao.adjustStock(product.id, delta)
            movementDao.insertMovement(
                StockMovementEntity(
                    productId = product.id,
                    productName = product.name,
                    type = if (delta >= 0) "IN" else "ADJUST",
                    quantityDelta = delta,
                    reason = reason.ifBlank { if (delta >= 0) "توريد مخزون" else "تعديل جرد" }
                )
            )
        }
    }

    suspend fun deleteProduct(productId: Long) {
        productDao.softDeleteProduct(productId)
    }

    suspend fun findProductByBarcode(barcode: String): ProductEntity? =
        productDao.getProductByBarcode(barcode.trim())

    suspend fun saveCustomer(customer: CustomerEntity): Long = customerDao.insertCustomer(customer)

    suspend fun recordCustomerPayment(customer: CustomerEntity, amountPaid: Double) {
        if (amountPaid <= 0.0) return
        customerDao.updateCustomerAccount(customer.id, -amountPaid, 0)
    }

    suspend fun deleteCustomer(customer: CustomerEntity) = customerDao.deleteCustomer(customer)

    suspend fun addExpense(expense: ExpenseEntity): Long = expenseDao.insertExpense(expense)

    suspend fun deleteExpense(expense: ExpenseEntity) = expenseDao.deleteExpense(expense)

    suspend fun openShift(cashierName: String, openingCash: Double): Long {
        return shiftDao.insertShift(
            CashShiftEntity(
                cashierName = cashierName.ifBlank { "الكاشير الرئيسي" },
                openingCash = openingCash
            )
        )
    }

    suspend fun closeShift(shift: CashShiftEntity, actualCash: Double) {
        shiftDao.updateShift(
            shift.copy(
                actualCash = actualCash,
                closedAt = System.currentTimeMillis(),
                status = "CLOSED"
            )
        )
    }

    suspend fun holdCart(label: String, lines: List<CartCheckoutLine>, discountAmount: Double, customerId: Long?) {
        val serialized = lines.joinToString(";") { "${it.product.id}:${it.quantity}" }
        heldCartDao.insertHeldCart(
            HeldCartEntity(
                label = label,
                itemsJson = serialized,
                discountAmount = discountAmount,
                customerId = customerId
            )
        )
    }

    suspend fun deleteHeldCart(cart: HeldCartEntity) {
        heldCartDao.deleteHeldCart(cart)
    }

    suspend fun completeSale(
        lines: List<CartCheckoutLine>,
        discountAmount: Double,
        paymentMethod: String,
        amountPaid: Double,
        customer: CustomerEntity?,
        notes: String = "",
        pricesIncludeTax: Boolean = false
    ): SaleWithItems {
        return db.withTransaction {
            val now = System.currentTimeMillis()
            val startOfDay = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val todayCount = saleDao.getTodaySaleCount(startOfDay) + 1
            val datePrefix = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(now))
            val invoiceNumber = "INV-$datePrefix-${todayCount.toString().padStart(4, '0')}"

            // Re-check stock against the database so a stale cart can never push stock below zero.
            for (line in lines) {
                val current = productDao.getProductById(line.product.id)
                if (current == null || !current.isActive) {
                    throw IllegalStateException("المنتج «${line.product.name}» لم يعد متوفراً")
                }
                if (line.quantity > current.stockQuantity) {
                    throw IllegalStateException(
                        "الكمية المطلوبة من «${line.product.name}» تتجاوز المتاح (${current.stockQuantity})"
                    )
                }
            }

            var subtotal = 0.0
            var totalTax = 0.0
            var totalCost = 0.0

            val preparedItems = mutableListOf<SaleItemEntity>()
            for (line in lines) {
                val qty = line.quantity
                val unitPrice = line.product.salePrice
                val unitCost = line.product.costPrice
                val lineBase = unitPrice * qty
                val taxRate = (line.product.taxRate.coerceAtLeast(0.0)) / 100.0
                val lineTax = if (pricesIncludeTax && taxRate > 0) {
                    lineBase - (lineBase / (1.0 + taxRate))
                } else {
                    lineBase * taxRate
                }
                val lineNetBase = if (pricesIncludeTax) lineBase - lineTax else lineBase
                val lineTotal = lineNetBase + lineTax
                val lineCost = unitCost * qty
                val lineProfit = lineNetBase - lineCost

                subtotal += lineNetBase
                totalTax += lineTax
                totalCost += lineCost

                preparedItems.add(
                    SaleItemEntity(
                        saleId = 0L,
                        productId = line.product.id,
                        productName = line.product.name,
                        barcode = line.product.barcode,
                        quantity = qty,
                        unitCost = unitCost,
                        unitPrice = unitPrice,
                        taxAmount = lineTax,
                        lineTotal = lineTotal,
                        lineProfit = lineProfit
                    )
                )
            }

            val safeDiscount = discountAmount.coerceIn(0.0, subtotal)
            // Adjust tax proportionally if discount applied on pre-tax subtotal
            val discountFactor = if (subtotal > 0.0) (subtotal - safeDiscount) / subtotal else 1.0
            val adjustedTax = totalTax * discountFactor
            val finalTotal = (subtotal - safeDiscount) + adjustedTax
            val netProfit = (subtotal - safeDiscount) - totalCost

            val paid = when (paymentMethod) {
                "CREDIT" -> amountPaid.coerceIn(0.0, finalTotal)
                else -> if (amountPaid <= 0.0) finalTotal else amountPaid
            }
            val change = if (paymentMethod == "CASH") (paid - finalTotal).coerceAtLeast(0.0) else 0.0

            val activeShift = shiftDao.getActiveShiftSync()

            val sale = SaleEntity(
                invoiceNumber = invoiceNumber,
                customerId = customer?.id,
                customerName = customer?.name ?: if (paymentMethod == "CREDIT") "عميل آجل" else "عميل نقدي",
                paymentMethod = paymentMethod,
                subtotal = subtotal,
                discountAmount = safeDiscount,
                taxAmount = adjustedTax,
                totalAmount = finalTotal,
                totalCost = totalCost,
                netProfit = netProfit,
                amountPaid = paid,
                changeAmount = change,
                status = "COMPLETED",
                notes = notes,
                shiftId = activeShift?.id,
                createdAt = now
            )

            val saleId = saleDao.insertSale(sale)
            val savedItems = preparedItems.map { it.copy(saleId = saleId) }
            saleDao.insertSaleItems(savedItems)

            // Deduct stock and log movement
            for (line in lines) {
                productDao.adjustStock(line.product.id, -line.quantity, now)
                movementDao.insertMovement(
                    StockMovementEntity(
                        productId = line.product.id,
                        productName = line.product.name,
                        type = "OUT",
                        quantityDelta = -line.quantity,
                        reason = "بيع فاتورة $invoiceNumber",
                        createdAt = now
                    )
                )
            }

            // Update customer credit & loyalty points
            if (customer != null) {
                val unpaid = (finalTotal - paid).coerceAtLeast(0.0)
                val earnedPoints = (finalTotal / 10.0).toInt()
                customerDao.updateCustomerAccount(customer.id, unpaid, earnedPoints)
            }

            // Update active cash shift
            if (activeShift != null && paymentMethod == "CASH") {
                shiftDao.updateShift(
                    activeShift.copy(
                        cashSalesTotal = activeShift.cashSalesTotal + finalTotal
                    )
                )
            }

            SaleWithItems(sale = sale.copy(id = saleId), items = savedItems)
        }
    }

    suspend fun refundSale(saleWithItems: SaleWithItems) {
        if (saleWithItems.sale.status == "REFUNDED") return
        db.withTransaction {
            val now = System.currentTimeMillis()
            val sale = saleWithItems.sale
            saleDao.updateSaleStatus(sale.id, "REFUNDED")

            for (item in saleWithItems.items) {
                productDao.adjustStock(item.productId, item.quantity, now)
                movementDao.insertMovement(
                    StockMovementEntity(
                        productId = item.productId,
                        productName = item.productName,
                        type = "RETURN",
                        quantityDelta = item.quantity,
                        reason = "مرتجع فاتورة ${sale.invoiceNumber}",
                        createdAt = now
                    )
                )
            }

            if (sale.customerId != null) {
                val unpaid = (sale.totalAmount - sale.amountPaid).coerceAtLeast(0.0)
                val earnedPoints = (sale.totalAmount / 10.0).toInt()
                if (unpaid > 0.0 || earnedPoints > 0) {
                    customerDao.updateCustomerAccount(sale.customerId, -unpaid, -earnedPoints)
                }
            }

            val activeShift = shiftDao.getActiveShiftSync()
            if (activeShift != null && sale.paymentMethod == "CASH") {
                shiftDao.updateShift(
                    activeShift.copy(
                        cashRefundsTotal = activeShift.cashRefundsTotal + sale.totalAmount
                    )
                )
            }
        }
    }

    suspend fun insertDemoCatalog() {
        val sample = listOf(
            ProductEntity(name = "قهوة عربية فاخرة 500جم", barcode = "6281001000011", category = "مشروبات", costPrice = 28.0, salePrice = 42.0, stockQuantity = 35.0, minStockAlert = 8.0, unit = "علبة"),
            ProductEntity(name = "مياه معدنية 330مل (كرتون)", barcode = "6281001000028", category = "مشروبات", costPrice = 11.5, salePrice = 18.0, stockQuantity = 48.0, minStockAlert = 10.0, unit = "كرتون"),
            ProductEntity(name = "عسل سدر طبيعي 1كجم", barcode = "6281001000035", category = "مواد غذائية", costPrice = 95.0, salePrice = 145.0, stockQuantity = 12.0, minStockAlert = 4.0, unit = "عبوة"),
            ProductEntity(name = "تمور خلاص ملكي 1كجم", barcode = "6281001000042", category = "مواد غذائية", costPrice = 18.0, salePrice = 29.0, stockQuantity = 24.0, minStockAlert = 6.0, unit = "علبة"),
            ProductEntity(name = "شاي أخضر بالنعناع", barcode = "6281001000059", category = "مشروبات", costPrice = 9.0, salePrice = 15.0, stockQuantity = 4.0, minStockAlert = 6.0, unit = "علبة"),
            ProductEntity(name = "شاحن سريع USB-C 20W", barcode = "6281001000066", category = "إلكترونيات", costPrice = 22.0, salePrice = 45.0, stockQuantity = 18.0, minStockAlert = 5.0, unit = "قطعة"),
            ProductEntity(name = "كيبل شحن مضفر 1.5م", barcode = "6281001000073", category = "إلكترونيات", costPrice = 8.5, salePrice = 20.0, stockQuantity = 30.0, minStockAlert = 8.0, unit = "قطعة"),
            ProductEntity(name = "صابون يدين مرطب 500مل", barcode = "6281001000080", category = "العناية", costPrice = 7.0, salePrice = 14.0, stockQuantity = 2.0, minStockAlert = 5.0, unit = "عبوة")
        )
        db.withTransaction {
            productDao.insertProducts(sample)
        }
    }
}
