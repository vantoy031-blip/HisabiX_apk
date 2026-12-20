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
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.DateTimeUtils
import com.example.util.MoneyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtEditorSheet(
    initialDirection: String,
    existing: DebtWithDetails?,
    accounts: List<AccountEntity>,
    people: List<PersonEntity>,
    useBengaliDigits: Boolean,
    externalError: String? = null,
    onSave: (
        personName: String,
        phone: String,
        direction: String,
        principalPoisha: Long,
        accountId: Long?,
        date: Long,
        dueDate: Long?,
        note: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var direction by remember(existing, initialDirection) { mutableStateOf(existing?.debt?.direction ?: initialDirection) }
    var personName by remember(existing) { mutableStateOf(existing?.person?.name ?: "") }
    var phone by remember(existing) { mutableStateOf(existing?.person?.phone ?: "") }
    var amountText by remember(existing) {
        mutableStateOf(existing?.let { MoneyFormatter.poishaToInputString(it.debt.principalPoisha) } ?: "")
    }
    var selectedAccountId by remember(existing) { mutableStateOf(existing?.debt?.accountId) }
    var dateMillis by remember(existing) { mutableStateOf(existing?.debt?.date ?: System.currentTimeMillis()) }
    var dueDateMillis by remember(existing) { mutableStateOf(existing?.debt?.dueDate) }
    var note by remember(existing) { mutableStateOf(existing?.debt?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "নতুন ধার-দেনা" else "ধার-দেনা সম্পাদনা",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )

            // Direction toggle (disabled when editing to keep history coherent)
            if (existing == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceMuted)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val rec = direction == DebtDirection.RECEIVABLE
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { direction = DebtDirection.RECEIVABLE },
                        shape = RoundedCornerShape(11.dp),
                        color = if (rec) CardWhite else Color.Transparent,
                        border = if (rec) BorderStroke(1.dp, ReceivableTeal.copy(alpha = 0.4f)) else null
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "আমি পাবো (ধার দিলাম)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (rec) ReceivableTeal else TextSecondary
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { direction = DebtDirection.PAYABLE },
                        shape = RoundedCornerShape(11.dp),
                        color = if (!rec) CardWhite else Color.Transparent,
                        border = if (!rec) BorderStroke(1.dp, PayableAmber.copy(alpha = 0.4f)) else null
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "আমি দেবো (ধার নিলাম)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (!rec) PayableAmber else TextSecondary
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = personName,
                onValueChange = { personName = it; errorMsg = null },
                label = { Text("ব্যক্তির নাম *") },
                leadingIcon = { Icon(Icons.Rounded.PersonOutline, contentDescription = null, tint = PrimaryTeal) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("debt_person_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryTeal,
                    unfocusedBorderColor = BorderSubtle
                )
            )

            // Quick chips for previously recorded people
            if (existing == null && people.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    people.take(8).forEach { person ->
                        SuggestionChip(
                            onClick = {
                                personName = person.name
                                if (person.phone.isNotBlank()) phone = person.phone
                            },
                            label = { Text(person.name) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("মোবাইল নম্বর (ঐচ্ছিক)") },
                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = TextSecondary) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("debt_phone_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryTeal,
                    unfocusedBorderColor = BorderSubtle
                )
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMsg = null },
                label = { Text("মূল পরিমাণ (৳ BDT) *") },
                leadingIcon = {
                    Text(
                        text = "৳",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (direction == DebtDirection.RECEIVABLE) ReceivableTeal else PayableAmber
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("debt_amount_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryTeal,
                    unfocusedBorderColor = BorderSubtle
                )
            )

            // Optional linked wallet
            Text(
                text = "ওয়ালেট সংযোগ (ঐচ্ছিক — ব্যালেন্সে প্রভাব ফেলবে)",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedAccountId == null,
                    onClick = { selectedAccountId = null },
                    label = { Text("যুক্ত করবেন না") },
                    shape = RoundedCornerShape(12.dp)
                )
                accounts.forEach { acc ->
                    FilterChip(
                        selected = selectedAccountId == acc.id,
                        onClick = { selectedAccountId = acc.id },
                        label = { Text(acc.name) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryContainerMint,
                            selectedLabelColor = PrimaryTeal
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DatePickerField(
                    label = "ধারের তারিখ",
                    selectedMillis = dateMillis,
                    useBengaliDigits = useBengaliDigits,
                    onDateSelected = { picked -> if (picked != null) dateMillis = picked },
                    modifier = Modifier.weight(1f)
                )
                DatePickerField(
                    label = "পরিশোধের তারিখ",
                    selectedMillis = dueDateMillis,
                    useBengaliDigits = useBengaliDigits,
                    allowClear = true,
                    onDateSelected = { dueDateMillis = it },
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("নোট (ঐচ্ছিক)") },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryTeal,
                    unfocusedBorderColor = BorderSubtle
                )
            )

            val displayError = errorMsg ?: externalError
            if (displayError != null) {
                Text(text = displayError, style = MaterialTheme.typography.bodySmall, color = DangerRed)
            }

            Button(
                onClick = {
                    val poisha = MoneyFormatter.parseTakaToPoisha(amountText)
                    when {
                        personName.trim().isEmpty() -> errorMsg = "ব্যক্তির নাম লেখা আবশ্যক"
                        poisha == null -> errorMsg = "সঠিক টাকার পরিমাণ লিখুন (০ এর বেশি)"
                        existing != null && poisha < existing.debt.paidPoisha ->
                            errorMsg = "মূল পরিমাণ ইতোমধ্যে পরিশোধিত টাকার চেয়ে কম হতে পারবে না"
                        else -> onSave(personName, phone, direction, poisha, selectedAccountId, dateMillis, dueDateMillis, note)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("debt_save_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = CardWhite)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(text = if (existing == null) "সংরক্ষণ করুন" else "হালনাগাদ করুন")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtDetailSheet(
    item: DebtWithDetails,
    accounts: List<AccountEntity>,
    useBengaliDigits: Boolean,
    externalError: String? = null,
    onAddPayment: (amountPoisha: Long, accountId: Long?, date: Long, note: String) -> Unit,
    onDeletePayment: (DebtPaymentEntity) -> Unit,
    onEditDebt: () -> Unit,
    onDeleteDebt: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val debt = item.debt
    val isReceivable = debt.direction == DebtDirection.RECEIVABLE
    val isSettled = debt.status == DebtStatus.SETTLED
    val accent = when {
        isSettled -> IncomeGreen
        isReceivable -> ReceivableTeal
        else -> PayableAmber
    }
    val accountMap = remember(accounts) { accounts.associate { it.id to it.name } }

    var payAmountText by remember(item.remainingPoisha) { mutableStateOf("") }
    var payAccountId by remember(item.debt.accountId) { mutableStateOf(item.debt.accountId) }
    var payDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var payNote by remember { mutableStateOf("") }
    var payError by remember { mutableStateOf<String?>(null) }

    var confirmDeleteDebt by remember { mutableStateOf(false) }
    var paymentToDelete by remember { mutableStateOf<DebtPaymentEntity?>(null) }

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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.person.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = buildString {
                            append(if (isReceivable) "আমি পাবো" else "আমি দেবো")
                            if (item.person.phone.isNotBlank()) append(" • ${item.person.phone}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = accent
                    )
                }
                IconButton(onClick = onEditDebt, modifier = Modifier.testTag("debt_edit_button")) {
                    Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", tint = TextSecondary)
                }
                IconButton(onClick = { confirmDeleteDebt = true }, modifier = Modifier.testTag("debt_delete_button")) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছে ফেলুন", tint = DangerRed)
                }
            }

            // Balance Overview Card
            HisabXCard(
                containerColor = BackgroundSurface,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("মূল পরিমাণ", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            MoneyFormatter.formatPoisha(debt.principalPoisha, useBengaliDigits = useBengaliDigits),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("পরিশোধিত", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            MoneyFormatter.formatPoisha(debt.paidPoisha, useBengaliDigits = useBengaliDigits),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = IncomeGreen
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("বাকি আছে", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            MoneyFormatter.formatPoisha(item.remainingPoisha, useBengaliDigits = useBengaliDigits),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { item.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = BorderSubtle
                )
                if (debt.note.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "নোট: ${debt.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Partial repayment form (only while active)
            if (!isSettled) {
                HisabXCard(
                    containerColor = CardWhite,
                    borderColor = accent.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isReceivable) "আংশিক / পূর্ণ আদায় যুক্ত করুন" else "আংশিক / পূর্ণ পরিশোধ যুক্ত করুন",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        TextButton(
                            onClick = {
                                payAmountText = MoneyFormatter.poishaToInputString(item.remainingPoisha)
                                payError = null
                            }
                        ) {
                            Text("সম্পূর্ণ", color = accent, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedTextField(
                        value = payAmountText,
                        onValueChange = { payAmountText = it; payError = null },
                        label = { Text("পরিশোধের পরিমাণ (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("debt_payment_amount_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = BorderSubtle
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = payAccountId == null,
                            onClick = { payAccountId = null },
                            label = { Text("ওয়ালেট ছাড়া") },
                            shape = RoundedCornerShape(10.dp)
                        )
                        accounts.forEach { acc ->
                            FilterChip(
                                selected = payAccountId == acc.id,
                                onClick = { payAccountId = acc.id },
                                label = { Text(acc.name) },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryContainerMint,
                                    selectedLabelColor = PrimaryTeal
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    DatePickerField(
                        label = "পরিশোধের তারিখ",
                        selectedMillis = payDate,
                        useBengaliDigits = useBengaliDigits,
                        onDateSelected = { picked -> if (picked != null) payDate = picked }
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = payNote,
                        onValueChange = { payNote = it },
                        label = { Text("নোট (ঐচ্ছিক)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = BorderSubtle
                        )
                    )
                    val displayPayError = payError ?: externalError
                    if (displayPayError != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(displayPayError, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val poisha = MoneyFormatter.parseTakaToPoisha(payAmountText)
                            when {
                                poisha == null -> payError = "সঠিক টাকার পরিমাণ লিখুন (০ এর বেশি)"
                                poisha > item.remainingPoisha -> payError = "পরিশোধের পরিমাণ বাকি টাকার চেয়ে বেশি হতে পারবে না"
                                else -> {
                                    onAddPayment(poisha, payAccountId, payDate, payNote)
                                    payAmountText = ""
                                    payNote = ""
                                    payError = null
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("debt_payment_submit_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = CardWhite)
                    ) {
                        Text("পরিশোধ সংরক্ষণ করুন")
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = IncomeSoftBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = IncomeGreen)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "এই হিসাবটি সম্পূর্ণভাবে পরিশোধিত হয়েছে। মূল রেকর্ড ইতিহাস হিসেবে সংরক্ষিত আছে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Repayment History List
            Text(
                text = "পরিশোধের ইতিহাস (${MoneyFormatter.formatCount(item.payments.size, useBengaliDigits)})",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            if (item.payments.isEmpty()) {
                Text(
                    text = "এখনও কোনো পরিশোধ যুক্ত করা হয়নি।",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                HisabXCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    item.payments.forEachIndexed { idx, payment ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = MoneyFormatter.formatPoisha(payment.amountPoisha, useBengaliDigits = useBengaliDigits),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = IncomeGreen
                                )
                                Text(
                                    text = buildString {
                                        append(DateTimeUtils.formatDateBn(payment.date, useBengaliDigits))
                                        payment.accountId?.let { accId ->
                                            accountMap[accId]?.let { append(" • $it") }
                                        }
                                        if (payment.note.isNotBlank()) append(" • ${payment.note}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            IconButton(onClick = { paymentToDelete = payment }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "পরিশোধ মুছুন",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (idx < item.payments.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = DividerSoft)
                        }
                    }
                }
            }
        }
    }

    if (confirmDeleteDebt) {
        ConfirmDestructiveDialog(
            title = "ধারের হিসাব মুছে ফেলবেন?",
            message = "মূল ধার এবং এর সাথে যুক্ত সকল পরিশোধের ইতিহাস স্থায়ীভাবে মুছে যাবে।",
            onConfirm = {
                confirmDeleteDebt = false
                onDeleteDebt()
            },
            onDismiss = { confirmDeleteDebt = false }
        )
    }

    paymentToDelete?.let { p ->
        ConfirmDestructiveDialog(
            title = "পরিশোধের এন্ট্রি মুছে ফেলবেন?",
            message = "এই পরিশোধটি মুছে ফেললে বাকি টাকার হিসাব স্বয়ংক্রিয়ভাবে পুনরায় নির্ধারিত হবে।",
            onConfirm = {
                onDeletePayment(p)
                paymentToDelete = null
            },
            onDismiss = { paymentToDelete = null }
        )
    }
}
