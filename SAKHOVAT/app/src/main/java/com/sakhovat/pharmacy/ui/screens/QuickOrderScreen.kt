package com.sakhovat.pharmacy.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.ui.MedicineImage
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Экран «Быстрый заказ» — поиск лекарства и добавление в корзину сразу.
 * Современный вид: поиск-пилюля, аккуратные результаты, счётчик количества.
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
    val flyState = rememberCartFlyState()

    val filteredMedicines = remember(query, medicines) {
        if (query.isBlank()) emptyList()
        else medicines.filter { med ->
            med.nameRu.contains(query, ignoreCase = true) ||
            med.nameTj.contains(query, ignoreCase = true) ||
            med.category.contains(query, ignoreCase = true)
        }
    }

    val cartTotal = cart.values.sum()

    Box(modifier = Modifier.fillMaxSize().cartFlyRoot(flyState)) {
    Scaffold(
        containerColor = SalomatiBg,
        floatingActionButton = {
            AnimatedVisibility(visible = cartTotal > 0, enter = fadeIn(), exit = fadeOut()) {
                ExtendedFloatingActionButton(
                    onClick = onGoToCart,
                    containerColor = SalomatiGreen,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(20.dp),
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
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = null)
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
            QuickOrderHeader(
                query = query,
                onQueryChange = { query = it },
                cartCount = cartTotal,
                onCartClick = onGoToCart,
                onCartPositioned = flyState::updateTarget
            )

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
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .background(SalomatiCardAlt, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.SearchOff,
                                    contentDescription = null,
                                    tint = SalomatiGreen,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = stringResource(R.string.quick_order_not_found, query),
                                color = SalomatiTextSecond,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }

                // Список результатов
                else -> {
                    Text(
                        text = stringResource(R.string.quick_order_results_count, filteredMedicines.size),
                        color = SalomatiTextSecond,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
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
                                onAdd = { position ->
                                    onAddToCart(medicine)
                                    flyState.launch(position)
                                },
                                onRemove = { onRemoveFromCart(medicine.id) }
                            )
                        }
                    }
                }
            }
        }
    }

        CartFlyHost(flyState)
    }
}

// ─── Шапка с поиском ──────────────────────────────────────────

@Composable
private fun QuickOrderHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    cartCount: Int,
    onCartClick: () -> Unit,
    onCartPositioned: (Offset) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        Brush.linearGradient(listOf(SalomatiGreenDark, SalomatiGreen)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(23.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.quick_order_title),
                    color = SalomatiTextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )
                Text(
                    text = stringResource(R.string.quick_order_subtitle),
                    color = SalomatiTextSecond,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }

            Spacer(Modifier.width(10.dp))

            CartIconWithBadge(
                cartCount = cartCount,
                onClick = onCartClick,
                onPositioned = onCartPositioned
            )
        }

        Spacer(Modifier.height(16.dp))

        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    stringResource(R.string.quick_order_search_hint),
                    color = SalomatiTextSecond,
                    fontSize = 14.sp
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = SalomatiGreen)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = SalomatiTextSecond)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            textStyle = LocalTextStyle.current.copy(
                color = SalomatiTextPrimary,
                fontSize = 15.sp
            ),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = SalomatiCard,
                unfocusedContainerColor = SalomatiCard,
                disabledContainerColor = SalomatiCard,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = SalomatiGreen,
                focusedTextColor = SalomatiTextPrimary,
                unfocusedTextColor = SalomatiTextPrimary
            )
        )
    }
}

// ─── Начальное состояние (подсказка) ──────────────────────────

@Composable
private fun QuickOrderEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .background(SalomatiCardAlt, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Bolt,
                contentDescription = null,
                tint = SalomatiGreen,
                modifier = Modifier.size(46.dp)
            )
        }

        Spacer(Modifier.height(18.dp))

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

        Spacer(Modifier.height(30.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            QuickInfoCard(
                icon = Icons.Rounded.Search,
                text = stringResource(R.string.quick_order_tip_search),
                modifier = Modifier.weight(1f)
            )
            QuickInfoCard(
                icon = Icons.Rounded.ShoppingCart,
                text = stringResource(R.string.quick_order_tip_cart),
                modifier = Modifier.weight(1f)
            )
            QuickInfoCard(
                icon = Icons.Rounded.LocalShipping,
                text = stringResource(R.string.quick_order_tip_delivery),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickInfoCard(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(SalomatiCardAlt, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = SalomatiGreen,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = text,
                color = SalomatiTextSecond,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                lineHeight = 15.sp
            )
        }
    }
}

// ─── Карточка лекарства в результатах ─────────────────────────

@Composable
private fun QuickOrderMedicineCard(
    medicine: Medicine,
    quantity: Int,
    onAdd: (Offset) -> Unit,
    onRemove: () -> Unit
) {
    var addPosition by remember { mutableStateOf(Offset.Zero) }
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
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SalomatiCardAlt),
                contentAlignment = Alignment.Center
            ) {
                MedicineImage(
                    imageName = medicine.imageName,
                    modifier = Modifier.size(46.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = medicine.nameRu,
                    color = SalomatiTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = medicine.category,
                    color = SalomatiTextSecond,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "${"%.2f".format(medicine.price)} ${stringResource(R.string.catalog_somoni)}",
                    color = SalomatiGreen,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(10.dp))

            if (quantity == 0) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SalomatiGreen)
                        .onGloballyPositioned { coordinates ->
                            addPosition = coordinates.boundsInRoot().center
                        }
                        .clickable { onAdd(addPosition) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.quick_order_add_btn),
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            } else {
                QuantityPill(
                    quantity = quantity,
                    onAdd = onAdd,
                    onRemove = onRemove
                )
            }
        }
    }
}

@Composable
private fun QuantityPill(
    quantity: Int,
    onAdd: (Offset) -> Unit,
    onRemove: () -> Unit
) {
    var addPosition by remember { mutableStateOf(Offset.Zero) }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(SalomatiCardAlt)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable { onRemove() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Remove,
                contentDescription = null,
                tint = SalomatiTextPrimary,
                modifier = Modifier.size(16.dp)
            )
        }

        Text(
            text = "$quantity",
            color = SalomatiTextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(26.dp)
        )

        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(SalomatiGreen)
                .onGloballyPositioned { coordinates ->
                    addPosition = coordinates.boundsInRoot().center
                }
                .clickable { onAdd(addPosition) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
