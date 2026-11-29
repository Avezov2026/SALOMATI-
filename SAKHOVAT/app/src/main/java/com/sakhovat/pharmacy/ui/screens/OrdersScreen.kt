package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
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
import com.sakhovat.pharmacy.data.Order
import com.sakhovat.pharmacy.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Экран истории заказов клиента.
 * Отображает список заказов, статус сборки и доставки, адрес, аптеку и сумму.
 */
@Composable
fun OrdersScreen(
    orders: List<Order>,
    onCatalogClick: () -> Unit,
    onBackClick: () -> Unit
) {
    val somoniStr = stringResource(R.string.catalog_somoni)
    val dateFormat = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault())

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
                    text = stringResource(R.string.more_orders),
                    color = SalomatiTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) { padding ->
        if (orders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📦", fontSize = 48.sp)
                    Spacer(Modifier.height(14.dp))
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
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onCatalogClick,
                        colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.orders_start_shopping),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(orders) { order ->
                    val (statusLabel, statusColor) = when (order.status) {
                        "delivered" -> stringResource(R.string.status_delivered) to Color(0xFF4CAF50)
                        "courier" -> stringResource(R.string.status_courier) to Color(0xFFFF9800)
                        "assembling" -> stringResource(R.string.status_assembling) to Color(0xFF29B6F6)
                        "confirmed" -> stringResource(R.string.status_confirmed) to Color(0xFF26A69A)
                        "cancelled" -> stringResource(R.string.status_cancelled) to SalomatiError
                        else -> stringResource(R.string.status_new) to Color(0xFFFFCA28)
                    }

                    val dateText = dateFormat.format(Date(order.createdAt))

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SalomatiCard)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Номер заказа и статус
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

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(statusColor.copy(alpha = 0.2f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = statusLabel,
                                        color = statusColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                            Text(
                                text = dateText,
                                color = SalomatiTextSecond,
                                fontSize = 12.sp
                            )

                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = SalomatiDivider)
                            Spacer(Modifier.height(10.dp))

                            // Товары
                            Text(
                                text = order.itemsSummary,
                                color = SalomatiTextPrimary,
                                fontSize = 14.sp,
                                lineHeight = 19.sp
                            )

                            Spacer(Modifier.height(8.dp))

                            // Аптека
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalPharmacy, null, tint = SalomatiGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = order.pharmacyName,
                                    color = SalomatiTextSecond,
                                    fontSize = 12.sp
                                )
                            }

                            Spacer(Modifier.height(4.dp))

                            // Адрес доставки
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, null, tint = SalomatiTextSecond, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = order.deliveryAddress,
                                    color = SalomatiTextSecond,
                                    fontSize = 12.sp
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = SalomatiDivider)
                            Spacer(Modifier.height(10.dp))

                            // Итого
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
