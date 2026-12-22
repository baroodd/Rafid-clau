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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.SaleWithItems
import com.example.data.local.entity.StoreSettingsEntity
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorContainer
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenContainer
import com.example.utils.Formatters

@Composable
fun InvoicesAndCustomersScreen(
    sales: List<SaleWithItems>,
    customers: List<CustomerEntity>,
    settings: StoreSettingsEntity,
    onPreviewReceipt: (SaleWithItems) -> Unit,
    onRefundSale: (SaleWithItems) -> Unit,
    onSaveCustomer: (CustomerEntity) -> Unit,
    onPayCustomerDebt: (CustomerEntity, Double) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var saleToRefund by remember { mutableStateOf<SaleWithItems?>(null) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var customerToPay by remember { mutableStateOf<CustomerEntity?>(null) }

    val currency = settings.currencySymbol

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "الفواتير والعملاء",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (selectedTab == 0) "ابحث برقم الفاتورة أو اسم العميل..." else "ابحث باسم العميل أو رقم الجوال...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("الفواتير (${sales.size})") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("العملاء والآجل (${customers.size})") })
                }
            }
        }

        if (selectedTab == 0) {
            val filteredSales = remember(sales, searchQuery) {
                val q = searchQuery.trim()
                if (q.isEmpty()) sales else sales.filter {
                    it.sale.invoiceNumber.contains(q, ignoreCase = true) ||
                        it.sale.customerName.contains(q, ignoreCase = true)
                }
            }

            if (filteredSales.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("لا توجد فواتير صادرة بعد", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredSales, key = { it.sale.id }) { saleWithItems ->
                        val sale = saleWithItems.sale
                        val isRefunded = sale.status == "REFUNDED"
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(sale.invoiceNumber, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${sale.customerName} • ${Formatters.paymentMethodLabel(sale.paymentMethod)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isRefunded) CoralErrorContainer else ProfitGreenContainer
                                    ) {
                                        Text(
                                            text = if (isRefunded) "مرتجع" else "مكتملة",
                                            color = if (isRefunded) CoralError else ProfitGreen,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Text(
                                    "${saleWithItems.items.size} أصناف • ${Formatters.dateTime(sale.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            Formatters.money(sale.totalAmount, currency),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (!isRefunded) {
                                            Text(
                                                "الربح: ${Formatters.money(sale.netProfit, currency)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ProfitGreen
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (!isRefunded) {
                                            OutlinedButton(
                                                onClick = { saleToRefund = saleWithItems },
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("إرجاع")
                                            }
                                        }
                                        Button(
                                            onClick = { onPreviewReceipt(saleWithItems) },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("طباعة")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val filteredCustomers = remember(customers, searchQuery) {
                val q = searchQuery.trim()
                if (q.isEmpty()) customers else customers.filter {
                    it.name.contains(q, ignoreCase = true) || it.phone.contains(q, ignoreCase = true)
                }
            }

            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Button(
                    onClick = { showAddCustomerDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_customer_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("إضافة عميل جديد")
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (filteredCustomers.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("لا يوجد عملاء مسجلون. أضف عملاء لتتبع مبيعات الآجل ونقاط الولاء.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredCustomers, key = { it.id }) { customer ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(customer.name, fontWeight = FontWeight.Bold)
                                        if (customer.phone.isNotBlank()) {
                                            Text(customer.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            "نقاط الولاء: ${customer.loyaltyPoints}  •  الذمم: ${Formatters.money(customer.balanceDue, currency)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (customer.balanceDue > 0) CoralError else ProfitGreen,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (customer.balanceDue > 0) {
                                            IconButton(onClick = { customerToPay = customer }) {
                                                Icon(Icons.Default.Payments, contentDescription = "تسجيل سداد", tint = ProfitGreen)
                                            }
                                        }
                                        IconButton(onClick = { onDeleteCustomer(customer) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف العميل", tint = CoralError)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    saleToRefund?.let { target ->
        AlertDialog(
            onDismissRequest = { saleToRefund = null },
            title = { Text("تأكيد إرجاع الفاتورة") },
            text = {
                Text("هل تريد إرجاع الفاتورة ${target.sale.invoiceNumber} وإعادة كميات الأصناف للمخزون؟")
            },
            confirmButton = {
                Button(onClick = {
                    onRefundSale(target)
                    saleToRefund = null
                }) {
                    Text("تأكيد الإرجاع")
                }
            },
            dismissButton = {
                TextButton(onClick = { saleToRefund = null }) { Text("إلغاء") }
            }
        )
    }

    if (showAddCustomerDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCustomerDialog = false },
            title = { Text("إضافة عميل جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسم العميل *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رقم الجوال") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("ملاحظات") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onSaveCustomer(CustomerEntity(name = name.trim(), phone = phone.trim(), notes = notes.trim()))
                        showAddCustomerDialog = false
                    }
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustomerDialog = false }) { Text("إلغاء") }
            }
        )
    }

    customerToPay?.let { cust ->
        var amountStr by remember { mutableStateOf(Formatters.number(cust.balanceDue).replace(",", "")) }
        AlertDialog(
            onDismissRequest = { customerToPay = null },
            title = { Text("سداد ذمم: ${cust.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("المبلغ المستحق الحالي: ${Formatters.money(cust.balanceDue, currency)}")
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("المبلغ المدفوع ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = (amountStr.toDoubleOrNull() ?: 0.0) > 0.0,
                    onClick = {
                        onPayCustomerDebt(cust, amountStr.toDoubleOrNull() ?: 0.0)
                        customerToPay = null
                    }
                ) {
                    Text("اعتماد السداد")
                }
            },
            dismissButton = {
                TextButton(onClick = { customerToPay = null }) { Text("إلغاء") }
            }
        )
    }
}
