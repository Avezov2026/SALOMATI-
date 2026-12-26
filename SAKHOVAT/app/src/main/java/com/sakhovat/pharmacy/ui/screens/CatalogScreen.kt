package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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

/**
 * Каталог лекарств в современном виде: крупная сетка 2 колонки,
 * «воздушный» поиск, чипы категорий и сортировки.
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
    onBackClick: () -> Unit,
    onCartClick: () -> Unit
) {
    var sortBy by remember { mutableStateOf("default") } // "default", "price_asc", "price_desc", "name"
    val flyState = rememberCartFlyState()

    val sortedMedicines = remember(medicines, sortBy) {
        com.sakhovat.pharmacy.ui.SalomatiLogic.sortMedicines(medicines, sortBy)
    }

    val sortOptions = listOf(
        "default" to stringResource(R.string.catalog_sort_default),
        "price_asc" to stringResource(R.string.catalog_sort_price_asc),
        "price_desc" to stringResource(R.string.catalog_sort_price_desc),
        "name" to stringResource(R.string.catalog_sort_name)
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

    Box(modifier = Modifier.fillMaxSize().cartFlyRoot(flyState)) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            CatalogHeader(
                count = sortedMedicines.size,
                onBackClick = onBackClick
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            SearchField(
                query = searchQuery,
                onQueryChange = onSearchChange
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            CategoryChips(
                categories = categories,
                selectedCategory = selectedCategory,
                onCategoryChange = onCategoryChange
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            SortRow(
                sortOptions = sortOptions,
                sortBy = sortBy,
                onSortChange = { sortBy = it }
            )
        }

        if (sortedMedicines.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyCatalog()
            }
        } else {
            items(sortedMedicines) { medicine ->
                CatalogMedicineCard(
                    medicine = medicine,
                    isFavorite = medicine.id in favorites,
                    cartCount = cart[medicine.id] ?: 0,
                    onAddToCart = { position ->
                        onAddToCart(medicine)
                        flyState.launch(position)
                    },
                    onToggleFavorite = { onToggleFavorite(medicine.id) },
                    onClick = { onMedicineClick(medicine) }
                )
            }
        }
    }

        CartIconWithBadge(
            cartCount = cart.values.sum(),
            onClick = onCartClick,
            onPositioned = flyState::updateTarget,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.dp, end = 16.dp)
        )

        CartFlyHost(flyState)
    }
}

// ─── Шапка ────────────────────────────────────────────────────

@Composable
private fun CatalogHeader(
    count: Int,
    onBackClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = SalomatiSurface,
            shadowElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        ) {
            IconButton(onClick = onBackClick, modifier = Modifier.size(42.dp)) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.btn_back),
                    tint = SalomatiTextPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.catalog_title),
                color = SalomatiTextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp
            )
            Text(
                text = stringResource(R.string.catalog_found, count),
                color = SalomatiTextSecond,
                fontSize = 12.sp
            )
        }
    }
}

// ─── Поиск ────────────────────────────────────────────────────

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = {
            Text(
                stringResource(R.string.home_search_hint),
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
        shape = RoundedCornerShape(16.dp),
        textStyle = LocalTextStyle.current.copy(
            color = SalomatiTextPrimary,
            fontSize = 15.sp
        ),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = SalomatiSurface,
            unfocusedContainerColor = SalomatiSurface,
            disabledContainerColor = SalomatiSurface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedTextColor = SalomatiTextPrimary,
            unfocusedTextColor = SalomatiTextPrimary,
            disabledTextColor = SalomatiTextPrimary,
            cursorColor = SalomatiGreen
        )
    )
}

// ─── Категории ────────────────────────────────────────────────

@Composable
private fun CategoryChips(
    categories: List<Pair<String, String>>,
    selectedCategory: String,
    onCategoryChange: (String) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(categories.size) { index ->
            val (key, label) = categories[index]
            val isSelected = selectedCategory.equals(key, ignoreCase = true)

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) SalomatiGreen else SalomatiSurface,
                onClick = { onCategoryChange(key) }
            ) {
                Text(
                    text = label,
                    color = if (isSelected) Color.White else SalomatiTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }
    }
}

// ─── Сортировка ───────────────────────────────────────────────

@Composable
private fun SortRow(
    sortOptions: List<Pair<String, String>>,
    sortBy: String,
    onSortChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.Sort,
            contentDescription = null,
            tint = SalomatiTextSecond,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.catalog_sort_label),
            color = SalomatiTextSecond,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.width(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(sortOptions.size) { index ->
                val (key, label) = sortOptions[index]
                val isSelected = sortBy == key

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) SalomatiCardAlt else Color.Transparent)
                        .clickable { onSortChange(key) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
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
    }
}

// ─── Пустой каталог ───────────────────────────────────────────

@Composable
private fun EmptyCatalog() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(SalomatiCardAlt, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.SearchOff,
                contentDescription = null,
                tint = SalomatiGreen,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.catalog_empty),
            color = SalomatiTextSecond,
            fontSize = 15.sp
        )
    }
}

// ─── Карточка товара в сетке ──────────────────────────────────

@Composable
private fun CatalogMedicineCard(
    medicine: Medicine,
    isFavorite: Boolean,
    cartCount: Int,
    onAddToCart: (Offset) -> Unit,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    var addPosition by remember { mutableStateOf(Offset.Zero) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SalomatiCardAlt),
                contentAlignment = Alignment.Center
            ) {
                MedicineImage(
                    imageName = medicine.imageName,
                    modifier = Modifier
                        .size(88.dp)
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

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SalomatiSurface.copy(alpha = 0.90f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = medicine.category,
                        color = SalomatiGreen,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(Modifier.height(9.dp))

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

            Spacer(Modifier.height(4.dp))

            Text(
                text = medicine.descriptionRu,
                color = SalomatiTextSecond,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${"%.2f".format(medicine.price)} ${stringResource(R.string.catalog_somoni)}",
                        color = SalomatiGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.catalog_in_stock),
                        color = Color(0xFF16A34A),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (cartCount > 0) SalomatiGreenDark else SalomatiGreen)
                        .onGloballyPositioned { coordinates ->
                            addPosition = coordinates.boundsInRoot().center
                        }
                        .clickable { onAddToCart(addPosition) },
                    contentAlignment = Alignment.Center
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
                            Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.catalog_add_to_cart),
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
