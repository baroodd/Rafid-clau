package com.example.utils

import android.util.Base64
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val enSymbols = DecimalFormatSymbols(Locale.US)
    private val moneyFormat = DecimalFormat("#,##0.00", enSymbols)
    private val qtyFormat = DecimalFormat("#,##0.##", enSymbols)
    private val percentFormat = DecimalFormat("0.#", enSymbols)

    private val arabicDateTimeFormat = SimpleDateFormat("yyyy/MM/dd  hh:mm a", Locale("ar"))
    private val shortDateFormat = SimpleDateFormat("dd/MM", Locale("ar"))
    private val isoUtcFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)

    fun money(amount: Double, currency: String = "ر.س"): String {
        return "${moneyFormat.format(amount)} $currency"
    }

    fun number(amount: Double): String = moneyFormat.format(amount)

    fun qty(value: Double): String = qtyFormat.format(value)

    fun percent(value: Double): String = "${percentFormat.format(value)}%"

    fun dateTime(millis: Long): String = arabicDateTimeFormat.format(Date(millis))

    fun shortDate(millis: Long): String = shortDateFormat.format(Date(millis))

    fun paymentMethodLabel(method: String): String = when (method) {
        "CASH" -> "نقدي"
        "CARD" -> "بطاقة / شبكة"
        "CREDIT" -> "آجل (ذمم)"
        "TRANSFER" -> "تحويل بنكي"
        else -> method
    }

    fun movementTypeLabel(type: String): String = when (type) {
        "IN" -> "توريد"
        "OUT" -> "بيع"
        "RETURN" -> "مرتجع"
        "ADJUST" -> "تعديل جرد"
        else -> type
    }

    /**
     * Generates a standard Base64 TLV QR payload compatible with Arabic e-Invoicing (ZATCA Phase 1).
     * Tags: 1=Seller Name, 2=VAT Number, 3=Timestamp, 4=Invoice Total, 5=VAT Total
     */
    fun buildZatcaTlvBase64(
        sellerName: String,
        vatNumber: String,
        timestampMillis: Long,
        totalWithVat: Double,
        vatAmount: Double
    ): String {
        val out = ByteArrayOutputStream()
        fun writeTag(tag: Int, value: String) {
            val bytes = value.toByteArray(StandardCharsets.UTF_8)
            val len = bytes.size.coerceAtMost(255)
            out.write(tag)
            out.write(len)
            out.write(bytes, 0, len)
        }
        writeTag(1, sellerName.ifBlank { "Store" })
        writeTag(2, vatNumber.ifBlank { "000000000000000" })
        writeTag(3, isoUtcFormat.format(Date(timestampMillis)))
        writeTag(4, String.format(Locale.US, "%.2f", totalWithVat))
        writeTag(5, String.format(Locale.US, "%.2f", vatAmount))
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
