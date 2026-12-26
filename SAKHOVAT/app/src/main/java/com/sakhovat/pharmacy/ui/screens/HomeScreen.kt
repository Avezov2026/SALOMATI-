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
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.ui.MedicineImage
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Главный экран SALOMATI (обновлённый дизайн).
 * Воздушная светлая тема, крупные скругления, мягкие акценты.
 * Полностью поддерживает тёмную тему через токены SALOMATI.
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
    onSeeAllClick: () -> Unit = onSearchClick,
    onFirstAidClick: () -> Unit = {},
    onCallEmergency: () -> Unit = {}
) {
    var selectedCity by remember { mutableStateOf("Душанбе") }
    var showCityDialog by remember { mutableStateOf(false) }
    val flyState = rememberCartFlyState()

    val cities = listOf("Душанбе", "Худжанд", "Куляб", "Бохтар")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
            .cartFlyRoot(flyState)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                HomeHeader(
                    city = selectedCity,
                    cartCount = cartCount,
                    onCityClick = { showCityDialog = true },
                    onCartClick = onCartClick,
                    onNotificationsClick = onNotificationsClick,
                    onCartPositioned = flyState::updateTarget
                )
            }

            item {
                SearchBar(
                    onClick = onSearchClick,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            item {
                FirstAidHomeCard(
                    onClick = onFirstAidClick,
                    onCallEmergency = onCallEmergency,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            item {
                QuickCategories(onCategoryClick = onCategoryClick)
            }

            item {
                PromoBanner(
                    onClick = onSeeAllClick,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            item {
                ProductsDayHeader(
                    onSeeAll = onSeeAllClick,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp, bottom = 10.dp)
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
                                onAddToCart = { position ->
                                    onAddToCart(med)
                                    flyState.launch(position)
                                },
                                onToggleFavorite = { onToggleFavorite(med.id) },
                                onClick = { onMedicineClick(med) }
                            )
                        }
                    }
                }
            }

            item {
                StatisticsRow(
                    pharmacyCount = 150,
                    doctorCount = 280,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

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

        CartFlyHost(flyState)
    }
}

// ─── Шапка ────────────────────────────────────────────────────

@Composable
private fun HomeHeader(
    city: String,
    cartCount: Int,
    onCityClick: () -> Unit,
    onCartClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onCartPositioned: (Offset) -> Unit
) {
    val isDark = LocalSalomatiPalette.current.isDark

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SalomatiGreen.copy(alpha = if (isDark) 0.18f else 0.10f),
                        Color.Transparent
                    )
                )
            )
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_greeting),
                    color = SalomatiTextSecond,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(Modifier.height(3.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onCityClick() }
                        .padding(vertical = 2.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = city,
                        color = SalomatiTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            CircleIconButton(
                icon = Icons.Rounded.Notifications,
                description = stringResource(R.string.notifications_title),
                onClick = onNotificationsClick
            )

            Spacer(Modifier.width(10.dp))

            CartIconWithBadge(
                cartCount = cartCount,
                onClick = onCartClick,
                onPositioned = onCartPositioned
            )
        }
    }
}

@Composable
private fun CircleIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    iconModifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = SalomatiSurface,
        shadowElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 2.dp
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                icon,
                contentDescription = description,
                tint = SalomatiTextPrimary,
                modifier = iconModifier.size(22.dp)
            )
        }
    }
}

// ─── Строка поиска ────────────────────────────────────────────

@Composable
private fun SearchBar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = SalomatiSurface,
        shadowElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = null,
                tint = SalomatiGreen,
                modifier = Modifier.size(21.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.home_search_hint),
                color = SalomatiTextSecond,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(SalomatiCardAlt, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = SalomatiGreen,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ─── Быстрые категории ────────────────────────────────────────

@Composable
private fun QuickCategories(onCategoryClick: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CategoryChip(
            icon = Icons.Rounded.LocalPharmacy,
            label = stringResource(R.string.category_pharmacies_short),
            tint = Color(0xFF3B82F6),
            modifier = Modifier.weight(1f),
            onClick = { onCategoryClick("pharmacies") }
        )
        CategoryChip(
            icon = Icons.Rounded.LocalHospital,
            label = stringResource(R.string.category_hospitals),
            tint = Color(0xFFA855F7),
            modifier = Modifier.weight(1f),
            onClick = { onCategoryClick("hospitals") }
        )
        CategoryChip(
            icon = Icons.Rounded.VolunteerActivism,
            label = stringResource(R.string.category_women),
            tint = Color(0xFFEC4899),
            modifier = Modifier.weight(1f),
            onClick = { onCategoryClick("women") }
        )
        CategoryChip(
            icon = Icons.Rounded.MedicalServices,
            label = stringResource(R.string.category_doctors),
            tint = SalomatiGreen,
            modifier = Modifier.weight(1f),
            onClick = { onCategoryClick("doctors") }
        )
    }
}

@Composable
private fun CategoryChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .background(tint.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            color = SalomatiTextPrimary,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
        )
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
            .height(150.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(SalomatiGreenDark, SalomatiGreen)
                )
            )
            .clickable { onClick() }
            .padding(20.dp)
    ) {
        // Декоративные круги
        Box(
            modifier = Modifier
                .size(170.dp)
                .background(Color.White.copy(alpha = 0.10f), CircleShape)
                .align(Alignment.TopEnd)
                .offset(x = 55.dp, y = (-70).dp)
        )
        Box(
            modifier = Modifier
                .size(90.dp)
                .background(Color.White.copy(alpha = 0.08f), CircleShape)
                .align(Alignment.BottomEnd)
                .offset(x = 20.dp, y = 35.dp)
        )

        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxHeight()
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.22f))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "−30%",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.home_banner_title),
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.home_banner_subtitle),
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 13.sp
            )

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_see_all),
                    color = SalomatiGreenDark,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ─── SALOMATI AI: первая помощь ───────────────────────────────

@Composable
private fun FirstAidHomeCard(
    onClick: () -> Unit,
    onCallEmergency: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0F766E), Color(0xFF14B8A6))
                )
            )
            .clickable { onClick() }
            .padding(18.dp)
    ) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .background(Color.White.copy(alpha = 0.10f), CircleShape)
                .align(Alignment.TopEnd)
                .offset(x = 50.dp, y = (-62).dp)
        )
        Box(
            modifier = Modifier
                .size(76.dp)
                .background(Color.White.copy(alpha = 0.08f), CircleShape)
                .align(Alignment.BottomEnd)
                .offset(x = 20.dp, y = 28.dp)
        )

        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(Color.White.copy(alpha = 0.20f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "SALOMATI AI",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.first_aid_hero_title),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.first_aid_hero_desc),
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color.White)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.first_aid_title),
                            color = Color(0xFF0F766E),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(3.dp))
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color(0xFF0F766E),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFFEF4444))
                        .clickable { onCallEmergency() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Call,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "103",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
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
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp
        )
        TextButton(onClick = onSeeAll) {
            Text(
                text = stringResource(R.string.home_see_all),
                color = SalomatiGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ─── Карточка товара (горизонтальная прокрутка) ───────────────

@Composable
private fun ProductDayCard(
    medicine: Medicine,
    isFavorite: Boolean,
    onAddToCart: (Offset) -> Unit,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    var addPosition by remember { mutableStateOf(Offset.Zero) }
    Card(
        modifier = Modifier
            .width(168.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SalomatiCardAlt),
                contentAlignment = Alignment.Center
            ) {
                MedicineImage(
                    imageName = medicine.imageName,
                    modifier = Modifier
                        .size(84.dp)
                        .padding(4.dp)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(SalomatiSurface.copy(alpha = 0.92f))
                        .clickable { onToggleFavorite() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavorite) Color(0xFFEF4444) else SalomatiTextSecond,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = medicine.nameRu,
                color = SalomatiTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 17.sp,
                modifier = Modifier.heightIn(min = 34.dp)
            )

            Spacer(Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${"%.2f".format(medicine.price)} ${stringResource(R.string.catalog_somoni)}",
                        color = SalomatiGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(SalomatiGreen)
                        .onGloballyPositioned { coordinates ->
                            addPosition = coordinates.boundsInRoot().center
                        }
                        .clickable { onAddToCart(addPosition) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.catalog_add_to_cart),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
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
            icon = Icons.Rounded.LocalPharmacy,
            iconColor = Color(0xFF3B82F6),
            modifier = Modifier.weight(1f)
        )
        StatCard(
            count = doctorCount,
            label = stringResource(R.string.home_stat_doctors),
            icon = Icons.Rounded.MedicalServices,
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
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(iconColor.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = iconColor, modifier = Modifier.size(21.dp))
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
                    fontSize = 11.sp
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
        shape = RoundedCornerShape(24.dp),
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
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(city) }
                            .padding(vertical = 12.dp, horizontal = 10.dp),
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
                                Icons.Rounded.Check,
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
