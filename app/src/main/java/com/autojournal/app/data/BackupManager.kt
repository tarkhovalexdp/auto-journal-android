package com.autojournal.app.data

import com.autojournal.app.domain.AnalyticsCalculator
import com.autojournal.app.domain.AppCurrency
import com.autojournal.app.domain.MaintenanceIntervalBounds
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class BackupPayload(
    val currency: AppCurrency,
    val defaultMaintenanceIntervalKm: Int,
    val cars: List<CarEntity>,
    val fuelEntries: List<FuelEntryEntity>,
    val maintenanceEntries: List<MaintenanceEntryEntity>
)

object BackupManager {
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

    fun exportToJson(
        cars: List<CarEntity>,
        fuelEntries: List<FuelEntryEntity>,
        maintenanceEntries: List<MaintenanceEntryEntity>,
        settings: UserSettings
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("currencyCode", settings.currency.code)
        root.put("defaultMaintenanceIntervalKm", settings.defaultMaintenanceIntervalKm)

        val carsArr = JSONArray()
        cars.forEach { car ->
            carsArr.put(JSONObject().apply {
                put("id", car.id)
                put("name", car.name)
                put("makeModel", car.makeModel)
                if (car.year != null) put("year", car.year)
                put("vin", car.vin)
                put("oilSpec", car.oilSpec)
                if (car.insuranceExpiryMillis != null) put("insuranceExpiryMillis", car.insuranceExpiryMillis)
                put("maintenanceIntervalKm", car.maintenanceIntervalKm)
                put("createdAtMillis", car.createdAtMillis)
            })
        }
        root.put("cars", carsArr)

        val fuelArr = JSONArray()
        fuelEntries.forEach { f ->
            fuelArr.put(JSONObject().apply {
                put("id", f.id)
                put("carId", f.carId)
                put("dateMillis", f.dateMillis)
                put("liters", f.liters)
                put("odometerKm", f.odometerKm)
                put("pricePerLiter", f.pricePerLiter)
                put("currencyCode", f.currencyCode)
                put("note", f.note)
            })
        }
        root.put("fuelEntries", fuelArr)

        val maintArr = JSONArray()
        maintenanceEntries.forEach { m ->
            maintArr.put(JSONObject().apply {
                put("id", m.id)
                put("carId", m.carId)
                put("dateMillis", m.dateMillis)
                put("odometerKm", m.odometerKm)
                put("workTypesCsv", m.workTypesCsv)
                put("customWork", m.customWork)
                put("materialsCost", m.materialsCost)
                put("laborCost", m.laborCost)
                put("currencyCode", m.currencyCode)
                put("note", m.note)
            })
        }
        root.put("maintenanceEntries", maintArr)

        return root.toString(2)
    }

    fun parseFromJson(json: String): BackupPayload {
        val root = JSONObject(json)
        val currency = AppCurrency.fromCode(root.optString("currencyCode", AppCurrency.UAH.code))
        val defaultInterval = root.optInt(
            "defaultMaintenanceIntervalKm",
            MaintenanceIntervalBounds.DEFAULT_KM
        ).coerceIn(MaintenanceIntervalBounds.MIN_KM, MaintenanceIntervalBounds.MAX_KM)

        val cars = mutableListOf<CarEntity>()
        val carsArr = root.optJSONArray("cars") ?: JSONArray()
        for (i in 0 until carsArr.length()) {
            val obj = carsArr.getJSONObject(i)
            cars.add(
                CarEntity(
                    id = obj.optLong("id", (i + 1).toLong()),
                    name = obj.optString("name", "Авто ${i + 1}"),
                    makeModel = obj.optString("makeModel", ""),
                    year = if (obj.has("year") && !obj.isNull("year")) obj.optInt("year") else null,
                    vin = obj.optString("vin", ""),
                    oilSpec = obj.optString("oilSpec", ""),
                    insuranceExpiryMillis = if (obj.has("insuranceExpiryMillis") && !obj.isNull("insuranceExpiryMillis")) {
                        obj.optLong("insuranceExpiryMillis")
                    } else null,
                    maintenanceIntervalKm = obj.optInt("maintenanceIntervalKm", defaultInterval)
                        .coerceIn(MaintenanceIntervalBounds.MIN_KM, MaintenanceIntervalBounds.MAX_KM),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                )
            )
        }

        val fuelEntries = mutableListOf<FuelEntryEntity>()
        val fuelArr = root.optJSONArray("fuelEntries") ?: JSONArray()
        for (i in 0 until fuelArr.length()) {
            val obj = fuelArr.getJSONObject(i)
            fuelEntries.add(
                FuelEntryEntity(
                    id = obj.optLong("id", 0L),
                    carId = obj.getLong("carId"),
                    dateMillis = obj.getLong("dateMillis"),
                    liters = obj.getDouble("liters"),
                    odometerKm = obj.getInt("odometerKm"),
                    pricePerLiter = obj.getDouble("pricePerLiter"),
                    currencyCode = obj.optString("currencyCode", currency.code),
                    note = obj.optString("note", "")
                )
            )
        }

        val maintenanceEntries = mutableListOf<MaintenanceEntryEntity>()
        val maintArr = root.optJSONArray("maintenanceEntries") ?: JSONArray()
        for (i in 0 until maintArr.length()) {
            val obj = maintArr.getJSONObject(i)
            maintenanceEntries.add(
                MaintenanceEntryEntity(
                    id = obj.optLong("id", 0L),
                    carId = obj.getLong("carId"),
                    dateMillis = obj.getLong("dateMillis"),
                    odometerKm = obj.getInt("odometerKm"),
                    workTypesCsv = obj.optString("workTypesCsv", ""),
                    customWork = obj.optString("customWork", ""),
                    materialsCost = obj.optDouble("materialsCost", 0.0),
                    laborCost = obj.optDouble("laborCost", 0.0),
                    currencyCode = obj.optString("currencyCode", currency.code),
                    note = obj.optString("note", "")
                )
            )
        }

        return BackupPayload(
            currency = currency,
            defaultMaintenanceIntervalKm = defaultInterval,
            cars = cars,
            fuelEntries = fuelEntries,
            maintenanceEntries = maintenanceEntries
        )
    }

    fun exportToCsv(
        cars: List<CarEntity>,
        fuelEntries: List<FuelEntryEntity>,
        maintenanceEntries: List<MaintenanceEntryEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val carNames = cars.associate { it.id to it.name }
        val sb = StringBuilder()
        // UTF-8 BOM for Excel Cyrillic compatibility
        sb.append('\uFEFF')
        sb.appendLine("Тип;Дата;Автомобиль;Пробег (км);Описание;Объём (л);Цена/л;Материалы;Работы;Итого;Валюта;Заметка")

        data class Row(val dateMillis: Long, val line: String)
        val rows = mutableListOf<Row>()

        fuelEntries.forEach { f ->
            val dateStr = Instant.ofEpochMilli(f.dateMillis).atZone(zoneId).toLocalDate().format(dateFormatter)
            val total = f.liters * f.pricePerLiter
            val line = listOf(
                "Топливо",
                dateStr,
                csvEscape(carNames[f.carId] ?: "Авто"),
                f.odometerKm.toString(),
                "Заправка",
                String.format(Locale.US, "%.2f", f.liters),
                String.format(Locale.US, "%.2f", f.pricePerLiter),
                "",
                "",
                String.format(Locale.US, "%.2f", total),
                f.currencyCode,
                csvEscape(f.note)
            ).joinToString(";")
            rows.add(Row(f.dateMillis, line))
        }

        maintenanceEntries.forEach { m ->
            val dateStr = Instant.ofEpochMilli(m.dateMillis).atZone(zoneId).toLocalDate().format(dateFormatter)
            val total = m.materialsCost + m.laborCost
            val line = listOf(
                "ТО",
                dateStr,
                csvEscape(carNames[m.carId] ?: "Авто"),
                m.odometerKm.toString(),
                csvEscape(AnalyticsCalculator.formatWorkSummary(m)),
                "",
                "",
                String.format(Locale.US, "%.2f", m.materialsCost),
                String.format(Locale.US, "%.2f", m.laborCost),
                String.format(Locale.US, "%.2f", total),
                m.currencyCode,
                csvEscape(m.note)
            ).joinToString(";")
            rows.add(Row(m.dateMillis, line))
        }

        rows.sortedByDescending { it.dateMillis }.forEach { sb.appendLine(it.line) }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(";") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
