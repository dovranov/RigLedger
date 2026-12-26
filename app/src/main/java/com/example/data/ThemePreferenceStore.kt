package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

private val Context.themePreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rigledger_theme_prefs",
)

class ThemePreferenceStore(context: Context) {
    private val appContext = context.applicationContext

    val themeModeFlow: Flow<ThemeMode> = appContext.themePreferencesDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            when (prefs[KEY_THEME_MODE]) {
                ThemeMode.LIGHT.name -> ThemeMode.LIGHT
                ThemeMode.DARK.name -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            }
        }

    val overviewRoadViewFlow: Flow<Boolean> = appContext.themePreferencesDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            prefs[KEY_OVERVIEW_ROAD_VIEW] ?: false
        }

    val carrierInvoiceProfileFlow: Flow<CarrierInvoiceProfile> = appContext.themePreferencesDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            CarrierInvoiceProfile(
                companyName = prefs[KEY_CARRIER_COMPANY].orEmpty(),
                mcNumber = prefs[KEY_CARRIER_MC].orEmpty(),
                dotNumber = prefs[KEY_CARRIER_DOT].orEmpty(),
                remitEmail = prefs[KEY_CARRIER_EMAIL].orEmpty(),
                remitPhone = prefs[KEY_CARRIER_PHONE].orEmpty(),
                paymentTermsDays = (prefs[KEY_CARRIER_TERMS] ?: 30).coerceIn(7, 90),
                remitNotes = prefs[KEY_CARRIER_REMIT_NOTES].orEmpty(),
            )
        }

    val truckingCostProfileFlow: Flow<TruckingCostProfile> = appContext.themePreferencesDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            val defaults = TruckingCostProfile()
            TruckingCostProfile(
                presetKey = prefs[KEY_COST_PRESET] ?: defaults.presetKey,
                monthlyMiles = prefs[KEY_COST_MONTHLY_MILES] ?: defaults.monthlyMiles,
                deadheadPercent = prefs[KEY_COST_DEADHEAD_PCT] ?: defaults.deadheadPercent,
                workingDaysPerMonth = prefs[KEY_COST_WORK_DAYS] ?: defaults.workingDaysPerMonth,
                expectedGrossRpm = prefs[KEY_COST_EXPECTED_RPM] ?: defaults.expectedGrossRpm,
                truckPaymentMonthly = prefs[KEY_COST_TRUCK_PMT] ?: defaults.truckPaymentMonthly,
                trailerPaymentMonthly = prefs[KEY_COST_TRAILER_PMT] ?: defaults.trailerPaymentMonthly,
                insuranceMonthly = prefs[KEY_COST_INSURANCE] ?: defaults.insuranceMonthly,
                permitsPlatesMonthly = prefs[KEY_COST_PERMITS] ?: defaults.permitsPlatesMonthly,
                softwareEldMonthly = prefs[KEY_COST_SOFTWARE] ?: defaults.softwareEldMonthly,
                parkingAccountingMonthly = prefs[KEY_COST_PARKING_MISC] ?: defaults.parkingAccountingMonthly,
                fuelPricePerGallon = prefs[KEY_COST_FUEL_PPG] ?: defaults.fuelPricePerGallon,
                truckMpg = prefs[KEY_COST_TRUCK_MPG] ?: defaults.truckMpg,
                defCpm = prefs[KEY_COST_DEF_CPM] ?: defaults.defCpm,
                maintenanceReserveCpm = prefs[KEY_COST_MAINT_CPM] ?: defaults.maintenanceReserveCpm,
                tiresReserveCpm = prefs[KEY_COST_TIRES_CPM] ?: defaults.tiresReserveCpm,
                tollsScalesCpm = prefs[KEY_COST_TOLLS_CPM] ?: defaults.tollsScalesCpm,
                driverPayCpm = prefs[KEY_COST_DRIVER_CPM] ?: defaults.driverPayCpm,
                dispatchCarrierFeePercent = prefs[KEY_COST_DISPATCH_PCT] ?: defaults.dispatchCarrierFeePercent,
                factoringFeePercent = prefs[KEY_COST_FACTORING_PCT] ?: defaults.factoringFeePercent,
                estimatedTaxPercent = prefs[KEY_COST_TAX_PCT] ?: defaults.estimatedTaxPercent,
                targetNetProfitCpm = prefs[KEY_COST_TARGET_PROFIT_CPM] ?: defaults.targetNetProfitCpm,
            )
        }

    suspend fun setDarkTheme(enabled: Boolean) {
        val targetMode = if (enabled) ThemeMode.DARK else ThemeMode.LIGHT
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = targetMode.name
        }
    }

    suspend fun setOverviewRoadView(enabled: Boolean) {
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_OVERVIEW_ROAD_VIEW] = enabled
        }
    }

    suspend fun saveCarrierInvoiceProfile(profile: CarrierInvoiceProfile) {
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_CARRIER_COMPANY] = profile.companyName.trim().take(80)
            prefs[KEY_CARRIER_MC] = profile.mcNumber.trim().take(24)
            prefs[KEY_CARRIER_DOT] = profile.dotNumber.trim().take(24)
            prefs[KEY_CARRIER_EMAIL] = profile.remitEmail.trim().take(80)
            prefs[KEY_CARRIER_PHONE] = profile.remitPhone.trim().take(32)
            prefs[KEY_CARRIER_TERMS] = profile.clampedPaymentTermsDays
            prefs[KEY_CARRIER_REMIT_NOTES] = profile.remitNotes.trim().take(240)
        }
    }

    suspend fun saveTruckingCostProfile(profile: TruckingCostProfile) {
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_COST_PRESET] = profile.presetKey.take(32)
            prefs[KEY_COST_MONTHLY_MILES] = profile.monthlyMiles.coerceIn(500.0, 40_000.0)
            prefs[KEY_COST_DEADHEAD_PCT] = profile.deadheadPercent.coerceIn(0.0, 45.0)
            prefs[KEY_COST_WORK_DAYS] = profile.workingDaysPerMonth.coerceIn(1, 31)
            prefs[KEY_COST_EXPECTED_RPM] = profile.expectedGrossRpm.coerceIn(0.0, 25.0)
            prefs[KEY_COST_TRUCK_PMT] = profile.truckPaymentMonthly.coerceAtLeast(0.0)
            prefs[KEY_COST_TRAILER_PMT] = profile.trailerPaymentMonthly.coerceAtLeast(0.0)
            prefs[KEY_COST_INSURANCE] = profile.insuranceMonthly.coerceAtLeast(0.0)
            prefs[KEY_COST_PERMITS] = profile.permitsPlatesMonthly.coerceAtLeast(0.0)
            prefs[KEY_COST_SOFTWARE] = profile.softwareEldMonthly.coerceAtLeast(0.0)
            prefs[KEY_COST_PARKING_MISC] = profile.parkingAccountingMonthly.coerceAtLeast(0.0)
            prefs[KEY_COST_FUEL_PPG] = profile.fuelPricePerGallon.coerceIn(0.5, 15.0)
            prefs[KEY_COST_TRUCK_MPG] = profile.truckMpg.coerceIn(2.0, 20.0)
            prefs[KEY_COST_DEF_CPM] = profile.defCpm.coerceAtLeast(0.0)
            prefs[KEY_COST_MAINT_CPM] = profile.maintenanceReserveCpm.coerceAtLeast(0.0)
            prefs[KEY_COST_TIRES_CPM] = profile.tiresReserveCpm.coerceAtLeast(0.0)
            prefs[KEY_COST_TOLLS_CPM] = profile.tollsScalesCpm.coerceAtLeast(0.0)
            prefs[KEY_COST_DRIVER_CPM] = profile.driverPayCpm.coerceAtLeast(0.0)
            prefs[KEY_COST_DISPATCH_PCT] = profile.dispatchCarrierFeePercent.coerceIn(0.0, 45.0)
            prefs[KEY_COST_FACTORING_PCT] = profile.factoringFeePercent.coerceIn(0.0, 15.0)
            prefs[KEY_COST_TAX_PCT] = profile.estimatedTaxPercent.coerceIn(0.0, 50.0)
            prefs[KEY_COST_TARGET_PROFIT_CPM] = profile.targetNetProfitCpm.coerceAtLeast(0.0)
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_OVERVIEW_ROAD_VIEW = androidx.datastore.preferences.core.booleanPreferencesKey("overview_road_view")
        val KEY_CARRIER_COMPANY = stringPreferencesKey("carrier_company_name")
        val KEY_CARRIER_MC = stringPreferencesKey("carrier_mc_number")
        val KEY_CARRIER_DOT = stringPreferencesKey("carrier_dot_number")
        val KEY_CARRIER_EMAIL = stringPreferencesKey("carrier_remit_email")
        val KEY_CARRIER_PHONE = stringPreferencesKey("carrier_remit_phone")
        val KEY_CARRIER_TERMS = androidx.datastore.preferences.core.intPreferencesKey("carrier_payment_terms_days")
        val KEY_CARRIER_REMIT_NOTES = stringPreferencesKey("carrier_remit_notes")

        val KEY_COST_PRESET = stringPreferencesKey("cost_calc_preset")
        val KEY_COST_MONTHLY_MILES = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_monthly_miles")
        val KEY_COST_DEADHEAD_PCT = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_deadhead_pct")
        val KEY_COST_WORK_DAYS = androidx.datastore.preferences.core.intPreferencesKey("cost_calc_work_days")
        val KEY_COST_EXPECTED_RPM = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_expected_rpm")
        val KEY_COST_TRUCK_PMT = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_truck_pmt")
        val KEY_COST_TRAILER_PMT = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_trailer_pmt")
        val KEY_COST_INSURANCE = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_insurance")
        val KEY_COST_PERMITS = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_permits")
        val KEY_COST_SOFTWARE = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_software")
        val KEY_COST_PARKING_MISC = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_parking_misc")
        val KEY_COST_FUEL_PPG = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_fuel_ppg")
        val KEY_COST_TRUCK_MPG = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_truck_mpg")
        val KEY_COST_DEF_CPM = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_def_cpm")
        val KEY_COST_MAINT_CPM = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_maint_cpm")
        val KEY_COST_TIRES_CPM = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_tires_cpm")
        val KEY_COST_TOLLS_CPM = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_tolls_cpm")
        val KEY_COST_DRIVER_CPM = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_driver_cpm")
        val KEY_COST_DISPATCH_PCT = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_dispatch_pct")
        val KEY_COST_FACTORING_PCT = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_factoring_pct")
        val KEY_COST_TAX_PCT = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_tax_pct")
        val KEY_COST_TARGET_PROFIT_CPM = androidx.datastore.preferences.core.doublePreferencesKey("cost_calc_target_profit_cpm")
    }
}
