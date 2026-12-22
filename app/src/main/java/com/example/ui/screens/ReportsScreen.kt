package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CashShiftEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.StoreSettingsEntity
import com.example.ui.components.SalesProfitBarChart
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenContainer
import com.example.ui.viewmodel.ReportPeriod
import com.example.ui.viewmodel.ReportSummaryUi
import com.example.utils.Formatters

@Composable
fun ReportsScreen(
    report: ReportSummaryUi,
    expenses: List<ExpenseEntity>,
    activeShift: CashShiftEntity?,
    allShifts: List<CashShiftEntity>,
    settings: StoreSettingsEntity,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onAddExpense: (title: String, category: String, amount: Double, notes: String) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onOpenShift: (cashierName: String, openingCash: Double) -> Unit,
    onCloseShift: (CashShiftEntity, Double) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var showOpenShiftDialog by remember { mutableStateOf(false) }
    var showCloseShiftDialog by remember { mutableStateOf(false) }

    val currency = settings.currencySymbol

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "التقارير والأرباح والصندوق",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("بطاقات التقارير") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("المصروفات") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("الورديات") })
                }
            }
        }

        when (selectedTab) {
            0 -> ReportsOverviewTab(
                report = report,
                currency = currency,
                onSelectPeriod = onSelectPeriod
            )
            1 -> ExpensesTab(
                expenses = expenses,
                currency = currency,
                onOpenAdd = { showAddExpenseDialog = true },
                onDelete = onDeleteExpense
            )
            2 -> ShiftsTab(
                activeShift = activeShift,
                allShifts = allShifts,
                currency = currency,
                onOpenShiftClick = { showOpenShiftDialog = true },
                onCloseShiftClick = { showCloseShiftDialog = true }
            )
        }
    }

    if (showAddExpenseDialog) {
        AddExpenseDialog(
            currency = currency,
            onDismiss = { showAddExpenseDialog = false },
            onConfirm = { title, cat, amount, notes ->
                onAddExpense(title, cat, amount, notes)
                showAddExpenseDialog = false
            }
        )
    }

    if (showOpenShiftDialog) {
        var cashier by remember { mutableStateOf("الكاشير الرئيسي") }
        var openingCash by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showOpenShiftDialog = false },
            title = { Text("فتح وردية / صندوق جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = cashier,
                        onValueChange = { cashier = it },
                        label = { Text("اسم الكاشير") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = openingCash,
                        onValueChange = { openingCash = it },
                        label = { Text("الرصيد الافتتاحي بالدرج ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onOpenShift(cashier, openingCash.toDoubleOrNull() ?: 0.0)
                    showOpenShiftDialog = false
                }) {
                    Text("فتح الوردية")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOpenShiftDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showCloseShiftDialog && activeShift != null) {
        val expected = activeShift.openingCash + activeShift.cashSalesTotal - activeShift.cashRefundsTotal
        var actualStr by remember { mutableStateOf(Formatters.number(expected).replace(",", "")) }
        AlertDialog(
            onDismissRequest = { showCloseShiftDialog = false },
            title = { Text("إغلاق الوردية وجرد الصندوق") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("النقد المتوقع في الدرج: ${Formatters.money(expected, currency)}", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = actualStr,
                        onValueChange = { actualStr = it },
                        label = { Text("النقد الفعلي المعدود ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCloseShift(activeShift, actualStr.toDoubleOrNull() ?: expected)
                    showCloseShiftDialog = false
                }) {
                    Text("اعتماد وإغلاق")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloseShiftDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun ReportsOverviewTab(
    report: ReportSummaryUi,
    currency: String,
    onSelectPeriod: (ReportPeriod) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ReportPeriod.entries) { period ->
                    FilterChip(
                        selected = report.period == period,
                        onClick = { onSelectPeriod(period) },
                        label = { Text(period.label) },
                        modifier = Modifier.testTag("report_period_${period.name}")
                    )
                }
            }
        }

        // Hero Daily Profit & Revenue Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(EmeraldPrimary, Color(0xFF0E6F64))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ملخص الأداء (${report.period.label})",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            fontWeight = FontWeight.SemiBold
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.TrendingUp,
                                    contentDescription = null,
                                    tint = Color(0xFFF4B942),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "هامش ${Formatters.percent(report.profitMarginPercent)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "إجمالي المبيعات",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                text = Formatters.money(report.totalSales, currency),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "صافي الربح النهائي",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFDE68A)
                            )
                            Text(
                                text = Formatters.money(report.netStoreProfit, currency),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFFF4B942),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 2x2 Report Cards Grid
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReportMiniCard(
                    title = "ربح المبيعات (قبل المصاريف)",
                    value = Formatters.money(report.grossSalesProfit, currency),
                    subtitle = "تكلفة البضاعة: ${Formatters.money(report.totalCostOfGoods, currency)}",
                    accent = ProfitGreen,
                    modifier = Modifier.weight(1f)
                )
                ReportMiniCard(
                    title = "المصروفات التشغيلية",
                    value = Formatters.money(report.totalExpenses, currency),
                    subtitle = "مخصومة من صافي الربح",
                    accent = CoralError,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReportMiniCard(
                    title = "عدد الفواتير المكتملة",
                    value = "${report.completedCount} فاتورة",
                    subtitle = "متوسط السلة: ${Formatters.money(report.averageTicket, currency)}",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                ReportMiniCard(
                    title = "المرتجعات",
                    value = Formatters.money(report.refundedAmount, currency),
                    subtitle = "${report.refundedCount} فاتورة مرتجعة",
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Payment Methods Card
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("توزيع طرق الدفع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val total = report.totalSales.coerceAtLeast(1.0)
                    PaymentBreakdownRow("نقدي (كاش)", report.cashSales, total, currency)
                    PaymentBreakdownRow("بطاقة / شبكة", report.cardSales, total, currency)
                    PaymentBreakdownRow("تحويل بنكي", report.transferSales, total, currency)
                    PaymentBreakdownRow("آجل (ذمم عملاء)", report.creditSales, total, currency)
                }
            }
        }

        // 7-Day Chart Card
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "تحليل المبيعات والأرباح (آخر 7 أيام)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SalesProfitBarChart(points = report.chartPoints)
                }
            }
        }

        // Top Profitable Products
        if (report.topProducts.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "الأصناف الأعلى ربحية",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        report.topProducts.forEachIndexed { idx, prod ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${idx + 1}. ${prod.productName}", fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "الكمية: ${Formatters.qty(prod.quantitySold)} • المبيعات: ${Formatters.money(prod.revenue, currency)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "+${Formatters.money(prod.profit, currency)}",
                                    fontWeight = FontWeight.Bold,
                                    color = ProfitGreen
                                )
                            }
                            if (idx < report.topProducts.lastIndex) HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportMiniCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PaymentBreakdownRow(label: String, amount: Double, total: Double, currency: String) {
    val ratio = (amount / total).toFloat().coerceIn(0f, 1f)
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(Formatters.money(amount, currency), fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun ExpensesTab(
    expenses: List<ExpenseEntity>,
    currency: String,
    onOpenAdd: () -> Unit,
    onDelete: (ExpenseEntity) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Button(
            onClick = onOpenAdd,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("add_expense_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("تسجيل مصروف تشغيلي جديد")
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (expenses.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("لا توجد مصروفات مسجلة. المصروفات تُخصم تلقائياً لحساب صافي ربح المتجر.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(expenses, key = { it.id }) { exp ->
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
                                Text(exp.title, fontWeight = FontWeight.Bold)
                                Text(
                                    "${exp.category} • ${Formatters.dateTime(exp.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                Formatters.money(exp.amount, currency),
                                color = CoralError,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onDelete(exp) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "حذف المصروف", tint = CoralError)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShiftsTab(
    activeShift: CashShiftEntity?,
    allShifts: List<CashShiftEntity>,
    currency: String,
    onOpenShiftClick: () -> Unit,
    onCloseShiftClick: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = if (activeShift != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (activeShift != null) "الوردية الحالية مفتوحة" else "لا توجد وردية مفتوحة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (activeShift != null) {
                        val expected = activeShift.openingCash + activeShift.cashSalesTotal - activeShift.cashRefundsTotal
                        Text("الكاشير: ${activeShift.cashierName}")
                        Text("الرصيد الافتتاحي: ${Formatters.money(activeShift.openingCash, currency)}")
                        Text("المبيعات النقدية: ${Formatters.money(activeShift.cashSalesTotal, currency)}")
                        Text(
                            "النقد المتوقع بالدرج: ${Formatters.money(expected, currency)}",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Button(
                            onClick = onCloseShiftClick,
                            colors = ButtonDefaults.buttonColors(containerColor = CoralError),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.PointOfSale, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("إغلاق الوردية وجرد الصندوق")
                        }
                    } else {
                        Text(
                            "افتح وردية لتتبع النقد داخل درج الكاشير ومطابقته عند نهاية الدوام.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenShiftClick,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.LockOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("فتح وردية جديدة")
                        }
                    }
                }
            }
        }

        val closedShifts = allShifts.filter { it.status == "CLOSED" }
        if (closedShifts.isNotEmpty()) {
            item {
                Text("سجل الورديات المغلقة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(closedShifts, key = { it.id }) { shift ->
                val expected = shift.openingCash + shift.cashSalesTotal - shift.cashRefundsTotal
                val actual = shift.actualCash ?: expected
                val diff = actual - expected
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(shift.cashierName, fontWeight = FontWeight.Bold)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (diff >= -0.01) ProfitGreenContainer else CoralErrorContainer
                            ) {
                                Text(
                                    text = if (kotlin.math.abs(diff) < 0.01) "مطابق" else "فرق: ${Formatters.money(diff, currency)}",
                                    color = if (diff >= -0.01) ProfitGreen else CoralError,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            "المتوقع: ${Formatters.money(expected, currency)}  |  الفعلي: ${Formatters.money(actual, currency)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "أُغلقت في: ${shift.closedAt?.let { Formatters.dateTime(it) } ?: "-"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddExpenseDialog(
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, category: String, amount: Double, notes: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("تشغيل وإيجار") }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة مصروف تشغيلي") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("بيان المصروف *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("التصنيف (إيجار، رواتب، فواتير...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("المبلغ ($currency) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                enabled = title.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = { onConfirm(title.trim(), category.trim(), amount.toDoubleOrNull() ?: 0.0, notes.trim()) }
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
