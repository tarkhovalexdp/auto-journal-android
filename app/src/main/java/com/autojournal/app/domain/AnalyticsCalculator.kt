package com.autojournal.app.domain

import com.autojournal.app.data.CarEntity
import com.autojournal.app.data.FuelEntryEntity
import com.autojournal.app.data.MaintenanceEntryEntity
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object AnalyticsCalculator {

    private val shortMonthFormatter = DateTimeFormatter.ofPattern("LLL", Locale("ru"))

    fun computeFuelOverview(entries: List<FuelEntryEntity>): FuelOverview {
        if (entries.isEmpty()) {
            return FuelOverview(
                entries = emptyList(),
                averageConsumptionPer100Km = null,
                lastConsumptionPer100Km = null,
                totalLiters = 0.0,
                totalsByCurrency = emptyMap(),
                latestOdometerKm = null
            )
        }

        // Sort ascending by odometer then date so consumption uses the previous refueling mileage.
        val sortedAsc = entries.sortedWith(
            compareBy<FuelEntryEntity>({ it.odometerKm }, { it.dateMillis }, { it.id })
        )

        val computedAsc = sortedAsc.mapIndexed { index, current ->
            val totalCost = current.liters * current.pricePerLiter
            val prev = sortedAsc.getOrNull(index - 1)
            val diff = if (prev != null) current.odometerKm - prev.odometerKm else null
            val validDiff = diff?.takeIf { it > 0 }
            val consumption = validDiff?.let { (current.liters / it.toDouble()) * 100.0 }
            val costPerKm = validDiff?.let { totalCost / it.toDouble() }
            ComputedFuelEntry(
                entry = current,
                totalCost = totalCost,
                distanceSincePreviousKm = validDiff,
                consumptionPer100Km = consumption,
                costPerKm = costPerKm
            )
        }

        // Weighted average consumption: total liters after baseline / total covered distance * 100
        val entriesWithDistance = computedAsc.filter { it.distanceSincePreviousKm != null }
        val totalDistance = entriesWithDistance.sumOf { it.distanceSincePreviousKm ?: 0 }
        val litersForDistance = entriesWithDistance.sumOf { it.entry.liters }
        val avgConsumption = if (totalDistance > 0) {
            (litersForDistance / totalDistance.toDouble()) * 100.0
        } else {
            null
        }

        val lastConsumption = computedAsc.lastOrNull { it.consumptionPer100Km != null }?.consumptionPer100Km
        val totalsByCurrency = computedAsc
            .groupBy { AppCurrency.fromCode(it.entry.currencyCode) }
            .mapValues { (_, list) -> list.sumOf { it.totalCost } }

        val displayDesc = computedAsc.sortedWith(
            compareByDescending<ComputedFuelEntry>({ it.entry.dateMillis })
                .thenByDescending { it.entry.odometerKm }
                .thenByDescending { it.entry.id }
        )

        return FuelOverview(
            entries = displayDesc,
            averageConsumptionPer100Km = avgConsumption,
            lastConsumptionPer100Km = lastConsumption,
            totalLiters = entries.sumOf { it.liters },
            totalsByCurrency = totalsByCurrency,
            latestOdometerKm = entries.maxOfOrNull { it.odometerKm }
        )
    }

    fun latestOdometer(
        fuelEntries: List<FuelEntryEntity>,
        maintenanceEntries: List<MaintenanceEntryEntity>
    ): Int? {
        val maxFuel = fuelEntries.maxOfOrNull { it.odometerKm }
        val maxMaint = maintenanceEntries.maxOfOrNull { it.odometerKm }
        return listOfNotNull(maxFuel, maxMaint).maxOrNull()
    }

    fun computeServiceStatus(
        intervalKm: Int,
        fuelEntries: List<FuelEntryEntity>,
        maintenanceEntries: List<MaintenanceEntryEntity>
    ): ServiceStatus {
        val safeInterval = intervalKm.coerceIn(
            MaintenanceIntervalBounds.MIN_KM,
            MaintenanceIntervalBounds.MAX_KM
        )
        val currentOdo = latestOdometer(fuelEntries, maintenanceEntries)

        val oilEntries = maintenanceEntries.filter { entry ->
            MaintenanceWorkType.fromCsv(entry.workTypesCsv).any { it.resetsOilInterval }
        }
        val isOilBased = oilEntries.isNotEmpty()
        val referenceEntry = (if (isOilBased) oilEntries else maintenanceEntries)
            .maxWithOrNull(compareBy<MaintenanceEntryEntity>({ it.odometerKm }, { it.dateMillis }, { it.id }))

        if (referenceEntry == null || currentOdo == null) {
            return ServiceStatus(
                intervalKm = safeInterval,
                currentOdometerKm = currentOdo,
                lastServiceOdometerKm = referenceEntry?.odometerKm,
                lastServiceDateMillis = referenceEntry?.dateMillis,
                nextServiceOdometerKm = referenceEntry?.let { it.odometerKm + safeInterval },
                kmSinceService = null,
                kmRemaining = null,
                progress = 0f,
                urgency = ServiceUrgency.UNKNOWN,
                isOilBased = isOilBased
            )
        }

        val lastOdo = referenceEntry.odometerKm
        val nextOdo = lastOdo + safeInterval
        val kmSince = (currentOdo - lastOdo).coerceAtLeast(0)
        val kmRemaining = nextOdo - currentOdo
        val ratio = kmSince.toFloat() / safeInterval.toFloat()
        val urgency = when {
            kmRemaining <= 0 -> ServiceUrgency.OVERDUE
            ratio >= 0.80f -> ServiceUrgency.SOON
            else -> ServiceUrgency.OK
        }

        return ServiceStatus(
            intervalKm = safeInterval,
            currentOdometerKm = currentOdo,
            lastServiceOdometerKm = lastOdo,
            lastServiceDateMillis = referenceEntry.dateMillis,
            nextServiceOdometerKm = nextOdo,
            kmSinceService = kmSince,
            kmRemaining = kmRemaining,
            progress = ratio.coerceIn(0f, 1f),
            urgency = urgency,
            isOilBased = isOilBased
        )
    }

    fun resolvePeriodBounds(
        period: FinancePeriod,
        customStartMillis: Long?,
        customEndMillis: Long?,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Long, Long> {
        val (startDate, endDate) = when (period) {
            FinancePeriod.MONTH -> {
                today.withDayOfMonth(1) to today
            }
            FinancePeriod.QUARTER -> {
                val quarterStartMonth = ((today.monthValue - 1) / 3) * 3 + 1
                LocalDate.of(today.year, quarterStartMonth, 1) to today
            }
            FinancePeriod.YEAR -> {
                LocalDate.of(today.year, 1, 1) to today
            }
            FinancePeriod.CUSTOM -> {
                val s = customStartMillis?.let {
                    Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate()
                } ?: today.minusDays(30)
                val e = customEndMillis?.let {
                    Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate()
                } ?: today
                if (s.isAfter(e)) e to s else s to e
            }
        }

        val startMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = endDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        return startMillis to endMillis
    }

    fun computeFinanceSummary(
        cars: List<CarEntity>,
        allFuelEntries: List<FuelEntryEntity>,
        allMaintenanceEntries: List<MaintenanceEntryEntity>,
        selectedCarId: Long?, // null means all cars
        startDateMillis: Long,
        endDateMillis: Long,
        preferredCurrency: AppCurrency,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FinanceSummary {
        val carNames = cars.associate { it.id to it.name }

        // Precompute consumption per car across full history so each refueling in range keeps accurate L/100km
        val computedFuelById = allFuelEntries
            .groupBy { it.carId }
            .values
            .flatMap { computeFuelOverview(it).entries }
            .associateBy { it.entry.id }

        val filteredFuel = allFuelEntries.filter { entry ->
            (selectedCarId == null || entry.carId == selectedCarId) &&
                entry.dateMillis in startDateMillis..endDateMillis
        }
        val filteredMaint = allMaintenanceEntries.filter { entry ->
            (selectedCarId == null || entry.carId == selectedCarId) &&
                entry.dateMillis in startDateMillis..endDateMillis
        }

        // Distance covered in the period (summed per car from min to max odometer recorded in range, or fuel diffs)
        val distanceKm = computePeriodDistanceKm(
            filteredFuel = filteredFuel,
            filteredMaint = filteredMaint,
            computedFuelById = computedFuelById
        )

        val avgConsumption = filteredFuel
            .mapNotNull { computedFuelById[it.id] }
            .filter { it.distanceSincePreviousKm != null }
            .let { valid ->
                val dist = valid.sumOf { it.distanceSincePreviousKm ?: 0 }
                val lit = valid.sumOf { it.entry.liters }
                if (dist > 0) (lit / dist.toDouble()) * 100.0 else null
            }

        val currenciesPresent = buildSet {
            filteredFuel.forEach { add(AppCurrency.fromCode(it.currencyCode)) }
            filteredMaint.forEach { add(AppCurrency.fromCode(it.currencyCode)) }
        }.ifEmpty { setOf(preferredCurrency) }

        val sortedCurrencies = currenciesPresent.sortedBy { if (it == preferredCurrency) 0 else it.ordinal + 1 }

        val breakdowns = sortedCurrencies.map { currency ->
            val fuelSum = filteredFuel
                .filter { AppCurrency.fromCode(it.currencyCode) == currency }
                .sumOf { it.liters * it.pricePerLiter }
            val maintItems = filteredMaint.filter { AppCurrency.fromCode(it.currencyCode) == currency }
            val materialsSum = maintItems.sumOf { it.materialsCost }
            val laborSum = maintItems.sumOf { it.laborCost }
            val maintSum = materialsSum + laborSum
            val grand = fuelSum + maintSum
            val canCalcPerKm = distanceKm != null && distanceKm > 0 && sortedCurrencies.size == 1
            val fuelCostPerKm = if (canCalcPerKm) fuelSum / distanceKm!!.toDouble() else null
            val maintenanceCostPerKm = if (canCalcPerKm) maintSum / distanceKm!!.toDouble() else null
            val costPerKm = if (canCalcPerKm) grand / distanceKm!!.toDouble() else null
            CurrencyBreakdown(
                currency = currency,
                fuelTotal = fuelSum,
                maintenanceMaterialsTotal = materialsSum,
                maintenanceLaborTotal = laborSum,
                maintenanceTotal = maintSum,
                grandTotal = grand,
                fuelCostPerKm = fuelCostPerKm,
                maintenanceCostPerKm = maintenanceCostPerKm,
                costPerKm = costPerKm
            )
        }

        val primaryCurrency = breakdowns.firstOrNull()?.currency ?: preferredCurrency

        // Monthly chart points in primary currency (up to last 6 months in range)
        val fuelByMonth = filteredFuel
            .filter { AppCurrency.fromCode(it.currencyCode) == primaryCurrency }
            .groupBy { YearMonth.from(Instant.ofEpochMilli(it.dateMillis).atZone(zoneId)) }
            .mapValues { (_, list) -> list.sumOf { it.liters * it.pricePerLiter } }
        val maintByMonth = filteredMaint
            .filter { AppCurrency.fromCode(it.currencyCode) == primaryCurrency }
            .groupBy { YearMonth.from(Instant.ofEpochMilli(it.dateMillis).atZone(zoneId)) }
            .mapValues { (_, list) -> list.sumOf { it.materialsCost + it.laborCost } }

        val allMonths = (fuelByMonth.keys + maintByMonth.keys).sorted().takeLast(6)
        val monthlyPoints = allMonths.map { ym ->
            MonthlyExpensePoint(
                label = ym.atDay(1).format(shortMonthFormatter).replaceFirstChar { it.uppercase() },
                fuelAmount = fuelByMonth[ym] ?: 0.0,
                maintenanceAmount = maintByMonth[ym] ?: 0.0
            )
        }

        val timelineItems = buildList {
            filteredFuel.forEach { fuel ->
                val computed = computedFuelById[fuel.id]
                add(
                    TimelineExpenseItem.Fuel(
                        entry = fuel,
                        carName = carNames[fuel.carId] ?: "Авто",
                        totalCost = fuel.liters * fuel.pricePerLiter,
                        consumptionPer100Km = computed?.consumptionPer100Km
                    )
                )
            }
            filteredMaint.forEach { maint ->
                add(
                    TimelineExpenseItem.Maintenance(
                        entry = maint,
                        carName = carNames[maint.carId] ?: "Авто",
                        worksSummary = formatWorkSummary(maint)
                    )
                )
            }
        }.sortedByDescending { it.dateMillis }

        return FinanceSummary(
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis,
            fuelCount = filteredFuel.size,
            maintenanceCount = filteredMaint.size,
            totalLiters = filteredFuel.sumOf { it.liters },
            distanceKm = distanceKm,
            averageConsumptionPer100Km = avgConsumption,
            breakdowns = breakdowns,
            primaryCurrency = primaryCurrency,
            monthlyPoints = monthlyPoints,
            items = timelineItems
        )
    }

    private fun computePeriodDistanceKm(
        filteredFuel: List<FuelEntryEntity>,
        filteredMaint: List<MaintenanceEntryEntity>,
        computedFuelById: Map<Long, ComputedFuelEntry>
    ): Int? {
        // Prefer sum of fuel segment distances if available
        val fuelSegmentsDistance = filteredFuel
            .mapNotNull { computedFuelById[it.id]?.distanceSincePreviousKm }
            .sum()
        if (fuelSegmentsDistance > 0) return fuelSegmentsDistance

        // Fallback: per-car max minus min odometer inside period
        val byCar = mutableMapOf<Long, MutableList<Int>>()
        filteredFuel.forEach { byCar.getOrPut(it.carId) { mutableListOf() }.add(it.odometerKm) }
        filteredMaint.forEach { byCar.getOrPut(it.carId) { mutableListOf() }.add(it.odometerKm) }

        val span = byCar.values.sumOf { odos ->
            if (odos.size >= 2) (odos.max() - odos.min()).coerceAtLeast(0) else 0
        }
        return span.takeIf { it > 0 }
    }

    fun formatWorkSummary(entry: MaintenanceEntryEntity): String {
        val works = MaintenanceWorkType.fromCsv(entry.workTypesCsv)
            .filter { it != MaintenanceWorkType.OTHER }
            .map { it.shortTitle }
            .toMutableList()
        if (entry.customWork.isNotBlank()) {
            works.add(entry.customWork.trim())
        }
        return if (works.isEmpty()) "Техобслуживание" else works.joinToString(", ")
    }
}
