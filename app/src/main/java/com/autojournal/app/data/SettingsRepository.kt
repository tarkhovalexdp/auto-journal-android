package com.autojournal.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.autojournal.app.domain.AppCurrency
import com.autojournal.app.domain.MaintenanceIntervalBounds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auto_journal_settings")

data class UserSettings(
    val currency: AppCurrency = AppCurrency.UAH,
    val defaultMaintenanceIntervalKm: Int = MaintenanceIntervalBounds.DEFAULT_KM,
    val activeCarId: Long? = null
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val CURRENCY = stringPreferencesKey("currency_code")
        val DEFAULT_MAINTENANCE_INTERVAL_KM = intPreferencesKey("default_maintenance_interval_km")
        val ACTIVE_CAR_ID = longPreferencesKey("active_car_id")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            currency = AppCurrency.fromCode(prefs[Keys.CURRENCY]),
            defaultMaintenanceIntervalKm = (prefs[Keys.DEFAULT_MAINTENANCE_INTERVAL_KM]
                ?: MaintenanceIntervalBounds.DEFAULT_KM)
                .coerceIn(MaintenanceIntervalBounds.MIN_KM, MaintenanceIntervalBounds.MAX_KM),
            activeCarId = prefs[Keys.ACTIVE_CAR_ID]
        )
    }

    suspend fun setCurrency(currency: AppCurrency) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CURRENCY] = currency.code
        }
    }

    suspend fun setDefaultMaintenanceIntervalKm(intervalKm: Int) {
        val clamped = intervalKm.coerceIn(
            MaintenanceIntervalBounds.MIN_KM,
            MaintenanceIntervalBounds.MAX_KM
        )
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_MAINTENANCE_INTERVAL_KM] = clamped
        }
    }

    suspend fun setActiveCarId(carId: Long?) {
        context.dataStore.edit { prefs ->
            if (carId == null) {
                prefs.remove(Keys.ACTIVE_CAR_ID)
            } else {
                prefs[Keys.ACTIVE_CAR_ID] = carId
            }
        }
    }
}
