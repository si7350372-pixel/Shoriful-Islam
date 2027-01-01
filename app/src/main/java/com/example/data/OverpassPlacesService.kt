package com.example.data

import com.example.model.PublicEstablishment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Fetches REAL public establishments (Hospitals, Banks/ATMs, Police Stations, Fire Services)
 * directly from OpenStreetMap Overpass API around any latitude/longitude in Bangladesh.
 * Works live without requiring a Google Maps API key.
 */
class OverpassPlacesService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun fetchNearbyEstablishments(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int = 6000
    ): Result<List<PublicEstablishment>> = withContext(Dispatchers.IO) {
        try {
            val query = """
                [out:json][timeout:18];
                (
                  node["amenity"="hospital"](around:$radiusMeters,$latitude,$longitude);
                  node["amenity"="police"](around:$radiusMeters,$latitude,$longitude);
                  node["amenity"="fire_station"](around:$radiusMeters,$latitude,$longitude);
                  node["amenity"="bank"](around:$radiusMeters,$latitude,$longitude);
                  way["amenity"="hospital"](around:$radiusMeters,$latitude,$longitude);
                  way["amenity"="police"](around:$radiusMeters,$latitude,$longitude);
                  way["amenity"="fire_station"](around:$radiusMeters,$latitude,$longitude);
                );
                out center 40;
            """.trimIndent()

            val bodyStr = "data=" + URLEncoder.encode(query, "UTF-8")
            val request = Request.Builder()
                .url("https://overpass-api.de/api/interpreter")
                .header("User-Agent", "ShebaBD-Android/1.0")
                .post(bodyStr.toRequestBody("application/x-www-form-urlencoded".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Public places lookup returned HTTP ${response.code}")
                    )
                }
                val raw = response.body?.string().orEmpty()
                val json = JSONObject(raw)
                val elements = json.optJSONArray("elements") ?: return@withContext Result.success(emptyList())

                val items = mutableListOf<PublicEstablishment>()
                for (i in 0 until elements.length()) {
                    val el = elements.optJSONObject(i) ?: continue
                    val tags = el.optJSONObject("tags") ?: continue
                    val amenity = tags.optString("amenity")
                    val name = tags.optString("name:en").ifBlank {
                        tags.optString("name")
                    }.ifBlank { continue }

                    val center = el.optJSONObject("center")
                    val lat = el.optDouble("lat", center?.optDouble("lat", Double.NaN) ?: Double.NaN)
                    val lng = el.optDouble("lon", center?.optDouble("lon", Double.NaN) ?: Double.NaN)
                    if (lat.isNaN() || lng.isNaN()) continue

                    val categoryId = when (amenity) {
                        "hospital" -> "hospital"
                        "police" -> "police"
                        "fire_station" -> "fire_service"
                        "bank" -> "bank_atm"
                        else -> "hospital"
                    }

                    val street = tags.optString("addr:street")
                    val city = tags.optString("addr:city")
                    val address = listOf(street, city).filter { it.isNotBlank() }.joinToString(", ")
                        .ifBlank { "Nearby public establishment" }
                    val phone = tags.optString("phone").ifBlank { tags.optString("contact:phone") }

                    items.add(
                        PublicEstablishment(
                            placeId = "osm_${el.optLong("id")}",
                            name = name,
                            categoryId = categoryId,
                            latitude = lat,
                            longitude = lng,
                            address = address,
                            phone = phone,
                            sourceLabel = "OpenStreetMap Live"
                        )
                    )
                }
                Result.success(items.distinctBy { it.name.lowercase() })
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
