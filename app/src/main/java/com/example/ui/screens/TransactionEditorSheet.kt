package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.DateTimeUtils
import com.example.util.MoneyFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    initialType: String,
    existing: TransactionEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    useBengaliDigits: Boolean,
    externalError: String? = null,
    onClearExternalError: () -> Unit = {},
    onSave: (
        type: String,
        amountPoisha: Long,
        accountId: Long,
        toAccountId: Long?,
        categoryId: Long?,
        note: String,
        timestamp: Long
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember(existing, initialType) { mutableStateOf(existing?.type ?: initialType) }
    var amountText by remember(existing) {
        mutableStateOf(existing?.let { MoneyFormatter.poishaToInputString(it.amountPoisha) } ?: "")
    }
    var selectedAccountId by remember(existing, accounts) {
        mutableStateOf(existing?.accountId ?: accounts.firstOrNull()?.id)
    }
    var selectedToAccountId by remember(existing, accounts) {
        mutableStateOf(existing?.toAccountId ?: accounts.getOrNull(1)?.id)
    }
    val filteredCategories = remember(categories, type) {
        categories.filter { it.type == type }
    }
    var selectedCategoryId by remember(existing, filteredCategories, type) {
        mutableStateOf(
            if (existing != null && existing.type == type) existing.categoryId
            else filteredCategories.firstOrNull()?.id
        )
    }
    LaunchedEffect(type, filteredCategories) {
        if (type != TransactionType.TRANSFER && filteredCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = filteredCategories.firstOrNull()?.id
        }
    }

    var timestamp by remember(existing) { mutableStateOf(existing?.timestamp ?: System.currentTimeMillis()) }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "নতুন লেনদেন" else "লেনদেন সম্পাদনা",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                if (existing != null && onDelete != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("tx_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "লেনদেন মুছুন",
                            tint = DangerRed
                        )
                    }
                }
            }

            // Type selector segmented pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceMuted)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TypeSegmentPill(
                    label = "আয়",
                    selected = type == TransactionType.INCOME,
                    activeColor = IncomeGreen,
                    onClick = { type = TransactionType.INCOME; errorMsg = null },
                    modifier = Modifier.weight(1f).testTag("tx_type_income")
                )
                TypeSegmentPill(
                    label = "ব্যয়",
                    selected = type == TransactionType.EXPENSE,
                    activeColor = ExpenseCoral,
                    onClick = { type = TransactionType.EXPENSE; errorMsg = null },
                    modifier = Modifier.weight(1f).testTag("tx_type_expense")
                )
                TypeSegmentPill(
                    label = "স্থানান্তর",
                    selected = type == TransactionType.TRANSFER,
                    activeColor = TransferSlate,
                    onClick = { type = TransactionType.TRANSFER; errorMsg = null },
                    modifier = Modifier.weight(1f).testTag("tx_type_transfer")
                )
            }

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMsg = null },
                label = { Text("পরিমাণ (৳ BDT)") },
                leadingIcon = {
                    Text(
                        text = "৳",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = when (type) {
                            TransactionType.INCOME -> IncomeGreen
                            TransactionType.EXPENSE -> ExpenseCoral
                            else -> TransferSlate
                        }
                    )
                },
                placeholder = { Text("যেমন: ৫০০ বা 1250.50") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("tx_amount_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryTeal,
                    unfocusedBorderColor = BorderSubtle
                )
            )

            // Account selector
            Text(
                text = if (type == TransactionType.TRANSFER) "উৎস অ্যাকাউন্ট (যেখান থেকে যাবে)" else "অ্যাকাউন্ট / ওয়ালেট",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accounts.forEach { acc ->
                    val selected = acc.id == selectedAccountId
                    FilterChip(
                        selected = selected,
                        onClick = { selectedAccountId = acc.id; errorMsg = null },
                        label = { Text(acc.name, maxLines = 1) },
                        leadingIcon = {
                            Icon(
                                imageVector = iconForKey(acc.iconKey),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryContainerMint,
                            selectedLabelColor = PrimaryTeal,
                            selectedLeadingIconColor = PrimaryTeal
                        )
                    )
                }
            }

            // Destination account (only for transfer)
            if (type == TransactionType.TRANSFER) {
                if (accounts.size < 2) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PayableSoftBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "স্থানান্তর করার জন্য অন্তত ২টি ওয়ালেট প্রয়োজন। সেটিংস → ওয়ালেট থেকে নতুন অ্যাকাউন্ট যোগ করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = PayableAmber,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Text(
                        text = "গন্তব্য অ্যাকাউন্ট (যেখানে যাবে)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        accounts.forEach { acc ->
                            val selected = acc.id == selectedToAccountId
                            FilterChip(
                                selected = selected,
                                onClick = { selectedToAccountId = acc.id; errorMsg = null; onClearExternalError() },
                                label = { Text(acc.name, maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = iconForKey(acc.iconKey),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TransferSoftBg,
                                    selectedLabelColor = TransferSlate,
                                    selectedLeadingIconColor = TransferSlate
                                )
                            )
                        }
                    }
                }
            } else {
                // Category picker
                Text(
                    text = "ক্যাটাগরি",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredCategories.forEach { cat ->
                        val isSelected = cat.id == selectedCategoryId
                        val chipColor = parseHexColor(cat.colorHex, PrimaryTeal)
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedCategoryId = cat.id; errorMsg = null },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) chipColor.copy(alpha = 0.14f) else SurfaceMuted.copy(alpha = 0.6f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) chipColor else BorderSubtle
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = iconForKey(cat.iconKey),
                                    contentDescription = null,
                                    tint = if (isSelected) chipColor else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Date & Time row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DatePickerField(
                    label = "তারিখ",
                    selectedMillis = timestamp,
                    useBengaliDigits = useBengaliDigits,
                    onDateSelected = { picked -> if (picked != null) timestamp = picked },
                    modifier = Modifier.weight(1f)
                )
                TimePickerField(
                    label = "সময়",
                    selectedMillis = timestamp,
                    useBengaliDigits = useBengaliDigits,
                    onTimeSelected = { h, m -> timestamp = DateTimeUtils.combineDateAndTime(timestamp, h, m) },
                    modifier = Modifier.weight(0.9f)
                )
            }

            // Optional note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("নোট (ঐচ্ছিক)") },
                placeholder = { Text("বিবরণ লিখুন…") },
                singleLine = false,
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("tx_note_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryTeal,
                    unfocusedBorderColor = BorderSubtle
                )
            )

            // Validation or repository error shown inline (never hidden behind sheet window)
            val displayError = errorMsg ?: externalError
            if (displayError != null) {
                Text(
                    text = displayError,
                    style = MaterialTheme.typography.bodySmall,
                    color = DangerRed
                )
            }

            // Save button
            Button(
                onClick = {
                    val poisha = MoneyFormatter.parseTakaToPoisha(amountText)
                    when {
                        poisha == null -> errorMsg = "সঠিক টাকার পরিমাণ লিখুন (০ এর বেশি)"
                        selectedAccountId == null -> errorMsg = "একটি অ্যাকাউন্ট নির্বাচন করুন"
                        type == TransactionType.TRANSFER && (selectedToAccountId == null || selectedToAccountId == selectedAccountId) ->
                            errorMsg = "উৎস ও গন্তব্য অ্যাকাউন্ট ভিন্ন হতে হবে"
                        type != TransactionType.TRANSFER && selectedCategoryId == null ->
                            errorMsg = "একটি ক্যাটাগরি নির্বাচন করুন"
                        else -> onSave(
                            type,
                            poisha,
                            selectedAccountId!!,
                            if (type == TransactionType.TRANSFER) selectedToAccountId else null,
                            if (type == TransactionType.TRANSFER) null else selectedCategoryId,
                            note,
                            timestamp
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("tx_save_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = CardWhite)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (existing == null) "সংরক্ষণ করুন" else "হালনাগাদ করুন",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        ConfirmDestructiveDialog(
            title = "লেনদেন মুছে ফেলবেন?",
            message = "এই লেনদেনটি স্থায়ীভাবে মুছে যাবে এবং ওয়ালেটের ব্যালেন্স পুনরায় হিসাব করা হবে।",
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun TypeSegmentPill(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) CardWhite else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, activeColor.copy(alpha = 0.35f)) else null
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) activeColor else TextSecondary,
                maxLines = 1
            )
        }
    }
}
