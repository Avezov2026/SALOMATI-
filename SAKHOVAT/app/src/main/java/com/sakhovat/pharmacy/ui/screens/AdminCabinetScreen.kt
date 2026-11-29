package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Consultation
import com.sakhovat.pharmacy.data.Doctor
import com.sakhovat.pharmacy.data.Order
import com.sakhovat.pharmacy.data.Pharmacy
import com.sakhovat.pharmacy.data.User
import com.sakhovat.pharmacy.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Административная панель SALOMATI (Этап 12).
 * Позволяет администратору просматривать статистику, управлять ролями пользователей,
 * модерировать заявки врачей и аптек, а также управлять заказами.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCabinetScreen(
    users: List<User>,
    doctors: List<Doctor>,
    pharmacies: List<Pharmacy>,
    orders: List<Order>,
    consultations: List<Consultation>,
    medicinesCount: Int,
    onBackClick: () -> Unit,
    onUpdateUserRole: (userId: Int, newRole: String) -> Unit,
    onUpdateDoctorStatus: (doctorId: Int, newStatus: String) -> Unit,
    onUpdatePharmacyStatus: (pharmacyId: Int, newStatus: String) -> Unit,
    onUpdateOrderStatus: (orderId: Int, newStatus: String) -> Unit,
    initialApiUrl: String = "",
    initialBotToken: String = "",
    initialChatId: String = "",
    onSaveServerConfig: (baseUrl: String, botToken: String, chatId: String) -> Unit = { _, _, _ -> },
    onTestServerIntegration: (baseUrl: String, botToken: String, chatId: String, onResult: (Boolean) -> Unit) -> Unit = { _, _, _, _ -> }
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showServerDialog by remember { mutableStateOf(false) }
    val tabs = listOf(
        stringResource(R.string.admin_tab_stats),
        stringResource(R.string.admin_tab_users),
        stringResource(R.string.admin_tab_moderation),
        stringResource(R.string.admin_tab_orders)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
    ) {
        // Шапка
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SalomatiSurface)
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
            Icon(
                Icons.Default.AdminPanelSettings,
                contentDescription = null,
                tint = Color(0xFFFFB74D),
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.admin_cabinet_title),
                color = SalomatiTextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(onClick = { showServerDialog = true }) {
                Icon(
                    Icons.Default.CloudSync,
                    contentDescription = stringResource(R.string.admin_server_title),
                    tint = SalomatiGreen
                )
            }
        }

        // Вкладки
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = SalomatiSurface,
            contentColor = SalomatiGreen
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selectedContentColor = SalomatiGreen,
                    unselectedContentColor = SalomatiTextSecond
                )
            }
        }

        when (selectedTab) {
            0 -> AdminStatsTab(
                users = users,
                doctors = doctors,
                pharmacies = pharmacies,
                orders = orders,
                consultations = consultations,
                medicinesCount = medicinesCount
            )
            1 -> AdminUsersTab(
                users = users,
                onUpdateRole = onUpdateUserRole
            )
            2 -> AdminModerationTab(
                doctors = doctors,
                pharmacies = pharmacies,
                onUpdateDoctorStatus = onUpdateDoctorStatus,
                onUpdatePharmacyStatus = onUpdatePharmacyStatus
            )
            3 -> AdminOrdersTab(
                orders = orders,
                onUpdateOrderStatus = onUpdateOrderStatus
            )
        }
    }

    if (showServerDialog) {
        ServerConfigDialog(
            initialApiUrl = initialApiUrl,
            initialBotToken = initialBotToken,
            initialChatId = initialChatId,
            onDismiss = { showServerDialog = false },
            onSave = { url, token, chat ->
                onSaveServerConfig(url, token, chat)
                showServerDialog = false
            },
            onTest = onTestServerIntegration
        )
    }
}

@Composable
private fun ServerConfigDialog(
    initialApiUrl: String,
    initialBotToken: String,
    initialChatId: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onTest: (String, String, String, (Boolean) -> Unit) -> Unit
) {
    var apiUrl by remember { mutableStateOf(initialApiUrl) }
    var botToken by remember { mutableStateOf(initialBotToken) }
    var chatId by remember { mutableStateOf(initialChatId) }
    var testStatus by remember { mutableStateOf<Boolean?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SalomatiSurface,
        title = {
            Text(
                text = stringResource(R.string.admin_server_title),
                color = SalomatiTextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = apiUrl,
                    onValueChange = { apiUrl = it; testStatus = null },
                    label = { Text(stringResource(R.string.admin_server_url_label), fontSize = 12.sp) },
                    placeholder = { Text(stringResource(R.string.admin_server_url_hint), fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider
                    )
                )
                OutlinedTextField(
                    value = botToken,
                    onValueChange = { botToken = it; testStatus = null },
                    label = { Text(stringResource(R.string.admin_tg_token_label), fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider
                    )
                )
                OutlinedTextField(
                    value = chatId,
                    onValueChange = { chatId = it; testStatus = null },
                    label = { Text(stringResource(R.string.admin_tg_chat_label), fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider
                    )
                )
                if (testStatus != null) {
                    Text(
                        text = if (testStatus == true) stringResource(R.string.admin_server_ok)
                        else stringResource(R.string.admin_server_fail),
                        color = if (testStatus == true) SalomatiGreen else Color(0xFFE57373),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onTest(apiUrl, botToken, chatId) { ok -> testStatus = ok }
            }) {
                Text(stringResource(R.string.admin_server_test), color = Color(0xFF4FC3F7))
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(apiUrl, botToken, chatId) },
                colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen)
            ) {
                Text(stringResource(R.string.btn_save), color = Color.White)
            }
        }
    )
}

// ─── Вкладка 1: Обзор и статистика ─────────────────────────────────────────

@Composable
private fun AdminStatsTab(
    users: List<User>,
    doctors: List<Doctor>,
    pharmacies: List<Pharmacy>,
    orders: List<Order>,
    consultations: List<Consultation>,
    medicinesCount: Int
) {
    val totalRevenue = orders.sumOf { it.totalAmount }
    val pendingDoctors = doctors.count { it.status == "pending" }
    val pendingPharmacies = pharmacies.count { it.status == "pending" }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = stringResource(R.string.admin_stats_users),
                    value = users.size.toString(),
                    icon = Icons.Default.People,
                    accent = Color(0xFF4FC3F7),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = stringResource(R.string.admin_stats_orders),
                    value = orders.size.toString(),
                    icon = Icons.Default.ShoppingBag,
                    accent = SalomatiGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = stringResource(R.string.admin_stats_revenue),
                    value = String.format(Locale.US, "%.0f", totalRevenue),
                    icon = Icons.Default.Payments,
                    accent = Color(0xFFFFB74D),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = stringResource(R.string.admin_stats_consults),
                    value = consultations.size.toString(),
                    icon = Icons.Default.MedicalServices,
                    accent = Color(0xFFBA68C8),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = stringResource(R.string.admin_stats_doctors),
                    value = doctors.size.toString(),
                    subtitle = if (pendingDoctors > 0) stringResource(R.string.admin_pending_count, pendingDoctors) else null,
                    icon = Icons.Default.LocalHospital,
                    accent = Color(0xFF4FC3F7),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = stringResource(R.string.admin_stats_pharmacies),
                    value = pharmacies.size.toString(),
                    subtitle = if (pendingPharmacies > 0) stringResource(R.string.admin_pending_count, pendingPharmacies) else null,
                    icon = Icons.Default.LocalPharmacy,
                    accent = Color(0xFF81C784),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            StatCard(
                title = stringResource(R.string.admin_stats_medicines),
                value = medicinesCount.toString(),
                icon = Icons.Default.Medication,
                accent = SalomatiGreen,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(accent.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = value,
                color = SalomatiTextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                color = SalomatiTextSecond,
                fontSize = 12.sp
            )
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = Color(0xFFFFB74D),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ─── Вкладка 2: Пользователи ────────────────────────────────────────────────

@Composable
private fun AdminUsersTab(
    users: List<User>,
    onUpdateRole: (Int, String) -> Unit
) {
    var selectedRoleFilter by remember { mutableStateOf("all") }
    val roles = listOf("all", "client", "doctor", "pharmacy", "admin")

    val filtered = remember(users, selectedRoleFilter) {
        if (selectedRoleFilter == "all") users
        else users.filter { it.role == selectedRoleFilter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(roles) { role ->
                val isSelected = selectedRoleFilter == role
                val label = when (role) {
                    "all" -> stringResource(R.string.admin_filter_all)
                    else -> roleDisplayName(role)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) SalomatiGreen else SalomatiCard)
                        .clickable { selectedRoleFilter = role }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else SalomatiTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            AdminEmptyBox()
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { user ->
                    AdminUserCard(user = user, onUpdateRole = { newRole -> onUpdateRole(user.id, newRole) })
                }
            }
        }
    }
}

@Composable
private fun AdminUserCard(
    user: User,
    onUpdateRole: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val allRoles = listOf("client", "doctor", "pharmacy", "admin")
    val roleColor = roleBadgeColor(user.role)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(roleColor.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = roleColor)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${user.firstName} ${user.lastName}".trim(),
                    color = SalomatiTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = user.phone,
                    color = SalomatiTextSecond,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .background(roleColor.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = roleDisplayName(user.role),
                        color = roleColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Box {
                OutlinedButton(
                    onClick = { expanded = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SalomatiDivider)
                ) {
                    Text(
                        text = stringResource(R.string.admin_change_role),
                        color = SalomatiTextPrimary,
                        fontSize = 12.sp
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = SalomatiTextSecond)
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.background(SalomatiSurface)
                ) {
                    allRoles.forEach { role ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = roleDisplayName(role),
                                    color = if (role == user.role) SalomatiGreen else SalomatiTextPrimary,
                                    fontWeight = if (role == user.role) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                expanded = false
                                if (role != user.role) onUpdateRole(role)
                            }
                        )
                    }
                }
            }
        }
    }
}

// ─── Вкладка 3: Модерация врачей и аптек ────────────────────────────────────

@Composable
private fun AdminModerationTab(
    doctors: List<Doctor>,
    pharmacies: List<Pharmacy>,
    onUpdateDoctorStatus: (Int, String) -> Unit,
    onUpdatePharmacyStatus: (Int, String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = врачи, 1 = аптеки

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SubTabChip(
                text = "${stringResource(R.string.admin_doctors_subtab)} (${doctors.size})",
                selected = subTab == 0,
                onClick = { subTab = 0 },
                modifier = Modifier.weight(1f)
            )
            SubTabChip(
                text = "${stringResource(R.string.admin_pharmacies_subtab)} (${pharmacies.size})",
                selected = subTab == 1,
                onClick = { subTab = 1 },
                modifier = Modifier.weight(1f)
            )
        }

        if (subTab == 0) {
            if (doctors.isEmpty()) {
                AdminEmptyBox()
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(doctors, key = { it.id }) { doc ->
                        ModerationCard(
                            title = doc.fullName,
                            subtitle = "${doc.specialtyRu} • ${doc.city}",
                            extra = "${doc.workplace} • ${doc.phone}",
                            status = doc.status,
                            onApprove = { onUpdateDoctorStatus(doc.id, "approved") },
                            onReject = { onUpdateDoctorStatus(doc.id, "rejected") }
                        )
                    }
                }
            }
        } else {
            if (pharmacies.isEmpty()) {
                AdminEmptyBox()
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(pharmacies, key = { it.id }) { ph ->
                        ModerationCard(
                            title = ph.name,
                            subtitle = "${ph.city} • ${ph.address}",
                            extra = "${ph.workingHours} • ${ph.phone}",
                            status = ph.status,
                            onApprove = { onUpdatePharmacyStatus(ph.id, "approved") },
                            onReject = { onUpdatePharmacyStatus(ph.id, "rejected") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubTabChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) SalomatiGreen else SalomatiCard)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else SalomatiTextPrimary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun ModerationCard(
    title: String,
    subtitle: String,
    extra: String,
    status: String,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    color = SalomatiTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                ModerationStatusBadge(status)
            }
            Spacer(Modifier.height(4.dp))
            Text(text = subtitle, color = SalomatiGreen, fontSize = 13.sp)
            Spacer(Modifier.height(2.dp))
            Text(text = extra, color = SalomatiTextSecond, fontSize = 12.sp)

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (status != "approved") {
                    Button(
                        onClick = onApprove,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.admin_approve), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (status != "rejected") {
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE57373)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE57373)),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.admin_reject), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModerationStatusBadge(status: String) {
    val (label, color) = when (status) {
        "approved" -> stringResource(R.string.admin_status_approved) to SalomatiGreen
        "rejected" -> stringResource(R.string.admin_status_rejected) to Color(0xFFE57373)
        else -> stringResource(R.string.admin_status_pending) to Color(0xFFFFB74D)
    }
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text = label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

// ─── Вкладка 4: Все заказы ──────────────────────────────────────────────────

@Composable
private fun AdminOrdersTab(
    orders: List<Order>,
    onUpdateOrderStatus: (Int, String) -> Unit
) {
    if (orders.isEmpty()) {
        AdminEmptyBox()
        return
    }
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    val statuses = listOf("new", "confirmed", "delivering", "completed", "cancelled")

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(orders, key = { it.id }) { order ->
            var menuExpanded by remember { mutableStateOf(false) }
            val statusColor = when (order.status) {
                "completed" -> SalomatiGreen
                "cancelled" -> Color(0xFFE57373)
                "delivering" -> Color(0xFF4FC3F7)
                "confirmed" -> Color(0xFF81C784)
                else -> Color(0xFFFFB74D)
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SalomatiCard)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Заказ #${order.id} • ${order.pharmacyName}",
                            color = SalomatiTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .background(statusColor.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = order.status,
                                color = statusColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = order.itemsSummary,
                        color = SalomatiTextSecond,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${order.deliveryAddress} • ${dateFormat.format(Date(order.createdAt))}",
                        color = SalomatiTextSecond,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${order.totalAmount} сом.",
                            color = SalomatiGreen,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Box {
                            OutlinedButton(
                                onClick = { menuExpanded = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, SalomatiDivider)
                            ) {
                                Text("Статус", color = SalomatiTextPrimary, fontSize = 12.sp)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = SalomatiTextSecond)
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier.background(SalomatiSurface)
                            ) {
                                statuses.forEach { st ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = st,
                                                color = if (st == order.status) SalomatiGreen else SalomatiTextPrimary,
                                                fontWeight = if (st == order.status) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            if (st != order.status) onUpdateOrderStatus(order.id, st)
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

// ─── Вспомогательные ────────────────────────────────────────────────────────

@Composable
private fun AdminEmptyBox() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.admin_no_items),
            color = SalomatiTextSecond,
            fontSize = 15.sp
        )
    }
}

@Composable
private fun roleDisplayName(role: String): String = when (role) {
    "doctor" -> stringResource(R.string.role_doctor)
    "pharmacy" -> stringResource(R.string.role_pharmacy)
    "admin" -> stringResource(R.string.role_admin)
    else -> stringResource(R.string.role_client)
}

private fun roleBadgeColor(role: String): Color = when (role) {
    "doctor" -> Color(0xFF4FC3F7)
    "pharmacy" -> Color(0xFF81C784)
    "admin" -> Color(0xFFFFB74D)
    else -> SalomatiGreen
}
