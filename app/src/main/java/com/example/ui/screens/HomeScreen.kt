package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AccountBalance
import com.example.data.local.DebtDirection
import com.example.data.local.TransactionType
import com.example.data.local.TransactionWithDetails
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.HisabXUiState
import com.example.util.MoneyFormatter

@Composable
fun HomeScreen(
    uiState: HisabXUiState,
    onQuickAddTransaction: (type: String) -> Unit,
    onQuickAddDebt: (direction: String) -> Unit,
    onTransactionClick: (TransactionWithDetails) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onSeeDebts: (String?) -> Unit,
    onSeeWallets: () -> Unit,
    onSeeReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dash = uiState.dashboard
    val useBn = uiState.useBengaliDigits

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundSurface),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "HisabX",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = "আপনার ব্যক্তিগত হিসাব-নিকাশ",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PrimaryContainerMint,
                    border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OfflinePin,
                            contentDescription = "অফলাইন মোড সক্রিয়",
                            tint = PrimaryTeal,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "অফলাইন",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = PrimaryTeal
                        )
                    }
                }
            }
        }

        // Hero Balance Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(PrimaryTeal, PrimaryTealDark)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "মোট নগদ ও ওয়ালেট ব্যালেন্স",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onSeeWallets)
                                .testTag("home_wallets_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = "ওয়ালেটসমূহ",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${MoneyFormatter.formatCount(uiState.accountBalances.size, useBn)} ওয়ালেট",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = MoneyFormatter.formatPoisha(dash.totalBalancePoisha, useBengaliDigits = useBn),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_total_balance")
                    )

                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeroStatPill(
                            icon = Icons.Rounded.ArrowDownward,
                            label = "মোট আয়",
                            amount = MoneyFormatter.formatPoisha(dash.totalIncomePoisha, useBengaliDigits = useBn),
                            tint = Color(0xFF9BF0D1),
                            modifier = Modifier.weight(1f)
                        )
                        HeroStatPill(
                            icon = Icons.Rounded.ArrowUpward,
                            label = "মোট ব্যয়",
                            amount = MoneyFormatter.formatPoisha(dash.totalExpensePoisha, useBengaliDigits = useBn),
                            tint = Color(0xFFFFB4AE),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Quick Actions (4 crisp buttons)
        item {
            Column {
                Text(
                    text = "দ্রুত কাজ",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionButton(
                        icon = Icons.Rounded.AddCircleOutline,
                        label = "আয় যোগ",
                        tint = IncomeGreen,
                        bgColor = IncomeSoftBg,
                        testTag = "quick_add_income",
                        onClick = { onQuickAddTransaction(TransactionType.INCOME) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionButton(
                        icon = Icons.Rounded.RemoveCircleOutline,
                        label = "ব্যয় যোগ",
                        tint = ExpenseCoral,
                        bgColor = ExpenseSoftBg,
                        testTag = "quick_add_expense",
                        onClick = { onQuickAddTransaction(TransactionType.EXPENSE) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionButton(
                        icon = Icons.Rounded.CallMade,
                        label = "ধার দিন",
                        tint = ReceivableTeal,
                        bgColor = ReceivableSoftBg,
                        testTag = "quick_lend",
                        onClick = { onQuickAddDebt(DebtDirection.RECEIVABLE) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionButton(
                        icon = Icons.Rounded.CallReceived,
                        label = "ধার নিন",
                        tint = PayableAmber,
                        bgColor = PayableSoftBg,
                        testTag = "quick_borrow",
                        onClick = { onQuickAddDebt(DebtDirection.PAYABLE) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Receivable & Payable Summary Duo
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DebtSummaryCard(
                    title = "আমি পাবো",
                    amountPoisha = dash.totalReceivablePoisha,
                    accent = ReceivableTeal,
                    softBg = ReceivableSoftBg,
                    icon = Icons.Rounded.CallMade,
                    useBengaliDigits = useBn,
                    onClick = { onSeeDebts(DebtDirection.RECEIVABLE) },
                    modifier = Modifier.weight(1f).testTag("home_receivable_card")
                )
                DebtSummaryCard(
                    title = "আমি দেবো",
                    amountPoisha = dash.totalPayablePoisha,
                    accent = PayableAmber,
                    softBg = PayableSoftBg,
                    icon = Icons.Rounded.CallReceived,
                    useBengaliDigits = useBn,
                    onClick = { onSeeDebts(DebtDirection.PAYABLE) },
                    modifier = Modifier.weight(1f).testTag("home_payable_card")
                )
            }
        }

        // Wallets horizontal glance strip
        if (uiState.accountBalances.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(
                        title = "ওয়ালেটসমূহ",
                        actionText = "ব্যবস্থাপনা",
                        onActionClick = onSeeWallets
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        uiState.accountBalances.forEach { accBal ->
                            WalletMiniCard(
                                item = accBal,
                                useBengaliDigits = useBn,
                                onClick = onSeeWallets
                            )
                        }
                    }
                }
            }
        }

        // Monthly Income & Expense Chart
        item {
            HisabXCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                SectionHeader(
                    title = "মাসিক আয় ও ব্যয়",
                    actionText = "বিস্তারিত",
                    onActionClick = onSeeReports
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "গত ৬ মাসের তুলনামূলক চিত্র",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(14.dp))
                val hasChartData = dash.last6MonthsBars.any { it.incomePoisha > 0L || it.expensePoisha > 0L }
                if (hasChartData) {
                    IncomeExpenseBarChart(
                        points = dash.last6MonthsBars,
                        useBengaliDigits = useBn,
                        height = 164.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BackgroundSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = TextTertiary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "আয় বা ব্যয় যোগ করলে এখানে গ্রাফ দেখা যাবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Recent Transactions
        item {
            SectionHeader(
                title = "সাম্প্রতিক লেনদেন",
                actionText = if (uiState.transactions.isNotEmpty()) "সব দেখুন" else null,
                onActionClick = onSeeAllTransactions
            )
        }

        if (uiState.transactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "এখনও কোনো লেনদেন নেই",
                    subtitle = "উপরের 'আয় যোগ' বা 'ব্যয় যোগ' বাটন চেপে আপনার প্রথম হিসাব যুক্ত করুন।",
                    actionLabel = "প্রথম লেনদেন যোগ করুন",
                    onAction = { onQuickAddTransaction(TransactionType.EXPENSE) }
                )
            }
        } else {
            item {
                HisabXCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    val recent = uiState.transactions.take(6)
                    recent.forEachIndexed { idx, item ->
                        TransactionRowItem(
                            item = item,
                            useBengaliDigits = useBn,
                            onClick = { onTransactionClick(item) }
                        )
                        if (idx < recent.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = DividerSoft
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatPill(
    icon: ImageVector,
    label: String,
    amount: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f)
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    bgColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DebtSummaryCard(
    title: String,
    amountPoisha: Long,
    accent: Color,
    softBg: Color,
    icon: ImageVector,
    useBengaliDigits: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HisabXCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(softBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = MoneyFormatter.formatPoisha(amountPoisha, useBengaliDigits = useBengaliDigits),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WalletMiniCard(
    item: AccountBalance,
    useBengaliDigits: Boolean,
    onClick: () -> Unit
) {
    val accent = parseHexColor(item.account.colorHex, PrimaryTeal)
    HisabXCard(
        modifier = Modifier.widthIn(min = 138.dp),
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryIconBadge(iconKey = item.account.iconKey, color = accent, size = 32.dp, iconSize = 17.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = item.account.name,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = MoneyFormatter.formatPoisha(item.balancePoisha, useBengaliDigits = useBengaliDigits),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (item.balancePoisha < 0L) ExpenseCoral else TextPrimary,
            maxLines = 1
        )
    }
}
