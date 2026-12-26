package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Order
import com.sakhovat.pharmacy.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Экран истории заказов клиента в современном оформлении.
 */
@Composable
fun OrdersScreen(
    orders: List<Order>,
    onCatalogClick: () -> Unit,
    onBackClick: () -> Unit
) {
    val somoniStr = stringResource(R.string.catalog_somoni)
    val dateFormat = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
    ) {
        CabinetTopBar(
            title = stringResource(R.string.more_orders),
            subtitle = "История покупок",
            onBackClick = onBackClick
        )

        if (orders.isEmpty()) {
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
                        Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.orders_empty),
                    color = SalomatiTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Оформляйте заказы на лекарства с доставкой или самовывозом из аптек",
                    color = SalomatiTextSecond,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = onCatalogClick,
                    colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.orders_start_shopping),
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
                items(orders) { order ->
                    val statusColor = orderStatusColor(order.status)
                    val dateText = dateFormat.format(Date(order.createdAt))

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
                                    text = stringResource(R.string.order_number, order.id),
                                    color = SalomatiTextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusPill(
                                    text = orderStatusLabel(order.status),
                                    color = statusColor
                                )
                            }

                            Spacer(Modifier.height(6.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = SalomatiTextSecond,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = dateText,
                                    color = SalomatiTextSecond,
                                    fontSize = 12.sp
                                )
                            }

                            HorizontalDivider(
                                color = SalomatiDivider,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )

                            Text(
                                text = order.itemsSummary,
                                color = SalomatiTextPrimary,
                                fontSize = 14.sp,
                                lineHeight = 19.sp
                            )

                            Spacer(Modifier.height(10.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .background(SalomatiCardAlt, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalPharmacy,
                                        contentDescription = null,
                                        tint = SalomatiGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = order.pharmacyName,
                                    color = SalomatiTextSecond,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }

                            Spacer(Modifier.height(6.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .background(SalomatiCardAlt, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = SalomatiTextSecond,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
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
                                    text = stringResource(R.string.cart_total),
                                    color = SalomatiTextSecond,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${"%.2f".format(order.totalAmount)} $somoniStr",
                                    color = SalomatiGreen,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun orderStatusColor(status: String): Color = when (status) {
    "delivered", "completed" -> Color(0xFF16A34A)
    "courier", "delivering" -> Color(0xFFF59E0B)
    "assembling" -> Color(0xFF0EA5E9)
    "ready" -> Color(0xFF16A34A)
    "confirmed" -> Color(0xFF14B8A6)
    "cancelled" -> Color(0xFFEF4444)
    else -> Color(0xFFEAB308)
}

@Composable
private fun orderStatusLabel(status: String): String = when (status) {
    "delivered", "completed" -> stringResource(R.string.status_delivered)
    "courier", "delivering" -> stringResource(R.string.status_courier)
    "assembling" -> stringResource(R.string.status_assembling)
    "ready" -> stringResource(R.string.status_ready)
    "confirmed" -> stringResource(R.string.status_confirmed)
    "cancelled" -> stringResource(R.string.status_cancelled)
    else -> stringResource(R.string.status_new)
}
