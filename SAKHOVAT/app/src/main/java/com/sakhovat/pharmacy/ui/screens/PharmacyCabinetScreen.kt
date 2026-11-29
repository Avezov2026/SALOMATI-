package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.data.Order
import com.sakhovat.pharmacy.data.Pharmacy
import com.sakhovat.pharmacy.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Личный кабинет владельца аптеки (Этап 8).
 * Позволяет:
 * 1. Просматривать заказы покупателей и изменять их статус (В обработке, Подтвержден, Собирается, Передан курьеру, Доставлен, Отменен).
 * 2. Управлять ассортиментом препаратов и ценами (добавление, редактирование, удаление).
 * 3. Редактировать информацию об аптеке (режим работы, телефон, адрес).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PharmacyCabinetScreen(
    pharmacy: Pharmacy,
    orders: List<Order>,
    medicines: List<Medicine>,
    onUpdatePharmacy: (Pharmacy) -> Unit,
    onAddMedicine: (Medicine) -> Unit,
    onUpdateMedicine: (Medicine) -> Unit,
    onDeleteMedicine: (Medicine) -> Unit,
    onUpdateOrderStatus: (orderId: Int, newStatus: String) -> Unit,
    onBackClick: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Заказы, 1: Товары, 2: Данные
    val somoniStr = stringResource(R.string.catalog_somoni)

    var showProductDialog by remember { mutableStateOf(false) }
    var editingMedicine by remember { mutableStateOf<Medicine?>(null) }

    Scaffold(
        containerColor = SalomatiBg,
        topBar = {
            Column(modifier = Modifier.background(SalomatiSurface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = SalomatiTextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.pharmacy_cabinet_title),
                            color = SalomatiTextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = pharmacy.name,
                            color = SalomatiGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Вкладки
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = SalomatiSurface,
                    contentColor = SalomatiGreen
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                stringResource(R.string.pharmacy_tab_orders),
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                stringResource(R.string.pharmacy_tab_inventory),
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = {
                            Text(
                                stringResource(R.string.pharmacy_tab_info),
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                FloatingActionButton(
                    onClick = {
                        editingMedicine = null
                        showProductDialog = true
                    },
                    containerColor = SalomatiGreen,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.pharmacy_btn_add_product))
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> PharmacyOrdersTab(
                    orders = orders,
                    somoniStr = somoniStr,
                    onUpdateStatus = onUpdateOrderStatus
                )
                1 -> PharmacyInventoryTab(
                    medicines = medicines,
                    somoniStr = somoniStr,
                    onEdit = {
                        editingMedicine = it
                        showProductDialog = true
                    },
                    onDelete = onDeleteMedicine
                )
                2 -> PharmacyInfoTab(
                    pharmacy = pharmacy,
                    onSave = onUpdatePharmacy
                )
            }
        }
    }

    if (showProductDialog) {
        ProductEditDialog(
            initialMedicine = editingMedicine,
            onDismiss = { showProductDialog = false },
            onSave = { med ->
                if (editingMedicine == null) {
                    onAddMedicine(med)
                } else {
                    onUpdateMedicine(med)
                }
                showProductDialog = false
            }
        )
    }
}

// ── Вкладка 1: Заказы ─────────────────────────────────────────

@Composable
private fun PharmacyOrdersTab(
    orders: List<Order>,
    somoniStr: String,
    onUpdateStatus: (Int, String) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault()) }

    if (orders.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📋", fontSize = 44.sp)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Заказов пока нет",
                    color = SalomatiTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Новые заказы покупателей будут появляться здесь",
                    color = SalomatiTextSecond,
                    fontSize = 13.sp
                )
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(orders) { order ->
                var expandedStatus by remember { mutableStateOf(false) }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SalomatiCard)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Заказ #${order.id}",
                                color = SalomatiTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            val (statusLabel, statusColor) = when (order.status) {
                                "delivered"  -> stringResource(R.string.status_delivered) to Color(0xFF4CAF50)
                                "courier"    -> stringResource(R.string.status_courier) to Color(0xFFFF9800)
                                "assembling" -> stringResource(R.string.status_assembling) to Color(0xFF29B6F6)
                                "confirmed"  -> stringResource(R.string.status_confirmed) to Color(0xFF26A69A)
                                "cancelled"  -> stringResource(R.string.status_cancelled) to SalomatiError
                                else         -> stringResource(R.string.status_new) to Color(0xFFFFCA28)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(statusColor.copy(alpha = 0.2f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = statusLabel,
                                    color = statusColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = dateFormat.format(Date(order.createdAt)),
                            color = SalomatiTextSecond,
                            fontSize = 12.sp
                        )

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = order.itemsSummary,
                            color = SalomatiTextPrimary,
                            fontSize = 14.sp
                        )

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Адрес: ${order.deliveryAddress}",
                            color = SalomatiTextSecond,
                            fontSize = 12.sp
                        )

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = SalomatiDivider)
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${"%.2f".format(order.totalAmount)} $somoniStr",
                                color = SalomatiGreen,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Box {
                                OutlinedButton(
                                    onClick = { expandedStatus = true },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SalomatiGreen)
                                ) {
                                    Text("Статус: ${formatStatusName(order.status)}", fontSize = 12.sp)
                                    Icon(Icons.Default.ArrowDropDown, null, modifier = Modifier.size(16.dp))
                                }

                                DropdownMenu(
                                    expanded = expandedStatus,
                                    onDismissRequest = { expandedStatus = false },
                                    modifier = Modifier.background(SalomatiSurface)
                                ) {
                                    val statuses = listOf(
                                        "new" to "Новый",
                                        "pending" to "В обработке",
                                        "confirmed" to "Подтвержден",
                                        "assembling" to "Собирается",
                                        "courier" to "Передан курьеру",
                                        "delivered" to "Доставлен",
                                        "cancelled" to "Отменен"
                                    )
                                    statuses.forEach { (code, name) ->
                                        DropdownMenuItem(
                                            text = { Text(name, color = SalomatiTextPrimary, fontSize = 13.sp) },
                                            onClick = {
                                                onUpdateStatus(order.id, code)
                                                expandedStatus = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Вкладка 2: Ассортимент товаров ───────────────────────────

@Composable
private fun PharmacyInventoryTab(
    medicines: List<Medicine>,
    somoniStr: String,
    onEdit: (Medicine) -> Unit,
    onDelete: (Medicine) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(medicines, searchQuery) {
        if (searchQuery.isBlank()) medicines
        else medicines.filter { it.nameRu.contains(searchQuery, ignoreCase = true) || it.nameTj.contains(searchQuery, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Поиск по ассортименту…", color = SalomatiTextSecond, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = SalomatiGreen) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = SalomatiTextPrimary,
                unfocusedTextColor = SalomatiTextPrimary,
                focusedBorderColor = SalomatiGreen,
                unfocusedBorderColor = SalomatiDivider,
                focusedContainerColor = SalomatiCard,
                unfocusedContainerColor = SalomatiCard
            )
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered) { med ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = med.category,
                                color = SalomatiGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = med.nameRu,
                                color = SalomatiTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${"%.2f".format(med.price)} $somoniStr",
                                color = SalomatiGreen,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(onClick = { onEdit(med) }) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = SalomatiTextPrimary)
                        }
                        IconButton(onClick = { onDelete(med) }) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = SalomatiError)
                        }
                    }
                }
            }
        }
    }
}

// ── Вкладка 3: Данные аптеки ──────────────────────────────────

@Composable
private fun PharmacyInfoTab(
    pharmacy: Pharmacy,
    onSave: (Pharmacy) -> Unit
) {
    var name by remember { mutableStateOf(pharmacy.name) }
    var address by remember { mutableStateOf(pharmacy.address) }
    var phone by remember { mutableStateOf(pharmacy.phone) }
    var hours by remember { mutableStateOf(pharmacy.workingHours) }
    var savedNotice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (savedNotice) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SalomatiGreen.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.pharmacy_save_success),
                    color = SalomatiGreen,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SalomatiCard)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Название аптеки", color = SalomatiTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider,
                        focusedContainerColor = SalomatiCardAlt,
                        unfocusedContainerColor = SalomatiCardAlt
                    )
                )

                Text("Адрес", color = SalomatiTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider,
                        focusedContainerColor = SalomatiCardAlt,
                        unfocusedContainerColor = SalomatiCardAlt
                    )
                )

                Text("Телефон", color = SalomatiTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider,
                        focusedContainerColor = SalomatiCardAlt,
                        unfocusedContainerColor = SalomatiCardAlt
                    )
                )

                Text("Режим работы", color = SalomatiTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = hours,
                    onValueChange = { hours = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider,
                        focusedContainerColor = SalomatiCardAlt,
                        unfocusedContainerColor = SalomatiCardAlt
                    )
                )
            }
        }

        Button(
            onClick = {
                onSave(pharmacy.copy(name = name, address = address, phone = phone, workingHours = hours))
                savedNotice = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(stringResource(R.string.btn_save), color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

// ── Диалог добавления/редактирования товара ────────────────────

@Composable
private fun ProductEditDialog(
    initialMedicine: Medicine?,
    onDismiss: () -> Unit,
    onSave: (Medicine) -> Unit
) {
    var nameRu by remember { mutableStateOf(initialMedicine?.nameRu ?: "") }
    var nameTj by remember { mutableStateOf(initialMedicine?.nameTj ?: "") }
    var descRu by remember { mutableStateOf(initialMedicine?.descriptionRu ?: "") }
    var descTj by remember { mutableStateOf(initialMedicine?.descriptionTj ?: "") }
    var priceStr by remember { mutableStateOf(initialMedicine?.price?.toString() ?: "") }
    var category by remember { mutableStateOf(initialMedicine?.category ?: "Лекарства") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SalomatiSurface,
        title = {
            Text(
                text = if (initialMedicine == null) stringResource(R.string.pharmacy_btn_add_product) else stringResource(R.string.pharmacy_edit_product),
                color = SalomatiTextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nameRu,
                    onValueChange = { nameRu = it },
                    label = { Text(stringResource(R.string.pharmacy_product_name_ru)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameTj,
                    onValueChange = { nameTj = it },
                    label = { Text(stringResource(R.string.pharmacy_product_name_tj)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it },
                    label = { Text(stringResource(R.string.pharmacy_product_price)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(stringResource(R.string.pharmacy_product_category)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = descRu,
                    onValueChange = { descRu = it },
                    label = { Text(stringResource(R.string.pharmacy_product_desc_ru)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = descTj,
                    onValueChange = { descTj = it },
                    label = { Text(stringResource(R.string.pharmacy_product_desc_tj)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceStr.toDoubleOrNull() ?: 0.0
                    val updated = initialMedicine?.copy(
                        nameRu = nameRu.trim(),
                        nameTj = nameTj.trim(),
                        descriptionRu = descRu.trim(),
                        descriptionTj = descTj.trim(),
                        price = price,
                        category = category.trim()
                    ) ?: Medicine(
                        nameRu = nameRu.trim(),
                        nameTj = nameTj.trim(),
                        descriptionRu = descRu.trim(),
                        descriptionTj = descTj.trim(),
                        price = price,
                        category = category.trim()
                    )
                    onSave(updated)
                },
                colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen)
            ) {
                Text(stringResource(R.string.btn_save), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = SalomatiTextSecond)
            }
        }
    )
}

private fun formatStatusName(code: String): String = when (code) {
    "new"        -> "Новый"
    "pending"    -> "В обработке"
    "confirmed"  -> "Подтвержден"
    "assembling" -> "Собирается"
    "courier"    -> "Передан курьеру"
    "delivered"  -> "Доставлен"
    "cancelled"  -> "Отменен"
    else         -> code
}
