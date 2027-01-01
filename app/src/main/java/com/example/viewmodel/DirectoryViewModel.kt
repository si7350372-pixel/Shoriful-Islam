package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BangladeshGeoData
import com.example.data.OverpassPlacesService
import com.example.data.ServiceCatalog
import com.example.data.ServiceGroup
import com.example.data.ShebaRepository
import com.example.location.LocationHelper
import com.example.model.AreaFilter
import com.example.model.FavoriteProvider
import com.example.model.GeoPointBd
import com.example.model.LanguageMode
import com.example.model.ProviderReview
import com.example.model.PublicEstablishment
import com.example.model.ServiceProvider
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MapSourceFilter {
    ALL, COMMUNITY, PUBLIC_PLACES
}

data class DirectoryFilterState(
    val searchQuery: String = "",
    val selectedGroup: ServiceGroup? = null,
    val selectedCategoryId: String? = null,
    val areaFilter: AreaFilter = AreaFilter(),
    val mapSourceFilter: MapSourceFilter = MapSourceFilter.ALL,
    val languageMode: LanguageMode = LanguageMode.BOTH
)

class DirectoryViewModel(
    private val repository: ShebaRepository,
    private val overpassService: OverpassPlacesService,
    private val locationHelper: LocationHelper,
    private val currentUserId: String,
    private val currentUserDisplayName: String
) : ViewModel() {

    val isAdmin: Boolean = repository.isCurrentUserAdmin()

    private val _filters = MutableStateFlow(DirectoryFilterState())
    val filters: StateFlow<DirectoryFilterState> = _filters.asStateFlow()

    private val _referencePoint = MutableStateFlow(BangladeshGeoData.centerDhaka)
    val referencePoint: StateFlow<GeoPointBd> = _referencePoint.asStateFlow()

    private val _gpsLabel = MutableStateFlow<String?>(null)
    val gpsLabel: StateFlow<String?> = _gpsLabel.asStateFlow()

    private val _isDetectingLocation = MutableStateFlow(false)
    val isDetectingLocation: StateFlow<Boolean> = _isDetectingLocation.asStateFlow()

    private val _publicPlacesState = MutableStateFlow<UiState<List<PublicEstablishment>>>(UiState.Success(emptyList()))
    val publicPlacesState: StateFlow<UiState<List<PublicEstablishment>>> = _publicPlacesState.asStateFlow()

    private val _focusedMapPoint = MutableStateFlow<GeoPointBd?>(null)
    val focusedMapPoint: StateFlow<GeoPointBd?> = _focusedMapPoint.asStateFlow()

    private val _focusedProviderId = MutableStateFlow<String?>(null)
    val focusedProviderId: StateFlow<String?> = _focusedProviderId.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    // Two-Tier Flow Unwrapping for Approved Providers
    val approvedProvidersState: StateFlow<UiState<List<ServiceProvider>>> =
        repository.observeApprovedProviders()
            .map<List<ServiceProvider>, UiState<List<ServiceProvider>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load providers."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myProvidersState: StateFlow<UiState<List<ServiceProvider>>> =
        repository.observeMyProviders()
            .map<List<ServiceProvider>, UiState<List<ServiceProvider>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load your listings."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminProvidersState: StateFlow<UiState<List<ServiceProvider>>> =
        repository.observeAllProvidersForAdmin()
            .map<List<ServiceProvider>, UiState<List<ServiceProvider>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load moderation queue."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val favoritesState: StateFlow<UiState<List<FavoriteProvider>>> =
        repository.observeFavorites()
            .map<List<FavoriteProvider>, UiState<List<FavoriteProvider>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load saved providers."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val favoriteIds: StateFlow<Set<String>> = favoritesState
        .map { state ->
            if (state is UiState.Success) state.data.map { it.providerId }.toSet() else emptySet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val filteredProviders: StateFlow<List<ServiceProvider>> = combine(
        approvedProvidersState,
        filters,
        referencePoint
    ) { state, filter, refPt ->
        val list = if (state is UiState.Success) state.data else emptyList()
        val q = filter.searchQuery.trim().lowercase()

        list.filter { provider ->
            val groupMatch = filter.selectedGroup == null ||
                ServiceCatalog.byId(provider.categoryId).group == filter.selectedGroup
            val categoryMatch = filter.selectedCategoryId == null ||
                provider.categoryId == filter.selectedCategoryId
            val divMatch = filter.areaFilter.division.isNullOrBlank() ||
                provider.division.equals(filter.areaFilter.division, ignoreCase = true)
            val distMatch = filter.areaFilter.district.isNullOrBlank() ||
                provider.district.equals(filter.areaFilter.district, ignoreCase = true)
            val upMatch = filter.areaFilter.upazila.isNullOrBlank() ||
                provider.upazila.equals(filter.areaFilter.upazila, ignoreCase = true)
            val cat = ServiceCatalog.byId(provider.categoryId)
            val queryMatch = q.isBlank() ||
                provider.fullName.lowercase().contains(q) ||
                provider.businessName.orEmpty().lowercase().contains(q) ||
                provider.addressDetail.lowercase().contains(q) ||
                provider.district.lowercase().contains(q) ||
                provider.upazila.lowercase().contains(q) ||
                cat.nameEn.lowercase().contains(q) ||
                cat.nameBn.lowercase().contains(q) ||
                provider.bio.lowercase().contains(q)
            groupMatch && categoryMatch && divMatch && distMatch && upMatch && queryMatch
        }.sortedBy {
            BangladeshGeoData.haversineKm(refPt.latitude, refPt.longitude, it.latitude, it.longitude)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val filteredPublicPlaces: StateFlow<List<PublicEstablishment>> = combine(
        publicPlacesState,
        filters,
        referencePoint
    ) { state, filter, refPt ->
        val list = if (state is UiState.Success) state.data else emptyList()
        val q = filter.searchQuery.trim().lowercase()
        list.filter { place ->
            val groupMatch = filter.selectedGroup == null ||
                ServiceCatalog.byId(place.categoryId).group == filter.selectedGroup
            val catMatch = filter.selectedCategoryId == null || place.categoryId == filter.selectedCategoryId
            val cat = ServiceCatalog.byId(place.categoryId)
            val queryMatch = q.isBlank() ||
                place.name.lowercase().contains(q) ||
                place.address.lowercase().contains(q) ||
                cat.nameEn.lowercase().contains(q) ||
                cat.nameBn.lowercase().contains(q)
            groupMatch && catMatch && queryMatch
        }.sortedBy {
            BangladeshGeoData.haversineKm(refPt.latitude, refPt.longitude, it.latitude, it.longitude)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedProviderId = MutableStateFlow<String?>(null)
    private val _reviewsState = MutableStateFlow<UiState<List<ProviderReview>>>(UiState.Success(emptyList()))
    val reviewsState: StateFlow<UiState<List<ProviderReview>>> = _reviewsState.asStateFlow()

    init {
        loadUserPreferences()
        refreshPublicPlaces()
    }

    private fun loadUserPreferences() {
        viewModelScope.launch {
            repository.loadUserProfile().onSuccess { profile ->
                if (profile != null) {
                    val mode = LanguageMode.safeParse(profile.languageMode)
                    val area = AreaFilter(profile.division, profile.district, profile.upazila)
                    _filters.update { it.copy(languageMode = mode, areaFilter = area) }
                    if (profile.division != null || profile.district != null) {
                        _referencePoint.value = BangladeshGeoData.coordinatesFor(
                            profile.division, profile.district, profile.upazila
                        )
                    }
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _filters.update { it.copy(searchQuery = query) }
    }

    fun selectGroup(group: ServiceGroup?) {
        _filters.update {
            it.copy(
                selectedGroup = if (it.selectedGroup == group) null else group,
                selectedCategoryId = null
            )
        }
    }

    fun selectCategory(categoryId: String?) {
        _filters.update {
            it.copy(
                selectedCategoryId = if (it.selectedCategoryId == categoryId) null else categoryId,
                selectedGroup = if (categoryId != null) ServiceCatalog.byId(categoryId).group else it.selectedGroup
            )
        }
    }

    fun clearFilters() {
        _filters.update {
            it.copy(
                searchQuery = "",
                selectedGroup = null,
                selectedCategoryId = null,
                areaFilter = AreaFilter()
            )
        }
        _gpsLabel.value = null
    }

    fun applyAreaFilter(area: AreaFilter) {
        _filters.update { it.copy(areaFilter = area) }
        val pt = BangladeshGeoData.coordinatesFor(area.division, area.district, area.upazila)
        _referencePoint.value = pt
        _focusedMapPoint.value = pt
        _gpsLabel.value = listOfNotNull(area.upazila, area.district, area.division).firstOrNull()
        refreshPublicPlaces(pt)
        persistPreferences()
    }

    fun setMapSourceFilter(source: MapSourceFilter) {
        _filters.update { it.copy(mapSourceFilter = source) }
    }

    fun setLanguageMode(mode: LanguageMode) {
        _filters.update { it.copy(languageMode = mode) }
        persistPreferences()
    }

    private fun persistPreferences() {
        val f = _filters.value
        viewModelScope.launch {
            repository.upsertUserProfile(
                displayName = currentUserDisplayName,
                languageMode = f.languageMode,
                division = f.areaFilter.division,
                district = f.areaFilter.district,
                upazila = f.areaFilter.upazila
            )
        }
    }

    fun detectCurrentLocation() {
        viewModelScope.launch {
            _isDetectingLocation.value = true
            locationHelper.detectCurrentLocation()
                .onSuccess { result ->
                    _referencePoint.value = result.point
                    _focusedMapPoint.value = result.point
                    _gpsLabel.value = result.label
                    _filters.update {
                        it.copy(
                            areaFilter = AreaFilter(
                                division = result.division,
                                district = result.district,
                                upazila = result.upazila
                            )
                        )
                    }
                    _statusMessage.value = "Detected area: ${result.label}"
                    refreshPublicPlaces(result.point)
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Unable to detect GPS location."
                }
            _isDetectingLocation.value = false
        }
    }

    fun refreshPublicPlaces(center: GeoPointBd = _referencePoint.value) {
        viewModelScope.launch {
            _publicPlacesState.value = UiState.Loading
            overpassService.fetchNearbyEstablishments(center.latitude, center.longitude, radiusMeters = 7000)
                .onSuccess { places ->
                    _publicPlacesState.value = UiState.Success(places)
                }
                .onFailure { err ->
                    _publicPlacesState.value = UiState.Error(
                        err.localizedMessage ?: "Could not fetch nearby public establishments."
                    )
                }
        }
    }

    fun focusProviderOnMap(provider: ServiceProvider) {
        _focusedProviderId.value = provider.id
        _focusedMapPoint.value = GeoPointBd(provider.latitude, provider.longitude)
    }

    fun focusPointOnMap(point: GeoPointBd) {
        _focusedMapPoint.value = point
    }

    fun clearFocusedProvider() {
        _focusedProviderId.value = null
    }

    fun startObservingReviews(providerId: String) {
        if (_selectedProviderId.value == providerId) return
        _selectedProviderId.value = providerId
        viewModelScope.launch {
            _reviewsState.value = UiState.Loading
            repository.observeReviews(providerId)
                .map<List<ProviderReview>, UiState<List<ProviderReview>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load reviews."))
                }
                .collect { state ->
                    if (_selectedProviderId.value == providerId) {
                        _reviewsState.value = state
                    }
                }
        }
    }

    fun submitProvider(
        fullName: String,
        businessName: String,
        categoryId: String,
        mobileNumber: String,
        whatsappNumber: String,
        division: String,
        district: String,
        upazila: String,
        addressDetail: String,
        bio: String,
        serviceHours: String,
        latitude: Double,
        longitude: Double,
        photoLabel: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            repository.submitProvider(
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
                latitude = latitude,
                longitude = longitude,
                photoLabel = photoLabel
            ).onSuccess {
                _statusMessage.value = "Submitted! Pending admin verification (অ্যাডমিন অনুমোদনের অপেক্ষায়)."
                onSuccess()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Submission failed. Check your details."
            }
            _isMutating.value = false
        }
    }

    fun toggleFavorite(provider: ServiceProvider) {
        val saved = favoriteIds.value.contains(provider.id)
        viewModelScope.launch {
            repository.toggleFavorite(provider, saved)
                .onSuccess {
                    _statusMessage.value = if (saved) "Removed from saved." else "Saved to favorites!"
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not update saved state."
                }
        }
    }

    fun addReview(providerId: String, rating: Int, comment: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            repository.addReview(providerId, currentUserDisplayName, rating, comment)
                .onSuccess {
                    _statusMessage.value = "Thank you for your review!"
                    onDone()
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not post review."
                }
            _isMutating.value = false
        }
    }

    fun setApproval(providerId: String, approved: Boolean) {
        viewModelScope.launch {
            repository.setProviderApproval(providerId, approved)
                .onSuccess {
                    _statusMessage.value = if (approved) "Provider approved & live!" else "Provider hidden."
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Moderation update failed."
                }
        }
    }

    fun deleteProvider(providerId: String) {
        viewModelScope.launch {
            repository.deleteProvider(providerId)
                .onSuccess {
                    _statusMessage.value = "Listing deleted."
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Delete failed."
                }
        }
    }

    fun seedEmergencyDirectory() {
        viewModelScope.launch {
            _isMutating.value = true
            repository.seedVerifiedBangladeshEmergencyHelplines()
                .onSuccess { count ->
                    _statusMessage.value = if (count > 0) {
                        "Added $count verified Bangladesh emergency helplines!"
                    } else {
                        "Verified emergency helplines are already live."
                    }
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not seed helplines."
                }
            _isMutating.value = false
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun distanceFromReference(lat: Double, lng: Double): Double {
        val ref = _referencePoint.value
        return BangladeshGeoData.haversineKm(ref.latitude, ref.longitude, lat, lng)
    }

    fun providerById(id: String): ServiceProvider? {
        val approved = (approvedProvidersState.value as? UiState.Success)?.data.orEmpty()
        val mine = (myProvidersState.value as? UiState.Success)?.data.orEmpty()
        val admin = (adminProvidersState.value as? UiState.Success)?.data.orEmpty()
        return (approved + mine + admin).firstOrNull { it.id == id }
    }

    companion object {
        fun provideFactory(
            context: Context,
            userId: String,
            displayName: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                DirectoryViewModel(
                    repository = ShebaRepository(appContext),
                    overpassService = OverpassPlacesService(),
                    locationHelper = LocationHelper(appContext),
                    currentUserId = userId,
                    currentUserDisplayName = displayName
                )
            }
        }
    }
}
