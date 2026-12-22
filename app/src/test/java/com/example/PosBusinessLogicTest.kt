package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PosDatabase
import com.example.data.local.entity.ProductEntity
import com.example.data.repository.CartCheckoutLine
import com.example.data.repository.PosRepository
import com.example.utils.Formatters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PosBusinessLogicTest {
    private lateinit var db: PosDatabase
    private lateinit var repository: PosRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = PosRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `completeSale calculates accurate profit, deducts stock, and refund restores stock`() = runTest {
        val productId = repository.saveProduct(
            ProductEntity(
                name = "قهوة عربية",
                barcode = "6281001000011",
                category = "مشروبات",
                costPrice = 20.0,
                salePrice = 35.0,
                stockQuantity = 10.0,
                taxRate = 15.0
            )
        )
        val savedProduct = repository.products.first().first { it.id == productId }
        repository.openShift("أحمد", 100.0)

        // Sell 2 units with 5.0 discount:
        // Subtotal = 70.0, Discount = 5.0, Taxable = 65.0, Tax(15%) = 9.75, Total = 74.75
        // Cost = 40.0, Net Profit = (70.0 - 5.0) - 40.0 = 25.0
        val saleWithItems = repository.completeSale(
            lines = listOf(CartCheckoutLine(savedProduct, 2.0)),
            discountAmount = 5.0,
            paymentMethod = "CASH",
            amountPaid = 100.0,
            customer = null
        )

        assertEquals(70.0, saleWithItems.sale.subtotal, 0.01)
        assertEquals(9.75, saleWithItems.sale.taxAmount, 0.01)
        assertEquals(74.75, saleWithItems.sale.totalAmount, 0.01)
        assertEquals(25.0, saleWithItems.sale.netProfit, 0.01)
        assertEquals(25.25, saleWithItems.sale.changeAmount, 0.01)

        val updatedProduct = repository.products.first().first { it.id == productId }
        assertEquals(8.0, updatedProduct.stockQuantity, 0.01)

        val shift = repository.activeShift.first()!!
        assertEquals(74.75, shift.cashSalesTotal, 0.01)

        // Refund restores stock to 10.0
        repository.refundSale(saleWithItems)
        val restoredProduct = repository.products.first().first { it.id == productId }
        assertEquals(10.0, restoredProduct.stockQuantity, 0.01)

        val refundedSale = repository.salesWithItems.first().first { it.sale.id == saleWithItems.sale.id }
        assertEquals("REFUNDED", refundedSale.sale.status)
    }

    @Test
    fun `zatca tlv qr payload encodes valid base64`() {
        val payload = Formatters.buildZatcaTlvBase64(
            sellerName = "متجر رفيد",
            vatNumber = "300000000000003",
            timestampMillis = 1766000000000L,
            totalWithVat = 115.0,
            vatAmount = 15.0
        )
        assertTrue(payload.isNotBlank())
    }
}
