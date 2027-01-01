package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ServiceCatalog
import com.example.data.ServiceGroup
import com.example.model.LanguageMode
import com.example.model.ServiceProvider
import com.example.model.UiState
import com.example.ui.components.ActionIntents
import com.example.ui.components.CascadingAreaFilterSheet
import com.example.ui.components.InteractiveBdMap
import com.example.ui.components.ProviderCard
import com.example.ui.components.PublicPlaceCard
import com.example.ui.components.providerToMapPin
import com.example.ui.theme.NotoSansBengali
import com.example.viewmodel.DirectoryViewModel

@Composable
fun HomeScreen(
    viewModel: DirectoryViewModel,
    onOpenMap: () -> Unit,
    onOpenProvider: (String) -> Unit,
    onOpenJoin: () -> Unit,
    onOpenAiStudio: () -> Unit
) {
    val context = LocalContext.current
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val refPoint by viewModel.referencePoint.collectAsStateWithLifecycle()
    val gpsLabel by viewModel.gpsLabel.collectAsStateWithLifecycle()
    val isDetecting by viewModel.isDetectingLocation.collectAsStateWithLifecycle()
    val providersState by viewModel.approvedProvidersState.collectAsStateWithLifecycle()
    val filteredProviders by viewModel.filteredProviders.collectAsStateWithLifecycle()
    val publicPlacesState by viewModel.publicPlacesState.collectAsStateWithLifecycle()
    val filteredPublicPlaces by viewModel.filteredPublicPlaces.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()

    var showAreaSheet by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) viewModel.detectCurrentLocation()
    }

    fun triggerGpsDetect() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            viewModel.detectCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val activeAreaLabel = gpsLabel
        ?: listOfNotNull(filters.areaFilter.upazila, filters.areaFilter.district, filters.areaFilter.division)
            .firstOrNull()
        ?: "All Bangladesh · সমগ্র বাংলাদেশ"

    val mapPins = remember(filteredProviders, filteredPublicPlaces) {
        filteredProviders.map {
            providerToMapPin(it.id, it.fullName, it.latitude, it.longitude, it.categoryId, isPublic = false)
        } + filteredPublicPlaces.take(20).map {
            providerToMapPin(it.placeId, it.name, it.latitude, it.longitude, it.categoryId, isPublic = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Header + Location Chip
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ShebaBD · সেবা বিডি",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = NotoSansBengali
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Find trusted local services across Bangladesh",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .testTag("language_cycle_button")
                            .clickable {
                                val next = when (filters.languageMode) {
                                    LanguageMode.BOTH -> LanguageMode.BN
                                    LanguageMode.BN -> LanguageMode.EN
                                    LanguageMode.EN -> LanguageMode.BOTH
                                }
                                viewModel.setLanguageMode(next)
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (filters.languageMode) {
                                    LanguageMode.BOTH -> "EN/বাং"
                                    LanguageMode.BN -> "বাংলা"
                                    LanguageMode.EN -> "EN"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Location Area Pill + GPS button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("area_filter_button")
                            .clickable { showAreaSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = activeAreaLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = NotoSansBengali),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Rounded.FilterList,
                                contentDescription = "Filter by division, district, upazila",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("gps_detect_button")
                            .clickable(enabled = !isDetecting) { triggerGpsDetect() },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isDetecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.MyLocation,
                                    contentDescription = "Detect GPS location",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Top Search Bar
                OutlinedTextField(
                    value = filters.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input"),
                    placeholder = {
                        Text(
                            text = if (filters.languageMode == LanguageMode.BN) {
                                "মিস্ত্রি, হাসপাতাল, ব্যাংক বা এলাকা খুঁজুন…"
                            } else {
                                "Search mechanic, hospital, bKash, or area…"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filters.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )
            }
        }

        // Emergency 999 / Quick Strip + Hero Banner
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.5f)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_bd_hero_banner)
                    } else null
                    AsyncImage(
                        model = R.drawable.img_bd_hero_banner,
                        contentDescription = "Bangladesh service map banner",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xD6003828),
                                        Color(0x70003828),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(16.dp)
                            .fillMaxWidth(0.75f)
                    ) {
                        Text(
                            text = "Emergency Helpline · ৯৯৯",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = NotoSansBengali),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Police, Ambulance & Fire Service 24/7",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { ActionIntents.dialNumber(context, "999") },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("call_999_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary
                                )
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Call 999")
                            }
                            OutlinedButton(
                                onClick = onOpenAiStudio,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("hero_ai_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("AI Help")
                            }
                        }
                    }
                }
            }
        }

        // 4 Service Category Groups
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (filters.languageMode == LanguageMode.BN) "সার্ভিস ক্যাটাগরি" else "Service Categories",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = NotoSansBengali),
                        fontWeight = FontWeight.Bold
                    )
                    if (filters.selectedGroup != null || filters.selectedCategoryId != null || filters.areaFilter.division != null) {
                        TextButton(
                            onClick = viewModel::clearFilters,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Clear all")
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ServiceGroup.entries) { group ->
                        val selected = filters.selectedGroup == group
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectGroup(group) },
                            label = {
                                Text(
                                    text = ServiceCatalog.groupLabel(group, filters.languageMode),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = NotoSansBengali)
                                )
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("group_chip_${group.name.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val visibleCategories = remember(filters.selectedGroup) {
                    filters.selectedGroup?.let { ServiceCatalog.categoriesInGroup(it) }
                        ?: ServiceCatalog.categories
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleCategories) { cat ->
                        val selected = filters.selectedCategoryId == cat.id
                        Surface(
                            modifier = Modifier
                                .testTag("category_chip_${cat.id}")
                                .clickable { viewModel.selectCategory(cat.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) cat.tint else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) cat.tint else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else cat.tint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when (filters.languageMode) {
                                        LanguageMode.BN -> cat.nameBn
                                        LanguageMode.EN -> cat.nameEn
                                        LanguageMode.BOTH -> "${cat.nameEn} · ${cat.nameBn}"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = NotoSansBengali),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive Map Preview
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (filters.languageMode == LanguageMode.BN) "ম্যাপ ভিউ" else "Nearby on Map",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = NotoSansBengali),
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = onOpenMap,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("expand_map_button")
                    ) {
                        Text("Open Full Map")
                    }
                }
                InteractiveBdMap(
                    pins = mapPins,
                    userLocation = refPoint,
                    showControls = false,
                    onPinSelected = { onOpenMap() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clickable(onClick = onOpenMap)
                )
            }
        }

        // Verified Community Providers Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (filters.languageMode == LanguageMode.BN) {
                        "ভেরিফায়েড সার্ভিস প্রোভাইডার (${filteredProviders.size})"
                    } else {
                        "Verified Providers (${filteredProviders.size})"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = NotoSansBengali),
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = onOpenJoin,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Join")
                }
            }
        }

        when (providersState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = (providersState as UiState.Error).message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (filteredProviders.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val previewPainter = if (LocalInspectionMode.current) {
                                    painterResource(R.drawable.img_empty_directory)
                                } else null
                                AsyncImage(
                                    model = R.drawable.img_empty_directory,
                                    contentDescription = "No providers found",
                                    placeholder = previewPainter,
                                    error = previewPainter,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth(0.7f)
                                        .aspectRatio(4f / 3f)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "No approved providers match this filter yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "আপনার এলাকায় প্রথম সার্ভিস প্রোভাইডার হিসেবে যুক্ত হোন!",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = NotoSansBengali),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = onOpenJoin,
                                    modifier = Modifier.height(48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Register a Service Provider")
                                }
                            }
                        }
                    }
                } else {
                    items(filteredProviders, key = { it.id }) { provider: ServiceProvider ->
                        ProviderCard(
                            provider = provider,
                            distanceKm = viewModel.distanceFromReference(provider.latitude, provider.longitude),
                            languageMode = filters.languageMode,
                            isSaved = favoriteIds.contains(provider.id),
                            onCardClick = { onOpenProvider(provider.id) },
                            onViewOnMap = {
                                viewModel.focusProviderOnMap(provider)
                                onOpenMap()
                            },
                            onToggleSave = { viewModel.toggleFavorite(provider) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }

        // Live Public Establishments from OpenStreetMap Overpass API
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Public Places (${filteredPublicPlaces.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Hospitals, Police, Fire Service & Banks (OpenStreetMap Live)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { viewModel.refreshPublicPlaces() },
                    modifier = Modifier.testTag("refresh_public_places_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh live public places")
                }
            }
        }

        when (publicPlacesState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(
                        text = (publicPlacesState as UiState.Error).message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
            is UiState.Success -> {
                items(filteredPublicPlaces.take(8), key = { it.placeId }) { place ->
                    PublicPlaceCard(
                        place = place,
                        distanceKm = viewModel.distanceFromReference(place.latitude, place.longitude),
                        languageMode = filters.languageMode,
                        onViewOnMap = {
                            viewModel.focusPointOnMap(com.example.model.GeoPointBd(place.latitude, place.longitude))
                            onOpenMap()
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    if (showAreaSheet) {
        CascadingAreaFilterSheet(
            currentArea = filters.areaFilter,
            languageMode = filters.languageMode,
            onApply = viewModel::applyAreaFilter,
            onDetectGps = { triggerGpsDetect() },
            onDismiss = { showAreaSheet = false }
        )
    }
}
