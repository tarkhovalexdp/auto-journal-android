package com.autojournal.app.domain

import com.autojournal.app.data.CarEntity
import com.autojournal.app.data.FuelEntryEntity
import com.autojournal.app.data.MaintenanceEntryEntity

enum class AppCurrency(
    val code: String,
    val symbol: String,
    val title: String
) {
    UAH("UAH", "₴", "Гривна (₴)"),
    USD("USD", "$", "Доллар США ($)"),
    EUR("EUR", "€", "Евро (€)");

    companion object {
        fun fromCode(code: String?): AppCurrency {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: UAH
        }
    }
}

enum class MaintenanceWorkType(
    val title: String,
    val shortTitle: String,
    val resetsOilInterval: Boolean = false
) {
    ENGINE_OIL("Замена моторного масла", "Моторное масло", resetsOilInterval = true),
    OIL_FILTER("Замена масляного фильтра", "Масляный фильтр"),
    AIR_FILTER("Замена воздушного фильтра", "Воздушный фильтр"),
    FUEL_FILTER("Замена топливного фильтра", "Топливный фильтр"),
    TRANSMISSION_OIL("Замена масла в КПП / АКПП", "Масло КПП"),
    CABIN_FILTER("Замена салонного фильтра", "Салонный фильтр"),
    BRAKE_PADS("Замена тормозных колодок", "Тормозные колодки"),
    BRAKE_DISKS("Замена тормозных дисков", "Тормозные диски"),
    SPARK_PLUGS("Замена свечей зажигания", "Свечи зажигания"),
    TIMING_BELT("Замена ремня / цепи ГРМ", "Ремень / цепь ГРМ"),
    COOLANT("Замена антифриза", "Антифриз"),
    BRAKE_FLUID("Замена тормозной жидкости", "Тормозная жидкость"),
    TIRES_SERVICE("Шиномонтаж / балансировка", "Шиномонтаж"),
    WHEEL_ALIGNMENT("Развал-схождение", "Развал-схождение"),
    SUSPENSION("Диагностика / ремонт ходовой", "Ходовая"),
    BATTERY("Замена аккумулятора", "Аккумулятор"),
    WIPERS("Замена щёток стеклоочистителя", "Щётки стеклоочистителя"),
    OTHER("Другое", "Другое");

    companion object {
        fun fromCsv(csv: String): List<MaintenanceWorkType> {
            if (csv.isBlank()) return emptyList()
            return csv.split(",")
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
        }

        fun toCsv(types: Collection<MaintenanceWorkType>): String {
            return types.distinct().joinToString(",") { it.name }
        }
    }
}

data class ComputedFuelEntry(
    val entry: FuelEntryEntity,
    val totalCost: Double,
    val distanceSincePreviousKm: Int?,
    val consumptionPer100Km: Double?,
    val costPerKm: Double?
)

data class FuelOverview(
    val entries: List<ComputedFuelEntry>,
    val averageConsumptionPer100Km: Double?,
    val lastConsumptionPer100Km: Double?,
    val totalLiters: Double,
    val totalsByCurrency: Map<AppCurrency, Double>,
    val latestOdometerKm: Int?
)

enum class ServiceUrgency {
    UNKNOWN,
    OK,
    SOON,
    OVERDUE
}

data class ServiceStatus(
    val intervalKm: Int,
    val currentOdometerKm: Int?,
    val lastServiceOdometerKm: Int?,
    val lastServiceDateMillis: Long?,
    val nextServiceOdometerKm: Int?,
    val kmSinceService: Int?,
    val kmRemaining: Int?,
    val progress: Float,
    val urgency: ServiceUrgency,
    val isOilBased: Boolean
)

enum class FinancePeriod(val label: String) {
    MONTH("Месяц"),
    QUARTER("Квартал"),
    YEAR("Год"),
    CUSTOM("Диапазон")
}

data class CurrencyBreakdown(
    val currency: AppCurrency,
    val fuelTotal: Double,
    val maintenanceMaterialsTotal: Double,
    val maintenanceLaborTotal: Double,
    val maintenanceTotal: Double,
    val grandTotal: Double,
    val fuelCostPerKm: Double?,
    val maintenanceCostPerKm: Double?,
    val costPerKm: Double?
)

data class MonthlyExpensePoint(
    val label: String,
    val fuelAmount: Double,
    val maintenanceAmount: Double
) {
    val total: Double get() = fuelAmount + maintenanceAmount
}

sealed class TimelineExpenseItem(
    val id: String,
    val dateMillis: Long,
    val carId: Long,
    val carName: String,
    val odometerKm: Int,
    val amount: Double,
    val currency: AppCurrency
) {
    class Fuel(
        val entry: FuelEntryEntity,
        carName: String,
        val totalCost: Double,
        val consumptionPer100Km: Double?
    ) : TimelineExpenseItem(
        id = "fuel_${entry.id}",
        dateMillis = entry.dateMillis,
        carId = entry.carId,
        carName = carName,
        odometerKm = entry.odometerKm,
        amount = totalCost,
        currency = AppCurrency.fromCode(entry.currencyCode)
    )

    class Maintenance(
        val entry: MaintenanceEntryEntity,
        carName: String,
        val worksSummary: String
    ) : TimelineExpenseItem(
        id = "maint_${entry.id}",
        dateMillis = entry.dateMillis,
        carId = entry.carId,
        carName = carName,
        odometerKm = entry.odometerKm,
        amount = entry.materialsCost + entry.laborCost,
        currency = AppCurrency.fromCode(entry.currencyCode)
    )
}

data class FinanceSummary(
    val startDateMillis: Long,
    val endDateMillis: Long,
    val fuelCount: Int,
    val maintenanceCount: Int,
    val totalLiters: Double,
    val distanceKm: Int?,
    val averageConsumptionPer100Km: Double?,
    val breakdowns: List<CurrencyBreakdown>,
    val primaryCurrency: AppCurrency,
    val monthlyPoints: List<MonthlyExpensePoint>,
    val items: List<TimelineExpenseItem>
)

data class CarSummary(
    val car: CarEntity,
    val latestOdometerKm: Int?,
    val serviceStatus: ServiceStatus,
    val fuelEntryCount: Int,
    val maintenanceEntryCount: Int
)

object MaintenanceIntervalBounds {
    const val MIN_KM = 5000
    const val MAX_KM = 15000
    const val DEFAULT_KM = 10000
    const val STEP_KM = 500
    val PRESETS = listOf(5000, 7500, 8000, 10000, 12000, 15000)
}
