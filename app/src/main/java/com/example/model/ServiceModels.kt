package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class LanguageMode {
    BOTH, BN, EN;

    companion object {
        fun safeParse(raw: String?): LanguageMode =
            entries.firstOrNull { it.name == raw } ?: BOTH
    }
}

enum class ProviderSource {
    COMMUNITY, PUBLIC_DIRECTORY;

    companion object {
        fun safeParse(raw: String?): ProviderSource =
            entries.firstOrNull { it.name == raw } ?: COMMUNITY
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val languageMode: String = LanguageMode.BOTH.name,
    val division: String? = null,
    val district: String? = null,
    val upazila: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteProvider(
    @DocumentId val id: String = "",
    val userId: String = "",
    val providerId: String = "",
    val providerName: String = "",
    val categoryId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceProvider(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val fullName: String = "",
    val businessName: String? = null,
    val categoryId: String = "electronics_mechanic",
    val mobileNumber: String = "",
    val whatsappNumber: String = "",
    val division: String = "Dhaka",
    val district: String = "Dhaka",
    val upazila: String = "Savar",
    val addressDetail: String = "",
    val bio: String = "",
    val serviceHours: String = "9:00 AM - 9:00 PM",
    val latitude: Double = 23.8103,
    val longitude: Double = 90.4125,
    @get:PropertyName("isApproved")
    @PropertyName("isApproved")
    val isApproved: Boolean = false,
    val sourceType: String = ProviderSource.COMMUNITY.name,
    val photoLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProviderReview(
    @DocumentId val id: String = "",
    val reviewerUid: String = "",
    val reviewerName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/** Public establishment fetched live from OpenStreetMap Overpass API or Google Places API */
data class PublicEstablishment(
    val placeId: String,
    val name: String,
    val categoryId: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val phone: String = "",
    val sourceLabel: String = "OpenStreetMap Live"
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class GeoPointBd(
    val latitude: Double,
    val longitude: Double
)

data class UpazilaEntry(
    val nameEn: String,
    val nameBn: String,
    val lat: Double,
    val lng: Double
)

data class DistrictEntry(
    val nameEn: String,
    val nameBn: String,
    val lat: Double,
    val lng: Double,
    val upazilas: List<UpazilaEntry>
)

data class DivisionEntry(
    val nameEn: String,
    val nameBn: String,
    val lat: Double,
    val lng: Double,
    val districts: List<DistrictEntry>
)

data class AreaFilter(
    val division: String? = null,
    val district: String? = null,
    val upazila: String? = null
)
