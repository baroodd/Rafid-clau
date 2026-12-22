package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.data.local.entity.StoreSettingsEntity
import com.example.utils.Formatters

@Composable
fun SettingsScreen(
    settings: StoreSettingsEntity,
    onSaveSettings: (StoreSettingsEntity) -> Unit,
    onLoadDemoCatalog: () -> Unit
) {
    var storeName by remember(settings) { mutableStateOf(settings.storeName) }
    var storeSubtitle by remember(settings) { mutableStateOf(settings.storeSubtitle) }
    var storeAddress by remember(settings) { mutableStateOf(settings.storeAddress) }
    var storePhone by remember(settings) { mutableStateOf(settings.storePhone) }
    var taxNumber by remember(settings) { mutableStateOf(settings.taxNumber) }
    var currencySymbol by remember(settings) { mutableStateOf(settings.currencySymbol) }
    var defaultTaxRate by remember(settings) { mutableStateOf(Formatters.qty(settings.defaultTaxRate)) }
    var receiptFooter by remember(settings) { mutableStateOf(settings.receiptFooter) }
    var paperWidthMm by remember(settings) { mutableIntStateOf(settings.paperWidthMm) }
    var includeQr by remember(settings) { mutableStateOf(settings.includeQrOnReceipt) }

    val currencies = listOf("ر.س", "د.إ", "د.ك", "ج.م", "د.ع", "د.أ", "$")

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Store, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "إعدادات المتجر والفاتورة العربية",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("هوية المتجر في الإيصال", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = storeName,
                        onValueChange = { storeName = it },
                        label = { Text("اسم المتجر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = storeSubtitle,
                        onValueChange = { storeSubtitle = it },
                        label = { Text("النشاط أو الفرع") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = storeAddress,
                        onValueChange = { storeAddress = it },
                        label = { Text("العنوان") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = storePhone,
                        onValueChange = { storePhone = it },
                        label = { Text("رقم الهاتف") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = taxNumber,
                        onValueChange = { taxNumber = it },
                        label = { Text("الرقم الضريبي (يُدرج في QR الفاتورة)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("العملة والضريبة والطباعة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    Text("العملة الافتراضية", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(currencies) { cur ->
                            FilterChip(
                                selected = currencySymbol == cur,
                                onClick = { currencySymbol = cur },
                                label = { Text(cur) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = currencySymbol,
                            onValueChange = { currencySymbol = it },
                            label = { Text("رمز العملة") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = defaultTaxRate,
                            onValueChange = { defaultTaxRate = it },
                            label = { Text("الضريبة الافتراضية %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Print, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("عرض الورق الحراري")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = paperWidthMm == 58,
                                onClick = { paperWidthMm = 58 },
                                label = { Text("58mm") }
                            )
                            FilterChip(
                                selected = paperWidthMm == 80,
                                onClick = { paperWidthMm = 80 },
                                label = { Text("80mm") }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("رمز QR للفاتورة الضريبية (TLV)", fontWeight = FontWeight.SemiBold)
                            Text(
                                "يُطبع أسفل الإيصال العربي بشكل متوافق مع الفوترة الإلكترونية",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = includeQr,
                            onCheckedChange = { includeQr = it }
                        )
                    }

                    OutlinedTextField(
                        value = receiptFooter,
                        onValueChange = { receiptFooter = it },
                        label = { Text("رسالة تذييل الإيصال") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Button(
                onClick = {
                    onSaveSettings(
                        StoreSettingsEntity(
                            id = 1,
                            storeName = storeName.trim().ifBlank { "متجر رفيد" },
                            storeSubtitle = storeSubtitle.trim(),
                            storeAddress = storeAddress.trim(),
                            storePhone = storePhone.trim(),
                            taxNumber = taxNumber.trim(),
                            currencySymbol = currencySymbol.trim().ifBlank { "ر.س" },
                            defaultTaxRate = defaultTaxRate.toDoubleOrNull() ?: 15.0,
                            receiptFooter = receiptFooter.trim(),
                            paperWidthMm = paperWidthMm,
                            includeQrOnReceipt = includeQr
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_settings_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("حفظ الإعدادات", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onLoadDemoCatalog,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("إضافة أصناف تجريبية سريعة للمتجر")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
