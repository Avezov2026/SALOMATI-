package com.sakhovat.pharmacy.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.data.User
import com.sakhovat.pharmacy.ui.theme.LocalSalomatiPalette
import com.sakhovat.pharmacy.ui.theme.SalomatiBg
import com.sakhovat.pharmacy.ui.theme.SalomatiCard
import com.sakhovat.pharmacy.ui.theme.SalomatiError
import com.sakhovat.pharmacy.ui.theme.SalomatiGreen
import com.sakhovat.pharmacy.ui.theme.SalomatiTextPrimary
import com.sakhovat.pharmacy.ui.theme.SalomatiTextSecond

/**
 * Экран ожидания одобрения администратора для врача или аптеки.
 *
 * До одобрения аккаунт не имеет доступа к рабочему кабинету,
 * пациентам, заказам и чату. Приложение автоматически проверяет статус
 * на сервере и открывает кабинет сразу после одобрения.
 */
@Composable
fun PendingApprovalScreen(
    user: User,
    onCheckStatus: () -> Unit,
    onLogout: () -> Unit
) {
    val isRejected = user.status == "rejected"
    val roleLabel = when (user.role) {
        "doctor" -> "врача"
        "pharmacy" -> "аптеки"
        else -> "специалиста"
    }
    val accent = if (isRejected) SalomatiError else Color(0xFFF59E0B)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = SalomatiCard),
            elevation = CardDefaults.cardElevation(
                defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 2.dp
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .background(accent.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRejected) Icons.Rounded.ErrorOutline else Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Text(
                    text = "SALOMATI",
                    color = SalomatiGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )

                Text(
                    text = if (isRejected) {
                        "Заявка отклонена администратором"
                    } else {
                        "Ожидает одобрения администратора"
                    },
                    color = SalomatiTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 26.sp
                )

                Text(
                    text = if (isRejected) {
                        "К сожалению, администратор отклонил заявку на регистрацию $roleLabel. " +
                            "Проверьте корректность данных или свяжитесь с поддержкой SALOMATI."
                    } else {
                        "Ваша заявка на регистрацию $roleLabel отправлена администратору. " +
                            "Доступ к рабочему кабинету, пациентам и заказам откроется только после одобрения."
                    },
                    color = SalomatiTextSecond,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(2.dp))

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isRejected) "Статус: Отклонена" else "Статус: Ожидает одобрения администратора",
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${user.firstName} ${user.lastName}".trim().ifBlank { user.phone },
                            color = SalomatiTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = user.phone,
                            color = SalomatiTextSecond,
                            fontSize = 12.sp
                        )
                    }
                }

                if (!isRejected) {
                    Text(
                        text = "Мы автоматически проверяем статус заявки. Как только администратор одобрит аккаунт, кабинет откроется сам.",
                        color = SalomatiTextSecond,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = onCheckStatus,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = "Проверить статус",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onLogout,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = SalomatiTextSecond,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = "Выйти",
                        color = SalomatiTextSecond,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
