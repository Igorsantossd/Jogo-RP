package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "igordapop2020@gmail.com"

enum class Faction(val label: String, val badge: String) {
    CIVIL("Civil", "CV"),
    POLICIA("Polícia Militar", "PM"),
    GANGUE("Facção", "GX"),
    PARAMEDICO("SAMU / Médico", "MD");

    companion object {
        fun fromRaw(raw: String): Faction = entries.firstOrNull { it.name == raw } ?: CIVIL
    }
}

enum class HouseTier(val label: String) {
    POPULAR("Popular"),
    MEDIA("Média"),
    LUXO("Luxo"),
    MANSAO("Mansão");

    companion object {
        fun fromRaw(raw: String): HouseTier = entries.firstOrNull { it.name == raw } ?: POPULAR
    }
}

enum class VehicleCategory(val label: String) {
    POPULAR("Popular"),
    ESPORTIVO("Esportivo"),
    SUPERCARRO("Supercarro"),
    SUV("SUV"),
    POLICIA("Polícia"),
    MOTO("Moto");

    companion object {
        fun fromRaw(raw: String): VehicleCategory = entries.firstOrNull { it.name == raw } ?: POPULAR
    }
}

enum class MessageChannel(val label: String) {
    GERAL("Geral"),
    POLICIA("Polícia"),
    GANGUE("Facção"),
    DECRETO("Decreto ADM");

    companion object {
        fun fromRaw(raw: String): MessageChannel = entries.firstOrNull { it.name == raw } ?: GERAL
    }
}

@Keep
@IgnoreExtraProperties
data class Citizen(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Cidadão",
    val faction: String = Faction.CIVIL.name,
    val jobId: String = "job_driver",
    val jobTitle: String = "Motorista Executivo",
    val cash: Long = 5000L,
    val bank: Long = 15000L,
    val salaryOverride: Long = 0L,
    val wantedLevel: Long = 0L,
    val shiftsCompleted: Long = 0L,
    val posX: Double = 0.5,
    val posY: Double = 0.5,
    val role: String = "CITIZEN",
    val frozen: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val lastPaydayAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class House(
    @DocumentId val id: String = "",
    val name: String = "",
    val district: String = "",
    val tier: String = HouseTier.POPULAR.name,
    val price: Long = 50000L,
    val garageSlots: Long = 1L,
    val mapX: Double = 0.5,
    val mapY: Double = 0.5,
    val ownerId: String = "",
    val ownerName: String = "",
    val forSale: Boolean = true,
    val locked: Boolean = false,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Vehicle(
    @DocumentId val id: String = "",
    val name: String = "",
    val brand: String = "",
    val category: String = VehicleCategory.POPULAR.name,
    val price: Long = 35000L,
    val topSpeedKmh: Long = 190L,
    val acceleration: Double = 8.0,
    val colorHex: String = "#00D4FF",
    val inStock: Boolean = true,
    val stockCount: Long = 10L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OwnedVehicle(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val vehicleId: String = "",
    val name: String = "",
    val brand: String = "",
    val category: String = VehicleCategory.POPULAR.name,
    val topSpeedKmh: Long = 190L,
    val purchasePrice: Long = 35000L,
    val colorHex: String = "#00D4FF",
    val plate: String = "NVS0001",
    val parked: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Job(
    @DocumentId val id: String = "",
    val title: String = "",
    val faction: String = Faction.CIVIL.name,
    val salary: Long = 2000L,
    val shiftBonus: Long = 500L,
    val hiringOpen: Boolean = true,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CityMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val faction: String = Faction.CIVIL.name,
    val channel: String = MessageChannel.GERAL.name,
    val text: String = "",
    val announcement: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val action: String = "",
    val target: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun formatMoney(value: Long): String {
    val absStr = kotlin.math.abs(value).toString()
    val formatted = absStr.reversed().chunked(3).joinToString(".").reversed()
    return if (value < 0) "-$$formatted" else "$$formatted"
}
