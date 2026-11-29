package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
 * Раздел «Ещё» — содержит ссылки на все разделы платформы и диалог «О приложении».
 */
@Composable
fun MoreScreen(
    isLoggedIn: Boolean,
    userRole: String? = null,
    onNavigate: (String) -> Unit
) {
    var showAboutDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
    ) {
        item {
            Text(
                text = stringResource(R.string.more_title),
                color = SalomatiTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
            )
        }

        // Блок авторизации / профиля
        item {
            if (!isLoggedIn) {
                AuthPromptCard(onNavigate = onNavigate)
            } else {
                LoggedInCard(onNavigate = onNavigate)
            }
            Spacer(Modifier.height(16.dp))
        }

        // Кабинеты по ролям
        if (isLoggedIn && userRole in listOf("pharmacy", "doctor", "admin")) {
            item {
                if (userRole == "pharmacy" || userRole == "admin") {
                    MoreItem(Icons.Default.Store, stringResource(R.string.pharmacy_cabinet_title), Color(0xFF81C784)) {
                        onNavigate("pharmacy_cabinet")
                    }
                }
                if (userRole == "doctor" || userRole == "admin") {
                    MoreItem(Icons.Default.MedicalServices, stringResource(R.string.doctor_cabinet_title), Color(0xFF4FC3F7)) {
                        onNavigate("doctor_cabinet")
                    }
                }
                if (userRole == "admin") {
                    MoreItem(Icons.Default.AdminPanelSettings, stringResource(R.string.admin_cabinet_title), Color(0xFFFFB74D)) {
                        onNavigate("admin_cabinet")
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        // Основные разделы
        item {
            SectionLabel(stringResource(R.string.more_section_services))
            MoreItem(Icons.Default.LocalPharmacy, stringResource(R.string.more_pharmacies), Color(0xFF4FC3F7)) { onNavigate("pharmacies") }
            MoreItem(Icons.Default.MedicalServices, stringResource(R.string.more_doctors), SalomatiGreen) { onNavigate("doctors") }
            MoreItem(Icons.Default.LocalHospital, stringResource(R.string.more_hospitals), Color(0xFFCE93D8)) { onNavigate("hospitals") }
            Spacer(Modifier.height(8.dp))
        }

        // Личный раздел
        item {
            SectionLabel(stringResource(R.string.more_section_personal))
            MoreItem(Icons.Default.FavoriteBorder, stringResource(R.string.more_favorites), Color(0xFFF48FB1)) { onNavigate("favorites") }
            MoreItem(Icons.Default.Receipt, stringResource(R.string.more_orders), Color(0xFFFFCC80)) { onNavigate("orders") }
            MoreItem(Icons.Default.CalendarMonth, stringResource(R.string.more_consultations), Color(0xFF4FC3F7)) { onNavigate("consultations") }
            MoreItem(Icons.Default.Person, stringResource(R.string.more_profile), SalomatiGreen) { onNavigate("profile") }
            Spacer(Modifier.height(8.dp))
        }

        // Настройки и информация
        item {
            SectionLabel(stringResource(R.string.more_section_other))
            MoreItem(Icons.Default.Language, stringResource(R.string.more_language), Color(0xFF4FC3F7)) { onNavigate("language") }
            MoreItem(Icons.Default.Settings, stringResource(R.string.more_settings), SalomatiTextSecond) { onNavigate("settings") }
            MoreItem(Icons.Default.Info, stringResource(R.string.more_about), SalomatiTextSecond) { showAboutDialog = true }
            Spacer(Modifier.height(24.dp))
        }

        // Версия приложения
        item {
            Text(
                text = "SALOMATI v1.0.0",
                color = SalomatiTextSecond,
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                textAlign = TextAlign.Center
            )
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = SalomatiSurface,
            icon = {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(SalomatiGreen.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.LocalPharmacy, contentDescription = null, tint = SalomatiGreen, modifier = Modifier.size(28.dp))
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
                    colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen)
                ) {
                    Text(stringResource(R.string.btn_close), color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun AuthPromptCard(onNavigate: (String) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCardAlt)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("👤", fontSize = 32.sp)
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.more_login_title),
                color = SalomatiTextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.more_login_subtitle),
                color = SalomatiTextSecond,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onNavigate("auth_login") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SalomatiGreen)
                ) {
                    Text(stringResource(R.string.auth_btn_login))
                }
                Button(
                    onClick = { onNavigate("auth_register") },
                    colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen)
                ) {
                    Text(stringResource(R.string.auth_btn_register), color = Color.White)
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCardAlt)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .background(SalomatiGreen.copy(0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, null, tint = SalomatiGreen, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.more_my_profile), color = SalomatiTextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(stringResource(R.string.more_tap_to_view), color = SalomatiTextSecond, fontSize = 12.sp)
            }
            Icon(Icons.Default.ChevronRight, null, tint = SalomatiTextSecond)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = SalomatiTextSecond,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}

@Composable
private fun MoreItem(
    icon: ImageVector,
    label: String,
    iconColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(iconColor.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(label, color = SalomatiTextPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SalomatiTextSecond, modifier = Modifier.size(18.dp))
    }
    HorizontalDivider(
        modifier = Modifier.padding(start = 72.dp, end = 20.dp),
        color = SalomatiDivider
    )
}
