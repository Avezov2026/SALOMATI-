package com.sakhovat.pharmacy.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Hospital
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Каталог больниц, поликлиник и медицинских центров.
 */
@Composable
fun HospitalsScreen(
    hospitals: List<Hospital>,
    onBackClick: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCity by remember { mutableStateOf("Все") }
    val context = LocalContext.current

    val cities = listOf("Все", "Душанбе", "Худжанд", "Куляб", "Бохтар")

    val filteredHospitals = hospitals.filter { h ->
        val matchesQuery = searchQuery.isBlank() ||
                h.name.contains(searchQuery, ignoreCase = true) ||
                h.typeRu.contains(searchQuery, ignoreCase = true) ||
                h.address.contains(searchQuery, ignoreCase = true)
        val matchesCity = selectedCity == "Все" || h.city.equals(selectedCity, ignoreCase = true)
        matchesQuery && matchesCity
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
    ) {
        // Шапка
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
                text = stringResource(R.string.category_hospitals),
                color = SalomatiTextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }

        // Поиск больниц
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            placeholder = {
                Text(
                    stringResource(R.string.hospital_search_hint),
                    color = SalomatiTextSecond,
                    fontSize = 14.sp
                )
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = SalomatiGreen)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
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

        // Чипсы городов
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            items(cities) { city ->
                val isSelected = selectedCity == city
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) SalomatiGreen else SalomatiCard)
                        .clickable { selectedCity = city }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = city,
                        color = if (isSelected) Color.White else SalomatiTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // Список учреждений
        if (filteredHospitals.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Медицинские учреждения не найдены",
                    color = SalomatiTextSecond,
                    fontSize = 16.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredHospitals) { hospital ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SalomatiCard)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(Color(0xFFCE93D8).copy(alpha = 0.15f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.LocalHospital,
                                            contentDescription = null,
                                            tint = Color(0xFFCE93D8),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = hospital.name,
                                            color = SalomatiTextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = hospital.typeRu,
                                            color = SalomatiGreen,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(
                                        onClick = {
                                            openMapQuery(context, "${hospital.city}, ${hospital.address}")
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(SalomatiCardAlt, CircleShape)
                                    ) {
                                        Icon(
                                            Icons.Default.Map,
                                            contentDescription = stringResource(R.string.btn_on_map),
                                            tint = Color(0xFFCE93D8),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_DIAL).apply {
                                                data = Uri.parse("tel:${hospital.phone}")
                                            }
                                            context.startActivity(intent)
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(SalomatiCardAlt, CircleShape)
                                    ) {
                                        Icon(
                                            Icons.Default.Phone,
                                            contentDescription = null,
                                            tint = SalomatiGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Адрес
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = SalomatiTextSecond, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${hospital.city}, ${hospital.address}",
                                    color = SalomatiTextSecond,
                                    fontSize = 13.sp
                                )
                            }

                            Spacer(Modifier.height(6.dp))

                            // График
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, tint = SalomatiGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = hospital.workingHours,
                                    color = SalomatiGreen,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
