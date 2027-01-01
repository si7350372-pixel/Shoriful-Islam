package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.FavoriteProvider
import com.example.model.LanguageMode
import com.example.model.ProviderReview
import com.example.model.ProviderSource
import com.example.model.ServiceProvider
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

const val ADMIN_EMAIL = "si7350372@gmail.com"

class ShebaRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    /** Public directory query — strictly aligned with firestore.rules `resource.data.isApproved == true` */
    fun observeApprovedProviders(): Flow<List<ServiceProvider>> = flow {
        val uid = requireUserId()
        val path = "providers"
        emitAll(
            db.collection(path)
                .whereEqualTo("isApproved", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ServiceProvider::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /** Signed-in user's own listings — strictly aligned with `resource.data.ownerId == request.auth.uid` */
    fun observeMyProviders(): Flow<List<ServiceProvider>> = flow {
        val uid = requireUserId()
        val path = "providers"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ServiceProvider::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /** Admin moderation queue — invoked ONLY when verified admin is signed in */
    fun observeAllProvidersForAdmin(): Flow<List<ServiceProvider>> = flow {
        val uid = requireUserId()
        if (!isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "providers"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ServiceProvider::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFavorites(): Flow<List<FavoriteProvider>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FavoriteProvider::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeReviews(providerId: String): Flow<List<ProviderReview>> = flow {
        val uid = requireUserId()
        val path = "providers/$providerId/reviews"
        emitAll(
            db.collection("providers").document(providerId).collection("reviews")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ProviderReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(
        displayName: String,
        languageMode: LanguageMode,
        division: String?,
        district: String?,
        upazila: String?
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val existing = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "ShebaBD User" }.take(80)
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "displayName" to safeName,
                    "languageMode" to languageMode.name,
                    "division" to division?.take(50),
                    "district" to district?.take(50),
                    "upazila" to upazila?.take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "languageMode" to languageMode.name,
                    "division" to division?.take(50),
                    "district" to district?.take(50),
                    "upazila" to upazila?.take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun loadUserProfile(): Result<UserProfile?> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snap = docRef.get().await()
            val profile = if (snap.exists()) {
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun submitProvider(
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
        photoLabel: String?
    ): Result<String> {
        var path = "providers"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            val cleanMobile = mobileNumber.trim()
            val cleanAddress = addressDetail.trim()
            require(cleanName.length in 2..100) { "Full name must be 2 to 100 characters." }
            require(cleanMobile.length in 3..24) { "Enter a valid mobile or helpline number." }
            require(cleanAddress.length in 2..200) { "Please enter your village, market, or street address." }
            require(latitude in 20.0..27.5 && longitude in 87.5..93.5) {
                "Pinned location must be inside Bangladesh bounds."
            }

            val docRef = db.collection("providers").document()
            path = docRef.path
            // Never include "id" key; omit null optional keys to align with rules
            val payload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "fullName" to cleanName,
                "businessName" to businessName.trim().takeIf { it.isNotEmpty() }?.take(100),
                "categoryId" to categoryId.trim().take(60),
                "mobileNumber" to cleanMobile.take(24),
                "whatsappNumber" to whatsappNumber.trim().take(24),
                "division" to division.trim().take(50),
                "district" to district.trim().take(50),
                "upazila" to upazila.trim().take(60),
                "addressDetail" to cleanAddress.take(200),
                "bio" to bio.trim().take(500),
                "serviceHours" to serviceHours.trim().ifBlank { "9:00 AM - 9:00 PM" }.take(80),
                "latitude" to latitude,
                "longitude" to longitude,
                "isApproved" to false,
                "sourceType" to ProviderSource.COMMUNITY.name,
                "photoLabel" to photoLabel?.takeIf { it.isNotBlank() }?.take(60),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setProviderApproval(providerId: String, approved: Boolean): Result<Unit> {
        val path = "providers/$providerId"
        return try {
            requireUserId()
            require(isCurrentUserAdmin()) { "Only verified admins can change approval status." }
            db.collection("providers").document(providerId)
                .update(
                    mapOf(
                        "isApproved" to approved,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProvider(providerId: String): Result<Unit> {
        val path = "providers/$providerId"
        return try {
            requireUserId()
            db.collection("providers").document(providerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedVerifiedBangladeshEmergencyHelplines(): Result<Int> {
        return try {
            val uid = requireUserId()
            if (!isCurrentUserAdmin()) {
                return Result.failure(IllegalStateException("Only admins can seed verified national helplines."))
            }
            var count = 0
            for (seed in ServiceCatalog.verifiedSeedEntries) {
                val docRef = db.collection("providers").document(seed.id)
                val existing = docRef.get().await()
                if (!existing.exists()) {
                    val payload = mutableMapOf<String, Any?>(
                        "ownerId" to uid,
                        "fullName" to seed.name,
                        "businessName" to seed.business,
                        "categoryId" to seed.categoryId,
                        "mobileNumber" to seed.phone,
                        "whatsappNumber" to seed.whatsapp,
                        "division" to seed.division,
                        "district" to seed.district,
                        "upazila" to seed.upazila,
                        "addressDetail" to seed.address,
                        "bio" to seed.bio,
                        "serviceHours" to seed.hours,
                        "latitude" to seed.lat,
                        "longitude" to seed.lng,
                        "isApproved" to true,
                        "sourceType" to ProviderSource.PUBLIC_DIRECTORY.name,
                        "photoLabel" to seed.photoLabel,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    docRef.set(payload).await()
                    count++
                }
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "providers")
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(provider: ServiceProvider, currentlySaved: Boolean): Result<Unit> {
        var path = "users/unauthenticated/favorites/${provider.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("favorites").document(provider.id)
            path = docRef.path
            if (currentlySaved) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "providerId" to provider.id,
                    "providerName" to provider.fullName.take(120),
                    "categoryId" to provider.categoryId.take(60),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addReview(
        providerId: String,
        reviewerName: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val path = "providers/$providerId/reviews"
        return try {
            val uid = requireUserId()
            require(rating in 1..5) { "Rating must be between 1 and 5 stars." }
            val cleanComment = comment.trim().take(600)
            val docRef = db.collection("providers").document(providerId)
                .collection("reviews").document()
            val payload = mapOf(
                "reviewerUid" to uid,
                "reviewerName" to reviewerName.trim().ifBlank { "Local User" }.take(80),
                "rating" to rating,
                "comment" to cleanComment,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
