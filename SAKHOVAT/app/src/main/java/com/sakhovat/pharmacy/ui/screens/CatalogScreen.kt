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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
 * Полноценный каталог лекарств и товаров с поиском и фильтром по категориям.
 * Доступен для свободного просмотра без регистрации.
 */
@Composable
fun CatalogScreen(
    medicines: List<Medicine>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: String,
    onCategoryChange: (String) -> Unit,
    favorites: Set<Int>,
    cart: Map<Int, Int>,
    onAddToCart: (Medicine) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onMedicineClick: (Medicine) -> Unit,
    onBackClick: () -> Unit
) {
    var sortBy by remember { mutableStateOf("default") } // "default", "price_asc", "price_desc", "name"

    val sortedMedicines = remember(medicines, sortBy) {
        com.sakhovat.pharmacy.ui.SalomatiLogic.sortMedicines(medicines, sortBy)
    }

    val sortOptions = listOf(
        "default" to stringResource(R.string.catalog_sort_default),
        "price_asc" to stringResource(R.string.catalog_sort_price_asc),
        "price_desc" to stringResource(R.string.catalog_sort_price_desc),
        "name" to stringResource(R.string.catalog_sort_name)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
    ) {
        // ── Шапка ──────────────────────────────────────────────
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
                text = stringResource(R.string.catalog_title),
                color = SalomatiTextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }

        // ── Поиск ──────────────────────────────────────────────
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            placeholder = {
                Text(
                    stringResource(R.string.home_search_hint),
                    color = SalomatiTextSecond,
                    fontSize = 14.sp
                )
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = SalomatiGreen)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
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

        val categories = listOf(
            "all" to stringResource(R.string.catalog_all),
            "Лекарства" to stringResource(R.string.category_medicines),
            "Витамины" to stringResource(R.string.category_vitamins),
            "Косметика" to stringResource(R.string.category_cosmetics),
            "Оптика" to stringResource(R.string.category_optics),
            "Медтехника" to stringResource(R.string.category_medical),
            "Детские товары" to stringResource(R.string.category_children),
            "Для женщин" to stringResource(R.string.category_women)
        )

        // ── Горизонтальные чипсы категорий ─────────────────────
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            items(categories) { (key, label) ->
                val isSelected = selectedCategory.equals(key, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) SalomatiGreen else SalomatiCard)
                        .clickable { onCategoryChange(key) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else SalomatiTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // ── Строка сортировки ──────────────────────────────────
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            items(sortOptions) { (key, label) ->
                val isSelected = sortBy == key
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) SalomatiCardAlt else Color.Transparent)
                        .clickable { sortBy = key }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) SalomatiGreen else SalomatiTextSecond,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // ── Список лекарств ────────────────────────────────────
        if (sortedMedicines.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🔍", fontSize = 40.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.catalog_empty),
                        color = SalomatiTextSecond,
                        fontSize = 16.sp
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sortedMedicines) { medicine ->
                    CatalogMedicineCard(
                        medicine = medicine,
                        isFavorite = medicine.id in favorites,
                        cartCount = cart[medicine.id] ?: 0,
                        onAddToCart = { onAddToCart(medicine) },
                        onToggleFavorite = { onToggleFavorite(medicine.id) },
                        onClick = { onMedicineClick(medicine) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogMedicineCard(
    medicine: Medicine,
    isFavorite: Boolean,
    cartCount: Int,
    onAddToCart: () -> Unit,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Изображение препарата
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(SalomatiCardAlt, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                MedicineImage(
                    imageName = medicine.imageName,
                    modifier = Modifier
                        .size(65.dp)
                        .padding(4.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            // Описание
            Column(modifier = Modifier.weight(1f)) {
                // Категория
                Text(
                    text = medicine.category,
                    color = SalomatiGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(Modifier.height(2.dp))

                Text(
                    text = medicine.nameRu,
                    color = SalomatiTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(2.dp))

                Text(
                    text = medicine.descriptionRu,
                    color = SalomatiTextSecond,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )

                Spacer(Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${"%.2f".format(medicine.price)} ${stringResource(R.string.catalog_somoni)}",
                        color = SalomatiGreen,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.catalog_in_stock),
                        color = Color(0xFF4CAF50),
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Кнопки действий: избранное и корзина
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavorite) Color.Red else SalomatiTextSecond,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onAddToCart,
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (cartCount > 0) SalomatiGreenDark else SalomatiGreen,
                            CircleShape
                        )
                ) {
                    if (cartCount > 0) {
                        Text(
                            text = cartCount.toString(),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            Icons.Default.AddShoppingCart,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
