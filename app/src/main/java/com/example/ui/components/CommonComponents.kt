package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BangladeshGeoData
import com.example.data.ServiceCatalog
import com.example.model.AreaFilter
import com.example.model.LanguageMode
import com.example.model.PublicEstablishment
import com.example.model.ServiceProvider
import com.example.ui.theme.NotoSansBengali
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.WhatsAppGreen

object ActionIntents {
    fun dialNumber(context: Context, rawPhone: String) {
        val clean = rawPhone.replace(Regex("[^0-9+]"), "")
        if (clean.isBlank()) {
            Toast.makeText(context, "Phone number unavailable", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
        } catch (_: Exception) {
            Toast.makeText(context, "No dialer app available", Toast.LENGTH_SHORT).show()
        }
    }

    fun openWhatsApp(context: Context, rawPhone: String, providerName: String) {
        val digits = rawPhone.replace(Regex("[^0-9]"), "")
        val bdNumber = when {
            digits.startsWith("880") -> digits
            digits.startsWith("01") -> "88$digits"
            else -> digits
        }
        if (bdNumber.length < 10) {
            Toast.makeText(context, "WhatsApp number not provided", Toast.LENGTH_SHORT).show()
            return
        }
        val text = Uri.encode("Hello $providerName, I found your contact on ShebaBD.")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$bdNumber?text=$text")))
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open WhatsApp", Toast.LENGTH_SHORT).show()
        }
    }

    fun openGoogleMaps(context: Context, lat: Double, lng: Double, label: String) {
        val encoded = Uri.encode(label)
        val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($encoded)")
        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to open Maps", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
fun ProviderAvatar(
    photoLabel: String?,
    categoryId: String,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val cat = ServiceCatalog.byId(categoryId)
    val drawableRes = when (photoLabel) {
        "agro" -> R.drawable.img_provider_agro
        "electronics" -> R.drawable.img_provider_electronics
        else -> null
    }
    if (drawableRes != null) {
        val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
        AsyncImage(
            model = drawableRes,
            contentDescription = "Service provider photo",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(16.dp))
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(16.dp))
                .background(cat.tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = cat.icon,
                contentDescription = cat.nameEn,
                tint = cat.tint,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}

@Composable
fun CategoryBadge(
    categoryId: String,
    languageMode: LanguageMode,
    modifier: Modifier = Modifier
) {
    val cat = ServiceCatalog.byId(categoryId)
    Surface(
        modifier = modifier,
        color = cat.tint.copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = cat.icon,
                contentDescription = null,
                tint = cat.tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = when (languageMode) {
                    LanguageMode.BN -> cat.nameBn
                    LanguageMode.EN -> cat.nameEn
                    LanguageMode.BOTH -> "${cat.nameEn} · ${cat.nameBn}"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (languageMode != LanguageMode.EN) NotoSansBengali else MaterialTheme.typography.labelSmall.fontFamily
                ),
                color = cat.tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ProviderCard(
    provider: ServiceProvider,
    distanceKm: Double,
    languageMode: LanguageMode,
    isSaved: Boolean,
    onCardClick: () -> Unit,
    onViewOnMap: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasWhatsApp = provider.whatsappNumber.isNotBlank()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("provider_card_${provider.id}")
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                ProviderAvatar(
                    photoLabel = provider.photoLabel,
                    categoryId = provider.categoryId,
                    size = 58.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = provider.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (provider.isApproved) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified provider",
                                tint = VerifiedBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (!provider.businessName.isNullOrBlank()) {
                        Text(
                            text = provider.businessName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    CategoryBadge(categoryId = provider.categoryId, languageMode = languageMode)
                }
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("save_provider_${provider.id}")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isSaved) "Remove bookmark" else "Save provider",
                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${provider.addressDetail}, ${provider.upazila}, ${provider.district}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = BangladeshGeoData.formatDistance(distanceKm),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = provider.serviceHours,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!provider.isApproved) {
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Pending Review",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Prominent One-Tap Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { ActionIntents.dialNumber(context, provider.mobileNumber) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("call_provider_${provider.id}"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (languageMode == LanguageMode.BN) "সরাসরি কল" else "Call",
                        maxLines = 1,
                        fontFamily = if (languageMode == LanguageMode.BN) NotoSansBengali else null
                    )
                }

                if (hasWhatsApp) {
                    Button(
                        onClick = {
                            ActionIntents.openWhatsApp(context, provider.whatsappNumber, provider.fullName)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("whatsapp_provider_${provider.id}"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Message,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (languageMode == LanguageMode.BN) "হোয়াটসঅ্যাপ" else "WhatsApp",
                            maxLines = 1,
                            fontFamily = if (languageMode == LanguageMode.BN) NotoSansBengali else null
                        )
                    }
                }

                OutlinedButton(
                    onClick = onViewOnMap,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("map_provider_${provider.id}"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = "View on Map", modifier = Modifier.size(18.dp))
                    if (!hasWhatsApp) {
                        Spacer(Modifier.width(6.dp))
                        Text(if (languageMode == LanguageMode.BN) "ম্যাপ" else "Map", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun PublicPlaceCard(
    place: PublicEstablishment,
    distanceKm: Double,
    languageMode: LanguageMode,
    onViewOnMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("public_place_${place.placeId}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProviderAvatar(photoLabel = null, categoryId = place.categoryId, size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryBadge(categoryId = place.categoryId, languageMode = languageMode)
                        Text(
                            text = place.sourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = BangladeshGeoData.formatDistance(distanceKm),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = place.address,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (place.phone.isNotBlank()) {
                    Button(
                        onClick = { ActionIntents.dialNumber(context, place.phone) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Call", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onViewOnMap,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pin", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        ActionIntents.openGoogleMaps(context, place.latitude, place.longitude, place.name)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Go", maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CascadingAreaFilterSheet(
    currentArea: AreaFilter,
    languageMode: LanguageMode,
    onApply: (AreaFilter) -> Unit,
    onDetectGps: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var division by remember { mutableStateOf(currentArea.division) }
    var district by remember { mutableStateOf(currentArea.district) }
    var upazila by remember { mutableStateOf(currentArea.upazila) }

    val districts = remember(division) { BangladeshGeoData.districtsFor(division) }
    val upazilas = remember(division, district) { BangladeshGeoData.upazilasFor(division, district) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Select Bangladesh Area",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "বিভাগ → জেলা → উপজেলা / থানা নির্বাচন করুন",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = NotoSansBengali),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    onDetectGps()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sheet_detect_gps_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Use My Current GPS Location")
            }

            Spacer(Modifier.height(16.dp))
            Text("Division · বিভাগ", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = division == null,
                        onClick = { division = null; district = null; upazila = null },
                        label = { Text("All BD") },
                        modifier = Modifier.height(48.dp)
                    )
                }
                items(BangladeshGeoData.divisions) { div ->
                    FilterChip(
                        selected = division == div.nameEn,
                        onClick = {
                            division = div.nameEn
                            district = null
                            upazila = null
                        },
                        label = {
                            Text(
                                when (languageMode) {
                                    LanguageMode.BN -> div.nameBn
                                    LanguageMode.EN -> div.nameEn
                                    LanguageMode.BOTH -> "${div.nameEn} (${div.nameBn})"
                                }
                            )
                        },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }

            if (districts.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("District · জেলা", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = district == null,
                            onClick = { district = null; upazila = null },
                            label = { Text("All") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                    items(districts) { dist ->
                        FilterChip(
                            selected = district == dist.nameEn,
                            onClick = {
                                district = dist.nameEn
                                upazila = null
                            },
                            label = {
                                Text(
                                    when (languageMode) {
                                        LanguageMode.BN -> dist.nameBn
                                        LanguageMode.EN -> dist.nameEn
                                        LanguageMode.BOTH -> "${dist.nameEn} (${dist.nameBn})"
                                    }
                                )
                            },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            if (upazilas.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("Upazila / Thana · উপজেলা / থানা", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = upazila == null,
                            onClick = { upazila = null },
                            label = { Text("All") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                    items(upazilas) { up ->
                        FilterChip(
                            selected = upazila == up.nameEn,
                            onClick = { upazila = up.nameEn },
                            label = {
                                Text(
                                    when (languageMode) {
                                        LanguageMode.BN -> up.nameBn
                                        LanguageMode.EN -> up.nameEn
                                        LanguageMode.BOTH -> "${up.nameEn} (${up.nameBn})"
                                    }
                                )
                            },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = {
                        onApply(AreaFilter())
                        onDismiss()
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Reset")
                }
                Button(
                    onClick = {
                        onApply(AreaFilter(division, district, upazila))
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("apply_area_filter_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Apply Area Filter")
                }
            }
        }
    }
}

@Composable
fun RatingRow(rating: Double, reviewCount: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = if (reviewCount > 0) String.format(java.util.Locale.US, "%.1f", rating) else "New",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (reviewCount > 0) "($reviewCount reviews)" else "(No reviews yet)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
