package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.ui.MedicineImage
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Главный экран SALOMATI.
 * Содержит: заголовок, выбор города, поиск, категории,
 * рекламный баннер, товары дня и статистику.
 */
@Composable
fun HomeScreen(
    medicines: List<Medicine>,
    cartCount: Int,
    onSearchClick: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onMedicineClick: (Medicine) -> Unit,
    onAddToCart: (Medicine) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    favorites: Set<Int>,
    onCartClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onSeeAllClick: () -> Unit = onSearchClick
) {
    var selectedCity by remember { mutableStateOf("Душанбе") }
    var showCityDialog by remember { mutableStateOf(false) }

    val cities = listOf("Душанбе", "Худжанд", "Куляб", "Бохтар")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            // ── 1. Шапка ──────────────────────────────────────────
            item {
                HomeHeader(
                    city = selectedCity,
                    cartCount = cartCount,
                    onCityClick = { showCityDialog = true },
                    onCartClick = onCartClick,
                    onNotificationsClick = onNotificationsClick
                )
            }

            // ── 2. Строка поиска ──────────────────────────────────
            item {
                SearchBar(
                    onClick = onSearchClick,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            // ── 3. Категории ──────────────────────────────────────
            item {
                CategoriesGrid(onCategoryClick = onCategoryClick)
            }

            // ── 4. Рекламный баннер ───────────────────────────────
            item {
                PromoBanner(
                    onClick = onSeeAllClick,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            // ── 5. Товары дня ─────────────────────────────────────
            item {
                ProductsDayHeader(
                    onSeeAll = onSeeAllClick,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(top = 16.dp, bottom = 8.dp)
                )
            }

            item {
                val popularMedicines = medicines.filter { it.isPopular }
                if (popularMedicines.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.no_data),
                            color = SalomatiTextSecond,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(popularMedicines) { med ->
                            ProductDayCard(
                                medicine = med,
                                isFavorite = med.id in favorites,
                                onAddToCart = { onAddToCart(med) },
                                onToggleFavorite = { onToggleFavorite(med.id) },
                                onClick = { onMedicineClick(med) }
                            )
                        }
                    }
                }
            }

            // ── 6. Статистика ──────────────────────────────────────
            item {
                StatisticsRow(
                    pharmacyCount = 150,
                    doctorCount = 280,
                    modifier = Modifier.padding(16.dp)
                )
            }

            item { Spacer(Modifier.height(16.dp)) }
        }

        // Диалог выбора города
        if (showCityDialog) {
            CityDialog(
                cities = cities,
                current = selectedCity,
                onSelect = {
                    selectedCity = it
                    showCityDialog = false
                },
                onDismiss = { showCityDialog = false }
            )
        }
    }
}

// ─── Шапка ────────────────────────────────────────────────────

@Composable
private fun HomeHeader(
    city: String,
    cartCount: Int,
    onCityClick: () -> Unit,
    onCartClick: () -> Unit,
    onNotificationsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SalomatiSurface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Город
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onCityClick() }
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.LocationOn,
                contentDescription = null,
                tint = SalomatiGreen,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Column {
                Text(
                    text = stringResource(R.string.home_search_title),
                    color = SalomatiTextSecond,
                    fontSize = 10.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = city,
                        color = SalomatiTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Уведомления
        IconButton(onClick = onNotificationsClick) {
            Icon(
                Icons.Default.Notifications,
                contentDescription = stringResource(R.string.notifications_title),
                tint = SalomatiTextPrimary
            )
        }

        // Корзина с бейджем
        Box {
            IconButton(onClick = onCartClick) {
                Icon(
                    Icons.Default.ShoppingCart,
                    contentDescription = stringResource(R.string.cart_title),
                    tint = SalomatiTextPrimary
                )
            }
            if (cartCount > 0) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .background(SalomatiGreen, CircleShape)
                        .align(Alignment.TopEnd)
                        .offset(x = (-4).dp, y = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (cartCount > 9) "9+" else cartCount.toString(),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ─── Строка поиска ────────────────────────────────────────────

@Composable
private fun SearchBar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SalomatiCard)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Search,
            contentDescription = null,
            tint = SalomatiGreen,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.home_search_hint),
            color = SalomatiTextSecond,
            fontSize = 15.sp
        )
    }
}

// ─── Категории 2×2 ───────────────────────────────────────────

@Composable
private fun CategoriesGrid(onCategoryClick: (String) -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CategoryCard(
                icon = Icons.Default.LocalPharmacy,
                label = stringResource(R.string.category_pharmacies_map),
                color = Color(0xFF1A4D6E),
                iconColor = Color(0xFF4FC3F7),
                modifier = Modifier.weight(1f),
                onClick = { onCategoryClick("pharmacies") }
            )
            CategoryCard(
                icon = Icons.Default.LocalHospital,
                label = stringResource(R.string.category_hospitals),
                color = Color(0xFF4A1942),
                iconColor = Color(0xFFCE93D8),
                modifier = Modifier.weight(1f),
                onClick = { onCategoryClick("hospitals") }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CategoryCard(
                icon = Icons.Default.VolunteerActivism,
                label = stringResource(R.string.category_women),
                color = Color(0xFF4A1930),
                iconColor = Color(0xFFF48FB1),
                modifier = Modifier.weight(1f),
                onClick = { onCategoryClick("women") }
            )
            CategoryCard(
                icon = Icons.Default.MedicalServices,
                label = stringResource(R.string.category_doctors),
                color = Color(0xFF1A4D2E),
                iconColor = SalomatiGreen,
                modifier = Modifier.weight(1f),
                onClick = { onCategoryClick("doctors") }
            )
        }
    }
}

@Composable
private fun CategoryCard(
    icon: ImageVector,
    label: String,
    color: Color,
    iconColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(90.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(color)
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )
        }
    }
}

// ─── Рекламный баннер ─────────────────────────────────────────

@Composable
private fun PromoBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(SalomatiGreenDark, Color(0xFF0D3D22))
                )
            )
            .clickable { onClick() }
            .padding(20.dp)
    ) {
        // Декоративный круг
        Box(
            modifier = Modifier
                .size(120.dp)
                .background(
                    SalomatiGreen.copy(alpha = 0.15f),
                    CircleShape
                )
                .align(Alignment.CenterEnd)
                .offset(x = 30.dp)
        )

        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxHeight()
        ) {
            Text(
                text = "🎉 ${stringResource(R.string.home_banner_title)}",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.home_banner_subtitle),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.2f))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_see_all),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ─── Заголовок «Товары дня» ───────────────────────────────────

@Composable
private fun ProductsDayHeader(
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.home_products_day),
            color = SalomatiTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        TextButton(onClick = onSeeAll) {
            Text(
                text = stringResource(R.string.home_see_all),
                color = SalomatiGreen,
                fontSize = 13.sp
            )
        }
    }
}

// ─── Карточка товара (горизонтальная прокрутка) ───────────────

@Composable
private fun ProductDayCard(
    medicine: Medicine,
    isFavorite: Boolean,
    onAddToCart: () -> Unit,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(150.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {

            // Картинка + кнопка избранного
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .background(SalomatiCardAlt, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                MedicineImage(
                    imageName = medicine.imageName,
                    modifier = Modifier
                        .size(70.dp)
                        .padding(4.dp)
                )
                // Кнопка избранного
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.TopEnd)
                ) {
                    Icon(
                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavorite) Color.Red else SalomatiTextSecond,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = medicine.nameRu,
                color = SalomatiTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 17.sp
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "${"%.2f".format(medicine.price)} ${stringResource(R.string.catalog_somoni)}",
                color = SalomatiGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = onAddToCart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SalomatiGreen
                )
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = Color.White
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    stringResource(R.string.catalog_add_to_cart),
                    fontSize = 11.sp,
                    color = Color.White
                )
            }
        }
    }
}

// ─── Статистика ───────────────────────────────────────────────

@Composable
private fun StatisticsRow(
    pharmacyCount: Int,
    doctorCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            count = pharmacyCount,
            label = stringResource(R.string.home_stat_pharmacies),
            icon = Icons.Default.LocalPharmacy,
            iconColor = Color(0xFF4FC3F7),
            modifier = Modifier.weight(1f)
        )
        StatCard(
            count = doctorCount,
            label = stringResource(R.string.home_stat_doctors),
            icon = Icons.Default.MedicalServices,
            iconColor = SalomatiGreen,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatCard(
    count: Int,
    label: String,
    icon: ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(iconColor.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = iconColor, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(
                    text = count.toString(),
                    color = SalomatiTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = label,
                    color = SalomatiTextSecond,
                    fontSize = 12.sp
                )
            }
        }
    }
}

// ─── Диалог выбора города ─────────────────────────────────────

@Composable
private fun CityDialog(
    cities: List<String>,
    current: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SalomatiSurface,
        title = {
            Text(
                stringResource(R.string.home_city_hint),
                color = SalomatiTextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                cities.forEach { city ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(city) }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = city,
                            color = if (city == current) SalomatiGreen else SalomatiTextPrimary,
                            fontWeight = if (city == current) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 16.sp
                        )
                        if (city == current) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = SalomatiGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (city != cities.last()) {
                        HorizontalDivider(color = SalomatiDivider)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_close), color = SalomatiGreen)
            }
        }
    )
}
