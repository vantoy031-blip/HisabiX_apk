package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.example.data.local.DebtDirection
import com.example.data.local.DebtStatus
import com.example.data.local.DebtWithDetails
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HisabXCard
import com.example.ui.theme.*
import com.example.ui.viewmodel.HisabXUiState
import com.example.util.DateTimeUtils
import com.example.util.MoneyFormatter

@Composable
fun DebtsScreen(
    uiState: HisabXUiState,
    initialDirection: String = DebtDirection.RECEIVABLE,
    onAddDebtClick: (direction: String) -> Unit,
    onDebtClick: (DebtWithDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    val useBn = uiState.useBengaliDigits
    var selectedDirection by remember(initialDirection) { mutableStateOf(initialDirection) }
    var statusFilter by remember { mutableStateOf<String?>(DebtStatus.ACTIVE) }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(uiState.debts, selectedDirection, statusFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        uiState.debts.filter { d ->
            val matchDir = d.debt.direction == selectedDirection
            val matchStatus = statusFilter == null || d.debt.status == statusFilter
            val matchQ = q.isEmpty() ||
                d.person.name.lowercase().contains(q) ||
                d.person.phone.contains(q) ||
                d.debt.note.lowercase().contains(q)
            matchDir && matchStatus && matchQ
        }
    }

    val totalReceivable = uiState.dashboard.totalReceivablePoisha
    val totalPayable = uiState.dashboard.totalPayablePoisha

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
                Column {
                    Text(
                        text = "ধার-দেনা",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "পাওনা, দেনা ও আংশিক পরিশোধের সম্পূর্ণ খাতা",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Summary header cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val recSelected = selectedDirection == DebtDirection.RECEIVABLE
                    val paySelected = selectedDirection == DebtDirection.PAYABLE
                    HisabXCard(
                        modifier = Modifier.weight(1f).testTag("debt_tab_receivable"),
                        onClick = { selectedDirection = DebtDirection.RECEIVABLE },
                        containerColor = if (recSelected) ReceivableSoftBg else CardWhite,
                        borderColor = if (recSelected) ReceivableTeal else BorderSubtle,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CallMade,
                                contentDescription = "আমি পাবো",
                                tint = ReceivableTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "আমি পাবো",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (recSelected) ReceivableTeal else TextSecondary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = MoneyFormatter.formatPoisha(totalReceivable, useBengaliDigits = useBn),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = ReceivableTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    HisabXCard(
                        modifier = Modifier.weight(1f).testTag("debt_tab_payable"),
                        onClick = { selectedDirection = DebtDirection.PAYABLE },
                        containerColor = if (paySelected) PayableSoftBg else CardWhite,
                        borderColor = if (paySelected) PayableAmber else BorderSubtle,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CallReceived,
                                contentDescription = "আমি দেবো",
                                tint = PayableAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "আমি দেবো",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (paySelected) PayableAmber else TextSecondary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = MoneyFormatter.formatPoisha(totalPayable, useBengaliDigits = useBn),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = PayableAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Search
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ব্যক্তির নাম বা ফোন নম্বর খুঁজুন…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "মুছুন", tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("debt_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardWhite,
                        unfocusedContainerColor = CardWhite,
                        focusedBorderColor = PrimaryTeal,
                        unfocusedBorderColor = BorderSubtle
                    )
                )
            }

            // Status filter chips
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = statusFilter == DebtStatus.ACTIVE,
                        onClick = { statusFilter = DebtStatus.ACTIVE },
                        label = { Text("চলমান") },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryContainerMint,
                            selectedLabelColor = PrimaryTeal
                        )
                    )
                    FilterChip(
                        selected = statusFilter == DebtStatus.SETTLED,
                        onClick = { statusFilter = DebtStatus.SETTLED },
                        label = { Text("পরিশোধিত") },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IncomeSoftBg,
                            selectedLabelColor = IncomeGreen
                        )
                    )
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("সব") },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    val isRec = selectedDirection == DebtDirection.RECEIVABLE
                    EmptyStateCard(
                        icon = Icons.Rounded.Handshake,
                        title = if (isRec) "কোনো পাওনা হিসাব নেই" else "কোনো দেনা হিসাব নেই",
                        subtitle = if (isRec) "কাউকে ধার দিলে তা এখানে সংরক্ষণ করুন এবং আংশিক পরিশোধের হিসাব রাখুন।"
                        else "কারো কাছ থেকে ধার নিলে তা এখানে লিখে রাখুন যাতে সময়মতো পরিশোধ করা যায়।",
                        actionLabel = if (isRec) "ধার দিন" else "ধার নিন",
                        onAction = { onAddDebtClick(selectedDirection) }
                    )
                }
            } else {
                items(filtered, key = { it.debt.id }) { item ->
                    DebtCardItem(
                        item = item,
                        useBengaliDigits = useBn,
                        onClick = { onDebtClick(item) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { onAddDebtClick(selectedDirection) },
            containerColor = if (selectedDirection == DebtDirection.RECEIVABLE) ReceivableTeal else PayableAmber,
            contentColor = CardWhite,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .testTag("debt_fab_add")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "নতুন ধার যোগ করুন")
        }
    }
}

@Composable
private fun DebtCardItem(
    item: DebtWithDetails,
    useBengaliDigits: Boolean,
    onClick: () -> Unit
) {
    val debt = item.debt
    val isReceivable = debt.direction == DebtDirection.RECEIVABLE
    val isSettled = debt.status == DebtStatus.SETTLED
    val isOverdue = !isSettled && DateTimeUtils.isOverdue(debt.dueDate)
    val accent = when {
        isSettled -> IncomeGreen
        isReceivable -> ReceivableTeal
        else -> PayableAmber
    }
    val initialChar = MoneyFormatter.firstGrapheme(item.person.name)

    HisabXCard(
        modifier = Modifier.fillMaxWidth().testTag("debt_card_${debt.id}"),
        onClick = onClick,
        contentPadding = PaddingValues(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initialChar,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.person.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isSettled) {
                        Spacer(Modifier.width(6.dp))
                        StatusBadge(label = "পরিশোধিত", color = IncomeGreen, bg = IncomeSoftBg)
                    } else if (isOverdue) {
                        Spacer(Modifier.width(6.dp))
                        StatusBadge(label = "মেয়াদোত্তীর্ণ", color = DangerRed, bg = ExpenseSoftBg)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(DateTimeUtils.formatDateBn(debt.date, useBengaliDigits))
                        if (item.person.phone.isNotBlank()) {
                            append(" • ")
                            append(item.person.phone)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isSettled) "সম্পূর্ণ" else "বাকি",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = MoneyFormatter.formatPoisha(
                        if (isSettled) debt.principalPoisha else item.remainingPoisha,
                        useBengaliDigits = useBengaliDigits
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { item.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = accent,
            trackColor = SurfaceMuted
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "মূল: ${MoneyFormatter.formatPoisha(debt.principalPoisha, useBengaliDigits = useBengaliDigits)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = "পরিশোধ: ${MoneyFormatter.formatPoisha(debt.paidPoisha, useBengaliDigits = useBengaliDigits)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            if (debt.dueDate != null && !isSettled) {
                Text(
                    text = "শেষ তারিখ: ${DateTimeUtils.formatShortDateBn(debt.dueDate, useBengaliDigits)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOverdue) DangerRed else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(label: String, color: Color, bg: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.25f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
