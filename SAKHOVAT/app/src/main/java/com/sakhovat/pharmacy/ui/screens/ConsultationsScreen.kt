package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Consultation
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Экран консультаций и записей к врачам в современном оформлении.
 */
@Composable
fun ConsultationsScreen(
    consultations: List<Consultation>,
    onFindDoctorClick: () -> Unit,
    onBackClick: () -> Unit,
    onOpenChat: (Consultation) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
    ) {
        CabinetTopBar(
            title = stringResource(R.string.profile_consultations),
            subtitle = if (consultations.isEmpty()) "" else "Записей: ${consultations.size}",
            onBackClick = onBackClick
        )

        if (consultations.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(SalomatiCardAlt, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.MedicalServices,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.consultations_empty),
                    color = SalomatiTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Записывайтесь на приём и консультации к лучшим специалистам Таджикистана",
                    color = SalomatiTextSecond,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = onFindDoctorClick,
                    colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.PersonSearch,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.consultations_find_doctor),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(consultations) { item ->
                    val statusColor = consultationStatusColor(item.status)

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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(SalomatiGreen.copy(alpha = 0.14f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.MedicalServices,
                                            contentDescription = null,
                                            tint = SalomatiGreen,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = item.doctorName,
                                            color = SalomatiTextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = item.specialty,
                                            color = SalomatiGreen,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                StatusPill(
                                    text = consultationStatusLabel(item.status),
                                    color = statusColor
                                )
                            }

                            Spacer(Modifier.height(12.dp))

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SalomatiCardAlt,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = SalomatiGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${item.date} • ${item.time}",
                                        color = SalomatiTextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (item.notes.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Комментарий",
                                    color = SalomatiTextSecond,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.notes,
                                    color = SalomatiTextPrimary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }

                            Spacer(Modifier.height(12.dp))

                            Button(
                                onClick = { onOpenChat(item) },
                                enabled = item.serverId > 0,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SalomatiGreen,
                                    disabledContainerColor = SalomatiCardAlt,
                                    disabledContentColor = SalomatiTextSecond
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (item.serverId > 0) Color.White else SalomatiTextSecond,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (item.serverId > 0) {
                                        "Защищённый чат с врачом"
                                    } else {
                                        "Чат появится после синхронизации"
                                    },
                                    color = if (item.serverId > 0) Color.White else SalomatiTextSecond,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun consultationStatusColor(status: String): Color = when (status) {
    "confirmed" -> Color(0xFF16A34A)
    "completed" -> Color(0xFF0EA5E9)
    "cancelled" -> Color(0xFFEF4444)
    else -> Color(0xFFEAB308)
}

@Composable
private fun consultationStatusLabel(status: String): String = when (status) {
    "confirmed" -> stringResource(R.string.consultation_status_confirmed)
    "completed" -> stringResource(R.string.consultation_status_completed)
    "cancelled" -> stringResource(R.string.consultation_status_cancelled)
    else -> stringResource(R.string.consultation_status_pending)
}
