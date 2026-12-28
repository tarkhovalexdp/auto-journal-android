package com.autojournal.app.data

import androidx.room.withTransaction
import com.autojournal.app.domain.AppCurrency
import com.autojournal.app.domain.MaintenanceIntervalBounds
import kotlinx.coroutines.flow.Flow

class AutoJournalRepository(
    private val database: AppDatabase,
    private val settingsRepository: SettingsRepository
) {
    private val carDao = database.carDao()
    private val fuelDao = database.fuelDao()
    private val maintenanceDao = database.maintenanceDao()

    val carsFlow: Flow<List<CarEntity>> = carDao.observeAll()
    val fuelEntriesFlow: Flow<List<FuelEntryEntity>> = fuelDao.observeAll()
    val maintenanceEntriesFlow: Flow<List<MaintenanceEntryEntity>> = maintenanceDao.observeAll()
    val settingsFlow: Flow<UserSettings> = settingsRepository.settingsFlow

    suspend fun ensureDefaultCarExists() {
        if (carDao.count() == 0) {
            val id = carDao.insert(
                CarEntity(
                    name = "Мой автомобиль",
                    makeModel = "Основное авто",
                    maintenanceIntervalKm = MaintenanceIntervalBounds.DEFAULT_KM
                )
            )
            settingsRepository.setActiveCarId(id)
        }
    }

    suspend fun saveCar(car: CarEntity): Long {
        val sanitized = car.copy(
            maintenanceIntervalKm = car.maintenanceIntervalKm.coerceIn(
                MaintenanceIntervalBounds.MIN_KM,
                MaintenanceIntervalBounds.MAX_KM
            )
        )
        return if (sanitized.id == 0L) {
            val newId = carDao.insert(sanitized)
            settingsRepository.setActiveCarId(newId)
            newId
        } else {
            carDao.update(sanitized)
            sanitized.id
        }
    }

    suspend fun deleteCar(car: CarEntity) {
        carDao.delete(car)
        val remaining = carDao.getAll()
        if (remaining.isEmpty()) {
            ensureDefaultCarExists()
        } else {
            settingsRepository.setActiveCarId(remaining.first().id)
        }
    }

    suspend fun setActiveCar(carId: Long) {
        settingsRepository.setActiveCarId(carId)
    }

    suspend fun setCurrency(currency: AppCurrency) {
        settingsRepository.setCurrency(currency)
    }

    suspend fun setMaintenanceInterval(intervalKm: Int, activeCarId: Long?) {
        val clamped = intervalKm.coerceIn(
            MaintenanceIntervalBounds.MIN_KM,
            MaintenanceIntervalBounds.MAX_KM
        )
        settingsRepository.setDefaultMaintenanceIntervalKm(clamped)
        if (activeCarId != null) {
            carDao.updateMaintenanceInterval(activeCarId, clamped)
        }
    }

    suspend fun saveFuelEntry(entry: FuelEntryEntity) {
        if (entry.id == 0L) {
            fuelDao.insert(entry)
        } else {
            fuelDao.update(entry)
        }
    }

    suspend fun deleteFuelEntry(entry: FuelEntryEntity) {
        fuelDao.delete(entry)
    }

    suspend fun saveMaintenanceEntry(entry: MaintenanceEntryEntity) {
        if (entry.id == 0L) {
            maintenanceDao.insert(entry)
        } else {
            maintenanceDao.update(entry)
        }
    }

    suspend fun deleteMaintenanceEntry(entry: MaintenanceEntryEntity) {
        maintenanceDao.delete(entry)
    }

    suspend fun exportJson(settings: UserSettings): String {
        return BackupManager.exportToJson(
            cars = carDao.getAll(),
            fuelEntries = fuelDao.getAll(),
            maintenanceEntries = maintenanceDao.getAll(),
            settings = settings
        )
    }

    suspend fun exportCsv(): String {
        return BackupManager.exportToCsv(
            cars = carDao.getAll(),
            fuelEntries = fuelDao.getAll(),
            maintenanceEntries = maintenanceDao.getAll()
        )
    }

    suspend fun importJson(json: String): BackupImportResult {
        val payload = BackupManager.parseFromJson(json)
        database.withTransaction {
            fuelDao.deleteAll()
            maintenanceDao.deleteAll()
            carDao.deleteAll()

            val carIdMap = mutableMapOf<Long, Long>()
            for (car in payload.cars) {
                val insertedId = carDao.insert(car.copy(id = 0L))
                carIdMap[car.id] = insertedId
            }

            for (fuel in payload.fuelEntries) {
                val mappedCarId = carIdMap[fuel.carId] ?: continue
                fuelDao.insert(fuel.copy(id = 0L, carId = mappedCarId))
            }

            for (maint in payload.maintenanceEntries) {
                val mappedCarId = carIdMap[maint.carId] ?: continue
                maintenanceDao.insert(maint.copy(id = 0L, carId = mappedCarId))
            }
        }

        settingsRepository.setCurrency(payload.currency)
        settingsRepository.setDefaultMaintenanceIntervalKm(payload.defaultMaintenanceIntervalKm)
        val carsAfter = carDao.getAll()
        if (carsAfter.isEmpty()) {
            ensureDefaultCarExists()
        } else {
            settingsRepository.setActiveCarId(carsAfter.first().id)
        }

        return BackupImportResult(
            carsCount = payload.cars.size,
            fuelCount = payload.fuelEntries.size,
            maintenanceCount = payload.maintenanceEntries.size
        )
    }
}

data class BackupImportResult(
    val carsCount: Int,
    val fuelCount: Int,
    val maintenanceCount: Int
)
