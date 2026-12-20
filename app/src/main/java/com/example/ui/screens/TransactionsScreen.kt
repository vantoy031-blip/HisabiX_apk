package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionType
import com.example.data.local.TransactionWithDetails
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.HisabXUiState
import com.example.util.DateTimeUtils
import com.example.util.MoneyFormatter

@Composable
fun TransactionsScreen(
    uiState: HisabXUiState,
    onAddClick: (type: String) -> Unit,
    onItemClick: (TransactionWithDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    val useBn = uiState.useBengaliDigits
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<String?>(null) }
    var accountFilterId by remember { mutableStateOf<Long?>(null) }
    var showAccountFilters by remember { mutableStateOf(false) }

    val filtered = remember(uiState.transactions, searchQuery, typeFilter, accountFilterId) {
        val q = searchQuery.trim().lowercase()
        uiState.transactions.filter { item ->
            val tx = item.transaction
            val matchesType = typeFilter == null || tx.type == typeFilter
            val matchesAccount = accountFilterId == null || tx.accountId == accountFilterId || tx.toAccountId == accountFilterId
            val normalizedAmountQ = MoneyFormatter.toEnglishDigits(q).replace(",", "").replace("৳", "")
            val matchesQuery = q.isEmpty() ||
                (item.categoryName?.lowercase()?.contains(q) == true) ||
                item.accountName.lowercase().contains(q) ||
                (item.toAccountName?.lowercase()?.contains(q) == true) ||
                tx.note.lowercase().contains(q) ||
                (normalizedAmountQ.isNotEmpty() && MoneyFormatter.poishaToInputString(tx.amountPoisha).contains(normalizedAmountQ))
            matchesType && matchesAccount && matchesQuery
        }
    }

    val filteredIncome = remember(filtered) {
        filtered.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amountPoisha }
    }
    val filteredExpense = remember(filtered) {
        filtered.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amountPoisha }
    }

    val groupedByDay = remember(filtered) {
        filtered.groupBy { DateTimeUtils.startOfDay(it.transaction.timestamp) }
            .entries
            .sortedByDescending { it.key }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundSurface)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "লেনদেন",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "আয়, ব্যয় ও ওয়ালেট স্থানান্তরের তালিকা",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = { showAccountFilters = !showAccountFilters },
                        modifier = Modifier.testTag("tx_filter_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = "ফিল্টার",
                            tint = if (accountFilterId != null || showAccountFilters) PrimaryTeal else TextSecondary
                        )
                    }
                }
            }

            // Search box
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ক্যাটাগরি, নোট বা পরিমাণ খুঁজুন…") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = "খুঁজুন", tint = TextSecondary)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "মুছুন", tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("tx_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardWhite,
                        unfocusedContainerColor = CardWhite,
                        focusedBorderColor = PrimaryTeal,
                        unfocusedBorderColor = BorderSubtle
                    )
                )
            }

            // Type filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val chips = listOf(
                        null to "সব",
                        TransactionType.INCOME to "আয়",
                        TransactionType.EXPENSE to "ব্যয়",
                        TransactionType.TRANSFER to "স্থানান্তর"
                    )
                    chips.forEach { (value, label) ->
                        val selected = typeFilter == value
                        FilterChip(
                            selected = selected,
                            onClick = { typeFilter = value },
                            label = { Text(label) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryContainerMint,
                                selectedLabelColor = PrimaryTeal
                            )
                        )
                    }
                }
            }

            // Account filter chips when toggled or active
            if (showAccountFilters || accountFilterId != null) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = accountFilterId == null,
                            onClick = { accountFilterId = null },
                            label = { Text("সব অ্যাকাউন্ট") },
                            shape = RoundedCornerShape(12.dp)
                        )
                        uiState.accounts.forEach { acc ->
                            FilterChip(
                                selected = accountFilterId == acc.id,
                                onClick = { accountFilterId = if (accountFilterId == acc.id) null else acc.id },
                                label = { Text(acc.name) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryContainerMint,
                                    selectedLabelColor = PrimaryTeal
                                )
                            )
                        }
                    }
                }
            }

            // Filtered summary bar
            if (filtered.isNotEmpty()) {
                item {
                    HisabXCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("মোট আয়", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = MoneyFormatter.formatPoisha(filteredIncome, useBengaliDigits = useBn),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = IncomeGreen
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("এন্ট্রি", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = if (useBn) MoneyFormatter.toBengaliDigits(filtered.size.toString()) else filtered.size.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("মোট ব্যয়", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = MoneyFormatter.formatPoisha(filteredExpense, useBengaliDigits = useBn),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ExpenseCoral
                                )
                            }
                        }
                    }
                }
            }

            if (groupedByDay.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = if (uiState.transactions.isEmpty()) "কোনো লেনদেন পাওয়া যায়নি" else "ফিল্টারে কোনো তথ্য নেই",
                        subtitle = if (uiState.transactions.isEmpty()) "নতুন আয়, ব্যয় বা ওয়ালেট স্থানান্তর যোগ করতে '+' বাটনে ট্যাপ করুন।"
                        else "অন্য শব্দ লিখে খুঁজুন অথবা ফিল্টার পরিবর্তন করুন।",
                        actionLabel = "লেনদেন যোগ করুন",
                        onAction = { onAddClick(TransactionType.EXPENSE) }
                    )
                }
            } else {
                groupedByDay.forEach { (dayMillis, items) ->
                    item(key = "day_$dayMillis") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = DateTimeUtils.formatDateHeaderBn(dayMillis, useBn),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                            )
                            HisabXCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                                items.forEachIndexed { idx, item ->
                                    TransactionRowItem(
                                        item = item,
                                        useBengaliDigits = useBn,
                                        onClick = { onItemClick(item) }
                                    )
                                    if (idx < items.lastIndex) {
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
        }

        FloatingActionButton(
            onClick = { onAddClick(typeFilter ?: TransactionType.EXPENSE) },
            containerColor = PrimaryTeal,
            contentColor = CardWhite,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .testTag("tx_fab_add")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "নতুন লেনদেন যোগ করুন")
        }
    }
}
