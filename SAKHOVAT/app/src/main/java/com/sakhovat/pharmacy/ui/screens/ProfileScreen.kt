package com.sakhovat.pharmacy.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.User
import com.sakhovat.pharmacy.ui.theme.*
import java.io.File
import java.io.FileOutputStream

/**
 * Личный кабинет пользователя (Клиента, Врача, Аптеки или Администратора).
 * Включает: аватар, ФИО, телефон, email, статус аккаунта, переключение языка,
 * быстрый доступ к заказам, консультациям, избранному и выход из системы.
 */
@Composable
fun ProfileScreen(
    user: User,
    favoritesCount: Int,
    cartCount: Int,
    onLanguageClick: () -> Unit,
    onOrdersClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onConsultationsClick: () -> Unit,
    onAccountSettingsClick: () -> Unit,
    onPharmacyCabinetClick: () -> Unit = {},
    onDoctorCabinetClick: () -> Unit = {},
    onAdminCabinetClick: () -> Unit = {},
    onUpdatePhoto: (String?) -> Unit,
    onLogout: () -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current

    val photoBitmap = remember(user.photoUri) {
        user.photoUri?.let { path ->
            BitmapFactory.decodeFile(path)?.asImageBitmap()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val photoFile = File(context.filesDir, "profile_${user.id}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(photoFile).use { output ->
                        input.copyTo(output)
                    }
                }
                if (photoFile.exists()) {
                    onUpdatePhoto(photoFile.absolutePath)
                }
            } catch (e: Exception) {
                // Ошибка загрузки фото
            }
        }
    }

    Scaffold(
        containerColor = SalomatiBg,
        topBar = {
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
                Text(
                    text = stringResource(R.string.profile_title),
                    color = SalomatiTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Аватар
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(SalomatiCardAlt, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (photoBitmap != null) {
                    Image(
                        bitmap = photoBitmap,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            TextButton(onClick = { photoPicker.launch("image/*") }) {
                Text(
                    text = stringResource(R.string.profile_change_photo),
                    color = SalomatiGreen,
                    fontSize = 13.sp
                )
            }

            // Имя и роль
            Text(
                text = "${user.firstName} ${user.lastName}",
                color = SalomatiTextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(4.dp))

            // Бейдж роли
            val (roleTitle, roleColor) = when (user.role) {
                "doctor" -> stringResource(R.string.role_doctor) to Color(0xFF4FC3F7)
                "pharmacy" -> stringResource(R.string.role_pharmacy) to Color(0xFF81C784)
                "admin" -> stringResource(R.string.role_admin) to Color(0xFFFFB74D)
                else -> stringResource(R.string.role_client) to SalomatiGreen
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(roleColor.copy(alpha = 0.2f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = roleTitle,
                    color = roleColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Статус заявки (для врача или аптеки)
            if (user.status == "pending") {
                Spacer(Modifier.height(14.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF332A15)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("⏳", fontSize = 24.sp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Статус: На проверке",
                                color = Color(0xFFFFCC80),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Администратор проверяет документы и лицензии",
                                color = SalomatiTextSecond,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Карточка данных
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileField(label = stringResource(R.string.profile_phone), value = user.phone)
                    if (user.email.isNotBlank()) {
                        HorizontalDivider(color = SalomatiDivider)
                        ProfileField(label = stringResource(R.string.profile_email), value = user.email)
                    }
                    if (user.birthDate.isNotBlank()) {
                        HorizontalDivider(color = SalomatiDivider)
                        ProfileField(label = stringResource(R.string.profile_birth_date), value = user.birthDate)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Меню личного кабинета
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    if (user.role == "pharmacy" || user.role == "admin") {
                        ProfileMenuRow(
                            icon = Icons.Default.Store,
                            label = stringResource(R.string.pharmacy_cabinet_title),
                            badge = null,
                            onClick = onPharmacyCabinetClick
                        )
                        HorizontalDivider(color = SalomatiDivider, modifier = Modifier.padding(start = 56.dp))
                    }
                    if (user.role == "doctor" || user.role == "admin") {
                        ProfileMenuRow(
                            icon = Icons.Default.MedicalServices,
                            label = stringResource(R.string.doctor_cabinet_title),
                            badge = null,
                            onClick = onDoctorCabinetClick
                        )
                        HorizontalDivider(color = SalomatiDivider, modifier = Modifier.padding(start = 56.dp))
                    }
                    if (user.role == "admin") {
                        ProfileMenuRow(
                            icon = Icons.Default.AdminPanelSettings,
                            label = stringResource(R.string.admin_cabinet_title),
                            badge = null,
                            onClick = onAdminCabinetClick
                        )
                        HorizontalDivider(color = SalomatiDivider, modifier = Modifier.padding(start = 56.dp))
                    }
                    ProfileMenuRow(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        label = stringResource(R.string.profile_my_orders),
                        badge = null,
                        onClick = onOrdersClick
                    )
                    HorizontalDivider(color = SalomatiDivider, modifier = Modifier.padding(start = 56.dp))
                    ProfileMenuRow(
                        icon = Icons.Default.Favorite,
                        label = stringResource(R.string.profile_favorites),
                        badge = if (favoritesCount > 0) favoritesCount.toString() else null,
                        onClick = onFavoritesClick
                    )
                    HorizontalDivider(color = SalomatiDivider, modifier = Modifier.padding(start = 56.dp))
                    ProfileMenuRow(
                        icon = Icons.Default.MedicalServices,
                        label = stringResource(R.string.profile_consultations),
                        badge = null,
                        onClick = onConsultationsClick
                    )
                    HorizontalDivider(color = SalomatiDivider, modifier = Modifier.padding(start = 56.dp))
                    ProfileMenuRow(
                        icon = Icons.Default.Language,
                        label = stringResource(R.string.settings_language),
                        badge = null,
                        onClick = onLanguageClick
                    )
                    HorizontalDivider(color = SalomatiDivider, modifier = Modifier.padding(start = 56.dp))
                    ProfileMenuRow(
                        icon = Icons.Default.ManageAccounts,
                        label = stringResource(R.string.account_settings_title),
                        badge = null,
                        onClick = onAccountSettingsClick
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // Кнопка выхода из системы
            Button(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SalomatiError.copy(alpha = 0.2f))
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = SalomatiError,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.profile_logout),
                    color = SalomatiError,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun ProfileField(label: String, value: String) {
    Column {
        Text(text = label, color = SalomatiTextSecond, fontSize = 11.sp)
        Spacer(Modifier.height(2.dp))
        Text(text = value, color = SalomatiTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    label: String,
    badge: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = SalomatiGreen, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(text = label, color = SalomatiTextPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SalomatiGreenDark)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(text = badge, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SalomatiTextSecond, modifier = Modifier.size(18.dp))
    }
}
