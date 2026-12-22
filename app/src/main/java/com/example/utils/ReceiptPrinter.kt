package com.example.utils

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.entity.SaleWithItems
import com.example.data.local.entity.StoreSettingsEntity
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class BluetoothPrinterDevice(
    val name: String,
    val address: String
)

object ReceiptPrinter {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun generateQrBitmap(content: String, sizePx: Int): Bitmap? {
        return try {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    fun renderReceiptBitmap(
        context: Context,
        saleWithItems: SaleWithItems,
        settings: StoreSettingsEntity
    ): Bitmap {
        val widthPx = if (settings.paperWidthMm <= 58) 384 else 576
        val pad = if (settings.paperWidthMm <= 58) 16 else 24
        val contentWidth = widthPx - (pad * 2)
        val scale = widthPx / 576f

        val titleTypeface = ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
        val bodyTypeface = ResourcesCompat.getFont(context, R.font.ibm_plex_sans_arabic) ?: Typeface.DEFAULT

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 30f * scale
            typeface = Typeface.create(titleTypeface, Typeface.BOLD)
        }
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 21f * scale
            typeface = Typeface.create(titleTypeface, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 19f * scale
            typeface = bodyTypeface
        }
        val smallPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 16f * scale
            typeface = bodyTypeface
        }
        val linePaint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 2f * scale
            pathEffect = DashPathEffect(floatArrayOf(8f * scale, 6f * scale), 0f)
        }
        val solidLinePaint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 2.5f * scale
        }

        fun makeLayout(text: String, paint: TextPaint, width: Int, align: Layout.Alignment): StaticLayout {
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
                .setAlignment(align)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setIncludePad(false)
                .build()
        }

        val sale = saleWithItems.sale
        val currency = settings.currencySymbol

        // First measure total height by building draw commands
        val blocks = mutableListOf<(Canvas, Float) -> Float>()
        var totalHeight = pad.toFloat()

        fun addCenteredText(text: String, paint: TextPaint, extraSpace: Float = 6f * scale) {
            if (text.isBlank()) return
            val layout = makeLayout(text, paint, contentWidth, Layout.Alignment.ALIGN_CENTER)
            blocks.add { canvas, y ->
                canvas.save()
                canvas.translate(pad.toFloat(), y)
                layout.draw(canvas)
                canvas.restore()
                layout.height + extraSpace
            }
            totalHeight += layout.height + extraSpace
        }

        fun addKeyValue(label: String, value: String, paint: TextPaint = bodyPaint, extraSpace: Float = 6f * scale) {
            val halfW = (contentWidth * 0.52f).toInt()
            val valW = contentWidth - halfW
            val labelLayout = makeLayout(label, paint, halfW, Layout.Alignment.ALIGN_NORMAL)
            val valueLayout = makeLayout(value, paint, valW, Layout.Alignment.ALIGN_OPPOSITE)
            val rowH = maxOf(labelLayout.height, valueLayout.height)
            blocks.add { canvas, y ->
                // In RTL, ALIGN_NORMAL is right edge, ALIGN_OPPOSITE is left edge
                canvas.save()
                canvas.translate((pad + valW).toFloat(), y)
                labelLayout.draw(canvas)
                canvas.restore()

                canvas.save()
                canvas.translate(pad.toFloat(), y)
                valueLayout.draw(canvas)
                canvas.restore()
                rowH + extraSpace
            }
            totalHeight += rowH + extraSpace
        }

        fun addDivider(solid: Boolean = false, extraSpace: Float = 12f * scale) {
            val p = if (solid) solidLinePaint else linePaint
            val h = 10f * scale + extraSpace
            blocks.add { canvas, y ->
                val lineY = y + 5f * scale
                canvas.drawLine(pad.toFloat(), lineY, (widthPx - pad).toFloat(), lineY, p)
                h
            }
            totalHeight += h
        }

        // Header
        addCenteredText(settings.storeName, titlePaint, 4f * scale)
        addCenteredText(settings.storeSubtitle, smallPaint, 4f * scale)
        addCenteredText(settings.storeAddress, smallPaint, 2f * scale)
        if (settings.storePhone.isNotBlank()) {
            addCenteredText("هاتف: ${settings.storePhone}", smallPaint, 2f * scale)
        }
        if (settings.taxNumber.isNotBlank()) {
            addCenteredText("الرقم الضريبي: ${settings.taxNumber}", smallPaint, 8f * scale)
        }

        addDivider(solid = true)
        val invoiceTitle = if (sale.status == "REFUNDED") "إشعار مرتجع فاتورة ضريبية مبسطة" else "فاتورة ضريبية مبسطة"
        addCenteredText(invoiceTitle, boldPaint, 8f * scale)
        addKeyValue("رقم الفاتورة:", sale.invoiceNumber, bodyPaint)
        addKeyValue("التاريخ:", Formatters.dateTime(sale.createdAt), smallPaint)
        addKeyValue("العميل:", sale.customerName, bodyPaint)
        addKeyValue("طريقة الدفع:", Formatters.paymentMethodLabel(sale.paymentMethod), bodyPaint)
        addDivider()

        // Column headers
        val nameW = (contentWidth * 0.44f).toInt()
        val qtyW = (contentWidth * 0.16f).toInt()
        val priceW = (contentWidth * 0.20f).toInt()
        val totalW = contentWidth - nameW - qtyW - priceW

        fun addTableRow(colName: String, colQty: String, colPrice: String, colTotal: String, paint: TextPaint) {
            val lName = makeLayout(colName, paint, nameW, Layout.Alignment.ALIGN_NORMAL)
            val lQty = makeLayout(colQty, paint, qtyW, Layout.Alignment.ALIGN_CENTER)
            val lPrice = makeLayout(colPrice, paint, priceW, Layout.Alignment.ALIGN_CENTER)
            val lTotal = makeLayout(colTotal, paint, totalW, Layout.Alignment.ALIGN_OPPOSITE)
            val rowH = maxOf(lName.height, lQty.height, lPrice.height, lTotal.height)
            val step = rowH + 8f * scale
            blocks.add { canvas, y ->
                // Right to left layout: [Total (left)] [Price] [Qty] [Name (right)]
                var x = pad.toFloat()
                canvas.save(); canvas.translate(x, y); lTotal.draw(canvas); canvas.restore()
                x += totalW
                canvas.save(); canvas.translate(x, y); lPrice.draw(canvas); canvas.restore()
                x += priceW
                canvas.save(); canvas.translate(x, y); lQty.draw(canvas); canvas.restore()
                x += qtyW
                canvas.save(); canvas.translate(x, y); lName.draw(canvas); canvas.restore()
                step
            }
            totalHeight += step
        }

        addTableRow("الصنف", "ك", "السعر", "الإجمالي", boldPaint)
        addDivider()

        for (item in saleWithItems.items) {
            addTableRow(
                item.productName,
                Formatters.qty(item.quantity),
                Formatters.number(item.unitPrice),
                Formatters.number(item.lineTotal),
                bodyPaint
            )
        }

        addDivider()
        addKeyValue("المجموع الفرعي:", Formatters.money(sale.subtotal, currency), bodyPaint)
        if (sale.discountAmount > 0.0) {
            addKeyValue("الخصم:", "- ${Formatters.money(sale.discountAmount, currency)}", bodyPaint)
        }
        if (sale.taxAmount > 0.0) {
            addKeyValue("ضريبة القيمة المضافة:", Formatters.money(sale.taxAmount, currency), bodyPaint)
        }
        addDivider(solid = true)
        addKeyValue("الإجمالي المستحق:", Formatters.money(sale.totalAmount, currency), boldPaint, 8f * scale)
        addKeyValue("المدفوع:", Formatters.money(sale.amountPaid, currency), bodyPaint)
        if (sale.changeAmount > 0.0) {
            addKeyValue("المتبقي للعميل:", Formatters.money(sale.changeAmount, currency), bodyPaint)
        }

        // QR Code
        if (settings.includeQrOnReceipt) {
            val tlvPayload = Formatters.buildZatcaTlvBase64(
                sellerName = settings.storeName,
                vatNumber = settings.taxNumber,
                timestampMillis = sale.createdAt,
                totalWithVat = sale.totalAmount,
                vatAmount = sale.taxAmount
            )
            val qrSize = (180f * scale).toInt()
            val qrBitmap = generateQrBitmap(tlvPayload, qrSize)
            if (qrBitmap != null) {
                val blockH = qrSize + 24f * scale
                blocks.add { canvas, y ->
                    val left = (widthPx - qrSize) / 2f
                    canvas.drawBitmap(qrBitmap, left, y + 10f * scale, null)
                    blockH
                }
                totalHeight += blockH
            }
        }

        addDivider()
        addCenteredText(settings.receiptFooter, smallPaint, 10f * scale)
        addCenteredText("نظام رفيد كاشير", smallPaint, 4f * scale)
        totalHeight += pad

        val bitmap = Bitmap.createBitmap(widthPx, totalHeight.toInt().coerceAtLeast(100), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        var currentY = pad.toFloat()
        for (drawBlock in blocks) {
            currentY += drawBlock(canvas, currentY)
        }
        return bitmap
    }

    fun printReceiptPdf(
        context: Context,
        saleWithItems: SaleWithItems,
        settings: StoreSettingsEntity
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val receiptBitmap = renderReceiptBitmap(context, saleWithItems, settings)
        val jobName = "فاتورة_${saleWithItems.sale.invoiceNumber}"

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val pdf = PdfDocument()
                try {
                    val pageWidth = 226 // ~80mm in points (72dpi)
                    val scale = pageWidth.toFloat() / receiptBitmap.width.toFloat()
                    val pageHeight = (receiptBitmap.height * scale).toInt().coerceAtLeast(200)
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
                    val page = pdf.startPage(pageInfo)
                    page.canvas.save()
                    page.canvas.scale(scale, scale)
                    page.canvas.drawBitmap(receiptBitmap, 0f, 0f, null)
                    page.canvas.restore()
                    pdf.finishPage(page)
                    pdf.writeTo(FileOutputStream(destination.fileDescriptor))
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    pdf.close()
                }
            }
        }

        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun shareReceiptImage(
        context: Context,
        saleWithItems: SaleWithItems,
        settings: StoreSettingsEntity
    ) {
        val receiptBitmap = renderReceiptBitmap(context, saleWithItems, settings)
        val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(receiptsDir, "receipt_${saleWithItems.sale.invoiceNumber}.png")
        FileOutputStream(file).use { out ->
            receiptBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "فاتورة رقم ${saleWithItems.sale.invoiceNumber} من ${settings.storeName}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة الفاتورة"))
    }

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun getPairedBluetoothPrinters(context: Context): List<BluetoothPrinterDevice> {
        if (!hasBluetoothPermission(context)) return emptyList()
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter? = manager?.adapter
        if (adapter == null || !adapter.isEnabled) return emptyList()
        return adapter.bondedDevices.orEmpty().map {
            BluetoothPrinterDevice(
                name = it.name ?: "طابعة بلوتوث",
                address = it.address
            )
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun printToBluetoothThermalPrinter(
        context: Context,
        deviceAddress: String,
        receiptBitmap: Bitmap
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!hasBluetoothPermission(context)) {
            return@withContext Result.failure(IllegalStateException("يرجى منح صلاحية البلوتوث للطباعة"))
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = manager?.adapter ?: return@withContext Result.failure(IllegalStateException("البلوتوث غير مدعوم"))
        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("يرجى تفعيل البلوتوث أولاً"))
        }
        try {
            val device = adapter.getRemoteDevice(deviceAddress)
            val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.use { s ->
                s.connect()
                val out = s.outputStream
                // ESC @ Initialize printer
                out.write(byteArrayOf(0x1B, 0x40))
                // Convert bitmap to ESC/POS GS v 0 raster chunks (max 256px height per slice for buffer safety)
                val escPosBytes = bitmapToEscPosRaster(receiptBitmap)
                out.write(escPosBytes)
                // Feed 4 lines and partial cut
                out.write(byteArrayOf(0x1B, 0x64, 0x04))
                out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
                out.flush()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun bitmapToEscPosRaster(bitmap: Bitmap): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val widthBytes = (width + 7) / 8
        val out = ByteArrayOutputStream()
        val sliceHeight = 240

        var startY = 0
        while (startY < height) {
            val chunkH = minOf(sliceHeight, height - startY)
            // GS v 0 m xL xH yL yH
            out.write(0x1D)
            out.write(0x76)
            out.write(0x30)
            out.write(0x00)
            out.write(widthBytes and 0xFF)
            out.write((widthBytes shr 8) and 0xFF)
            out.write(chunkH and 0xFF)
            out.write((chunkH shr 8) and 0xFF)

            for (y in startY until (startY + chunkH)) {
                for (byteX in 0 until widthBytes) {
                    var b = 0
                    for (bit in 0 until 8) {
                        val x = byteX * 8 + bit
                        if (x < width) {
                            val pixel = bitmap.getPixel(x, y)
                            val lum = (Color.red(pixel) * 299 + Color.green(pixel) * 587 + Color.blue(pixel) * 114) / 1000
                            if (lum < 160) {
                                b = b or (1 shl (7 - bit))
                            }
                        }
                    }
                    out.write(b)
                }
            }
            startY += chunkH
        }
        return out.toByteArray()
    }
}
