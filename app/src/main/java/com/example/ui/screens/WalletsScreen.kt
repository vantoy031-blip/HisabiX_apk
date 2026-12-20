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
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.HisabXUiState
import com.example.util.MoneyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletsScreen(
    uiState: HisabXUiState,
    onSaveAccount: (
        existing: AccountEntity?,
        name: String,
        type: String,
        initialBalancePoisha: Long,
        colorHex: String,
        iconKey: String
    ) -> Unit,
    onDeleteAccount: (AccountEntity) -> Unit,
    onTransferClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val useBn = uiState.useBengaliDigits
    var showEditor by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var accountToDelete by remember { mutableStateOf<AccountEntity?>(null) }

    Scaffold(
        containerColor = BackgroundSurface,
        topBar = {
            TopAppBar(
                title = { Text("ওয়ালেট ও অ্যাকাউন্ট", style = MaterialTheme.typography.titleLarge) },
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
                onClick = { editingAccount = null; showEditor = true },
                containerColor = PrimaryTeal,
                contentColor = CardWhite,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("wallet_fab_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "নতুন ওয়ালেট যোগ করুন")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HisabXCard(
                    containerColor = PrimaryTeal,
                    borderColor = PrimaryTeal,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = "মোট সম্মিলিত ব্যালেন্স",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CardWhite.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = MoneyFormatter.formatPoisha(uiState.dashboard.totalBalancePoisha, useBengaliDigits = useBn),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = CardWhite
                    )
                    Spacer(Modifier.height(14.dp))
                    FilledTonalButton(
                        onClick = onTransferClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CardWhite.copy(alpha = 0.18f),
                            contentColor = CardWhite
                        ),
                        modifier = Modifier.testTag("wallet_transfer_button")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("অ্যাকাউন্ট থেকে স্থানান্তর করুন")
                    }
                }
            }

            items(uiState.accountBalances, key = { it.account.id }) { item ->
                val accent = parseHexColor(item.account.colorHex, PrimaryTeal)
                HisabXCard(
                    modifier = Modifier.fillMaxWidth().testTag("wallet_card_${item.account.id}"),
                    onClick = { editingAccount = item.account; showEditor = true },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryIconBadge(iconKey = item.account.iconKey, color = accent, size = 46.dp, iconSize = 23.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.account.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = AccountType.labelBn(item.account.type),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = MoneyFormatter.formatPoisha(item.balancePoisha, useBengaliDigits = useBn),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (item.balancePoisha < 0L) ExpenseCoral else TextPrimary
                            )
                            Text(
                                text = "শুরু: ${MoneyFormatter.formatPoisha(item.account.initialBalancePoisha, useBengaliDigits = useBn)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary
                            )
                        }
                        IconButton(onClick = { accountToDelete = item.account }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "মুছুন",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AccountEditorDialog(
            existing = editingAccount,
            onSave = { name, type, initBal, colorHex, iconKey ->
                onSaveAccount(editingAccount, name, type, initBal, colorHex, iconKey)
                showEditor = false
            },
            onDismiss = { showEditor = false }
        )
    }

    accountToDelete?.let { acc ->
        ConfirmDestructiveDialog(
            title = "ওয়ালেট মুছে ফেলবেন?",
            message = "'${acc.name}' ওয়ালেটটি মুছে ফেলতে চান? এই ওয়ালেটে কোনো লেনদেন থাকলে এটি মুছে ফেলা যাবে না।",
            onConfirm = {
                onDeleteAccount(acc)
                accountToDelete = null
            },
            onDismiss = { accountToDelete = null }
        )
    }
}

@Composable
private fun AccountEditorDialog(
    existing: AccountEntity?,
    onSave: (name: String, type: String, initialBalancePoisha: Long, colorHex: String, iconKey: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var type by remember(existing) { mutableStateOf(existing?.type ?: AccountType.CASH) }
    var initBalanceText by remember(existing) {
        mutableStateOf(existing?.let { MoneyFormatter.poishaToInputString(it.initialBalancePoisha) } ?: "")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val colorByType = mapOf(
        AccountType.CASH to "#087F68",
        AccountType.BANK to "#3E6B89",
        AccountType.BKASH to "#C2185B",
        AccountType.NAGAD to "#E65100",
        AccountType.CUSTOM to "#6B5B95"
    )
    val iconByType = mapOf(
        AccountType.CASH to "payments",
        AccountType.BANK to "account_balance",
        AccountType.BKASH to "phone_android",
        AccountType.NAGAD to "account_balance_wallet",
        AccountType.CUSTOM to "savings"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (existing == null) "নতুন ওয়ালেট / অ্যাকাউন্ট" else "ওয়ালেট সম্পাদনা",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("অ্যাকাউন্টের নাম *") },
                    placeholder = { Text("যেমন: ডাচ-বাংলা ব্যাংক") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("wallet_name_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccountType.ALL.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(AccountType.labelBn(t)) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryContainerMint,
                                selectedLabelColor = PrimaryTeal
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = initBalanceText,
                    onValueChange = { initBalanceText = it; errorMsg = null },
                    label = { Text("প্রারম্ভিক ব্যালেন্স (৳)") },
                    placeholder = { Text("০") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("wallet_balance_input")
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    val initPoisha = if (initBalanceText.isBlank()) 0L
                    else MoneyFormatter.parseTakaToPoisha(initBalanceText, allowZero = true)
                    when {
                        trimmed.isEmpty() -> errorMsg = "অ্যাকাউন্টের নাম লিখুন"
                        initPoisha == null -> errorMsg = "সঠিক ব্যালেন্স লিখুন"
                        else -> onSave(
                            trimmed,
                            type,
                            initPoisha,
                            colorByType[type] ?: "#087F68",
                            iconByType[type] ?: "account_balance_wallet"
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = CardWhite),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("wallet_save_button")
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল", color = TextSecondary) }
        }
    )
}
