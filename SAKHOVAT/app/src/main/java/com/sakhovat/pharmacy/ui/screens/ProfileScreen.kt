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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
 * Современный личный кабинет: hero-карточка с аватаром и ролью,
 * статус заявки, данные аккаунта и аккуратное меню разделов.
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
                android.util.Log.e(
                    "SALOMATI_PROFILE",
                    "Failed to load profile photo",
                    e
                )
            }
        }
    }

    Scaffold(
        containerColor = SalomatiBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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

                Text(
                    text = stringResource(R.string.profile_title),
                    color = SalomatiTextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(6.dp))

            ProfileHero(
                user = user,
                photoBitmap = photoBitmap,
                onChangePhoto = { photoPicker.launch("image/*") }
            )

            if (user.status == "pending") {
                Spacer(Modifier.height(14.dp))
                PendingCard()
            }

            Spacer(Modifier.height(16.dp))

            // ── Контактные данные ────────────────────────────
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    InfoRow(
                        icon = Icons.Rounded.Phone,
                        label = stringResource(R.string.profile_phone),
                        value = user.phone
                    )
                    if (user.email.isNotBlank()) {
                        HorizontalDivider(
                            color = SalomatiDivider,
                            modifier = Modifier.padding(start = 64.dp)
                        )
                        InfoRow(
                            icon = Icons.Rounded.Mail,
                            label = stringResource(R.string.profile_email),
                            value = user.email
                        )
                    }
                    if (user.birthDate.isNotBlank()) {
                        HorizontalDivider(
                            color = SalomatiDivider,
                            modifier = Modifier.padding(start = 64.dp)
                        )
                        InfoRow(
                            icon = Icons.Rounded.Cake,
                            label = stringResource(R.string.profile_birth_date),
                            value = user.birthDate
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // ── Меню разделов ────────────────────────────────
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    if (user.role == "pharmacy" || user.role == "admin") {
                        MenuRow(
                            icon = Icons.Rounded.Store,
                            label = stringResource(R.string.pharmacy_cabinet_title),
                            onClick = onPharmacyCabinetClick
                        )
                        MenuDivider()
                    }
                    if (user.role == "doctor" || user.role == "admin") {
                        MenuRow(
                            icon = Icons.Rounded.MedicalServices,
                            label = stringResource(R.string.doctor_cabinet_title),
                            onClick = onDoctorCabinetClick
                        )
                        MenuDivider()
                    }
                    if (user.role == "admin") {
                        MenuRow(
                            icon = Icons.Rounded.AdminPanelSettings,
                            label = stringResource(R.string.admin_cabinet_title),
                            onClick = onAdminCabinetClick
                        )
                        MenuDivider()
                    }
                    MenuRow(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        label = stringResource(R.string.profile_my_orders),
                        onClick = onOrdersClick
                    )
                    MenuDivider()
                    MenuRow(
                        icon = Icons.Rounded.Favorite,
                        label = stringResource(R.string.profile_favorites),
                        badge = if (favoritesCount > 0) favoritesCount.toString() else null,
                        onClick = onFavoritesClick
                    )
                    MenuDivider()
                    MenuRow(
                        icon = Icons.Rounded.CalendarMonth,
                        label = stringResource(R.string.profile_consultations),
                        onClick = onConsultationsClick
                    )
                    MenuDivider()
                    MenuRow(
                        icon = Icons.Rounded.Language,
                        label = stringResource(R.string.settings_language),
                        onClick = onLanguageClick
                    )
                    MenuDivider()
                    MenuRow(
                        icon = Icons.Rounded.ManageAccounts,
                        label = stringResource(R.string.account_settings_title),
                        onClick = onAccountSettingsClick
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SalomatiError.copy(alpha = 0.12f)
                )
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = SalomatiError,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.profile_logout),
                    color = SalomatiError,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

// ─── Hero-карточка профиля ────────────────────────────────────

@Composable
private fun ProfileHero(
    user: User,
    photoBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    onChangePhoto: () -> Unit
) {
    val roleTitle = when (user.role) {
        "doctor" -> stringResource(R.string.role_doctor)
        "pharmacy" -> stringResource(R.string.role_pharmacy)
        "admin" -> stringResource(R.string.role_admin)
        else -> stringResource(R.string.role_client)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(SalomatiGreenDark, SalomatiGreen)
                )
            )
            .padding(horizontal = 20.dp, vertical = 22.dp)
    ) {
        Box(
            modifier = Modifier
                .size(190.dp)
                .background(Color.White.copy(alpha = 0.08f), CircleShape)
                .align(Alignment.TopEnd)
                .offset(x = 70.dp, y = (-80).dp)
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.size(104.dp)) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .background(Color.White.copy(alpha = 0.18f), CircleShape)
                        .align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    if (photoBitmap != null) {
                        Image(
                            bitmap = photoBitmap,
                            contentDescription = null,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { onChangePhoto() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = SalomatiGreenDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "${user.firstName} ${user.lastName}".trim(),
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp
            )

            Spacer(Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.20f)
            ) {
                Text(
                    text = roleTitle,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.16f),
                onClick = onChangePhoto
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.profile_change_photo),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ─── Статус на проверке ───────────────────────────────────────

@Composable
private fun PendingCard() {
    val amber = Color(0xFFF59E0B)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = amber.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(amber.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = amber,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.admin_status_pending),
                    color = SalomatiTextPrimary,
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

// ─── Строки данных ────────────────────────────────────────────

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(SalomatiCardAlt, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = SalomatiGreen, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(text = label, color = SalomatiTextSecond, fontSize = 11.sp)
            Spacer(Modifier.height(1.dp))
            Text(
                text = value,
                color = SalomatiTextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    badge: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(SalomatiCardAlt, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = SalomatiGreen, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = SalomatiTextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(SalomatiGreen.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(text = badge, color = SalomatiGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = SalomatiTextSecond,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun MenuDivider() {
    HorizontalDivider(
        color = SalomatiDivider,
        modifier = Modifier.padding(start = 64.dp)
    )
}
