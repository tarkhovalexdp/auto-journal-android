package com.autojournal.app

import com.autojournal.app.data.CarEntity
import com.autojournal.app.data.FuelEntryEntity
import com.autojournal.app.data.MaintenanceEntryEntity
import com.autojournal.app.domain.AnalyticsCalculator
import com.autojournal.app.domain.AppCurrency
import com.autojournal.app.domain.FinancePeriod
import com.autojournal.app.domain.MaintenanceWorkType
import com.autojournal.app.domain.ServiceUrgency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class AnalyticsCalculatorTest {

    @Test
    fun fuelConsumptionCalculatedFromMileageDelta() {
        val entries = listOf(
            FuelEntryEntity(id = 1, carId = 1, dateMillis = 1_000L, liters = 40.0, odometerKm = 100_000, pricePerLiter = 55.0),
            FuelEntryEntity(id = 2, carId = 1, dateMillis = 2_000L, liters = 42.0, odometerKm = 100_600, pricePerLiter = 56.0),
            FuelEntryEntity(id = 3, carId = 1, dateMillis = 3_000L, liters = 36.0, odometerKm = 101_000, pricePerLiter = 57.0)
        )

        val overview = AnalyticsCalculator.computeFuelOverview(entries)
        val byId = overview.entries.associateBy { it.entry.id }

        assertNull(byId[1]!!.consumptionPer100Km)
        assertEquals(600, byId[2]!!.distanceSincePreviousKm)
        assertEquals(7.0, byId[2]!!.consumptionPer100Km!!, 0.01)
        assertEquals(400, byId[3]!!.distanceSincePreviousKm)
        assertEquals(9.0, byId[3]!!.consumptionPer100Km!!, 0.01)

        // Weighted average: (42 + 36) / 1000 * 100 = 7.8 L/100km
        assertEquals(7.8, overview.averageConsumptionPer100Km!!, 0.01)
    }

    @Test
    fun serviceStatusTracksIntervalAndUrgency() {
        val fuel = listOf(
            FuelEntryEntity(id = 1, carId = 1, dateMillis = 2_000L, liters = 40.0, odometerKm = 108_500, pricePerLiter = 55.0)
        )
        val maint = listOf(
            MaintenanceEntryEntity(
                id = 1,
                carId = 1,
                dateMillis = 1_000L,
                odometerKm = 100_000,
                workTypesCsv = MaintenanceWorkType.ENGINE_OIL.name,
                materialsCost = 1800.0,
                laborCost = 600.0
            )
        )

        val status10k = AnalyticsCalculator.computeServiceStatus(10_000, fuel, maint)
        assertEquals(1_500, status10k.kmRemaining)
        assertEquals(ServiceUrgency.SOON, status10k.urgency)

        val status8k = AnalyticsCalculator.computeServiceStatus(8_000, fuel, maint)
        assertEquals(-500, status8k.kmRemaining)
        assertEquals(ServiceUrgency.OVERDUE, status8k.urgency)
    }

    @Test
    fun financeSummarySeparatesCurrenciesAndCars() {
        val zone = ZoneOffset.UTC
        val day1 = LocalDate.of(2026, 6, 5).atStartOfDay(zone).toInstant().toEpochMilli()
        val day2 = LocalDate.of(2026, 6, 15).atStartOfDay(zone).toInstant().toEpochMilli()
        val (start, end) = AnalyticsCalculator.resolvePeriodBounds(
            period = FinancePeriod.MONTH,
            customStartMillis = null,
            customEndMillis = null,
            today = LocalDate.of(2026, 6, 20),
            zoneId = zone
        )

        val cars = listOf(
            CarEntity(id = 1, name = "Skoda"),
            CarEntity(id = 2, name = "Toyota")
        )
        val fuels = listOf(
            FuelEntryEntity(id = 1, carId = 1, dateMillis = day1, liters = 50.0, odometerKm = 50_000, pricePerLiter = 60.0, currencyCode = "UAH"),
            FuelEntryEntity(id = 2, carId = 2, dateMillis = day2, liters = 40.0, odometerKm = 20_000, pricePerLiter = 1.5, currencyCode = "EUR")
        )
        val maints = listOf(
            MaintenanceEntryEntity(
                id = 1,
                carId = 1,
                dateMillis = day2,
                odometerKm = 50_500,
                workTypesCsv = MaintenanceWorkType.ENGINE_OIL.name,
                materialsCost = 2000.0,
                laborCost = 800.0,
                currencyCode = "UAH"
            )
        )

        val allCarsSummary = AnalyticsCalculator.computeFinanceSummary(
            cars = cars,
            allFuelEntries = fuels,
            allMaintenanceEntries = maints,
            selectedCarId = null,
            startDateMillis = start,
            endDateMillis = end,
            preferredCurrency = AppCurrency.UAH,
            zoneId = zone
        )

        assertEquals(2, allCarsSummary.breakdowns.size)
        val uah = allCarsSummary.breakdowns.first { it.currency == AppCurrency.UAH }
        val eur = allCarsSummary.breakdowns.first { it.currency == AppCurrency.EUR }
        assertEquals(3000.0, uah.fuelTotal, 0.01)
        assertEquals(2800.0, uah.maintenanceTotal, 0.01)
        assertEquals(5800.0, uah.grandTotal, 0.01)
        assertEquals(60.0, eur.fuelTotal, 0.01)

        // Single-car, single-currency period should compute separate cost per km values
        val skodaSummary = AnalyticsCalculator.computeFinanceSummary(
            cars = cars,
            allFuelEntries = fuels,
            allMaintenanceEntries = maints,
            selectedCarId = 1L,
            startDateMillis = start,
            endDateMillis = end,
            preferredCurrency = AppCurrency.UAH,
            zoneId = zone
        )
        assertEquals(500, skodaSummary.distanceKm)
        val skodaUah = skodaSummary.breakdowns.single()
        assertEquals(6.0, skodaUah.fuelCostPerKm!!, 0.01)        // 3000 / 500
        assertEquals(5.6, skodaUah.maintenanceCostPerKm!!, 0.01) // 2800 / 500
        assertEquals(11.6, skodaUah.costPerKm!!, 0.01)           // 5800 / 500
    }
}
