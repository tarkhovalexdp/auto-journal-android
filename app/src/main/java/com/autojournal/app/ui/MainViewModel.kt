package com.autojournal.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.autojournal.app.data.AutoJournalRepository
import com.autojournal.app.data.CarEntity
import com.autojournal.app.data.FuelEntryEntity
import com.autojournal.app.data.MaintenanceEntryEntity
import com.autojournal.app.data.UserSettings
import com.autojournal.app.domain.AnalyticsCalculator
import com.autojournal.app.domain.AppCurrency
import com.autojournal.app.domain.CarSummary
import com.autojournal.app.domain.FinancePeriod
import com.autojournal.app.domain.FinanceSummary
import com.autojournal.app.domain.FuelOverview
import com.autojournal.app.domain.MaintenanceIntervalBounds
import com.autojournal.app.domain.ServiceStatus
import com.autojournal.app.domain.ServiceUrgency
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FinanceFilterState(
    val period: FinancePeriod = FinancePeriod.MONTH,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val allCarsScope: Boolean = false
)

data class AutoJournalUiState(
    val isLoading: Boolean = true,
    val cars: List<CarEntity> = emptyList(),
    val activeCar: CarEntity? = null,
    val carSummaries: List<CarSummary> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val fuelOverview: FuelOverview = FuelOverview(emptyList(), null, null, 0.0, emptyMap(), null),
    val maintenanceEntries: List<MaintenanceEntryEntity> = emptyList(),
    val latestOdometerKm: Int? = null,
    val serviceStatus: ServiceStatus = ServiceStatus(
        intervalKm = MaintenanceIntervalBounds.DEFAULT_KM,
        currentOdometerKm = null,
        lastServiceOdometerKm = null,
        lastServiceDateMillis = null,
        nextServiceOdometerKm = null,
        kmSinceService = null,
        kmRemaining = null,
        progress = 0f,
        urgency = ServiceUrgency.UNKNOWN,
        isOilBased = false
    ),
    val financeFilter: FinanceFilterState = FinanceFilterState(),
    val financeSummary: FinanceSummary? = null
)

class MainViewModel(
    private val repository: AutoJournalRepository
) : ViewModel() {

    private val financeFilterFlow = MutableStateFlow(FinanceFilterState())
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultCarExists()
        }
    }

    val uiState: StateFlow<AutoJournalUiState> = combine(
        repository.carsFlow,
        repository.fuelEntriesFlow,
        repository.maintenanceEntriesFlow,
        repository.settingsFlow,
        financeFilterFlow
    ) { cars, allFuel, allMaintenance, settings, financeFilter ->
        val activeCar = cars.firstOrNull { it.id == settings.activeCarId } ?: cars.firstOrNull()
        val activeCarId = activeCar?.id

        val activeFuel = if (activeCarId != null) {
            allFuel.filter { it.carId == activeCarId }
        } else {
            emptyList()
        }
        val activeMaintenance = if (activeCarId != null) {
            allMaintenance.filter { it.carId == activeCarId }
        } else {
            emptyList()
        }

        val fuelOverview = AnalyticsCalculator.computeFuelOverview(activeFuel)
        val latestOdo = AnalyticsCalculator.latestOdometer(activeFuel, activeMaintenance)
        val intervalKm = activeCar?.maintenanceIntervalKm ?: settings.defaultMaintenanceIntervalKm
        val serviceStatus = AnalyticsCalculator.computeServiceStatus(
            intervalKm = intervalKm,
            fuelEntries = activeFuel,
            maintenanceEntries = activeMaintenance
        )

        val carSummaries = cars.map { car ->
            val carFuel = allFuel.filter { it.carId == car.id }
            val carMaint = allMaintenance.filter { it.carId == car.id }
            CarSummary(
                car = car,
                latestOdometerKm = AnalyticsCalculator.latestOdometer(carFuel, carMaint),
                serviceStatus = AnalyticsCalculator.computeServiceStatus(
                    intervalKm = car.maintenanceIntervalKm,
                    fuelEntries = carFuel,
                    maintenanceEntries = carMaint
                ),
                fuelEntryCount = carFuel.size,
                maintenanceEntryCount = carMaint.size
            )
        }

        val (startMillis, endMillis) = AnalyticsCalculator.resolvePeriodBounds(
            period = financeFilter.period,
            customStartMillis = financeFilter.customStartMillis,
            customEndMillis = financeFilter.customEndMillis
        )
        val financeSummary = AnalyticsCalculator.computeFinanceSummary(
            cars = cars,
            allFuelEntries = allFuel,
            allMaintenanceEntries = allMaintenance,
            selectedCarId = if (financeFilter.allCarsScope) null else activeCarId,
            startDateMillis = startMillis,
            endDateMillis = endMillis,
            preferredCurrency = settings.currency
        )

        AutoJournalUiState(
            isLoading = false,
            cars = cars,
            activeCar = activeCar,
            carSummaries = carSummaries,
            settings = settings,
            fuelOverview = fuelOverview,
            maintenanceEntries = activeMaintenance,
            latestOdometerKm = latestOdo,
            serviceStatus = serviceStatus,
            financeFilter = financeFilter,
            financeSummary = financeSummary
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AutoJournalUiState()
    )

    fun selectCar(carId: Long) {
        viewModelScope.launch {
            repository.setActiveCar(carId)
        }
    }

    fun saveCar(car: CarEntity) {
        viewModelScope.launch {
            val isNew = car.id == 0L
            repository.saveCar(car)
            _messages.emit(if (isNew) "Автомобиль «${car.name}» добавлен" else "Данные «${car.name}» обновлены")
        }
    }

    fun deleteCar(car: CarEntity) {
        viewModelScope.launch {
            repository.deleteCar(car)
            _messages.emit("Автомобиль «${car.name}» удалён")
        }
    }

    fun setCurrency(currency: AppCurrency) {
        viewModelScope.launch {
            repository.setCurrency(currency)
            _messages.emit("Валюта по умолчанию: ${currency.title}")
        }
    }

    fun setMaintenanceInterval(intervalKm: Int) {
        viewModelScope.launch {
            val activeCarId = uiState.value.activeCar?.id
            repository.setMaintenanceInterval(intervalKm, activeCarId)
        }
    }

    fun saveFuelEntry(entry: FuelEntryEntity) {
        viewModelScope.launch {
            val isNew = entry.id == 0L
            repository.saveFuelEntry(entry)
            _messages.emit(if (isNew) "Заправка сохранена" else "Заправка обновлена")
        }
    }

    fun deleteFuelEntry(entry: FuelEntryEntity) {
        viewModelScope.launch {
            repository.deleteFuelEntry(entry)
            _messages.emit("Запись о заправке удалена")
        }
    }

    fun saveMaintenanceEntry(entry: MaintenanceEntryEntity) {
        viewModelScope.launch {
            val isNew = entry.id == 0L
            repository.saveMaintenanceEntry(entry)
            _messages.emit(if (isNew) "Запись о ТО сохранена" else "Запись о ТО обновлена")
        }
    }

    fun deleteMaintenanceEntry(entry: MaintenanceEntryEntity) {
        viewModelScope.launch {
            repository.deleteMaintenanceEntry(entry)
            _messages.emit("Запись о ТО удалена")
        }
    }

    fun setFinancePeriod(period: FinancePeriod) {
        financeFilterFlow.value = financeFilterFlow.value.copy(period = period)
    }

    fun setFinanceCustomRange(startMillis: Long, endMillis: Long) {
        financeFilterFlow.value = financeFilterFlow.value.copy(
            period = FinancePeriod.CUSTOM,
            customStartMillis = startMillis,
            customEndMillis = endMillis
        )
    }

    fun setFinanceAllCarsScope(allCars: Boolean) {
        financeFilterFlow.value = financeFilterFlow.value.copy(allCarsScope = allCars)
    }

    suspend fun generateJsonBackup(): String {
        return repository.exportJson(uiState.value.settings)
    }

    suspend fun generateCsvExport(): String {
        return repository.exportCsv()
    }

    fun importJsonBackup(json: String) {
        viewModelScope.launch {
            runCatching { repository.importJson(json) }
                .onSuccess { res ->
                    _messages.emit(
                        "Восстановлено: авто (${res.carsCount}), заправок (${res.fuelCount}), ТО (${res.maintenanceCount})"
                    )
                }
                .onFailure {
                    _messages.emit("Не удалось прочитать файл резервной копии")
                }
        }
    }

    fun notifyMessage(message: String) {
        viewModelScope.launch {
            _messages.emit(message)
        }
    }

    class Factory(private val repository: AutoJournalRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
