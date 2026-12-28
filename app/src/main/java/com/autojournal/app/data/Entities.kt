package com.autojournal.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.autojournal.app.domain.MaintenanceIntervalBounds

@Entity(tableName = "cars")
data class CarEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val makeModel: String = "",
    val year: Int? = null,
    val vin: String = "",
    val oilSpec: String = "",
    val insuranceExpiryMillis: Long? = null,
    val maintenanceIntervalKm: Int = MaintenanceIntervalBounds.DEFAULT_KM,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "fuel_entries",
    foreignKeys = [
        ForeignKey(
            entity = CarEntity::class,
            parentColumns = ["id"],
            childColumns = ["carId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["carId"]), Index(value = ["dateMillis"])]
)
data class FuelEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val carId: Long,
    val dateMillis: Long,
    val liters: Double,
    val odometerKm: Int,
    val pricePerLiter: Double,
    val currencyCode: String = "UAH",
    val note: String = ""
)

@Entity(
    tableName = "maintenance_entries",
    foreignKeys = [
        ForeignKey(
            entity = CarEntity::class,
            parentColumns = ["id"],
            childColumns = ["carId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["carId"]), Index(value = ["dateMillis"])]
)
data class MaintenanceEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val carId: Long,
    val dateMillis: Long,
    val odometerKm: Int,
    val workTypesCsv: String,
    val customWork: String = "",
    val materialsCost: Double,
    val laborCost: Double,
    val currencyCode: String = "UAH",
    val note: String = ""
)
