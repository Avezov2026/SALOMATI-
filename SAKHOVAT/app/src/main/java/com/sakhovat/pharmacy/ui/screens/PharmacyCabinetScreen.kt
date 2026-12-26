package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.data.Order
import com.sakhovat.pharmacy.data.Pharmacy
import com.sakhovat.pharmacy.ui.MedicineImage
import com.sakhovat.pharmacy.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Личный кабинет владельца аптеки (Этап 8).
 * Заказы, ассортимент и данные аптеки в современном оформлении.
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
    onBackClick: () -> Unit,
    showBackButton: Boolean = true,
    onLogout: (() -> Unit)? = null
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Заказы, 1: Товары, 2: История, 3: Профиль
    val somoniStr = stringResource(R.string.catalog_somoni)
    val activeOrders = remember(orders) {
        orders.filter { it.status != "delivered" && it.status != "cancelled" }
    }
    val historyOrders = remember(orders) {
        orders.filter { it.status == "delivered" || it.status == "cancelled" }
    }

    var showProductDialog by remember { mutableStateOf(false) }
    var editingMedicine by remember { mutableStateOf<Medicine?>(null) }

    Scaffold(
        containerColor = SalomatiBg,
        topBar = {
            Column {
                CabinetTopBar(
                    title = stringResource(R.string.pharmacy_cabinet_title),
                    subtitle = pharmacy.name,
                    onBackClick = onBackClick,
                    showBackButton = showBackButton,
                    onLogout = onLogout
                )
                CabinetTabSwitch(
                    tabs = listOf(
                        stringResource(R.string.pharmacy_tab_orders),
                        stringResource(R.string.pharmacy_tab_inventory),
                        stringResource(R.string.pharmacy_tab_history),
                        stringResource(R.string.pharmacy_tab_profile)
                    ),
                    selectedTab = selectedTab,
                    onSelect = { selectedTab = it }
                )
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
                    contentColor = Color.White,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.pharmacy_btn_add_product))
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
                    orders = activeOrders,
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
                2 -> PharmacyOrdersTab(
                    orders = historyOrders,
                    somoniStr = somoniStr,
                    onUpdateStatus = onUpdateOrderStatus
                )
                3 -> PharmacyInfoTab(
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

// ── Общая шапка кабинета ──────────────────────────────────────

@Composable
internal fun CabinetTopBar(
    title: String,
    subtitle: String,
    onBackClick: () -> Unit,
    showBackButton: Boolean = true,
    onLogout: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (showBackButton) 12.dp else 16.dp,
                end = 16.dp,
                top = 10.dp,
                bottom = 6.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBackButton) {
            Surface(
                shape = CircleShape,
                color = SalomatiSurface,
                shadowElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(42.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.btn_back),
                        tint = SalomatiTextPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = SalomatiTextPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = SalomatiGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }

        if (onLogout != null) {
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = SalomatiSurface,
                shadowElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
            ) {
                IconButton(onClick = onLogout, modifier = Modifier.size(42.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = stringResource(R.string.profile_logout),
                        tint = SalomatiError,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun CabinetTabSwitch(
    tabs: List<String>,
    selectedTab: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = 2.dp
        )
    ) {
        items(tabs.size) { index ->
            val selected = selectedTab == index
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) SalomatiGreen else SalomatiCard,
                onClick = { onSelect(index) }
            ) {
                Text(
                    text = tabs[index],
                    color = if (selected) Color.White else SalomatiTextSecond,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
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
        CabinetEmptyState(
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            title = "Заказов пока нет",
            subtitle = "Новые заказы покупателей будут появляться здесь"
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(orders) { order ->
                var expandedStatus by remember { mutableStateOf(false) }

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Заказ #${if (order.serverId > 0) order.serverId else order.id}",
                                color = SalomatiTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            val statusColor = orderStatusColor(order.status)
                            StatusPill(
                                text = orderStatusLabel(order.status),
                                color = statusColor
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = SalomatiTextSecond,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = dateFormat.format(Date(order.createdAt)),
                                color = SalomatiTextSecond,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = order.itemsSummary,
                            color = SalomatiTextPrimary,
                            fontSize = 14.sp,
                            lineHeight = 19.sp
                        )

                        Spacer(Modifier.height(8.dp))

                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = SalomatiTextSecond,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = order.deliveryAddress,
                                color = SalomatiTextSecond,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }

                        HorizontalDivider(
                            color = SalomatiDivider,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${"%.2f".format(order.totalAmount)} $somoniStr",
                                color = SalomatiGreen,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )

                            Box {
                                OutlinedButton(
                                    onClick = { expandedStatus = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SalomatiGreen),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, SalomatiDivider)
                                ) {
                                    Text(
                                        "Статус: ${formatStatusName(order.status)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(Icons.Rounded.ArrowDropDown, null, modifier = Modifier.size(16.dp))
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
                                        "ready" to "Готов к выдаче",
                                        "courier" to "Передан курьеру",
                                        "delivered" to "Доставлен",
                                        "cancelled" to "Отменен"
                                    )
                                    statuses.forEach { (code, name) ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    name,
                                                    color = if (code == order.status) SalomatiGreen else SalomatiTextPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (code == order.status) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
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
        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Поиск по ассортименту…", color = SalomatiTextSecond, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = SalomatiGreen) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, null, tint = SalomatiTextSecond)
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(18.dp),
            textStyle = LocalTextStyle.current.copy(color = SalomatiTextPrimary, fontSize = 14.sp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = SalomatiCard,
                unfocusedContainerColor = SalomatiCard,
                disabledContainerColor = SalomatiCard,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = SalomatiGreen
            )
        )

        Text(
            text = "Товаров: ${filtered.size}",
            color = SalomatiTextSecond,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered) { med ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SalomatiCardAlt),
                            contentAlignment = Alignment.Center
                        ) {
                            MedicineImage(
                                imageName = med.imageName,
                                modifier = Modifier.size(44.dp)
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = med.category,
                                color = SalomatiGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = med.nameRu,
                                color = SalomatiTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${"%.2f".format(med.price)} $somoniStr",
                                color = SalomatiGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (med.stock > 0) "В наличии: ${med.stock} шт." else "Нет в наличии",
                                color = if (med.stock > 0) SalomatiTextSecond else SalomatiError,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(SalomatiCardAlt)
                                .clickable { onEdit(med) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = SalomatiTextPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        Spacer(Modifier.width(6.dp))

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(SalomatiError.copy(alpha = 0.12f))
                                .clickable { onDelete(med) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = SalomatiError,
                                modifier = Modifier.size(17.dp)
                            )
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
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SalomatiGreen.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pharmacy_save_success),
                        color = SalomatiGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = SalomatiCard),
            elevation = CardDefaults.cardElevation(
                defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CabinetField(
                    label = "Название аптеки",
                    value = name,
                    onValueChange = { name = it },
                    icon = Icons.Rounded.LocalPharmacy
                )
                CabinetField(
                    label = "Адрес",
                    value = address,
                    onValueChange = { address = it },
                    icon = Icons.Rounded.LocationOn
                )
                CabinetField(
                    label = "Телефон",
                    value = phone,
                    onValueChange = { phone = it },
                    icon = Icons.Rounded.Phone,
                    keyboardType = KeyboardType.Phone
                )
                CabinetField(
                    label = "Режим работы",
                    value = hours,
                    onValueChange = { hours = it },
                    icon = Icons.Rounded.Schedule
                )
            }
        }

        Button(
            onClick = {
                onSave(pharmacy.copy(name = name, address = address, phone = phone, workingHours = hours))
                savedNotice = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(
                Icons.Rounded.Save,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.btn_save),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

// ── Общие вспомогательные компоненты кабинетов ────────────────

@Composable
internal fun CabinetEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .background(SalomatiCardAlt, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = SalomatiGreen,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            color = SalomatiTextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = subtitle,
            color = SalomatiTextSecond,
            fontSize = 13.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 19.sp
        )
    }
}

@Composable
internal fun StatusPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun CabinetField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column {
        Text(
            text = label,
            color = SalomatiTextSecond,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(6.dp))
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = SalomatiGreen,
                    modifier = Modifier.size(18.dp)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = LocalTextStyle.current.copy(color = SalomatiTextPrimary, fontSize = 14.sp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = SalomatiCardAlt,
                unfocusedContainerColor = SalomatiCardAlt,
                disabledContainerColor = SalomatiCardAlt,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = SalomatiGreen
            )
        )
    }
}

private fun orderStatusColor(status: String): Color = when (status) {
    "delivered", "completed" -> Color(0xFF16A34A)
    "ready" -> Color(0xFF16A34A)
    "courier", "delivering" -> Color(0xFFF59E0B)
    "assembling" -> Color(0xFF0EA5E9)
    "confirmed" -> Color(0xFF14B8A6)
    "cancelled" -> Color(0xFFEF4444)
    else -> Color(0xFFEAB308)
}

@Composable
private fun orderStatusLabel(status: String): String = when (status) {
    "delivered", "completed" -> stringResource(R.string.status_delivered)
    "ready" -> stringResource(R.string.status_ready)
    "courier", "delivering" -> stringResource(R.string.status_courier)
    "assembling" -> stringResource(R.string.status_assembling)
    "confirmed" -> stringResource(R.string.status_confirmed)
    "cancelled" -> stringResource(R.string.status_cancelled)
    else -> stringResource(R.string.status_new)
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
    var stockStr by remember { mutableStateOf(initialMedicine?.stock?.toString() ?: "10") }
    var category by remember { mutableStateOf(initialMedicine?.category ?: "Лекарства") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SalomatiSurface,
        shape = RoundedCornerShape(26.dp),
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
                DialogField(
                    value = nameRu,
                    onValueChange = { nameRu = it },
                    label = stringResource(R.string.pharmacy_product_name_ru)
                )
                DialogField(
                    value = nameTj,
                    onValueChange = { nameTj = it },
                    label = stringResource(R.string.pharmacy_product_name_tj)
                )
                DialogField(
                    value = priceStr,
                    onValueChange = { priceStr = it },
                    label = stringResource(R.string.pharmacy_product_price),
                    keyboardType = KeyboardType.Number
                )
                DialogField(
                    value = stockStr,
                    onValueChange = { stockStr = it },
                    label = stringResource(R.string.pharmacy_product_stock),
                    keyboardType = KeyboardType.Number
                )
                DialogField(
                    value = category,
                    onValueChange = { category = it },
                    label = stringResource(R.string.pharmacy_product_category)
                )
                DialogField(
                    value = descRu,
                    onValueChange = { descRu = it },
                    label = stringResource(R.string.pharmacy_product_desc_ru)
                )
                DialogField(
                    value = descTj,
                    onValueChange = { descTj = it },
                    label = stringResource(R.string.pharmacy_product_desc_tj)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceStr.toDoubleOrNull() ?: 0.0
                    val stock = (stockStr.toIntOrNull() ?: 0).coerceAtLeast(0)
                    val updated = initialMedicine?.copy(
                        nameRu = nameRu.trim(),
                        nameTj = nameTj.trim(),
                        descriptionRu = descRu.trim(),
                        descriptionTj = descTj.trim(),
                        price = price,
                        stock = stock,
                        category = category.trim()
                    ) ?: Medicine(
                        nameRu = nameRu.trim(),
                        nameTj = nameTj.trim(),
                        descriptionRu = descRu.trim(),
                        descriptionTj = descTj.trim(),
                        price = price,
                        stock = stock,
                        category = category.trim()
                    )
                    onSave(updated)
                },
                shape = RoundedCornerShape(14.dp),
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

@Composable
internal fun DialogField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        textStyle = LocalTextStyle.current.copy(color = SalomatiTextPrimary, fontSize = 14.sp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = SalomatiCardAlt,
            unfocusedContainerColor = SalomatiCardAlt,
            disabledContainerColor = SalomatiCardAlt,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            cursorColor = SalomatiGreen,
            focusedLabelColor = SalomatiGreen,
            unfocusedLabelColor = SalomatiTextSecond
        )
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
