package com.sakhovat.pharmacy.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Экран «Быстрый заказ» — поиск лекарства и добавление в корзину прямо с главного экрана.
 * Показывает результаты поиска в реальном времени, счётчик в корзине, кнопку перехода.
 */
@Composable
fun QuickOrderScreen(
    medicines: List<Medicine> = emptyList(),
    cart: Map<Int, Int> = emptyMap(),
    onAddToCart: (Medicine) -> Unit = {},
    onRemoveFromCart: (Int) -> Unit = {},
    onGoToCart: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }

    val filteredMedicines = remember(query, medicines) {
        if (query.isBlank()) emptyList()
        else medicines.filter { med ->
            med.nameRu.contains(query, ignoreCase = true) ||
            med.nameTj.contains(query, ignoreCase = true) ||
            med.category.contains(query, ignoreCase = true)
        }
    }

    val cartTotal = cart.values.sum()

    Scaffold(
        containerColor = SalomatiBg,
        floatingActionButton = {
            AnimatedVisibility(visible = cartTotal > 0, enter = fadeIn(), exit = fadeOut()) {
                ExtendedFloatingActionButton(
                    onClick = onGoToCart,
                    containerColor = SalomatiGreen,
                    contentColor = Color.White,
                    icon = {
                        BadgedBox(badge = {
                            Badge(containerColor = Color.White) {
                                Text(
                                    text = "$cartTotal",
                                    color = SalomatiGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null)
                        }
                    },
                    text = {
                        Text(
                            stringResource(R.string.quick_order_go_cart),
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SalomatiBg)
        ) {
            // Шапка
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SalomatiSurface)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Bolt,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.quick_order_title),
                        color = SalomatiTextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.quick_order_subtitle),
                    color = SalomatiTextSecond,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                Spacer(Modifier.height(14.dp))

                // Поле поиска
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            stringResource(R.string.quick_order_search_hint),
                            color = SalomatiTextSecond,
                            fontSize = 14.sp
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = SalomatiGreen)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = null, tint = SalomatiTextSecond)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider,
                        cursorColor = SalomatiGreen,
                        focusedContainerColor = SalomatiCard,
                        unfocusedContainerColor = SalomatiCard
                    )
                )
            }

            // Контент
            when {
                // Пусто — начальное состояние
                query.isBlank() -> {
                    QuickOrderEmptyState()
                }

                // Нет результатов
                filteredMedicines.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🔍", fontSize = 48.sp)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.quick_order_not_found, query),
                                color = SalomatiTextSecond,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 22.sp
                            )
                        }
                    }
                }

                // Список результатов
                else -> {
                    // Счётчик результатов
                    Text(
                        text = stringResource(R.string.quick_order_results_count, filteredMedicines.size),
                        color = SalomatiTextSecond,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )

                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp, end = 16.dp,
                            bottom = if (cartTotal > 0) 100.dp else 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredMedicines, key = { it.id }) { medicine ->
                            val qty = cart[medicine.id] ?: 0
                            QuickOrderMedicineCard(
                                medicine = medicine,
                                quantity = qty,
                                onAdd = { onAddToCart(medicine) },
                                onRemove = { onRemoveFromCart(medicine.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Начальное состояние (подсказка) ────────────────────────────────────────

@Composable
private fun QuickOrderEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("⚡", fontSize = 56.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.quick_order_hint_title),
            color = SalomatiTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.quick_order_hint_body),
            color = SalomatiTextSecond,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(32.dp))

        // Инфо-карточки
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            QuickInfoCard(
                emoji = "🔎",
                text = stringResource(R.string.quick_order_tip_search),
                modifier = Modifier.weight(1f)
            )
            QuickInfoCard(
                emoji = "🛒",
                text = stringResource(R.string.quick_order_tip_cart),
                modifier = Modifier.weight(1f)
            )
            QuickInfoCard(
                emoji = "🚚",
                text = stringResource(R.string.quick_order_tip_delivery),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickInfoCard(emoji: String, text: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 24.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = text,
                color = SalomatiTextSecond,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )
        }
    }
}

// ─── Карточка лекарства в результатах ───────────────────────────────────────

@Composable
private fun QuickOrderMedicineCard(
    medicine: Medicine,
    quantity: Int,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Иконка лекарства
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (quantity > 0) SalomatiGreen.copy(alpha = 0.15f)
                        else SalomatiGreenDark.copy(alpha = 0.2f),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.MedicalServices,
                    contentDescription = null,
                    tint = SalomatiGreen,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            // Информация
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = medicine.nameRu,
                    color = SalomatiTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = medicine.category,
                    color = SalomatiTextSecond,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${medicine.price} сом.",
                    color = SalomatiGreen,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(10.dp))

            // Счётчик или кнопка добавления
            if (quantity == 0) {
                // Кнопка «+»
                Button(
                    onClick = onAdd,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.quick_order_add_btn),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                // Счётчик ±
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(SalomatiGreenDark.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 4.dp)
                ) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = null,
                            tint = SalomatiGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "$quantity",
                        color = SalomatiTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.widthIn(min = 24.dp),
                        textAlign = TextAlign.Center
                    )
                    IconButton(
                        onClick = onAdd,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            tint = SalomatiGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
