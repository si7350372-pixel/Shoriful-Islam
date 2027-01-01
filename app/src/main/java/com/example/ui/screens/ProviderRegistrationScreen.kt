package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Pending
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.BangladeshGeoData
import com.example.data.ServiceCatalog
import com.example.model.GeoPointBd
import com.example.model.UiState
import com.example.ui.components.CategoryBadge
import com.example.ui.components.InteractiveBdMap
import com.example.ui.components.ProviderAvatar
import com.example.ui.theme.NotoSansBengali
import com.example.viewmodel.DirectoryViewModel

@Composable
fun ProviderRegistrationScreen(
    viewModel: DirectoryViewModel,
    onOpenProvider: (String) -> Unit
) {
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val myProvidersState by viewModel.myProvidersState.collectAsStateWithLifecycle()

    var fullName by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf("electronics_mechanic") }
    var mobileNumber by remember { mutableStateOf("") }
    var whatsappNumber by remember { mutableStateOf("") }
    var division by remember { mutableStateOf(filters.areaFilter.division ?: "Dhaka") }
    var district by remember { mutableStateOf(filters.areaFilter.district ?: "Dhaka") }
    var upazila by remember { mutableStateOf(filters.areaFilter.upazila ?: "Savar") }
    var addressDetail by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var serviceHours by remember { mutableStateOf("9:00 AM - 9:00 PM") }
    var photoPreset by remember { mutableStateOf<String?>(null) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pinnedPoint by remember {
        mutableStateOf(BangladeshGeoData.coordinatesFor(division, district, upazila))
    }
    var formError by remember { mutableStateOf<String?>(null) }

    val districts = remember(division) { BangladeshGeoData.districtsFor(division) }
    val upazilas = remember(division, district) { BangladeshGeoData.upazilasFor(division, district) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedPhotoUri = uri
    }

    val myProviders = (myProvidersState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Join as a Service Provider",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "সার্ভিস প্রোভাইডার হিসেবে যুক্ত হোন — যাচাইয়ের পর লাইভ হবে",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = NotoSansBengali),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Profile Photo · প্রোফাইল ছবি",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (pickedPhotoUri != null) {
                            AsyncImage(
                                model = pickedPhotoUri,
                                contentDescription = "Selected photo preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        } else {
                            ProviderAvatar(photoLabel = photoPreset, categoryId = categoryId, size = 64.dp)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Choose Photo")
                            }
                            Text(
                                text = "Local preview only; cloud image uploads require Firebase Storage setup.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Or choose a cloud-synced portrait preset:", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(null to "Icon", "electronics" to "Technician", "agro" to "Agro Expert").forEach { (preset, label) ->
                            FilterChip(
                                selected = photoPreset == preset,
                                onClick = { photoPreset = preset },
                                label = { Text(label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { if (it.length <= 100) fullName = it },
                        label = { Text("Full Name / নাম *") },
                        placeholder = { Text("e.g., Rahim Uddin") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_full_name_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { if (it.length <= 100) businessName = it },
                        label = { Text("Shop / Center Name (Optional)") },
                        placeholder = { Text("e.g., Rahim Electronics & AC Care") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_business_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Text("Service Category · ক্যাটাগরি", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ServiceCatalog.categories) { cat ->
                            FilterChip(
                                selected = categoryId == cat.id,
                                onClick = { categoryId = cat.id },
                                label = {
                                    Text(
                                        "${cat.nameEn} · ${cat.nameBn}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = NotoSansBengali)
                                    )
                                },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = mobileNumber,
                            onValueChange = { if (it.length <= 24) mobileNumber = it },
                            label = { Text("Mobile *") },
                            placeholder = { Text("017XXXXXXXX") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reg_mobile_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = whatsappNumber,
                            onValueChange = { if (it.length <= 24) whatsappNumber = it },
                            label = { Text("WhatsApp") },
                            placeholder = { Text("017XXXXXXXX") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reg_whatsapp_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    Text("Division · বিভাগ", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BangladeshGeoData.divisions) { div ->
                            FilterChip(
                                selected = division == div.nameEn,
                                onClick = {
                                    division = div.nameEn
                                    val firstDist = div.districts.firstOrNull()
                                    district = firstDist?.nameEn ?: div.nameEn
                                    val firstUp = firstDist?.upazilas?.firstOrNull()
                                    upazila = firstUp?.nameEn ?: district
                                    pinnedPoint = BangladeshGeoData.coordinatesFor(division, district, upazila)
                                },
                                label = { Text("${div.nameEn} (${div.nameBn})") },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    if (districts.isNotEmpty()) {
                        Text("District · জেলা", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(districts) { dist ->
                                FilterChip(
                                    selected = district == dist.nameEn,
                                    onClick = {
                                        district = dist.nameEn
                                        upazila = dist.upazilas.firstOrNull()?.nameEn ?: dist.nameEn
                                        pinnedPoint = BangladeshGeoData.coordinatesFor(division, district, upazila)
                                    },
                                    label = { Text(dist.nameEn) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }

                    if (upazilas.isNotEmpty()) {
                        Text("Upazila / Thana · উপজেলা", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(upazilas) { up ->
                                FilterChip(
                                    selected = upazila == up.nameEn,
                                    onClick = {
                                        upazila = up.nameEn
                                        pinnedPoint = GeoPointBd(up.lat, up.lng)
                                    },
                                    label = { Text(up.nameEn) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = addressDetail,
                        onValueChange = { if (it.length <= 200) addressDetail = it },
                        label = { Text("Village / Market / Road Address *") },
                        placeholder = { Text("e.g., Station Bazar, Near Bus Stand") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_address_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = serviceHours,
                        onValueChange = { if (it.length <= 80) serviceHours = it },
                        label = { Text("Service Hours · সময়সূচি") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { if (it.length <= 500) bio = it },
                        label = { Text("Experience & Services Bio") },
                        placeholder = { Text("Describe your skills, brands serviced, or emergency availability…") },
                        minLines = 3,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_bio_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "Pin My Shop/Location on Map",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = String.format(
                            java.util.Locale.US,
                            "Pinned: %.4f° N, %.4f° E (tap map to adjust)",
                            pinnedPoint.latitude, pinnedPoint.longitude
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    InteractiveBdMap(
                        pins = emptyList(),
                        userLocation = pinnedPoint,
                        focusPoint = pinnedPoint,
                        pickMode = true,
                        pickedPoint = pinnedPoint,
                        onLocationPicked = { geo -> pinnedPoint = geo },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                }
            }
        }

        item {
            if (formError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formError.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            Button(
                onClick = {
                    formError = when {
                        fullName.trim().length < 2 -> "Please enter your full name (at least 2 characters)."
                        mobileNumber.trim().length < 3 -> "Please enter a valid mobile number."
                        addressDetail.trim().length < 2 -> "Please enter your village, market, or street address."
                        else -> null
                    }
                    if (formError == null) {
                        viewModel.submitProvider(
                            fullName = fullName,
                            businessName = businessName,
                            categoryId = categoryId,
                            mobileNumber = mobileNumber,
                            whatsappNumber = whatsappNumber,
                            division = division,
                            district = district,
                            upazila = upazila,
                            addressDetail = addressDetail,
                            bio = bio,
                            serviceHours = serviceHours,
                            latitude = pinnedPoint.latitude,
                            longitude = pinnedPoint.longitude,
                            photoLabel = photoPreset
                        ) {
                            fullName = ""
                            businessName = ""
                            mobileNumber = ""
                            whatsappNumber = ""
                            addressDetail = ""
                            bio = ""
                            pickedPhotoUri = null
                        }
                    }
                },
                enabled = !isMutating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_provider_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isMutating) {
                    CircularProgressIndicator(
                        Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Submit for Admin Approval")
                }
            }
        }

        if (myProviders.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    "My Listings (${myProviders.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(myProviders, key = { it.id }) { item ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenProvider(item.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            CategoryBadge(item.categoryId, filters.languageMode)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (item.isApproved) Icons.Rounded.CheckCircle else Icons.Rounded.Pending,
                                    contentDescription = null,
                                    tint = if (item.isApproved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (item.isApproved) "Approved & Live" else "Pending Admin Moderation",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.isApproved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.deleteProvider(item.id) }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete listing",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}
