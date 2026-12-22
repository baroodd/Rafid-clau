package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.SaleWithItems
import com.example.data.local.entity.StoreSettingsEntity
import com.example.utils.BluetoothPrinterDevice
import com.example.utils.Formatters
import com.example.utils.ReceiptPrinter
import kotlinx.coroutines.launch

@Composable
fun ReceiptPreviewDialog(
    saleWithItems: SaleWithItems,
    settings: StoreSettingsEntity,
    onFeedback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val receiptBitmap = remember(saleWithItems, settings) {
        ReceiptPrinter.renderReceiptBitmap(context, saleWithItems, settings)
    }

    var showBluetoothPicker by remember { mutableStateOf(false) }
    var pairedPrinters by remember { mutableStateOf<List<BluetoothPrinterDevice>>(emptyList()) }
    var isBluetoothPrinting by remember { mutableStateOf(false) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pairedPrinters = ReceiptPrinter.getPairedBluetoothPrinters(context)
            showBluetoothPicker = true
        } else {
            onFeedback("يتطلب الاتصال بالطابعة الحرارية منح صلاحية البلوتوث")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "معاينة الفاتورة الحرارية",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${saleWithItems.sale.invoiceNumber} • ${Formatters.paymentMethodLabel(saleWithItems.sale.paymentMethod)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_receipt_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق المعاينة")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Realistic Paper Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF3F1EA))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Surface(
                        shadowElevation = 4.dp,
                        color = Color.White,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Image(
                            bitmap = receiptBitmap.asImageBitmap(),
                            contentDescription = "صورة الإيصال العربي للطباعة",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            contentScale = ContentScale.FillWidth
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Primary Actions: System Print / PDF + Bluetooth ESC/POS + Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            ReceiptPrinter.printReceiptPdf(context, saleWithItems, settings)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("print_pdf_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("طباعة / PDF")
                    }

                    OutlinedButton(
                        onClick = {
                            if (ReceiptPrinter.hasBluetoothPermission(context)) {
                                pairedPrinters = ReceiptPrinter.getPairedBluetoothPrinters(context)
                                showBluetoothPicker = true
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                            }
                        },
                        enabled = !isBluetoothPrinting,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("print_bluetooth_button")
                    ) {
                        if (isBluetoothPrinting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بلوتوث حراري")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        ReceiptPrinter.shareReceiptImage(context, saleWithItems, settings)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_receipt_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("مشاركة الإيصال (واتساب / صورة)")
                }
            }
        }
    }

    if (showBluetoothPicker) {
        AlertDialog(
            onDismissRequest = { showBluetoothPicker = false },
            title = { Text("اختيار الطابعة الحرارية (${settings.paperWidthMm}mm)") },
            text = {
                if (pairedPrinters.isEmpty()) {
                    Text(
                        text = "لا توجد طابعات بلوتوث مقترنة حالياً.\nيرجى اقتران الطابعة الحرارية من إعدادات البلوتوث في الجهاز أولاً ثم المحاولة مجدداً.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Start
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pairedPrinters.forEach { device ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showBluetoothPicker = false
                                        isBluetoothPrinting = true
                                        scope.launch {
                                            val result = ReceiptPrinter.printToBluetoothThermalPrinter(
                                                context = context,
                                                deviceAddress = device.address,
                                                receiptBitmap = receiptBitmap
                                            )
                                            isBluetoothPrinting = false
                                            if (result.isSuccess) {
                                                onFeedback("تم إرسال الفاتورة إلى ${device.name}")
                                            } else {
                                                onFeedback("تعذر الاتصال بالطابعة: ${result.exceptionOrNull()?.localizedMessage ?: "خطأ"}")
                                            }
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Bluetooth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(device.name, fontWeight = FontWeight.Bold)
                                        Text(device.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBluetoothPicker = false }) {
                    Text("إغلاق")
                }
            }
        )
    }
}
