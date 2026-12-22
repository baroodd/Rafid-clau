package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "products",
    indices = [Index(value = ["barcode"]), Index(value = ["category"])]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val barcode: String = "",
    val category: String = "عام",
    val costPrice: Double,
    val salePrice: Double,
    val stockQuantity: Double,
    val minStockAlert: Double = 5.0,
    val unit: String = "قطعة",
    val taxRate: Double = 15.0,
    val isActive: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val balanceDue: Double = 0.0,
    val loyaltyPoints: Int = 0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sales",
    indices = [Index(value = ["createdAt"]), Index(value = ["invoiceNumber"])]
)
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val customerId: Long? = null,
    val customerName: String = "عميل نقدي",
    val paymentMethod: String, // CASH, CARD, CREDIT, TRANSFER
    val subtotal: Double,
    val discountAmount: Double,
    val taxAmount: Double,
    val totalAmount: Double,
    val totalCost: Double,
    val netProfit: Double,
    val amountPaid: Double,
    val changeAmount: Double,
    val status: String = "COMPLETED", // COMPLETED, REFUNDED
    val notes: String = "",
    val shiftId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sale_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleEntity::class,
            parentColumns = ["id"],
            childColumns = ["saleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["saleId"]), Index(value = ["productId"])]
)
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleId: Long,
    val productId: Long,
    val productName: String,
    val barcode: String = "",
    val quantity: Double,
    val unitCost: Double,
    val unitPrice: Double,
    val taxAmount: Double,
    val lineTotal: Double,
    val lineProfit: Double
)

data class SaleWithItems(
    @Embedded val sale: SaleEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "saleId"
    )
    val items: List<SaleItemEntity>
)

@Entity(tableName = "expenses", indices = [Index(value = ["createdAt"])])
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "مصروفات عامة",
    val amount: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "stock_movements", indices = [Index(value = ["productId"]), Index(value = ["createdAt"])])
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val productName: String,
    val type: String, // IN, OUT, ADJUST, RETURN
    val quantityDelta: Double,
    val reason: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cash_shifts")
data class CashShiftEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cashierName: String = "الكاشير الرئيسي",
    val openingCash: Double,
    val cashSalesTotal: Double = 0.0,
    val cashRefundsTotal: Double = 0.0,
    val actualCash: Double? = null,
    val openedAt: Long = System.currentTimeMillis(),
    val closedAt: Long? = null,
    val status: String = "OPEN" // OPEN, CLOSED
)

@Entity(tableName = "store_settings")
data class StoreSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val storeName: String = "متجر رفيد",
    val storeSubtitle: String = "نقطة بيع ومستلزمات متكاملة",
    val storeAddress: String = "الرياض - شارع العليا العام",
    val storePhone: String = "0500000000",
    val taxNumber: String = "300000000000003",
    val currencySymbol: String = "ر.س",
    val defaultTaxRate: Double = 15.0,
    val receiptFooter: String = "شكراً لتسوقكم معنا! البضاعة المباعة ترد وتستبدل خلال 7 أيام",
    val paperWidthMm: Int = 80,
    val includeQrOnReceipt: Boolean = true
)

@Entity(tableName = "held_carts")
data class HeldCartEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val itemsJson: String, // Serialized productId:qty pairs
    val discountAmount: Double = 0.0,
    val customerId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
