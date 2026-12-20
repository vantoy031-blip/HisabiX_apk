package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountType
import com.example.data.local.TransactionType
import com.example.data.local.TransactionWithDetails
import com.example.ui.theme.*
import com.example.util.DateTimeUtils
import com.example.util.MoneyFormatter
import java.util.Calendar

fun parseHexColor(hex: String?, fallback: Color = PrimaryTeal): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

fun iconForKey(key: String?): ImageVector = when (key) {
    "payments" -> Icons.Rounded.Payments
    "account_balance" -> Icons.Rounded.AccountBalance
    "phone_android" -> Icons.Rounded.PhoneAndroid
    "account_balance_wallet" -> Icons.Rounded.AccountBalanceWallet
    "savings" -> Icons.Rounded.Savings
    "credit_card" -> Icons.Rounded.CreditCard
    "work" -> Icons.Rounded.Work
    "store" -> Icons.Rounded.Store
    "laptop" -> Icons.Rounded.Laptop
    "card_giftcard" -> Icons.Rounded.CardGiftcard
    "trending_up" -> Icons.Rounded.TrendingUp
    "add_circle" -> Icons.Rounded.AddCircleOutline
    "shopping_basket" -> Icons.Rounded.ShoppingBasket
    "restaurant" -> Icons.Rounded.Restaurant
    "directions_bus" -> Icons.Rounded.DirectionsBus
    "home" -> Icons.Rounded.Home
    "receipt_long" -> Icons.Rounded.ReceiptLong
    "medical_services" -> Icons.Rounded.MedicalServices
    "school" -> Icons.Rounded.School
    "shopping_bag" -> Icons.Rounded.ShoppingBag
    "wifi" -> Icons.Rounded.Wifi
    "movie" -> Icons.Rounded.Movie
    "swap_horiz" -> Icons.Rounded.SwapHoriz
    else -> Icons.Rounded.Category
}

@Composable
fun HisabXCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = CardWhite,
    borderColor: Color = BorderSubtle,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clip(RoundedCornerShape(cornerRadius)).clickable(onClick = onClick)
            else Modifier
        ),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun CategoryIconBadge(
    iconKey: String?,
    color: Color,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = iconForKey(iconKey),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    HisabXCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(PrimaryContainerMint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PrimaryTeal,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                FilledTonalButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = PrimaryContainerMint,
                        contentColor = PrimaryTeal
                    )
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun TransactionRowItem(
    item: TransactionWithDetails,
    useBengaliDigits: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tx = item.transaction
    val isIncome = tx.type == TransactionType.INCOME
    val isTransfer = tx.type == TransactionType.TRANSFER

    val badgeColor = when {
        isTransfer -> TransferSlate
        isIncome -> IncomeGreen
        else -> parseHexColor(item.categoryColorHex, ExpenseCoral)
    }
    val amountColor = when {
        isTransfer -> TransferSlate
        isIncome -> IncomeGreen
        else -> ExpenseCoral
    }
    val title = when {
        isTransfer -> "${item.accountName} → ${item.toAccountName ?: ""}"
        else -> item.categoryName ?: TransactionType.labelBn(tx.type)
    }
    val subtitle = buildString {
        if (!isTransfer) {
            append(item.accountName)
        } else {
            append("অ্যাকাউন্ট স্থানান্তর")
        }
        append(" • ")
        append(DateTimeUtils.formatTimeBn(tx.timestamp, useBengaliDigits))
        if (tx.note.isNotBlank()) {
            append(" • ")
            append(tx.note)
        }
    }
    val amountText = when {
        isTransfer -> MoneyFormatter.formatPoisha(tx.amountPoisha, useBengaliDigits = useBengaliDigits)
        isIncome -> MoneyFormatter.formatPoisha(tx.amountPoisha, showSign = true, useBengaliDigits = useBengaliDigits)
        else -> MoneyFormatter.formatPoisha(-tx.amountPoisha, useBengaliDigits = useBengaliDigits)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIconBadge(
            iconKey = if (isTransfer) "swap_horiz" else item.categoryIconKey,
            color = badgeColor,
            size = 44.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = amountText,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = amountColor,
            maxLines = 1
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        if (actionText != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge,
                    color = PrimaryTeal
                )
            }
        }
    }
}

@Composable
fun ConfirmDestructiveDialog(
    title: String,
    message: String,
    confirmLabel: String = "মুছে ফেলুন",
    dismissLabel: String = "বাতিল",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = DangerRed,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        },
        text = {
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = CardWhite),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("dialog_confirm_delete")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel, color = TextSecondary)
            }
        }
    )
}

@Composable
fun DatePickerField(
    label: String,
    selectedMillis: Long?,
    useBengaliDigits: Boolean,
    allowClear: Boolean = false,
    onDateSelected: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                val cal = Calendar.getInstance().apply {
                    if (selectedMillis != null) timeInMillis = selectedMillis
                }
                DatePickerDialog(
                    context,
                    { _, year, month, dayOfMonth ->
                        val picked = Calendar.getInstance().apply {
                            if (selectedMillis != null) timeInMillis = selectedMillis
                            set(Calendar.YEAR, year)
                            set(Calendar.MONTH, month)
                            set(Calendar.DAY_OF_MONTH, dayOfMonth)
                        }
                        onDateSelected(picked.timeInMillis)
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                ).show()
            },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        colors = CardDefaults.outlinedCardColors(containerColor = CardWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarToday,
                contentDescription = label,
                tint = PrimaryTeal,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(
                    text = if (selectedMillis != null) DateTimeUtils.formatDateBn(selectedMillis, useBengaliDigits)
                    else "নির্ধারণ করুন",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selectedMillis != null) TextPrimary else TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (allowClear && selectedMillis != null) {
                IconButton(onClick = { onDateSelected(null) }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "তারিখ মুছুন",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TimePickerField(
    label: String,
    selectedMillis: Long,
    useBengaliDigits: Boolean,
    onTimeSelected: (hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val (hour, minute) = DateTimeUtils.getHourAndMinute(selectedMillis)
    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                TimePickerDialog(
                    context,
                    { _, h, m -> onTimeSelected(h, m) },
                    hour,
                    minute,
                    false
                ).show()
            },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        colors = CardDefaults.outlinedCardColors(containerColor = CardWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = label,
                tint = PrimaryTeal,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(
                    text = DateTimeUtils.formatTimeBn(selectedMillis, useBengaliDigits),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    maxLines = 1
                )
            }
        }
    }
}
