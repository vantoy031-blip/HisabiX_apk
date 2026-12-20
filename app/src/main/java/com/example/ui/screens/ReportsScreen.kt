package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.HisabXUiState
import com.example.util.DateTimeUtils
import com.example.util.MoneyFormatter
import com.example.util.ReportPeriod
import java.util.Calendar

@Composable
fun ReportsScreen(
    uiState: HisabXUiState,
    onOpenBudgets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val useBn = uiState.useBengaliDigits
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.MONTHLY) }
    var anchorMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    val (rangeStart, rangeEnd) = remember(anchorMillis, selectedPeriod) {
        DateTimeUtils.getPeriodRange(anchorMillis, selectedPeriod)
    }

    val periodTxs = remember(uiState.transactions, rangeStart, rangeEnd) {
        uiState.transactions.filter { it.transaction.timestamp in rangeStart..rangeEnd }
    }

    val periodIncome = remember(periodTxs) {
        periodTxs.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amountPoisha }
    }
    val periodExpense = remember(periodTxs) {
        periodTxs.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amountPoisha }
    }
    val netSavings = periodIncome - periodExpense

    val categoryExpenses = remember(periodTxs) {
        periodTxs
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .groupBy { it.transaction.categoryId }
            .map { (catId, list) ->
                val sample = list.first()
                CategoryTotal(
                    categoryId = catId,
                    categoryName = sample.categoryName ?: "অন্যান্য ব্যয়",
                    colorHex = sample.categoryColorHex ?: "#71817C",
                    iconKey = sample.categoryIconKey ?: "category",
                    totalPoisha = list.sumOf { it.transaction.amountPoisha }
                )
            }
            .sortedByDescending { it.totalPoisha }
    }

    val trendBars = remember(periodTxs, selectedPeriod, rangeStart) {
        buildTrendBars(periodTxs, selectedPeriod, rangeStart)
    }

    val activeReceivableCount = uiState.debts.count {
        it.debt.direction == DebtDirection.RECEIVABLE && it.debt.status == DebtStatus.ACTIVE
    }
    val activePayableCount = uiState.debts.count {
        it.debt.direction == DebtDirection.PAYABLE && it.debt.status == DebtStatus.ACTIVE
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundSurface),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("রিপোর্ট", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("আয়-ব্যয় ও খাতভিত্তিক বিশ্লেষণ", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                FilledTonalButton(
                    onClick = onOpenBudgets,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = PrimaryContainerMint,
                        contentColor = PrimaryTeal
                    )
                ) {
                    Icon(Icons.Rounded.PieChartOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("বাজেট")
                }
            }
        }

        // Period selector tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceMuted)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ReportPeriod.entries.forEach { period ->
                    val selected = selectedPeriod == period
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { selectedPeriod = period }
                            .testTag("report_period_${period.name.lowercase()}"),
                        shape = RoundedCornerShape(11.dp),
                        color = if (selected) CardWhite else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.25f)) else null
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = period.labelBn,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) PrimaryTeal else TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Date range navigator
        item {
            HisabXCard(contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { anchorMillis = DateTimeUtils.shiftAnchor(anchorMillis, selectedPeriod, -1) },
                        modifier = Modifier.testTag("report_prev_period")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "পূর্ববর্তী সময়কাল", tint = TextPrimary)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { anchorMillis = System.currentTimeMillis() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = DateTimeUtils.formatPeriodLabel(anchorMillis, selectedPeriod, useBn),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "${DateTimeUtils.formatShortDateBn(rangeStart, useBn)} – ${DateTimeUtils.formatShortDateBn(rangeEnd, useBn)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = { anchorMillis = DateTimeUtils.shiftAnchor(anchorMillis, selectedPeriod, 1) },
                        modifier = Modifier.testTag("report_next_period")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরবর্তী সময়কাল", tint = TextPrimary)
                    }
                }
            }
        }

        // Income vs Expense Summary & Comparison
        item {
            HisabXCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "আয় বনাম ব্যয়",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (netSavings >= 0L) IncomeSoftBg else ExpenseSoftBg
                    ) {
                        Text(
                            text = "নিট: ${MoneyFormatter.formatPoisha(netSavings, showSign = true, useBengaliDigits = useBn)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (netSavings >= 0L) IncomeGreen else ExpenseCoral,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                IncomeExpenseCompareBars(
                    incomePoisha = periodIncome,
                    expensePoisha = periodExpense,
                    useBengaliDigits = useBn
                )
            }
        }

        // Multi-bucket bar chart for Weekly/Monthly/Yearly
        if (trendBars.isNotEmpty()) {
            item {
                HisabXCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = when (selectedPeriod) {
                            ReportPeriod.WEEKLY -> "সাপ্তাহিক প্রবণতা"
                            ReportPeriod.MONTHLY -> "সপ্তাহভিত্তিক তুলনা"
                            ReportPeriod.YEARLY -> "মাসভিত্তিক আয় ও ব্যয়"
                            ReportPeriod.DAILY -> "দৈনিক চিত্র"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(12.dp))
                    if (trendBars.any { it.incomePoisha > 0L || it.expensePoisha > 0L }) {
                        IncomeExpenseBarChart(points = trendBars, useBengaliDigits = useBn, height = 160.dp)
                    } else {
                        Text(
                            text = "এই সময়কালে কোনো আয় বা ব্যয় নেই।",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Category-wise expense donut chart
        item {
            HisabXCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "ক্যাটাগরি অনুযায়ী ব্যয়",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(12.dp))
                if (categoryExpenses.isEmpty()) {
                    Text(
                        text = "এই সময়কালে কোনো ব্যয়ের হিসাব পাওয়া যায়নি।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    CategoryDonutChart(
                        items = categoryExpenses,
                        useBengaliDigits = useBn,
                        centerLabel = "মোট ব্যয়"
                    )
                }
            }
        }

        // Debt Summary
        item {
            HisabXCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "ধার-দেনা সারসংক্ষেপ",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ReceivableSoftBg)
                            .padding(12.dp)
                    ) {
                        Text("মোট পাবো", style = MaterialTheme.typography.labelSmall, color = ReceivableTeal)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = MoneyFormatter.formatPoisha(uiState.dashboard.totalReceivablePoisha, useBengaliDigits = useBn),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ReceivableTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${MoneyFormatter.formatCount(activeReceivableCount, useBn)} জন চলমান",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(PayableSoftBg)
                            .padding(12.dp)
                    ) {
                        Text("মোট দেবো", style = MaterialTheme.typography.labelSmall, color = PayableAmber)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = MoneyFormatter.formatPoisha(uiState.dashboard.totalPayablePoisha, useBengaliDigits = useBn),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PayableAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${MoneyFormatter.formatCount(activePayableCount, useBn)} জন চলমান",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                val netDebt = uiState.dashboard.totalReceivablePoisha - uiState.dashboard.totalPayablePoisha
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("নিট পাওনা অবস্থান", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text(
                        text = MoneyFormatter.formatPoisha(netDebt, showSign = true, useBengaliDigits = useBn),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (netDebt >= 0L) IncomeGreen else ExpenseCoral
                    )
                }
            }
        }
    }
}

private fun buildTrendBars(
    periodTxs: List<TransactionWithDetails>,
    period: ReportPeriod,
    rangeStart: Long
): List<MonthlyBarPoint> {
    return when (period) {
        ReportPeriod.DAILY -> emptyList()
        ReportPeriod.WEEKLY -> {
            (0..6).map { dayOffset ->
                val dayStart = DateTimeUtils.addDays(rangeStart, dayOffset)
                val dayEnd = DateTimeUtils.endOfDay(dayStart)
                val cal = Calendar.getInstance().apply { timeInMillis = dayStart }
                val label = DateTimeUtils.formatDayOfWeekShortBn(cal.get(Calendar.DAY_OF_WEEK))
                val inc = periodTxs.filter { it.transaction.type == TransactionType.INCOME && it.transaction.timestamp in dayStart..dayEnd }
                    .sumOf { it.transaction.amountPoisha }
                val exp = periodTxs.filter { it.transaction.type == TransactionType.EXPENSE && it.transaction.timestamp in dayStart..dayEnd }
                    .sumOf { it.transaction.amountPoisha }
                MonthlyBarPoint(label, inc, exp)
            }
        }
        ReportPeriod.MONTHLY -> {
            // Split into 4 week buckets
            val labels = listOf("১ম", "২য়", "৩য়", "৪র্থ+")
            val incArr = LongArray(4)
            val expArr = LongArray(4)
            val cal = Calendar.getInstance()
            for (item in periodTxs) {
                cal.timeInMillis = item.transaction.timestamp
                val dom = cal.get(Calendar.DAY_OF_MONTH)
                val bucket = when {
                    dom <= 7 -> 0
                    dom <= 14 -> 1
                    dom <= 21 -> 2
                    else -> 3
                }
                when (item.transaction.type) {
                    TransactionType.INCOME -> incArr[bucket] += item.transaction.amountPoisha
                    TransactionType.EXPENSE -> expArr[bucket] += item.transaction.amountPoisha
                }
            }
            (0..3).map { i -> MonthlyBarPoint(labels[i], incArr[i], expArr[i]) }
        }
        ReportPeriod.YEARLY -> {
            val incArr = LongArray(12)
            val expArr = LongArray(12)
            val cal = Calendar.getInstance()
            for (item in periodTxs) {
                cal.timeInMillis = item.transaction.timestamp
                val m = cal.get(Calendar.MONTH).coerceIn(0, 11)
                when (item.transaction.type) {
                    TransactionType.INCOME -> incArr[m] += item.transaction.amountPoisha
                    TransactionType.EXPENSE -> expArr[m] += item.transaction.amountPoisha
                }
            }
            (0..11).map { m ->
                MonthlyBarPoint(DateTimeUtils.formatMonthTinyBn(m), incArr[m], expArr[m])
            }
        }
    }
}
