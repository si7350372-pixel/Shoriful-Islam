package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BangladeshGeoData
import com.example.ui.components.ActionIntents
import com.example.ui.components.CascadingAreaFilterSheet
import com.example.ui.components.CategoryBadge
import com.example.ui.components.InteractiveBdMap
import com.example.ui.components.MapPinItem
import com.example.ui.components.providerToMapPin
import com.example.ui.theme.WhatsAppGreen
import com.example.viewmodel.DirectoryViewModel
import com.example.viewmodel.MapSourceFilter

@Composable
fun MapScreen(
    viewModel: DirectoryViewModel,
    onOpenProvider: (String) -> Unit
) {
    val context = LocalContext.current
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val refPoint by viewModel.referencePoint.collectAsStateWithLifecycle()
    val focusedPoint by viewModel.focusedMapPoint.collectAsStateWithLifecycle()
    val focusedProviderId by viewModel.focusedProviderId.collectAsStateWithLifecycle()
    val providers by viewModel.filteredProviders.collectAsStateWithLifecycle()
    val publicPlaces by viewModel.filteredPublicPlaces.collectAsStateWithLifecycle()

    var selectedPin by remember(focusedProviderId) {
        mutableStateOf<MapPinItem?>(
            focusedProviderId?.let { id ->
                providers.firstOrNull { it.id == id }?.let {
                    providerToMapPin(it.id, it.fullName, it.latitude, it.longitude, it.categoryId, false)
                }
            }
        )
    }
    var showAreaSheet by remember { mutableStateOf(false) }

    val mapPins = remember(providers, publicPlaces, filters.mapSourceFilter) {
        val communityPins = if (filters.mapSourceFilter != MapSourceFilter.PUBLIC_PLACES) {
            providers.map {
                providerToMapPin(it.id, it.fullName, it.latitude, it.longitude, it.categoryId, false)
            }
        } else emptyList()

        val osmPins = if (filters.mapSourceFilter != MapSourceFilter.COMMUNITY) {
            publicPlaces.map {
                providerToMapPin(it.placeId, it.name, it.latitude, it.longitude, it.categoryId, true)
            }
        } else emptyList()

        communityPins + osmPins
    }

    val selectedProvider = selectedPin?.takeIf { !it.isPublicPlace }?.let { pin ->
        providers.firstOrNull { it.id == pin.id }
    }
    val selectedPlace = selectedPin?.takeIf { it.isPublicPlace }?.let { pin ->
        publicPlaces.firstOrNull { it.placeId == pin.id }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Service Map · ম্যাপ",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap any pin to call, WhatsApp, or navigate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { showAreaSheet = true },
                modifier = Modifier.testTag("map_area_filter_button")
            ) {
                Icon(Icons.Rounded.FilterList, contentDescription = "Filter map area")
            }
            IconButton(
                onClick = { viewModel.refreshPublicPlaces() },
                modifier = Modifier.testTag("map_refresh_osm_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh public places")
            }
        }

        // Source toggle chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(
                listOf(
                    MapSourceFilter.ALL to "All (${providers.size + publicPlaces.size})",
                    MapSourceFilter.COMMUNITY to "Providers (${providers.size})",
                    MapSourceFilter.PUBLIC_PLACES to "Public Places (${publicPlaces.size})"
                )
            ) { (filter, label) ->
                FilterChip(
                    selected = filters.mapSourceFilter == filter,
                    onClick = { viewModel.setMapSourceFilter(filter) },
                    label = { Text(label) },
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        // Main Interactive Vector Geo-Map
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            InteractiveBdMap(
                pins = mapPins,
                userLocation = refPoint,
                selectedPinId = selectedPin?.id,
                focusPoint = focusedPoint,
                onPinSelected = { pin -> selectedPin = pin },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Selected pin preview card
        when {
            selectedProvider != null -> {
                val dist = viewModel.distanceFromReference(selectedProvider.latitude, selectedProvider.longitude)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedProvider.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${selectedProvider.addressDetail}, ${selectedProvider.upazila} · ${BangladeshGeoData.formatDistance(dist)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            CategoryBadge(selectedProvider.categoryId, filters.languageMode)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { ActionIntents.dialNumber(context, selectedProvider.mobileNumber) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Call")
                            }
                            if (selectedProvider.whatsappNumber.isNotBlank()) {
                                Button(
                                    onClick = {
                                        ActionIntents.openWhatsApp(context, selectedProvider.whatsappNumber, selectedProvider.fullName)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("WA")
                                }
                            }
                            OutlinedButton(
                                onClick = { onOpenProvider(selectedProvider.id) },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = "Details", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            selectedPlace != null -> {
                val dist = viewModel.distanceFromReference(selectedPlace.latitude, selectedPlace.longitude)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = selectedPlace.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${selectedPlace.address} · ${BangladeshGeoData.formatDistance(dist)} · ${selectedPlace.sourceLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (selectedPlace.phone.isNotBlank()) {
                                Button(
                                    onClick = { ActionIntents.dialNumber(context, selectedPlace.phone) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Call")
                                }
                            }
                            Button(
                                onClick = {
                                    ActionIntents.openGoogleMaps(context, selectedPlace.latitude, selectedPlace.longitude, selectedPlace.name)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Directions in Google Maps")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAreaSheet) {
        CascadingAreaFilterSheet(
            currentArea = filters.areaFilter,
            languageMode = filters.languageMode,
            onApply = viewModel::applyAreaFilter,
            onDetectGps = viewModel::detectCurrentLocation,
            onDismiss = { showAreaSheet = false }
        )
    }
}
