package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Bloodtype
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricalServices
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Plumbing
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.LanguageMode
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MarigoldTertiary
import com.example.ui.theme.MfsOrange
import com.example.ui.theme.MfsPink
import com.example.ui.theme.TransportTeal

enum class ServiceGroup(
    val titleEn: String,
    val titleBn: String,
    val accent: Color
) {
    EMERGENCY("Emergency & Govt", "জরুরি ও সরকারি সেবা", CoralSecondary),
    TECHNICIANS("Technicians & Mechanics", "টেকনিশিয়ান ও মিস্ত্রি", EmeraldPrimary),
    FINANCIAL("Financial & MFS", "আর্থিক ও মোবাইল ব্যাংকিং", MarigoldTertiary),
    DAILY("Daily & Transport", "দৈনন্দিন ও যাতায়াত", TransportTeal)
}

data class ServiceCategory(
    val id: String,
    val group: ServiceGroup,
    val nameEn: String,
    val nameBn: String,
    val icon: ImageVector,
    val tint: Color
)

object ServiceCatalog {
    val categories: List<ServiceCategory> = listOf(
        // Emergency & Govt
        ServiceCategory("ambulance", ServiceGroup.EMERGENCY, "Ambulance", "অ্যাম্বুলেন্স", Icons.Rounded.MedicalServices, CoralSecondary),
        ServiceCategory("fire_service", ServiceGroup.EMERGENCY, "Fire Service", "ফায়ার সার্ভিস", Icons.Rounded.LocalFireDepartment, Color(0xFFD9381E)),
        ServiceCategory("police", ServiceGroup.EMERGENCY, "Police Station (Thana)", "পুলিশ স্টেশন (থানা)", Icons.Rounded.LocalPolice, Color(0xFF1F4E79)),
        ServiceCategory("hospital", ServiceGroup.EMERGENCY, "Hospital", "হাসপাতাল", Icons.Rounded.LocalHospital, CoralSecondary),
        ServiceCategory("blood_bank", ServiceGroup.EMERGENCY, "Blood Bank", "ব্লাড ব্যাংক", Icons.Rounded.Bloodtype, Color(0xFFB71C1C)),
        ServiceCategory("agriculture_office", ServiceGroup.EMERGENCY, "Upazila Agro Office", "উপজেলা কৃষি অফিস", Icons.Rounded.Agriculture, EmeraldPrimary),

        // Technicians & Mechanics
        ServiceCategory("electronics_mechanic", ServiceGroup.TECHNICIANS, "Electronics Mechanic", "ইলেকট্রনিক্স মিস্ত্রি", Icons.Rounded.Tv, EmeraldPrimary),
        ServiceCategory("agro_mechanic", ServiceGroup.TECHNICIANS, "Agro Machinery Mechanic", "কৃষি যন্ত্রপাতি মিস্ত্রি", Icons.Rounded.Build, Color(0xFF2E7D32)),
        ServiceCategory("mobile_service", ServiceGroup.TECHNICIANS, "Mobile Servicing", "মোবাইল সার্ভিসিং", Icons.Rounded.PhoneAndroid, Color(0xFF00796B)),
        ServiceCategory("electrician", ServiceGroup.TECHNICIANS, "Electrician", "ইলেকট্রিশিয়ান", Icons.Rounded.ElectricalServices, MarigoldTertiary),
        ServiceCategory("plumber", ServiceGroup.TECHNICIANS, "Plumber", "প্লাম্বার", Icons.Rounded.Plumbing, Color(0xFF0277BD)),

        // Financial & Mobile Banking
        ServiceCategory("bkash", ServiceGroup.FINANCIAL, "bKash Agent / Center", "বিকাশ এজেন্ট / সেন্টার", Icons.Rounded.Payments, MfsPink),
        ServiceCategory("nagad", ServiceGroup.FINANCIAL, "Nagad Agent / Center", "নগদ এজেন্ট / সেন্টার", Icons.Rounded.Payments, MfsOrange),
        ServiceCategory("rocket", ServiceGroup.FINANCIAL, "Rocket Agent", "রকেট এজেন্ট", Icons.Rounded.Payments, Color(0xFF7B1FA2)),
        ServiceCategory("bank_atm", ServiceGroup.FINANCIAL, "Bank & ATM", "ব্যাংক ও এটিএম", Icons.Rounded.AccountBalance, Color(0xFF1B5E20)),

        // Daily & Transport
        ServiceCategory("rent_a_car", ServiceGroup.DAILY, "Rent-a-Car", "রেন্ট-এ-কার", Icons.Rounded.DirectionsCar, TransportTeal),
        ServiceCategory("courier", ServiceGroup.DAILY, "Courier Service", "কুরিয়ার সার্ভিস", Icons.Rounded.LocalShipping, Color(0xFF005B6A)),
        ServiceCategory("local_delivery", ServiceGroup.DAILY, "Local Delivery", "লোকাল ডেলিভারি", Icons.Rounded.ShoppingBag, Color(0xFF007B8A))
    )

    fun byId(id: String): ServiceCategory =
        categories.firstOrNull { it.id == id } ?: categories.first()

    fun labelFor(id: String, languageMode: LanguageMode): String {
        val cat = byId(id)
        return when (languageMode) {
            LanguageMode.BN -> cat.nameBn
            LanguageMode.EN -> cat.nameEn
            LanguageMode.BOTH -> "${cat.nameEn} · ${cat.nameBn}"
        }
    }

    fun groupLabel(group: ServiceGroup, languageMode: LanguageMode): String = when (languageMode) {
        LanguageMode.BN -> group.titleBn
        LanguageMode.EN -> group.titleEn
        LanguageMode.BOTH -> "${group.titleEn} · ${group.titleBn}"
    }

    fun categoriesInGroup(group: ServiceGroup): List<ServiceCategory> =
        categories.filter { it.group == group }

    /** Real Bangladesh national & verified emergency directory entries (for admin seeding into Firestore) */
    data class EmergencySeed(
        val id: String,
        val name: String,
        val business: String,
        val categoryId: String,
        val phone: String,
        val whatsapp: String,
        val division: String,
        val district: String,
        val upazila: String,
        val address: String,
        val bio: String,
        val hours: String,
        val lat: Double,
        val lng: Double,
        val photoLabel: String? = null
    )

    val verifiedSeedEntries: List<EmergencySeed> = listOf(
        EmergencySeed(
            "bd_national_999",
            "National Emergency Service 999",
            "Bangladesh Police / Ambulance / Fire",
            "police",
            "999",
            "",
            "Dhaka", "Dhaka", "Dhanmondi",
            "Toll-free nationwide emergency helpline",
            "24/7 toll-free national emergency response for Police, Ambulance, and Fire Service across Bangladesh.",
            "24/7 Open",
            23.7461, 90.3742
        ),
        EmergencySeed(
            "bd_fire_dhaka_hq",
            "Fire Service & Civil Defence HQ",
            "ফায়ার সার্ভিস সদর দপ্তর",
            "fire_service",
            "16163",
            "",
            "Dhaka", "Dhaka", "Motijheel",
            "Kazi Alauddin Road, Fulbaria, Dhaka",
            "Official Bangladesh Fire Service and Civil Defence emergency hotline and rescue control room.",
            "24/7 Open",
            23.7231, 90.4090
        ),
        EmergencySeed(
            "bd_agro_helpline",
            "Krishi Call Center (Agriculture)",
            "কৃষি কল সেন্টার ১৬১২৩",
            "agriculture_office",
            "16123",
            "",
            "Dhaka", "Dhaka", "Savar",
            "Department of Agricultural Extension, Farmgate / Savar",
            "Official agricultural advisory helpline for crop disease, fertilizer, and machinery guidance.",
            "7:00 AM - 9:00 PM",
            23.8583, 90.2667,
            photoLabel = "agro"
        ),
        EmergencySeed(
            "bd_health_16263",
            "Shastho Batayon (Health & Ambulance)",
            "স্বাস্থ্য বাতায়ন ১৬২৬৩",
            "ambulance",
            "16263",
            "",
            "Dhaka", "Dhaka", "Gulshan",
            "DGHS National Health Portal, Dhaka",
            "24/7 doctor consultation and emergency ambulance coordination service across all districts.",
            "24/7 Open",
            23.7810, 90.4068
        )
    )
}
