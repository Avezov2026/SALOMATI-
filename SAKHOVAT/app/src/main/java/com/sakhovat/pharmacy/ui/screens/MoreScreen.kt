package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Раздел «Ещё» — все разделы платформы, настройки и информация.
 * Современный вид: hero-карточка профиля, группы пунктов в карточках.
 */
@Composable
fun MoreScreen(
    isLoggedIn: Boolean,
    userRole: String? = null,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    uiSize: UiSize = UiSize.STANDARD,
    onUiSizeChange: (UiSize) -> Unit = {},
    onNavigate: (String) -> Unit
) {
    var showAboutDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showUiSizeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item { MoreHeader() }

        item {
            if (!isLoggedIn) {
                AuthPromptCard(onNavigate = onNavigate)
            } else {
                LoggedInCard(onNavigate = onNavigate)
            }
        }

        // Кабинеты по ролям
        if (isLoggedIn && userRole in listOf("pharmacy", "doctor", "admin")) {
            item {
                SectionLabel(stringResource(R.string.more_section_cabinets))
                MoreGroup {
                    if (userRole == "pharmacy" || userRole == "admin") {
                        MoreItem(
                            icon = Icons.Rounded.Store,
                            label = stringResource(R.string.pharmacy_cabinet_title),
                            iconColor = Color(0xFF22C55E),
                            onClick = { onNavigate("pharmacy_cabinet") }
                        )
                    }
                    if (userRole == "doctor" || userRole == "admin") {
                        MoreItem(
                            icon = Icons.Rounded.MedicalServices,
                            label = stringResource(R.string.doctor_cabinet_title),
                            iconColor = Color(0xFF0EA5E9),
                            onClick = { onNavigate("doctor_cabinet") }
                        )
                    }
                    if (userRole == "admin") {
                        MoreItem(
                            icon = Icons.Rounded.AdminPanelSettings,
                            label = stringResource(R.string.admin_cabinet_title),
                            iconColor = Color(0xFFF59E0B),
                            joinBottom = false,
                            onClick = { onNavigate("admin_cabinet") }
                        )
                    }
                }
            }
        }

        // Экстренная помощь — всегда сверху
        item {
            SectionLabel(stringResource(R.string.more_section_emergency))
            MoreGroup {
                MoreItem(
                    icon = Icons.Rounded.HealthAndSafety,
                    label = stringResource(R.string.more_first_aid),
                    iconColor = Color(0xFFEF4444),
                    joinBottom = false
                ) { onNavigate("first_aid") }
            }
        }

        // Основные разделы
        item {
            SectionLabel(stringResource(R.string.more_section_services))
            MoreGroup {
                MoreItem(Icons.Rounded.LocalPharmacy, stringResource(R.string.more_pharmacies), Color(0xFF0EA5E9)) { onNavigate("pharmacies") }
                MoreItem(Icons.Rounded.MedicalServices, stringResource(R.string.more_doctors), SalomatiGreen) { onNavigate("doctors") }
                MoreItem(Icons.Rounded.LocalHospital, stringResource(R.string.more_hospitals), Color(0xFFA855F7), joinBottom = false) { onNavigate("hospitals") }
            }
        }

        // Личный раздел
        item {
            SectionLabel(stringResource(R.string.more_section_personal))
            MoreGroup {
                MoreItem(Icons.Rounded.FavoriteBorder, stringResource(R.string.more_favorites), Color(0xFFF43F5E)) { onNavigate("favorites") }
                MoreItem(Icons.AutoMirrored.Rounded.ReceiptLong, stringResource(R.string.more_orders), Color(0xFFF59E0B)) { onNavigate("orders") }
                MoreItem(Icons.Rounded.CalendarMonth, stringResource(R.string.more_consultations), Color(0xFF0EA5E9)) { onNavigate("consultations") }
                MoreItem(Icons.Rounded.Person, stringResource(R.string.more_profile), SalomatiGreen, joinBottom = false) { onNavigate("profile") }
            }
        }

        // Настройки и информация
        item {
            SectionLabel(stringResource(R.string.more_section_other))
            MoreGroup {
                MoreItem(Icons.Rounded.DarkMode, stringResource(R.string.more_theme), SalomatiGreen) { showThemeDialog = true }
                MoreItem(Icons.Rounded.FormatSize, stringResource(R.string.more_ui_size), Color(0xFF8B5CF6)) { showUiSizeDialog = true }
                MoreItem(Icons.Rounded.Language, stringResource(R.string.more_language), Color(0xFF0EA5E9)) { onNavigate("language") }
                MoreItem(Icons.Rounded.Settings, stringResource(R.string.more_settings), SalomatiTextSecond) { onNavigate("settings") }
                MoreItem(Icons.Rounded.Info, stringResource(R.string.more_about), SalomatiTextSecond, joinBottom = false) { showAboutDialog = true }
            }
        }

        item {
            Spacer(Modifier.height(20.dp))
            Text(
                text = "SALOMATI v1.0.0",
                color = SalomatiTextSecond.copy(alpha = 0.7f),
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = SalomatiSurface,
            shape = RoundedCornerShape(26.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            Brush.linearGradient(listOf(SalomatiGreenDark, SalomatiGreen)),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.LocalPharmacy,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.about_title),
                    color = SalomatiTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.about_version),
                        color = SalomatiGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.about_description),
                        color = SalomatiTextSecond,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAboutDialog = false },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen)
                ) {
                    Text(stringResource(R.string.btn_close), color = Color.White)
                }
            }
        )
    }

    if (showThemeDialog) {
        ThemeDialog(
            current = themeMode,
            onSelect = {
                onThemeModeChange(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showUiSizeDialog) {
        UiSizeDialog(
            current = uiSize,
            onSelect = {
                onUiSizeChange(it)
                showUiSizeDialog = false
            },
            onDismiss = { showUiSizeDialog = false }
        )
    }
}

// ─── Шапка ────────────────────────────────────────────────────

@Composable
private fun MoreHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 14.dp)
    ) {
        Text(
            text = stringResource(R.string.more_title),
            color = SalomatiTextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = stringResource(R.string.more_subtitle),
            color = SalomatiTextSecond,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun ThemeDialog(
    current: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        Triple(ThemeMode.LIGHT, R.string.theme_light, Icons.Rounded.LightMode),
        Triple(ThemeMode.DARK, R.string.theme_dark, Icons.Rounded.DarkMode),
        Triple(ThemeMode.SYSTEM, R.string.theme_system, Icons.Rounded.SettingsBrightness)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SalomatiSurface,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = stringResource(R.string.theme_dialog_title),
                color = SalomatiTextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (mode, labelRes, icon) ->
                    val isSelected = current == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) SalomatiCardAlt else SalomatiCard)
                            .clickable { onSelect(mode) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(
                                    if (isSelected) SalomatiGreen.copy(alpha = 0.16f) else SalomatiCardAlt,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) SalomatiGreen else SalomatiTextSecond,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(labelRes),
                            color = if (isSelected) SalomatiGreen else SalomatiTextPrimary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SalomatiGreen,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_close), color = SalomatiGreen)
            }
        }
    )
}

@Composable
private fun UiSizeDialog(
    current: UiSize,
    onSelect: (UiSize) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        Triple(UiSize.STANDARD, R.string.ui_size_standard, R.string.ui_size_standard_desc),
        Triple(UiSize.COMFORTABLE, R.string.ui_size_comfortable, R.string.ui_size_comfortable_desc),
        Triple(UiSize.LARGE, R.string.ui_size_large, R.string.ui_size_large_desc)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SalomatiSurface,
        shape = RoundedCornerShape(26.dp),
        title = {
            Column {
                Text(
                    text = stringResource(R.string.ui_size_dialog_title),
                    color = SalomatiTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.more_ui_size),
                    color = SalomatiTextSecond,
                    fontSize = 12.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (size, labelRes, descRes) ->
                    val isSelected = current == size
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) SalomatiCardAlt else SalomatiCard)
                            .clickable { onSelect(size) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(
                                    if (isSelected) SalomatiGreen.copy(alpha = 0.16f) else SalomatiCardAlt,
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Aa",
                                color = if (isSelected) SalomatiGreen else SalomatiTextPrimary,
                                fontSize = (11f * size.scale).sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(labelRes),
                                color = if (isSelected) SalomatiGreen else SalomatiTextPrimary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 15.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(descRes),
                                color = SalomatiTextSecond,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                        if (isSelected) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SalomatiGreen,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_close), color = SalomatiGreen)
            }
        }
    )
}

// ─── Блок профиля ─────────────────────────────────────────────
@Composable
private fun AuthPromptCard(onNavigate: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(SalomatiGreenDark, SalomatiGreen)))
            .padding(20.dp)
    ) {
        Box(
            modifier = Modifier
                .size(170.dp)
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = (-70).dp)
                .background(Color.White.copy(alpha = 0.08f), CircleShape)
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(Color.White.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Person,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.more_login_title),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.more_login_subtitle),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { onNavigate("auth_login") },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = SalomatiGreenDark
                    )
                ) {
                    Text(
                        stringResource(R.string.auth_btn_login),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Button(
                    onClick = { onNavigate("auth_register") },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        stringResource(R.string.auth_btn_register),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun LoggedInCard(onNavigate: (String) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable { onNavigate("profile") },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(Brush.linearGradient(listOf(SalomatiGreenDark, SalomatiGreen)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Person,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(27.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.more_my_profile),
                    color = SalomatiTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(R.string.more_tap_to_view),
                    color = SalomatiTextSecond,
                    fontSize = 12.sp
                )
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = SalomatiTextSecond,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ─── Группы и пункты ──────────────────────────────────────────

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = SalomatiTextSecond,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun MoreGroup(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp), content = content)
    }
}

@Composable
private fun MoreItem(
    icon: ImageVector,
    label: String,
    iconColor: Color,
    joinBottom: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(iconColor.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = SalomatiTextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = SalomatiTextSecond,
            modifier = Modifier.size(19.dp)
        )
    }
    if (joinBottom) {
        HorizontalDivider(
            modifier = Modifier.padding(start = 62.dp, end = 12.dp),
            color = SalomatiDivider
        )
    } else {
        Spacer(Modifier.height(4.dp))
    }
}
