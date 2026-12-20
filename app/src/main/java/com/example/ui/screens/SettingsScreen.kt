package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BackupPreview
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.HisabXCard
import com.example.ui.theme.*
import com.example.ui.viewmodel.HisabXUiState
import com.example.util.DateTimeUtils
import com.example.util.MoneyFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: HisabXUiState,
    onOpenWallets: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenAbout: () -> Unit,
    onToggleBengaliDigits: (Boolean) -> Unit,
    onGenerateBackupJson: suspend () -> String,
    onBackupExported: () -> Unit,
    onBackupError: (String) -> Unit,
    onImportJsonLoaded: (String) -> Unit,
    onConfirmRestore: (replaceExisting: Boolean) -> Unit,
    onDismissBackupPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val useBn = uiState.useBengaliDigits

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = onGenerateBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                            out.flush()
                        } ?: throw IllegalStateException("ফাইল খোলা যায়নি")
                    }
                    onBackupExported()
                } catch (e: Exception) {
                    onBackupError("ব্যাকআপ সংরক্ষণ ব্যর্থ হয়েছে: ${e.localizedMessage ?: "অজানা ত্রুটি"}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: throw IllegalStateException("ফাইল পড়া যায়নি")
                    }
                    onImportJsonLoaded(json)
                } catch (e: Exception) {
                    onBackupError("ফাইল পড়া ব্যর্থ হয়েছে: ${e.localizedMessage ?: "অজানা ত্রুটি"}")
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundSurface),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("সেটিংস", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("ওয়ালেট, বাজেট, ব্যাকআপ ও অ্যাপের পছন্দসমূহ", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        // Offline Privacy Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PrimaryContainerMint,
                border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "১০০% অফলাইন ও নিরাপদ",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = OnPrimaryContainerTeal
                        )
                        Text(
                            text = "আপনার সকল আর্থিক তথ্য শুধুমাত্র এই ডিভাইসেই সংরক্ষিত থাকে। ইন্টারনেট বা ক্লাউডের কোনো ব্যবহার নেই।",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnPrimaryContainerTeal.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Management section
        item {
            Text("হিসাব ব্যবস্থাপনা", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            HisabXCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingsRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    iconColor = PrimaryTeal,
                    title = "ওয়ালেট ও অ্যাকাউন্ট",
                    subtitle = "${MoneyFormatter.formatCount(uiState.accountBalances.size, useBn)} টি সক্রিয় অ্যাকাউন্ট",
                    testTag = "settings_wallets",
                    onClick = onOpenWallets
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = DividerSoft)
                SettingsRow(
                    icon = Icons.Rounded.PieChartOutline,
                    iconColor = PayableAmber,
                    title = "মাসিক বাজেট",
                    subtitle = "ক্যাটাগরি অনুযায়ী ব্যয়ের সীমা নির্ধারণ",
                    testTag = "settings_budgets",
                    onClick = onOpenBudgets
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = DividerSoft)
                SettingsRow(
                    icon = Icons.Rounded.Category,
                    iconColor = TransferSlate,
                    title = "ক্যাটাগরি ব্যবস্থাপনা",
                    subtitle = "${MoneyFormatter.formatCount(uiState.categories.size, useBn)} টি আয় ও ব্যয়ের খাত",
                    testTag = "settings_categories",
                    onClick = onOpenCategories
                )
            }
        }

        // Local Backup & Restore (SAF)
        item {
            Text("লোকাল ব্যাকআপ ও রিস্টোর (JSON)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            HisabXCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingsRow(
                    icon = Icons.Rounded.SaveAlt,
                    iconColor = IncomeGreen,
                    title = "ব্যাকআপ এক্সপোর্ট করুন (JSON)",
                    subtitle = if (uiState.lastBackupTime > 0L) {
                        "সর্বশেষ: ${DateTimeUtils.formatDateBn(uiState.lastBackupTime, useBn)}"
                    } else {
                        "ডিভাইসের যেকোনো ফোল্ডারে নিরাপদ কপি রাখুন"
                    },
                    testTag = "settings_export_backup",
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportLauncher.launch("HisabX_Backup_$stamp.json")
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = DividerSoft)
                SettingsRow(
                    icon = Icons.Rounded.Restore,
                    iconColor = TransferSlate,
                    title = "ব্যাকআপ রিস্টোর করুন (JSON)",
                    subtitle = "ফাইল নির্বাচন করে যাচাইকৃতভাবে ফিরিয়ে আনুন",
                    testTag = "settings_import_backup",
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    }
                )
            }
        }

        // Preferences
        item {
            Text("পছন্দসমূহ", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            HisabXCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconBadge(iconKey = "category", color = PrimaryTeal, size = 38.dp, iconSize = 19.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("বাংলা সংখ্যা ব্যবহার করুন", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = if (useBn) "উদাহরণ: ৳১,২৫০" else "উদাহরণ: ৳1,250",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = useBn,
                        onCheckedChange = onToggleBengaliDigits,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CardWhite,
                            checkedTrackColor = PrimaryTeal
                        ),
                        modifier = Modifier.testTag("settings_bengali_digits_switch")
                    )
                }
            }
        }

        // About HisabX & Developer Information entry
        item {
            Text("অ্যাপ ও ডেভেলপার", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            HisabXCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingsRow(
                    icon = Icons.Rounded.Info,
                    iconColor = PrimaryTeal,
                    title = "HisabX সম্পর্কে",
                    subtitle = "অ্যাপের বিবরণ, ভার্সন ও ডেভেলপার তথ্য",
                    testTag = "settings_about_hisabx",
                    onClick = onOpenAbout
                )
            }
        }

        // App info footer (also opens About HisabX)
        item {
            val verText = if (useBn) {
                MoneyFormatter.toBengaliDigits(com.example.BuildConfig.VERSION_NAME)
            } else {
                com.example.BuildConfig.VERSION_NAME
            }
            HisabXCard(
                onClick = onOpenAbout,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("HisabX", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                        Text("বাংলাদেশি টাকা (৳ BDT) • লাইট মোড", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Text("ভার্সন $verText", style = MaterialTheme.typography.labelMedium, color = PrimaryTeal)
                }
            }
        }
    }

    // Restore Preview & Confirmation Dialog
    uiState.backupPreview?.let { preview ->
        BackupRestoreConfirmDialog(
            preview = preview,
            useBengaliDigits = useBn,
            onMerge = { onConfirmRestore(false) },
            onReplaceAll = { onConfirmRestore(true) },
            onDismiss = onDismissBackupPreview
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(iconColor.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = TextTertiary)
    }
}

@Composable
private fun BackupRestoreConfirmDialog(
    preview: BackupPreview,
    useBengaliDigits: Boolean,
    onMerge: () -> Unit,
    onReplaceAll: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmOverwriteStep by remember { mutableStateOf(false) }

    if (!confirmOverwriteStep) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CardWhite,
            shape = RoundedCornerShape(22.dp),
            icon = { Icon(Icons.Rounded.Restore, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(28.dp)) },
            title = { Text("ব্যাকআপ যাচাই সম্পন্ন", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "তারিখ: ${DateTimeUtils.formatDateBn(preview.exportedAt, useBengaliDigits)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PrimaryTeal
                    )
                    Text(
                        text = "• অ্যাকাউন্ট: ${MoneyFormatter.formatCount(preview.accountCount, useBengaliDigits)}\n" +
                            "• ক্যাটাগরি: ${MoneyFormatter.formatCount(preview.categoryCount, useBengaliDigits)}\n" +
                            "• লেনদেন: ${MoneyFormatter.formatCount(preview.transactionCount, useBengaliDigits)}\n" +
                            "• ধার-দেনা: ${MoneyFormatter.formatCount(preview.debtCount, useBengaliDigits)}\n" +
                            "• পরিশোধ ইতিহাস: ${MoneyFormatter.formatCount(preview.paymentCount, useBengaliDigits)}\n" +
                            "• বাজেট: ${MoneyFormatter.formatCount(preview.budgetCount, useBengaliDigits)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "আপনি কীভাবে রিস্টোর করতে চান? 'যুক্ত করুন' বেছে নিলে ডুপ্লিকেট তথ্য বাদ দিয়ে কেবল নতুন তথ্য যোগ হবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onMerge,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = CardWhite),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("নতুন তথ্য যুক্ত করুন (নিরাপদ)")
                    }
                    OutlinedButton(
                        onClick = { confirmOverwriteStep = true },
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("সম্পূর্ণ প্রতিস্থাপন করুন")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("বাতিল", color = TextSecondary) }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = { confirmOverwriteStep = false },
            containerColor = CardWhite,
            shape = RoundedCornerShape(22.dp),
            icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = DangerRed, modifier = Modifier.size(30.dp)) },
            title = { Text("বর্তমান তথ্য মুছে ফেলবেন?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "সম্পূর্ণ প্রতিস্থাপন করলে অ্যাপের বর্তমান সকল লেনদেন, ধার-দেনা ও বাজেট মুছে ব্যাকআপ ফাইলের তথ্য বসানো হবে। আপনি কি নিশ্চিত?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = onReplaceAll,
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = CardWhite),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("হ্যাঁ, প্রতিস্থাপন করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmOverwriteStep = false }) { Text("ফিরে যান", color = TextSecondary) }
            }
        )
    }
}
