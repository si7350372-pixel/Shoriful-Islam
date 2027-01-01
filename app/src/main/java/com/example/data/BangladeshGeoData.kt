package com.example.data

import com.example.model.DistrictEntry
import com.example.model.DivisionEntry
import com.example.model.GeoPointBd
import com.example.model.UpazilaEntry
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object BangladeshGeoData {

    val centerDhaka = GeoPointBd(23.8103, 90.4125)

    // Bounding box for Bangladesh Mercator projection
    const val MIN_LAT = 20.55
    const val MAX_LAT = 26.75
    const val MIN_LNG = 87.95
    const val MAX_LNG = 92.80

    val divisions: List<DivisionEntry> = listOf(
        DivisionEntry(
            nameEn = "Dhaka", nameBn = "ঢাকা", lat = 23.8103, lng = 90.4125,
            districts = listOf(
                DistrictEntry(
                    "Dhaka", "ঢাকা", 23.8103, 90.4125,
                    listOf(
                        UpazilaEntry("Savar", "সাভার", 23.8583, 90.2667),
                        UpazilaEntry("Dhamrai", "ধামরাই", 23.9167, 90.2167),
                        UpazilaEntry("Keraniganj", "কেরানীগঞ্জ", 23.6947, 90.3514),
                        UpazilaEntry("Dhanmondi", "ধানমন্ডি", 23.7461, 90.3742),
                        UpazilaEntry("Mirpur", "মিরপুর", 23.8223, 90.3654),
                        UpazilaEntry("Uttara", "উত্তরা", 23.8759, 90.3795),
                        UpazilaEntry("Gulshan", "গুলশান", 23.7925, 90.4078),
                        UpazilaEntry("Motijheel", "মতিঝিল", 23.7330, 90.4172)
                    )
                ),
                DistrictEntry(
                    "Gazipur", "গাজীপুর", 23.9999, 90.4203,
                    listOf(
                        UpazilaEntry("Gazipur Sadar", "গাজীপুর সদর", 23.9999, 90.4203),
                        UpazilaEntry("Kaliakair", "কালিয়াকৈর", 24.0756, 90.2202),
                        UpazilaEntry("Sreepur", "শ্রীপুর", 24.1981, 90.4789),
                        UpazilaEntry("Tongi", "টঙ্গী", 23.8979, 90.4023)
                    )
                ),
                DistrictEntry(
                    "Narayanganj", "নারায়ণগঞ্জ", 23.6238, 90.5000,
                    listOf(
                        UpazilaEntry("Narayanganj Sadar", "নারায়ণগঞ্জ সদর", 23.6238, 90.5000),
                        UpazilaEntry("Rupganj", "রূপগঞ্জ", 23.7985, 90.5256),
                        UpazilaEntry("Sonargaon", "সোনারগাঁও", 23.6494, 90.6085)
                    )
                ),
                DistrictEntry(
                    "Tangail", "টাঙ্গাইল", 24.2513, 89.9167,
                    listOf(
                        UpazilaEntry("Tangail Sadar", "টাঙ্গাইল সদর", 24.2513, 89.9167),
                        UpazilaEntry("Mirzapur", "মির্জাপুর", 24.1066, 90.0981),
                        UpazilaEntry("Kalihati", "কালিহাতী", 24.3833, 89.9833)
                    )
                ),
                DistrictEntry(
                    "Faridpur", "ফরিদপুর", 23.6070, 89.8429,
                    listOf(
                        UpazilaEntry("Faridpur Sadar", "ফরিদপুর সদর", 23.6070, 89.8429),
                        UpazilaEntry("Bhanga", "ভাঙ্গা", 23.3845, 89.9866),
                        UpazilaEntry("Boalmari", "বোয়ালমারী", 23.3812, 89.6873)
                    )
                )
            )
        ),
        DivisionEntry(
            nameEn = "Chattogram", nameBn = "চট্টগ্রাম", lat = 22.3569, lng = 91.7832,
            districts = listOf(
                DistrictEntry(
                    "Chattogram", "চট্টগ্রাম", 22.3569, 91.7832,
                    listOf(
                        UpazilaEntry("Kotwali", "কোতোয়ালী", 22.3375, 91.8389),
                        UpazilaEntry("Panchlaish", "পাঁচলাইশ", 22.3654, 91.8251),
                        UpazilaEntry("Sitakunda", "সীতাকুণ্ড", 22.6203, 91.6562),
                        UpazilaEntry("Patiya", "পটিয়া", 22.2974, 91.9815),
                        UpazilaEntry("Mirsharai", "মীরসরাই", 22.7717, 91.5731)
                    )
                ),
                DistrictEntry(
                    "Cox's Bazar", "কক্সবাজার", 21.4272, 92.0058,
                    listOf(
                        UpazilaEntry("Cox's Bazar Sadar", "কক্সবাজার সদর", 21.4272, 92.0058),
                        UpazilaEntry("Chakaria", "চকরিয়া", 21.7667, 92.0833),
                        UpazilaEntry("Teknaf", "টেকনাফ", 20.8583, 92.2981)
                    )
                ),
                DistrictEntry(
                    "Cumilla", "কুমিল্লা", 23.4607, 91.1809,
                    listOf(
                        UpazilaEntry("Cumilla Sadar", "কুমিল্লা সদর", 23.4607, 91.1809),
                        UpazilaEntry("Daudkandi", "দাউদকান্দি", 23.5333, 90.7167),
                        UpazilaEntry("Laksam", "লাকসাম", 23.2403, 91.1243)
                    )
                ),
                DistrictEntry(
                    "Noakhali", "নোয়াখালী", 22.8696, 91.0994,
                    listOf(
                        UpazilaEntry("Noakhali Sadar", "নোয়াখালী সদর", 22.8696, 91.0994),
                        UpazilaEntry("Begumganj", "বেগমগঞ্জ", 22.9482, 91.1167)
                    )
                )
            )
        ),
        DivisionEntry(
            nameEn = "Rajshahi", nameBn = "রাজশাহী", lat = 24.3745, lng = 88.6042,
            districts = listOf(
                DistrictEntry(
                    "Rajshahi", "রাজশাহী", 24.3745, 88.6042,
                    listOf(
                        UpazilaEntry("Boalia", "বোয়ালিয়া", 24.3745, 88.6042),
                        UpazilaEntry("Paba", "পবা", 24.4426, 88.6274),
                        UpazilaEntry("Godagari", "গোদাগাড়ী", 24.4694, 88.3292)
                    )
                ),
                DistrictEntry(
                    "Bogura", "বগুড়া", 24.8465, 89.3776,
                    listOf(
                        UpazilaEntry("Bogura Sadar", "বগুড়া সদর", 24.8465, 89.3776),
                        UpazilaEntry("Sherpur", "শেরপুর", 24.6746, 89.4202),
                        UpazilaEntry("Shibganj", "শিবগঞ্জ", 25.0029, 89.3183)
                    )
                ),
                DistrictEntry(
                    "Pabna", "পাবনা", 24.0064, 89.2372,
                    listOf(
                        UpazilaEntry("Pabna Sadar", "পাবনা সদর", 24.0064, 89.2372),
                        UpazilaEntry("Ishwardi", "ঈশ্বরদী", 24.1325, 89.0642)
                    )
                )
            )
        ),
        DivisionEntry(
            nameEn = "Khulna", nameBn = "খুলনা", lat = 22.8456, lng = 89.5403,
            districts = listOf(
                DistrictEntry(
                    "Khulna", "খুলনা", 22.8456, 89.5403,
                    listOf(
                        UpazilaEntry("Khulna Sadar", "খুলনা সদর", 22.8158, 89.5636),
                        UpazilaEntry("Dumuria", "ডুমুরিয়া", 22.8083, 89.4222),
                        UpazilaEntry("Daulatpur", "দৌলতপুর", 22.8768, 89.5145)
                    )
                ),
                DistrictEntry(
                    "Jashore", "যশোর", 23.1664, 89.2081,
                    listOf(
                        UpazilaEntry("Jashore Sadar", "যশোর সদর", 23.1664, 89.2081),
                        UpazilaEntry("Benapole", "বেনাপোল", 23.0422, 88.8961),
                        UpazilaEntry("Jhikargacha", "ঝিকরগাছা", 23.1003, 89.0991)
                    )
                ),
                DistrictEntry(
                    "Kushtia", "কুষ্টিয়া", 23.9013, 89.1205,
                    listOf(
                        UpazilaEntry("Kushtia Sadar", "কুষ্টিয়া সদর", 23.9013, 89.1205),
                        UpazilaEntry("Kumarkhali", "কুমারখালী", 23.8617, 89.2361)
                    )
                )
            )
        ),
        DivisionEntry(
            nameEn = "Sylhet", nameBn = "সিলেট", lat = 24.8949, lng = 91.8687,
            districts = listOf(
                DistrictEntry(
                    "Sylhet", "সিলেট", 24.8949, 91.8687,
                    listOf(
                        UpazilaEntry("Sylhet Sadar", "সিলেট সদর", 24.8949, 91.8687),
                        UpazilaEntry("Beanibazar", "বিয়ানীবাজার", 24.8261, 92.1642),
                        UpazilaEntry("Golapganj", "গোলাপগঞ্জ", 24.8617, 92.0222)
                    )
                ),
                DistrictEntry(
                    "Moulvibazar", "মৌলভীবাজার", 24.4829, 91.7774,
                    listOf(
                        UpazilaEntry("Moulvibazar Sadar", "মৌলভীবাজার সদর", 24.4829, 91.7774),
                        UpazilaEntry("Sreemangal", "শ্রীমঙ্গল", 24.3065, 91.7296)
                    )
                )
            )
        ),
        DivisionEntry(
            nameEn = "Barishal", nameBn = "বরিশাল", lat = 22.7010, lng = 90.3535,
            districts = listOf(
                DistrictEntry(
                    "Barishal", "বরিশাল", 22.7010, 90.3535,
                    listOf(
                        UpazilaEntry("Barishal Sadar", "বরিশাল সদর", 22.7010, 90.3535),
                        UpazilaEntry("Bakerganj", "বাকেরগঞ্জ", 22.5481, 90.3414),
                        UpazilaEntry("Babuganj", "বাবুগঞ্জ", 22.8286, 90.3208)
                    )
                ),
                DistrictEntry(
                    "Patuakhali", "পটুয়াখালী", 22.3596, 90.3299,
                    listOf(
                        UpazilaEntry("Patuakhali Sadar", "পটুয়াখালী সদর", 22.3596, 90.3299),
                        UpazilaEntry("Kuakata", "কুয়াকাটা", 21.8190, 90.1213)
                    )
                )
            )
        ),
        DivisionEntry(
            nameEn = "Rangpur", nameBn = "রংপুর", lat = 25.7439, lng = 89.2752,
            districts = listOf(
                DistrictEntry(
                    "Rangpur", "রংপুর", 25.7439, 89.2752,
                    listOf(
                        UpazilaEntry("Rangpur Sadar", "রংপুর সদর", 25.7439, 89.2752),
                        UpazilaEntry("Mithapukur", "মিঠাপুকুর", 25.5667, 89.2833),
                        UpazilaEntry("Pirganj", "পীরগঞ্জ", 25.4143, 89.3189)
                    )
                ),
                DistrictEntry(
                    "Dinajpur", "দিনাজপুর", 25.6279, 88.6332,
                    listOf(
                        UpazilaEntry("Dinajpur Sadar", "দিনাজপুর সদর", 25.6279, 88.6332),
                        UpazilaEntry("Birampur", "বিরামপুর", 25.3886, 88.9964)
                    )
                )
            )
        ),
        DivisionEntry(
            nameEn = "Mymensingh", nameBn = "ময়মনসিংহ", lat = 24.7471, lng = 90.4203,
            districts = listOf(
                DistrictEntry(
                    "Mymensingh", "ময়মনসিংহ", 24.7471, 90.4203,
                    listOf(
                        UpazilaEntry("Mymensingh Sadar", "ময়মনসিংহ সদর", 24.7471, 90.4203),
                        UpazilaEntry("Trishal", "ত্রিশাল", 24.5819, 90.3949),
                        UpazilaEntry("Bhaluka", "ভালুকা", 24.3765, 90.3822)
                    )
                ),
                DistrictEntry(
                    "Jamalpur", "জামালপুর", 24.9375, 89.9378,
                    listOf(
                        UpazilaEntry("Jamalpur Sadar", "জামালপুর সদর", 24.9375, 89.9378),
                        UpazilaEntry("Sarishabari", "সরিষাবাড়ী", 24.7433, 89.8322)
                    )
                )
            )
        )
    )

    // Simplified geographic outline of Bangladesh for vector Mercator map canvas
    val borderPolygon: List<GeoPointBd> = listOf(
        GeoPointBd(26.63, 88.41), GeoPointBd(26.35, 88.95), GeoPointBd(26.15, 89.65),
        GeoPointBd(25.92, 89.85), GeoPointBd(25.45, 89.82), GeoPointBd(25.18, 90.15),
        GeoPointBd(25.18, 91.25), GeoPointBd(25.15, 92.22), GeoPointBd(24.95, 92.48),
        GeoPointBd(24.48, 92.20), GeoPointBd(24.05, 91.60), GeoPointBd(23.58, 91.32),
        GeoPointBd(23.02, 91.50), GeoPointBd(23.38, 91.95), GeoPointBd(23.52, 92.35),
        GeoPointBd(22.75, 92.45), GeoPointBd(21.95, 92.60), GeoPointBd(21.18, 92.48),
        GeoPointBd(20.72, 92.34), GeoPointBd(21.40, 91.96), GeoPointBd(22.25, 91.78),
        GeoPointBd(22.75, 91.35), GeoPointBd(22.15, 90.85), GeoPointBd(21.82, 90.15),
        GeoPointBd(21.70, 89.45), GeoPointBd(21.65, 89.02), GeoPointBd(22.55, 88.95),
        GeoPointBd(23.15, 88.80), GeoPointBd(23.95, 88.62), GeoPointBd(24.65, 88.12),
        GeoPointBd(25.22, 88.85), GeoPointBd(25.85, 88.15), GeoPointBd(26.38, 88.12)
    )

    // Major river paths for visual geographic orientation
    val padmaRiver: List<GeoPointBd> = listOf(
        GeoPointBd(24.62, 88.15), GeoPointBd(24.35, 88.62), GeoPointBd(24.02, 89.18),
        GeoPointBd(23.75, 89.78), GeoPointBd(23.45, 90.22), GeoPointBd(23.22, 90.62)
    )

    val jamunaRiver: List<GeoPointBd> = listOf(
        GeoPointBd(25.92, 89.75), GeoPointBd(25.35, 89.68), GeoPointBd(24.75, 89.72),
        GeoPointBd(24.18, 89.78), GeoPointBd(23.75, 89.78)
    )

    val meghnaRiver: List<GeoPointBd> = listOf(
        GeoPointBd(24.92, 91.95), GeoPointBd(24.55, 91.35), GeoPointBd(24.05, 90.98),
        GeoPointBd(23.58, 90.65), GeoPointBd(23.22, 90.62), GeoPointBd(22.45, 90.68),
        GeoPointBd(21.95, 90.90)
    )

    fun districtsFor(divisionName: String?): List<DistrictEntry> =
        divisions.firstOrNull { it.nameEn == divisionName }?.districts ?: emptyList()

    fun upazilasFor(divisionName: String?, districtName: String?): List<UpazilaEntry> =
        districtsFor(divisionName).firstOrNull { it.nameEn == districtName }?.upazilas ?: emptyList()

    fun coordinatesFor(division: String?, district: String?, upazila: String?): GeoPointBd {
        val up = upazilasFor(division, district).firstOrNull { it.nameEn == upazila }
        if (up != null) return GeoPointBd(up.lat, up.lng)
        val dist = districtsFor(division).firstOrNull { it.nameEn == district }
        if (dist != null) return GeoPointBd(dist.lat, dist.lng)
        val div = divisions.firstOrNull { it.nameEn == division }
        if (div != null) return GeoPointBd(div.lat, div.lng)
        return centerDhaka
    }

    fun resolveNearestArea(lat: Double, lng: Double): Triple<DivisionEntry, DistrictEntry, UpazilaEntry> {
        var bestDiv = divisions.first()
        var bestDist = bestDiv.districts.first()
        var bestUp = bestDist.upazilas.first()
        var minKm = Double.MAX_VALUE

        for (div in divisions) {
            for (dist in div.districts) {
                for (up in dist.upazilas) {
                    val d = haversineKm(lat, lng, up.lat, up.lng)
                    if (d < minKm) {
                        minKm = d
                        bestDiv = div
                        bestDist = dist
                        bestUp = up
                    }
                }
            }
        }
        return Triple(bestDiv, bestDist, bestUp)
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }

    fun formatDistance(km: Double): String = when {
        km < 1.0 -> "${(km * 1000).toInt()} m"
        km < 10.0 -> String.format(java.util.Locale.US, "%.1f km", km)
        else -> "${km.toInt()} km"
    }
}
