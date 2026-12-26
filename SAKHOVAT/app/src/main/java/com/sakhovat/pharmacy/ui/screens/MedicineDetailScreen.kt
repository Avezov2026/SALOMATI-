package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.ui.MedicineImage
import com.sakhovat.pharmacy.ui.theme.*
import kotlin.math.abs

/**
 * Современная карточка препарата: крупное фото, мягкие карточки,
 * сравнение цен в аптеках с отметкой «Лучшая цена» и аналоги.
 */
@Composable
fun MedicineDetailScreen(
    medicine: Medicine,
    analogs: List<Medicine> = emptyList(),
    isFavorite: Boolean,
    cartCount: Int,
    onAddToCart: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMedicineClick: (Medicine) -> Unit = {},
    onBackClick: () -> Unit,
    onCartClick: () -> Unit = {}
) {
    val somoniStr = stringResource(R.string.catalog_somoni)
    val flyState = rememberCartFlyState()

    val pharmacyOffers = listOf(
        Triple("Аптека SAKHOVAT №1 (пр. Рудаки, 45)", medicine.price, "В наличии 18 шт."),
        Triple("Аптека «Маркази Шифо» (ул. Айни, 12)", medicine.price + 0.50, "В наличии 7 шт."),
        Triple("Аптека «Ориён Фарм» (пр. И. Сомони, 88)", medicine.price - 0.30, "В наличии 12 шт.")
    ).sortedBy { it.second }

    val bestPrice = pharmacyOffers.first().second

    Box(modifier = Modifier.fillMaxSize().cartFlyRoot(flyState)) {
    Scaffold(
        containerColor = SalomatiBg,
        topBar = {
            DetailTopBar(
                isFavorite = isFavorite,
                cartCount = cartCount,
                onBackClick = onBackClick,
                onToggleFavorite = onToggleFavorite,
                onCartClick = onCartClick,
                onCartPositioned = flyState::updateTarget
            )
        },
        bottomBar = {
            DetailBottomBar(
                price = medicine.price,
                cartCount = cartCount,
                somoni = somoniStr,
                onAddToCart = { position ->
                    onAddToCart()
                    flyState.launch(position)
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // ── Фото товара ──────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(SalomatiCardAlt, SalomatiCard)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(190.dp)
                        .background(SalomatiGreen.copy(alpha = 0.08f), CircleShape)
                )
                MedicineImage(
                    imageName = medicine.imageName,
                    modifier = Modifier
                        .size(170.dp)
                        .padding(10.dp)
                )
            }

            Spacer(Modifier.height(18.dp))

            // ── Категория и наличие ──────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SalomatiCardAlt
                ) {
                    Text(
                        text = medicine.category,
                        color = SalomatiGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(Color(0xFF16A34A), CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.catalog_in_stock),
                        color = Color(0xFF16A34A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = medicine.nameRu,
                color = SalomatiTextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
                lineHeight = 30.sp
            )

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${"%.2f".format(medicine.price)}",
                    color = SalomatiGreen,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = somoniStr,
                    color = SalomatiTextSecond,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            Spacer(Modifier.height(18.dp))

            // ── Описание ─────────────────────────────────────
            DetailCard {
                Text(
                    text = "Описание и назначение",
                    color = SalomatiTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = medicine.descriptionRu,
                    color = SalomatiTextSecond,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )

                if (medicine.descriptionTj.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = SalomatiDivider)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Тавсиф (тоҷикӣ)",
                        color = SalomatiGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = medicine.descriptionTj,
                        color = SalomatiTextSecond,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // ── Наличие в аптеках ────────────────────────────
            Text(
                text = stringResource(R.string.medicine_pharmacies_stock),
                color = SalomatiTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp
            )

            Spacer(Modifier.height(10.dp))

            pharmacyOffers.forEach { (pharmacyName, price, stock) ->
                val isBest = abs(price - bestPrice) < 0.001

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(SalomatiCardAlt, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.LocalPharmacy,
                                contentDescription = null,
                                tint = SalomatiGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pharmacyName,
                                color = SalomatiTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 17.sp
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stock,
                                    color = SalomatiTextSecond,
                                    fontSize = 11.sp
                                )
                                if (isBest) {
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = SalomatiGreen.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.medicine_best_price),
                                            color = SalomatiGreen,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.width(10.dp))

                        Text(
                            text = "${"%.2f".format(price)} $somoniStr",
                            color = SalomatiGreen,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ── Аналоги ──────────────────────────────────────
            if (analogs.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                Text(
                    text = stringResource(R.string.medicine_analogs),
                    color = SalomatiTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(analogs.size) { index ->
                        val item = analogs[index]
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                            elevation = CardDefaults.cardElevation(
                                defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                            ),
                            modifier = Modifier
                                .width(150.dp)
                                .clickable { onMedicineClick(item) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SalomatiCardAlt),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MedicineImage(
                                        imageName = item.imageName,
                                        modifier = Modifier.size(66.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = item.nameRu,
                                    color = SalomatiTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${"%.2f".format(item.price)} $somoniStr",
                                    color = SalomatiGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(26.dp))
        }
    }

        CartFlyHost(flyState)
    }
}

// ─── Верхняя панель ───────────────────────────────────────────

@Composable
private fun DetailTopBar(
    isFavorite: Boolean,
    cartCount: Int,
    onBackClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCartClick: () -> Unit,
    onCartPositioned: (Offset) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleIconButton(
            onClick = onBackClick,
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            tint = SalomatiTextPrimary
        )

        Text(
            text = stringResource(R.string.medicine_details),
            color = SalomatiTextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        CartIconWithBadge(
            cartCount = cartCount,
            onClick = onCartClick,
            onPositioned = onCartPositioned
        )

        Spacer(Modifier.width(8.dp))

        CircleIconButton(
            onClick = onToggleFavorite,
            icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            tint = if (isFavorite) Color(0xFFEF4444) else SalomatiTextPrimary
        )
    }
}

@Composable
private fun CircleIconButton(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color
) {
    Surface(
        shape = CircleShape,
        color = SalomatiSurface,
        shadowElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(42.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        }
    }
}

// ─── Нижняя панель ────────────────────────────────────────────

@Composable
private fun DetailBottomBar(
    price: Double,
    cartCount: Int,
    somoni: String,
    onAddToCart: (Offset) -> Unit
) {
    var addPosition by remember { mutableStateOf(Offset.Zero) }
    Surface(
        color = SalomatiSurface,
        shadowElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Цена",
                    color = SalomatiTextSecond,
                    fontSize = 11.sp
                )
                Text(
                    text = "${"%.2f".format(price)} $somoni",
                    color = SalomatiGreen,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Button(
                onClick = { onAddToCart(addPosition) },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                modifier = Modifier
                    .height(50.dp)
                    .onGloballyPositioned { coordinates ->
                        addPosition = coordinates.boundsInRoot().center
                    }
            ) {
                Icon(
                    Icons.Rounded.AddShoppingCart,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (cartCount > 0) "В корзине ($cartCount)" else stringResource(R.string.catalog_add_to_cart),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 14.sp
                )
            }
        }
    }
}

// ─── Контейнер-карточка ───────────────────────────────────────

@Composable
private fun DetailCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}
