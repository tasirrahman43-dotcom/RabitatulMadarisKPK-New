package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.data.KPK_DISTRICTS
import com.example.data.Madrasa
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone

@Composable
fun DirectoryScreen(
    strings: AppStrings,
    lang: AppLanguage,
    madrasasState: UiState<List<Madrasa>>
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedDistrict by remember { mutableStateOf("ALL") }
    var selectedMadrasa by remember { mutableStateOf<Madrasa?>(null) }

    val allMadrasas = (madrasasState as? UiState.Success)?.data.orEmpty()
    val filtered by remember(allMadrasas, searchQuery, selectedDistrict) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            allMadrasas.filter { m ->
                val districtMatch = selectedDistrict == "ALL" || m.district.equals(selectedDistrict, ignoreCase = true)
                val queryMatch = q.isEmpty() ||
                    m.name.lowercase().contains(q) ||
                    m.nameUrdu.lowercase().contains(q) ||
                    m.namePashto.lowercase().contains(q) ||
                    m.wifaqNumber.lowercase().contains(q) ||
                    m.city.lowercase().contains(q) ||
                    m.tehsil.lowercase().contains(q) ||
                    m.nazimName.lowercase().contains(q) ||
                    m.mohtamimName.lowercase().contains(q) ||
                    m.district.lowercase().contains(q)
                districtMatch && queryMatch
            }
        }
    }

    val availableDistricts = remember(allMadrasas) {
        (allMadrasas.map { it.district }.distinct() + KPK_DISTRICTS.take(10)).distinct().sorted()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("directory_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Text(
                    text = strings.directoryTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = strings.cancelAction)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("directory_search_input")
                )
            }
        }

        item {
            LazyRow(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedDistrict == "ALL",
                        onClick = { selectedDistrict = "ALL" },
                        label = { Text(strings.allDistricts) }
                    )
                }
                items(availableDistricts) { district ->
                    FilterChip(
                        selected = selectedDistrict == district,
                        onClick = { selectedDistrict = district },
                        label = { Text(district) }
                    )
                }
            }
        }

        when (madrasasState) {
            is UiState.Loading -> item { LoadingBanner(strings.loadingText) }
            is UiState.Error -> item {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    ErrorBanner(madrasasState.message)
                }
            }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    item {
                        Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                            EmptyStateCard(
                                icon = Icons.Default.AccountBalance,
                                title = strings.noMadrasasFound,
                                hint = strings.noMadrasasHint
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { m ->
                        Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                            MadrasaDirectoryCard(
                                madrasa = m,
                                strings = strings,
                                lang = lang,
                                onClick = { selectedMadrasa = m }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    selectedMadrasa?.let { m ->
        AlertDialog(
            onDismissRequest = { selectedMadrasa = null },
            title = {
                Text(
                    text = m.localizedName(lang),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(label = "${strings.wifaqNoLabel}: ${m.wifaqNumber}", tone = StatusTone.APPROVED)
                    DetailLine(strings.nazimNameLabel, m.displayNazim())
                    DetailLine(strings.districtLabel, "${m.district} (${m.displayTehsil()})")
                    if (m.address.isNotBlank()) DetailLine(strings.venueLabel, m.address)
                    DetailLine(strings.phoneLabel, m.publicPhone)
                    if (m.studentCount > 0) DetailLine(strings.studentsLabel, m.studentCount.toString())
                    if (m.establishedYear > 0) DetailLine(strings.establishedLabel, m.establishedYear.toString())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${m.publicPhone}"))
                    runCatching { context.startActivity(dialIntent) }
                }) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.callAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedMadrasa = null }) {
                    Text(strings.closeAction)
                }
            }
        )
    }
}

@Composable
private fun MadrasaDirectoryCard(
    madrasa: Madrasa,
    strings: AppStrings,
    lang: AppLanguage,
    onClick: () -> Unit
) {
    val catLabel = when (madrasa.category.uppercase()) {
        "GIRLS" -> strings.categoryGirls
        "BOTH" -> strings.categoryBoth
        else -> strings.categoryBoys
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = madrasa.wifaqNumber,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                StatusPill(label = catLabel, tone = StatusTone.GOLD)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = madrasa.localizedName(lang),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${strings.nazimNameLabel}: ${madrasa.displayNazim()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${madrasa.displayTehsil()}, ${madrasa.district}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
