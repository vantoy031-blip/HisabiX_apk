package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionType
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.HisabXUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    uiState: HisabXUiState,
    onSaveCategory: (existing: CategoryEntity?, name: String, type: String, colorHex: String, iconKey: String) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CategoryEntity?>(null) }
    var toDelete by remember { mutableStateOf<CategoryEntity?>(null) }

    val list = remember(uiState.categories, selectedType) {
        uiState.categories.filter { it.type == selectedType }
    }

    Scaffold(
        containerColor = BackgroundSurface,
        topBar = {
            TopAppBar(
                title = { Text("ক্যাটাগরি ব্যবস্থাপনা", style = MaterialTheme.typography.titleLarge) },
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
                onClick = { editing = null; showEditor = true },
                containerColor = PrimaryTeal,
                contentColor = CardWhite,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "নতুন ক্যাটাগরি")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceMuted)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(TransactionType.EXPENSE to "ব্যয়", TransactionType.INCOME to "আয়").forEach { (type, label) ->
                        val selected = selectedType == type
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { selectedType = type },
                            shape = RoundedCornerShape(11.dp),
                            color = if (selected) CardWhite else Color.Transparent
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) (if (type == TransactionType.INCOME) IncomeGreen else ExpenseCoral) else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            items(list, key = { it.id }) { cat ->
                val color = parseHexColor(cat.colorHex, PrimaryTeal)
                HisabXCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { editing = cat; showEditor = true },
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryIconBadge(iconKey = cat.iconKey, color = color, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(cat.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                        IconButton(onClick = { toDelete = cat }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = TextSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        CategoryEditorDialog(
            existing = editing,
            type = selectedType,
            onSave = { name, colorHex ->
                onSaveCategory(editing, name, selectedType, colorHex, editing?.iconKey ?: "category")
                showEditor = false
            },
            onDismiss = { showEditor = false }
        )
    }

    toDelete?.let { cat ->
        ConfirmDestructiveDialog(
            title = "ক্যাটাগরি মুছে ফেলবেন?",
            message = "'${cat.name}' ক্যাটাগরিটি মুছে ফেলা হবে। পুরনো লেনদেনগুলো নিরাপদ থাকবে।",
            onConfirm = {
                onDeleteCategory(cat)
                toDelete = null
            },
            onDismiss = { toDelete = null }
        )
    }
}

@Composable
private fun CategoryEditorDialog(
    existing: CategoryEntity?,
    type: String,
    onSave: (name: String, colorHex: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    val colors = listOf("#087F68", "#DC625B", "#3E6B89", "#D97706", "#6B5B95", "#15966C", "#C0567B")
    var selectedHex by remember(existing) {
        mutableStateOf(existing?.colorHex ?: if (type == TransactionType.INCOME) "#15966C" else "#DC625B")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        shape = RoundedCornerShape(22.dp),
        title = { Text(if (existing == null) "নতুন ক্যাটাগরি" else "ক্যাটাগরি সম্পাদনা") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("ক্যাটাগরির নাম") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colors.forEach { hex ->
                        val c = parseHexColor(hex)
                        val selected = selectedHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(c)
                                .clickable { selectedHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = CardWhite, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) errorMsg = "ক্যাটাগরির নাম লিখুন"
                    else onSave(name.trim(), selectedHex)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal, contentColor = CardWhite),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল", color = TextSecondary) }
        }
    )
}
