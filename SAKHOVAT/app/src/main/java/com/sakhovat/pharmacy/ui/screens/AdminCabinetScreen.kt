package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.sakhovat.pharmacy.ui.AdminNotification
import com.sakhovat.pharmacy.ui.SalomatiViewModel.AdminRemoteUser
import com.sakhovat.pharmacy.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Административная панель SALOMATI (Этап 12).
 * Статистика, пользователи, модерация, заказы и уведомления.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCabinetScreen(
    users: List<User>,
    remoteUsers: List<AdminRemoteUser> = emptyList(),
    remoteDoctors: List<Doctor>? = null,
    remotePharmacies: List<Pharmacy>? = null,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    doctors: List<Doctor>,
    pharmacies: List<Pharmacy>,
    orders: List<Order>,
    consultations: List<Consultation>,
    medicinesCount: Int,
    notifications: List<AdminNotification>,
    unreadCount: Int,
    onBackClick: () -> Unit,
    onUpdateUserRole: (userId: Int, newRole: String) -> Unit,
    onUpdateDoctorStatus: (doctorId: Int, newStatus: String) -> Unit,
    onUpdatePharmacyStatus: (pharmacyId: Int, newStatus: String) -> Unit,
    onUpdateRemoteUserStatus: (userId: Int, newStatus: String) -> Unit = { _, _ -> },
    onDeleteRemoteUser: (userId: Int) -> Unit = {},
    onDeleteLocalUser: (userId: Int) -> Unit = {},
    onUpdateOrderStatus: (orderId: Int, newStatus: String) -> Unit,
    onRefreshNotifications: () -> Unit = {},
    initialApiUrl: String = "",
    initialBotToken: String = "",
    initialChatId: String = "",
    onSaveServerConfig: (baseUrl: String, botToken: String, chatId: String) -> Unit = { _, _, _ -> },
    onTestServerIntegration: (baseUrl: String, botToken: String, chatId: String, onResult: (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    showBackButton: Boolean = true,
    onLogout: (() -> Unit)? = null
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showServerDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    val adminDoctors = remoteDoctors ?: doctors
    val adminPharmacies = remotePharmacies ?: pharmacies
    val usersCount = if (remoteUsers.isNotEmpty()) remoteUsers.size else users.size
    val handleDoctorStatus: (Int, String) -> Unit = { id, newStatus ->
        if (remoteDoctors != null) onUpdateRemoteUserStatus(id, newStatus)
        else onUpdateDoctorStatus(id, newStatus)
    }
    val handlePharmacyStatus: (Int, String) -> Unit = { id, newStatus ->
        if (remotePharmacies != null) onUpdateRemoteUserStatus(id, newStatus)
        else onUpdatePharmacyStatus(id, newStatus)
    }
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
        CabinetTopBar(
            title = stringResource(R.string.admin_cabinet_title),
            subtitle = "Панель управления",
            onBackClick = onBackClick,
            showBackButton = showBackButton,
            onLogout = onLogout,
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AdminTopBarButton(
                        icon = if (unreadCount > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                        contentDescription = stringResource(R.string.notifications_title),
                        tint = if (unreadCount > 0) SalomatiGreen else SalomatiTextPrimary,
                        badgeCount = unreadCount,
                        onClick = {
                            onRefreshNotifications()
                            showNotificationsDialog = true
                        }
                    )
                    AdminTopBarButton(
                        icon = Icons.Rounded.CloudSync,
                        contentDescription = stringResource(R.string.admin_server_title),
                        tint = SalomatiGreen,
                        onClick = { showServerDialog = true }
                    )
                }
            }
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 2.dp)
        ) {
            items(tabs.size) { index ->
                val selected = selectedTab == index
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) SalomatiGreen else SalomatiCard,
                    onClick = { selectedTab = index }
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

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (selectedTab) {
                0 -> AdminStatsTab(
                    usersCount = usersCount,
                    doctors = adminDoctors,
                    pharmacies = adminPharmacies,
                    orders = orders,
                    consultations = consultations,
                    medicinesCount = medicinesCount
                )
                1 -> AdminUsersTab(
                    users = users,
                    remoteUsers = remoteUsers,
                    onUpdateRole = onUpdateUserRole,
                    onUpdateRemoteUserStatus = onUpdateRemoteUserStatus,
                    onDeleteRemoteUser = onDeleteRemoteUser,
                    onDeleteLocalUser = onDeleteLocalUser
                )
                2 -> AdminModerationTab(
                    doctors = adminDoctors,
                    pharmacies = adminPharmacies,
                    onUpdateDoctorStatus = handleDoctorStatus,
                    onUpdatePharmacyStatus = handlePharmacyStatus
                )
                3 -> AdminOrdersTab(
                    orders = orders,
                    onUpdateOrderStatus = onUpdateOrderStatus
                )
            }
        }
    }

    if (showNotificationsDialog) {
        AdminNotificationsDialog(
            notifications = notifications,
            unreadCount = unreadCount,
            onDismiss = {
                // Всё, что администратор увидел в открытом диалоге,
                // считаем просмотренным — бейдж снова появится только
                // при следующем новом событии.
                onRefreshNotifications()
                showNotificationsDialog = false
            }
        )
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

// ─── Кнопка верхней панели администратора ─────────────────────

@Composable
private fun AdminTopBarButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Box(contentAlignment = Alignment.Center) {
        Surface(
            shape = CircleShape,
            color = SalomatiSurface,
            shadowElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp,
            onClick = onClick
        ) {
            Box(
                modifier = Modifier.size(42.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .background(SalomatiError, CircleShape)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ─── Диалог уведомлений администратора ────────────────────────

@Composable
private fun AdminNotificationsDialog(
    notifications: List<AdminNotification>,
    unreadCount: Int,
    onDismiss: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SalomatiSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = SalomatiGreen,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.notifications_title),
                    color = SalomatiTextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (unreadCount > 0) {
                    StatusPill(text = unreadCount.toString(), color = SalomatiGreen)
                }
            }
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 460.dp)
            ) {
                if (notifications.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = SalomatiTextSecond,
                            modifier = Modifier.size(42.dp)
                        )
                        Text(
                            text = "Пока нет уведомлений",
                            color = SalomatiTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Здесь появятся действия пользователей, заказы, записи и заявки",
                            color = SalomatiTextSecond,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 4.dp)
                    ) {
                        items(notifications.size) { index ->
                            val notification = notifications[index]
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                                shape = RoundedCornerShape(18.dp),
                                elevation = CardDefaults.cardElevation(
                                    defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                                )
                            ) {
                                Row(modifier = Modifier.padding(12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(
                                                if (notification.isRead) SalomatiCardAlt
                                                else SalomatiGreen.copy(alpha = 0.14f),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (notification.isRead) Icons.Rounded.NotificationsNone else Icons.Rounded.NotificationsActive,
                                            contentDescription = null,
                                            tint = if (notification.isRead) SalomatiTextSecond else SalomatiGreen,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    Spacer(Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = notification.title,
                                            color = SalomatiTextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = notification.message,
                                            color = SalomatiTextSecond,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            StatusPill(
                                                text = if (notification.isRead) "Прочитано" else "Новое",
                                                color = if (notification.isRead) SalomatiTextSecond else SalomatiGreen
                                            )
                                            if (notification.createdAt > 0) {
                                                Text(
                                                    text = dateFormat.format(Date(notification.createdAt)),
                                                    color = SalomatiTextSecond,
                                                    fontSize = 10.sp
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.btn_close),
                    color = SalomatiGreen,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

// ─── Диалог настройки сервера ─────────────────────────────────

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
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = stringResource(R.string.admin_server_title),
                color = SalomatiTextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogField(
                    value = apiUrl,
                    onValueChange = { apiUrl = it; testStatus = null },
                    label = stringResource(R.string.admin_server_url_label)
                )
                DialogField(
                    value = botToken,
                    onValueChange = { botToken = it; testStatus = null },
                    label = stringResource(R.string.admin_tg_token_label)
                )
                DialogField(
                    value = chatId,
                    onValueChange = { chatId = it; testStatus = null },
                    label = stringResource(R.string.admin_tg_chat_label)
                )
                if (testStatus != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (testStatus == true) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (testStatus == true) SalomatiGreen else Color(0xFFEF4444),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (testStatus == true) stringResource(R.string.admin_server_ok)
                            else stringResource(R.string.admin_server_fail),
                            color = if (testStatus == true) SalomatiGreen else Color(0xFFEF4444),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onTest(apiUrl, botToken, chatId) { ok -> testStatus = ok }
            }) {
                Text(stringResource(R.string.admin_server_test), color = SalomatiGreen)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(apiUrl, botToken, chatId) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen)
            ) {
                Text(stringResource(R.string.btn_save), color = Color.White)
            }
        }
    )
}

// ─── Вкладка 1: Обзор и статистика ────────────────────────────

@Composable
private fun AdminStatsTab(
    usersCount: Int,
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
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RevenueCard(total = totalRevenue, ordersCount = orders.size)
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = stringResource(R.string.admin_stats_users),
                    value = usersCount.toString(),
                    icon = Icons.Rounded.People,
                    accent = Color(0xFF0EA5E9),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = stringResource(R.string.admin_stats_orders),
                    value = orders.size.toString(),
                    icon = Icons.Rounded.ShoppingBag,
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
                    title = stringResource(R.string.admin_stats_doctors),
                    value = doctors.size.toString(),
                    subtitle = if (pendingDoctors > 0) stringResource(R.string.admin_pending_count, pendingDoctors) else null,
                    icon = Icons.Rounded.LocalHospital,
                    accent = Color(0xFF8B5CF6),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = stringResource(R.string.admin_stats_pharmacies),
                    value = pharmacies.size.toString(),
                    subtitle = if (pendingPharmacies > 0) stringResource(R.string.admin_pending_count, pendingPharmacies) else null,
                    icon = Icons.Rounded.LocalPharmacy,
                    accent = Color(0xFF14B8A6),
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
                    title = stringResource(R.string.admin_stats_consults),
                    value = consultations.size.toString(),
                    icon = Icons.Rounded.MedicalServices,
                    accent = Color(0xFFF59E0B),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = stringResource(R.string.admin_stats_medicines),
                    value = medicinesCount.toString(),
                    icon = Icons.Rounded.Medication,
                    accent = Color(0xFFEC4899),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RevenueCard(total: Double, ordersCount: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(SalomatiGreenDark, SalomatiGreen)))
            .padding(20.dp)
    ) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .align(Alignment.TopEnd)
                .offset(x = 50.dp, y = (-60).dp)
                .background(Color.White.copy(alpha = 0.10f), CircleShape)
        )

        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color.White.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.admin_stats_revenue),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "${"%.2f".format(total)} ${stringResource(R.string.catalog_somoni)}",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = "по $ordersCount заказам",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp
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
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(accent.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = value,
                color = SalomatiTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                color = SalomatiTextSecond,
                fontSize = 11.sp,
                lineHeight = 14.sp
            )
            if (subtitle != null) {
                Spacer(Modifier.height(5.dp))
                StatusPill(text = subtitle, color = Color(0xFFF59E0B))
            }
        }
    }
}

// ─── Вкладка 2: Пользователи ──────────────────────────────────

@Composable
private fun AdminUsersTab(
    users: List<User>,
    remoteUsers: List<AdminRemoteUser>,
    onUpdateRole: (Int, String) -> Unit,
    onUpdateRemoteUserStatus: (Int, String) -> Unit,
    onDeleteRemoteUser: (Int) -> Unit,
    onDeleteLocalUser: (Int) -> Unit
) {
    var selectedRoleFilter by remember { mutableStateOf("all") }
    var pendingDeleteName by remember { mutableStateOf<String?>(null) }
    var pendingDeleteAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val roles = listOf("all", "client", "doctor", "pharmacy", "admin")

    val requestDelete: (String, () -> Unit) -> Unit = { displayName, action ->
        pendingDeleteName = displayName
        pendingDeleteAction = action
    }

    val filteredRemote = remember(remoteUsers, selectedRoleFilter) {
        if (selectedRoleFilter == "all") remoteUsers
        else remoteUsers.filter { it.role == selectedRoleFilter }
    }

    val filtered = remember(users, selectedRoleFilter) {
        if (selectedRoleFilter == "all") users
        else users.filter { it.role == selectedRoleFilter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(roles.size) { index ->
                val role = roles[index]
                val isSelected = selectedRoleFilter == role
                val label = when (role) {
                    "all" -> stringResource(R.string.admin_filter_all)
                    else -> roleDisplayName(role)
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) SalomatiGreen else SalomatiCard,
                    onClick = { selectedRoleFilter = role }
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else SalomatiTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (filteredRemote.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredRemote, key = { "remote-${it.id}" }) { user ->
                    AdminRemoteUserCard(
                        user = user,
                        onUpdateStatus = { newStatus ->
                            onUpdateRemoteUserStatus(user.id, newStatus)
                        },
                        onDeleteClient = if (user.role == "client") {
                            {
                                requestDelete(
                                    "${user.firstName} ${user.lastName}".trim()
                                        .ifBlank { user.phone }
                                ) { onDeleteRemoteUser(user.id) }
                            }
                        } else {
                            null
                        }
                    )
                }
            }
        } else if (filtered.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { "local-${it.id}" }) { user ->
                    AdminUserCard(
                        user = user,
                        onUpdateRole = { newRole -> onUpdateRole(user.id, newRole) },
                        onDeleteClient = if (user.role == "client") {
                            {
                                requestDelete(
                                    "${user.firstName} ${user.lastName}".trim()
                                        .ifBlank { user.phone }
                                ) { onDeleteLocalUser(user.id) }
                            }
                        } else {
                            null
                        }
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize()) {
                        AdminEmptyBox()
                    }
                }
            }
        }
    }

    val deleteName = pendingDeleteName
    if (deleteName != null && pendingDeleteAction != null) {
        AlertDialog(
            onDismissRequest = {
                pendingDeleteName = null
                pendingDeleteAction = null
            },
            containerColor = SalomatiSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = stringResource(R.string.admin_delete_client_title),
                    color = SalomatiTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.admin_delete_client_confirm,
                        deleteName
                    ),
                    color = SalomatiTextSecond,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingDeleteName = null
                        pendingDeleteAction = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.btn_cancel),
                        color = SalomatiTextSecond
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteAction?.invoke()
                        pendingDeleteName = null
                        pendingDeleteAction = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SalomatiError,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = stringResource(R.string.admin_delete),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@Composable
private fun UserAvatar(firstName: String, role: String) {
    val color = roleBadgeColor(role)
    Box(
        modifier = Modifier
            .size(46.dp)
            .background(color.copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = firstName.trim().take(1).uppercase().ifBlank { "?" },
            color = color,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AdminUserCard(
    user: User,
    onUpdateRole: (String) -> Unit,
    onDeleteClient: (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val roles = listOf("client", "doctor", "pharmacy", "admin")
    val roleColor = roleBadgeColor(user.role)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(firstName = user.firstName, role = user.role)

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${user.firstName} ${user.lastName}".trim(),
                    color = SalomatiTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = user.phone,
                    color = SalomatiTextSecond,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(6.dp))
                StatusPill(text = roleDisplayName(user.role), color = roleColor)
                if (user.role == "client" && onDeleteClient != null) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onDeleteClient,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SalomatiError.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = SalomatiError,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.admin_delete_client),
                            color = SalomatiError,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Box {
                IconButton(onClick = { expanded = true }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Изменить роль",
                        tint = SalomatiTextSecond,
                        modifier = Modifier.size(19.dp)
                    )
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.background(SalomatiSurface)
                ) {
                    roles.forEach { role ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = roleDisplayName(role),
                                    color = if (role == user.role) SalomatiGreen else SalomatiTextPrimary
                                )
                            },
                            onClick = {
                                onUpdateRole(role)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRemoteUserCard(
    user: AdminRemoteUser,
    onUpdateStatus: (String) -> Unit,
    onDeleteClient: (() -> Unit)? = null
) {
    val roleColor = roleBadgeColor(user.role)
    val statusLabel = when (user.status) {
        "approved" -> stringResource(R.string.admin_status_approved)
        "rejected" -> stringResource(R.string.admin_status_rejected)
        else -> stringResource(R.string.admin_status_pending)
    }
    val statusColor = when (user.status) {
        "approved" -> SalomatiGreen
        "rejected" -> SalomatiError
        else -> Color(0xFFF59E0B)
    }
    val canModerate = user.role == "doctor" || user.role == "pharmacy"

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            UserAvatar(firstName = user.firstName, role = user.role)

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${user.firstName} ${user.lastName}".trim(),
                    color = SalomatiTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(text = user.phone, color = SalomatiTextSecond, fontSize = 12.sp)
                if (user.email.isNotBlank()) {
                    Text(text = user.email, color = SalomatiTextSecond, fontSize = 12.sp)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(text = roleDisplayName(user.role), color = roleColor)
                    StatusPill(text = statusLabel, color = statusColor)
                }
                if (canModerate) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (user.status != "approved") {
                            Button(
                                onClick = { onUpdateStatus("approved") },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SalomatiGreen,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(
                                    horizontal = 12.dp,
                                    vertical = 6.dp
                                ),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.admin_approve),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (user.status != "rejected") {
                            OutlinedButton(
                                onClick = { onUpdateStatus("rejected") },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(
                                    horizontal = 12.dp,
                                    vertical = 6.dp
                                ),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.admin_reject),
                                    color = SalomatiError,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                if (user.role == "client" && onDeleteClient != null) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onDeleteClient,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SalomatiError.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = SalomatiError,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.admin_delete_client),
                            color = SalomatiError,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "Регистрация: ${user.createdAt}",
                    color = SalomatiTextSecond,
                    fontSize = 11.sp
                )
            }
        }
    }
}

// ─── Вкладка 3: Модерация врачей и аптек ──────────────────────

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
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SalomatiCard)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item {
                        Box(modifier = Modifier.fillParentMaxSize()) {
                            AdminEmptyBox()
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(doctors, key = { it.id }) { doc ->
                        ModerationCard(
                            icon = Icons.Rounded.MedicalServices,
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
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item {
                        Box(modifier = Modifier.fillParentMaxSize()) {
                            AdminEmptyBox()
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(pharmacies, key = { it.id }) { ph ->
                        ModerationCard(
                            icon = Icons.Rounded.LocalPharmacy,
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
            .background(if (selected) SalomatiGreen else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else SalomatiTextSecond,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ModerationCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    extra: String,
    status: String,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(SalomatiGreen.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = SalomatiGreen, modifier = Modifier.size(20.dp))
                }

                Spacer(Modifier.width(10.dp))

                Text(
                    text = title,
                    color = SalomatiTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.width(8.dp))
                ModerationStatusBadge(status)
            }

            Spacer(Modifier.height(8.dp))
            Text(text = subtitle, color = SalomatiGreen, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(
                text = extra,
                color = SalomatiTextSecond,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (status != "approved") {
                    Button(
                        onClick = onApprove,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.admin_approve), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (status != "rejected") {
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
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
        "rejected" -> stringResource(R.string.admin_status_rejected) to Color(0xFFEF4444)
        else -> stringResource(R.string.admin_status_pending) to Color(0xFFF59E0B)
    }
    StatusPill(text = label, color = color)
}

// ─── Вкладка 4: Все заказы ────────────────────────────────────

@Composable
private fun AdminOrdersTab(
    orders: List<Order>,
    onUpdateOrderStatus: (Int, String) -> Unit
) {
    if (orders.isEmpty()) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Box(modifier = Modifier.fillParentMaxSize()) {
                    AdminEmptyBox()
                }
            }
        }
        return
    }
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    val statuses = listOf("new", "confirmed", "assembling", "ready", "delivering", "completed", "cancelled")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(orders, key = { it.id }) { order ->
            var menuExpanded by remember { mutableStateOf(false) }
            val statusColor = when (order.status) {
                "completed", "ready" -> Color(0xFF16A34A)
                "cancelled" -> Color(0xFFEF4444)
                "delivering" -> Color(0xFF0EA5E9)
                "confirmed", "assembling" -> Color(0xFF14B8A6)
                else -> Color(0xFFF59E0B)
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Заказ #${if (order.serverId > 0) order.serverId else order.id}",
                            color = SalomatiTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(text = order.status, color = statusColor)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = order.pharmacyName,
                        color = SalomatiGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    HorizontalDivider(
                        color = SalomatiDivider,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${"%.2f".format(order.totalAmount)} ${stringResource(R.string.catalog_somoni)}",
                            color = SalomatiGreen,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Box {
                            OutlinedButton(
                                onClick = { menuExpanded = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, SalomatiDivider)
                            ) {
                                Text("Статус", color = SalomatiTextPrimary, fontSize = 11.sp)
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = SalomatiTextSecond, modifier = Modifier.size(16.dp))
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

// ─── Вспомогательные ──────────────────────────────────────────

@Composable
private fun AdminEmptyState(icon: ImageVector, title: String, subtitle: String) {
    CabinetEmptyState(icon = icon, title = title, subtitle = subtitle)
}

@Composable
private fun AdminEmptyBox() {
    AdminEmptyState(
        icon = Icons.Rounded.Inbox,
        title = stringResource(R.string.admin_no_items),
        subtitle = "Новые заявки и записи появятся здесь"
    )
}

@Composable
private fun roleDisplayName(role: String): String = when (role) {
    "doctor" -> stringResource(R.string.role_doctor)
    "pharmacy" -> stringResource(R.string.role_pharmacy)
    "admin" -> stringResource(R.string.role_admin)
    else -> stringResource(R.string.role_client)
}

@Composable
private fun roleBadgeColor(role: String): Color = when (role) {
    "doctor" -> Color(0xFF0EA5E9)
    "pharmacy" -> Color(0xFF14B8A6)
    "admin" -> Color(0xFFF59E0B)
    else -> SalomatiGreen
}
