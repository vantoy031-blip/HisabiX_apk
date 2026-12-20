package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.HisabXUiState
import com.example.util.DateTimeUtils
import com.example.util.MoneyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    uiState: HisabXUiState,
    onSaveBudget: (categoryId: Long, yearMonth: String, limitPoisha: Long, note: String) -> Unit,
    onDeleteBudget: (BudgetEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val useBn = uiState.useBengaliDigits
    var selectedYearMonth by remember { mutableStateOf(DateTimeUtils.currentYearMonth()) }
    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var budgetToDelete by remember { mutableStateOf<BudgetEntity?>(null) }

    val (monthStart, monthEnd) = remember(selectedYearMonth) {
        DateTimeUtils.yearMonthToRange(selectedYearMonth)
    }

    val expenseCategories = remember(uiState.categories) {
        uiState.categories.filter { it.type == TransactionType.EXPENSE }
    }
    val categoryMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }

    val spentByCategory = remember(uiState.transactions, monthStart, monthEnd) {
        uiState.transactions
            .filter { it.transaction.type == TransactionType.EXPENSE && it.transaction.timestamp in monthStart..monthEnd }
            .groupBy { it.transaction.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.transaction.amountPoisha } }
    }

    val progressItems = remember(uiState.budgets, selectedYearMonth, categoryMap, spentByCategory) {
        uiState.budgets
            .filter { it.yearMonth == selectedYearMonth }
            .mapNotNull { b ->
                val cat = categoryMap[b.categoryId] ?: return@mapNotNull null
                BudgetProgress(
                    budget = b,
                    category = cat,
                    spentPoisha = spentByCategory[b.categoryId] ?: 0L
                )
            }
            .sortedByDescending { it.ratio }
    }

    val totalLimit = progressItems.sumOf { it.budget.limitPoisha }
    val totalSpent = progressItems.sumOf { it.spentPoisha }
    val totalRemaining = totalLimit - totalSpent
    val exceededCount = progressItems.count { it.isExceeded }

    Scaffold(
        containerColor = BackgroundSurface,
        topBar = {
            TopAppBar(
                title = { Text("মাসিক বাজেট", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পিছনে যান")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundSurface)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingBudget = null; showEditor = true },
                containerColor = PrimaryTeal,
                contentColor = CardWhite,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("budget_fab_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "নতুন বাজেট যোগ করুন")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Month switcher
            item {
                HisabXCard(contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { selectedYearMonth = DateTimeUtils.shiftYearMonth(selectedYearMonth, -1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "আগের মাস")
                        }
                        Text(
                            text = DateTimeUtils.formatMonthYearBn(selectedYearMonth, useBn),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        IconButton(onClick = { selectedYearMonth = DateTimeUtils.shiftYearMonth(selectedYearMonth, 1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের মাস")
                        }
                    }
                }
            }

            // Overall summary card
            if (progressItems.isNotEmpty()) {
                item {
                    HisabXCard(contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("মোট বাজেট", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    MoneyFormatter.formatPoisha(totalLimit, useBengaliDigits = useBn),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("খরচ হয়েছে", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    MoneyFormatter.formatPoisha(totalSpent, useBengaliDigits = useBn),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (totalSpent > totalLimit) DangerRed else ExpenseCoral
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(if (totalRemaining >= 0L) "অবশিষ্ট" else "অতিরিক্ত", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    MoneyFormatter.formatPoisha(kotlin.math.abs(totalRemaining), useBengaliDigits = useBn),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (totalRemaining >= 0L) IncomeGreen else DangerRed
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val overallProgress = if (totalLimit <= 0L) 0f else (totalSpent.toFloat() / totalLimit.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { overallProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (totalSpent > totalLimit) DangerRed else PrimaryTeal,
                            trackColor = SurfaceMuted
                        )
                        if (exceededCount > 0) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ExpenseSoftBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${MoneyFormatter.formatCount(exceededCount, useBn)} টি খাতে বাজেট অতিক্রম করেছে!",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = DangerRed
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (progressItems.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.PieChartOutline,
                        title = "এই মাসের কোনো বাজেট নেই",
                        subtitle = "বাজার, খাবার বা যাতায়াতের মতো খাতে মাসিক খরচের সীমা নির্ধারণ করুন।",
                        actionLabel = "বাজেট তৈরি করুন",
                        onAction = { editingBudget = null; showEditor = true }
                    )
                }
            } else {
                items(progressItems, key = { it.budget.id }) { item ->
                    BudgetProgressCard(
                        item = item,
                        useBengaliDigits = useBn,
                        onEdit = { editingBudget = item.budget; showEditor = true },
                        onDelete = { budgetToDelete = item.budget }
                    )
                }
            }
        }
    }

    if (showEditor) {
        BudgetEditorDialog(
            existing = editingBudget,
            yearMonth = selectedYearMonth,
            useBengaliDigits = useBn,
            expenseCategories = expenseCategories,
            onSave = { catId, limit, note ->
                onSaveBudget(catId, selectedYearMonth, limit, note)
                showEditor = false
            },
            onDismiss = { showEditor = false }
        )
    }

    budgetToDelete?.let { b ->
        ConfirmDestructiveDialog(
            title = "বাজেট মুছে ফেলবেন?",
            message = "এই খাতের মাসিক বাজেট সীমাটি মুছে ফেলা হবে। আপনার লেনদেনের কোনো ক্ষতি হবে না।",
            onConfirm = {
                onDeleteBudget(b)
                budgetToDelete = null
            },
            onDismiss = { budgetToDelete = null }
        )
    }
}

@Composable
private fun BudgetProgressCard(
    item: BudgetProgress,
    useBengaliDigits: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val barColor = when {
        item.isExceeded -> DangerRed
        item.ratio >= 0.8f -> WarningAmber
        else -> parseHexColor(item.category.colorHex, PrimaryTeal)
    }
    val pctText = "${MoneyFormatter.formatCount((item.ratio * 100f).toInt(), useBengaliDigits)}%"

    HisabXCard(
        modifier = Modifier.fillMaxWidth().testTag("budget_card_${item.budget.id}"),
        onClick = onEdit,
        borderColor = if (item.isExceeded) DangerRed.copy(alpha = 0.5f) else BorderSubtle,
        contentPadding = PaddingValues(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(iconKey = item.category.iconKey, color = barColor, size = 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.category.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    text = "বাজেট: ${MoneyFormatter.formatPoisha(item.budget.limitPoisha, useBengaliDigits = useBengaliDigits)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Text(
                text = pctText,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = barColor
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছে ফেলুন", tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { item.ratio.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = SurfaceMuted
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "খরচ: ${MoneyFormatter.formatPoisha(item.spentPoisha, useBengaliDigits = useBengaliDigits)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = if (item.isExceeded) {
                    "বাজেট অতিক্রম: ${MoneyFormatter.formatPoisha(-item.remainingPoisha, useBengaliDigits = useBengaliDigits)}"
                } else {
                    "বাকি আছে: ${MoneyFormatter.formatPoisha(item.remainingPoisha, useBengaliDigits = useBengaliDigits)}"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (item.isExceeded) DangerRed else IncomeGreen
            )
        }
    }
}

@Composable
private fun BudgetEditorDialog(
    existing: BudgetEntity?,
    yearMonth: String,
    useBengaliDigits: Boolean,
    expenseCategories: List<CategoryEntity>,
    onSave: (categoryId: Long, limitPoisha: Long, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategoryId by remember(existing, expenseCategories) {
        mutableStateOf(existing?.categoryId ?: expenseCategories.firstOrNull()?.id)
    }
    var amountText by remember(existing) {
        mutableStateOf(existing?.let { MoneyFormatter.poishaToInputString(it.limitPoisha) } ?: "")
    }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (existing == null) "নতুন মাসিক বাজেট" else "বাজেট সম্পাদনা",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = DateTimeUtils.formatMonthYearBn(yearMonth, useBengaliDigits),
                    style = MaterialTheme.typography.bodySmall,
                    color = PrimaryTeal
                )
                if (existing == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        expenseCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id; errorMsg = null },
                                label = { Text(cat.name) },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryContainerMint,
                                    selectedLabelColor = PrimaryTeal
                                )
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = null },
                    label = { Text("বাজেটের পরিমাণ (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("budget_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("নোট (ঐচ্ছিক)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val poisha = MoneyFormatter.parseTakaToPoisha(amountText)
                    when {
                        selectedCategoryId == null -> errorMsg = "ক্যাটাগরি নির্বাচন করুন"
                        poisha == null -> errorMsg = "সঠিক টাকার পরিমাণ লিখুন"
                        else -> onSave(selectedCategoryId!!, poisha, note)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = CardWhite),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("budget_save_button")
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল", color = TextSecondary) }
        }
    )
}
