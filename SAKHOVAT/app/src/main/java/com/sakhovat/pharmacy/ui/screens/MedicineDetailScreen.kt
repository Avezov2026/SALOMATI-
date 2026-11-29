package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.ui.MedicineImage
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Подробный экран карточки лекарства.
 * Включает: описание, форму выпуска, категорию, сравнение цен в аптеках
 * и кнопку быстрого добавления в корзину.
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
    onBackClick: () -> Unit
) {
    val somoniStr = stringResource(R.string.catalog_somoni)

    // Примеры наличия и цен в различных аптеках города
    val pharmacyOffers = listOf(
        Triple("Аптека SAKHOVAT №1 (пр. Рудаки, 45)", medicine.price, "В наличии 18 шт."),
        Triple("Аптека «Маркази Шифо» (ул. Айни, 12)", medicine.price + 0.50, "В наличии 7 шт."),
        Triple("Аптека «Ориён Фарм» (пр. И. Сомони, 88)", medicine.price - 0.30, "В наличии 12 шт.")
    )

    Scaffold(
        containerColor = SalomatiBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SalomatiSurface)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.btn_back),
                        tint = SalomatiTextPrimary
                    )
                }
                Text(
                    text = stringResource(R.string.medicine_details),
                    color = SalomatiTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavorite) Color.Red else SalomatiTextPrimary
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = SalomatiSurface,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Цена",
                            color = SalomatiTextSecond,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "${"%.2f".format(medicine.price)} $somoniStr",
                            color = SalomatiGreen,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Button(
                        onClick = onAddToCart,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.AddShoppingCart, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (cartCount > 0) "В корзине ($cartCount)" else stringResource(R.string.catalog_add_to_cart),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Фото товара
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(SalomatiCard),
                contentAlignment = Alignment.Center
            ) {
                MedicineImage(
                    imageName = medicine.imageName,
                    modifier = Modifier
                        .size(160.dp)
                        .padding(16.dp)
                )
            }

            Spacer(Modifier.height(18.dp))

            // Категория и бейдж наличия
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SalomatiGreenDark.copy(alpha = 0.3f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = medicine.category,
                        color = SalomatiGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "● ${stringResource(R.string.catalog_in_stock)}",
                    color = Color(0xFF4CAF50),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(10.dp))

            // Название
            Text(
                text = medicine.nameRu,
                color = SalomatiTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(Modifier.height(14.dp))

            // Описание
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SalomatiCard)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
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
                        lineHeight = 20.sp
                    )

                    if (medicine.descriptionTj.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = SalomatiDivider)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Тавсиф (тоҷикӣ):",
                            color = SalomatiGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = medicine.descriptionTj,
                            color = SalomatiTextSecond,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Сравнение цен в аптеках
            Text(
                text = stringResource(R.string.medicine_pharmacies_stock),
                color = SalomatiTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(10.dp))

            pharmacyOffers.forEach { (pharmacyName, price, stock) ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pharmacyName,
                                color = SalomatiTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stock,
                                color = SalomatiTextSecond,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = "${"%.2f".format(price)} $somoniStr",
                            color = SalomatiGreen,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Блок аналогов и похожих препаратов
            if (analogs.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.medicine_analogs),
                    color = SalomatiTextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(analogs.size) { index ->
                        val item = analogs[index]
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                            modifier = Modifier
                                .width(150.dp)
                                .clickable { onMedicineClick(item) }
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .background(SalomatiCardAlt, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MedicineImage(
                                        imageName = item.imageName,
                                        modifier = Modifier.size(45.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = item.nameRu,
                                    color = SalomatiTextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${"%.2f".format(item.price)} $somoniStr",
                                    color = SalomatiGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
