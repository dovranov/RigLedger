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

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Day"),
    DARK("Night");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: DARK
    }
}

enum class AppAccentPalette(
    val label: String,
    val subtitle: String,
    val swatchHex: Long,
) {
    HIGHWAY_AMBER("Highway Amber", "Signature warm diesel gold", 0xFFD96B0F),
    INTERSTATE_BLUE("Interstate Blue", "Crisp highway shield cobalt", 0xFF1D4ED8),
    DIESEL_EMERALD("Diesel Emerald", "Profit & dispatch green", 0xFF15803D),
    PETERBILT_CRIMSON("Cab Crimson", "Classic deep rig red", 0xFFC83A2B),
    COBALT_TEAL("Freight Teal", "High-clarity marine teal", 0xFF0F766E),
    CHROME_VIOLET("Night Violet", "Low-glare electric indigo", 0xFF6D28D9);

    companion object {
        fun fromRaw(raw: String?): AppAccentPalette =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: HIGHWAY_AMBER
    }
}

enum class AppFontPreset(
    val label: String,
    val subtitle: String,
) {
    INDUSTRIAL("Industrial", "Space Grotesk + Plus Jakarta"),
    HIGHWAY("Highway Sign", "Barlow Interstate grotesk"),
    MODERN("Modern Clean", "Outfit + Inter crisp UI"),
    DISPATCH_MONO("Dispatch Mono", "Roboto Mono technical ledger"),
    SYSTEM("System Classic", "Default Android sans-serif");

    companion object {
        fun fromRaw(raw: String?): AppFontPreset =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: INDUSTRIAL
    }
}

enum class AppTextScale(
    val label: String,
    val percentLabel: String,
    val multiplier: Float,
) {
    COMPACT("Compact", "92%", 0.92f),
    STANDARD("Standard", "100%", 1.00f),
    LARGE("Large", "112%", 1.12f),
    CAB_XL("Cab XL", "122%", 1.22f);

    companion object {
        fun fromRaw(raw: String?): AppTextScale =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: STANDARD
    }
}

enum class AppCornerStyle(
    val label: String,
    val subtitle: String,
) {
    SHARP("Sharp", "Rugged gauges"),
    BALANCED("Balanced", "Default cards"),
    ROUNDED("Rounded", "Soft pill feel");

    companion object {
        fun fromRaw(raw: String?): AppCornerStyle =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: BALANCED
    }
}

data class ThemeAppearanceConfig(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPalette: AppAccentPalette = AppAccentPalette.HIGHWAY_AMBER,
    val useDynamicColor: Boolean = false,
    val fontPreset: AppFontPreset = AppFontPreset.INDUSTRIAL,
    val textScale: AppTextScale = AppTextScale.STANDARD,
    val cornerStyle: AppCornerStyle = AppCornerStyle.BALANCED,
    val highContrast: Boolean = false,
) {
    val isDefault: Boolean
        get() = themeMode == ThemeMode.DARK &&
            accentPalette == AppAccentPalette.HIGHWAY_AMBER &&
            !useDynamicColor &&
            fontPreset == AppFontPreset.INDUSTRIAL &&
            textScale == AppTextScale.STANDARD &&
            cornerStyle == AppCornerStyle.BALANCED &&
            !highContrast
}

enum class DistanceUnit(val label: String, val shortLabel: String) {
    MILES("Miles (mi)", "mi"),
    KILOMETERS("Kilometers (km)", "km");

    companion object {
        fun fromRaw(raw: String?): DistanceUnit =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MILES
    }
}

data class AppSettingsPreferences(
    val defaultDriverSplitPercent: Double = 80.0,
    val distanceUnit: DistanceUnit = DistanceUnit.MILES,
    val alertLeadDays: Int = 30,
    val autoOpenScanSheet: Boolean = true,
    val confirmBeforeDelete: Boolean = true,
)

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
            ThemeMode.fromRaw(prefs[KEY_THEME_MODE])
        }

    val themeAppearanceFlow: Flow<ThemeAppearanceConfig> = appContext.themePreferencesDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            ThemeAppearanceConfig(
                themeMode = ThemeMode.fromRaw(prefs[KEY_THEME_MODE]),
                accentPalette = AppAccentPalette.fromRaw(prefs[KEY_ACCENT_PALETTE]),
                useDynamicColor = prefs[KEY_USE_DYNAMIC_COLOR] ?: false,
                fontPreset = AppFontPreset.fromRaw(prefs[KEY_FONT_PRESET]),
                textScale = AppTextScale.fromRaw(prefs[KEY_TEXT_SCALE]),
                cornerStyle = AppCornerStyle.fromRaw(prefs[KEY_CORNER_STYLE]),
                highContrast = prefs[KEY_HIGH_CONTRAST] ?: false,
            )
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

    val roadModeConfigFlow: Flow<RoadModeConfig> = appContext.themePreferencesDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            val preset = RoadModePreset.fromRaw(prefs[KEY_ROAD_PRESET])
            val actions = prefs[KEY_ROAD_ACTIONS]
                ?.split(",")
                ?.mapNotNull { RoadQuickAction.fromRaw(it) }
                ?.distinct()
                ?.take(6)
                ?.takeIf { it.isNotEmpty() }
                ?: preset.defaultActions
            val widgets = prefs[KEY_ROAD_WIDGETS]
                ?.split(",")
                ?.mapNotNull { RoadHomeWidget.fromRaw(it) }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: preset.defaultWidgets
            val pinnedTools = prefs[KEY_TOOLS_PINNED]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                ?: preset.defaultPinnedTools
            RoadModeConfig(
                preset = preset,
                quickActions = actions,
                visibleWidgets = widgets,
                bigButtonCabMode = prefs[KEY_ROAD_BIG_BUTTONS] ?: preset.defaultBigButtons,
                pinnedToolRoutes = pinnedTools,
                cabFocusNote = prefs[KEY_ROAD_FOCUS_NOTE].orEmpty(),
            )
        }

    val appSettingsFlow: Flow<AppSettingsPreferences> = appContext.themePreferencesDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            AppSettingsPreferences(
                defaultDriverSplitPercent = (prefs[KEY_SETTINGS_DRIVER_SPLIT] ?: 80.0).coerceIn(10.0, 100.0),
                distanceUnit = DistanceUnit.fromRaw(prefs[KEY_SETTINGS_DISTANCE_UNIT]),
                alertLeadDays = (prefs[KEY_SETTINGS_ALERT_LEAD_DAYS] ?: 30).coerceIn(7, 90),
                autoOpenScanSheet = prefs[KEY_SETTINGS_AUTO_OPEN_SCAN] ?: true,
                confirmBeforeDelete = prefs[KEY_SETTINGS_CONFIRM_DELETE] ?: true,
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        setThemeMode(if (enabled) ThemeMode.DARK else ThemeMode.LIGHT)
    }

    suspend fun saveThemeAppearance(config: ThemeAppearanceConfig) {
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = config.themeMode.name
            prefs[KEY_ACCENT_PALETTE] = config.accentPalette.name
            prefs[KEY_USE_DYNAMIC_COLOR] = config.useDynamicColor
            prefs[KEY_FONT_PRESET] = config.fontPreset.name
            prefs[KEY_TEXT_SCALE] = config.textScale.name
            prefs[KEY_CORNER_STYLE] = config.cornerStyle.name
            prefs[KEY_HIGH_CONTRAST] = config.highContrast
        }
    }

    suspend fun resetThemeAppearance() {
        saveThemeAppearance(ThemeAppearanceConfig())
    }

    suspend fun saveAppSettings(settings: AppSettingsPreferences) {
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_SETTINGS_DRIVER_SPLIT] = settings.defaultDriverSplitPercent.coerceIn(10.0, 100.0)
            prefs[KEY_SETTINGS_DISTANCE_UNIT] = settings.distanceUnit.name
            prefs[KEY_SETTINGS_ALERT_LEAD_DAYS] = settings.alertLeadDays.coerceIn(7, 90)
            prefs[KEY_SETTINGS_AUTO_OPEN_SCAN] = settings.autoOpenScanSheet
            prefs[KEY_SETTINGS_CONFIRM_DELETE] = settings.confirmBeforeDelete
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

    suspend fun saveRoadModeConfig(config: RoadModeConfig) {
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_ROAD_PRESET] = config.preset.name
            prefs[KEY_ROAD_ACTIONS] = config.effectiveQuickActions.joinToString(",") { it.name }
            prefs[KEY_ROAD_WIDGETS] = config.effectiveWidgets.joinToString(",") { it.name }
            prefs[KEY_ROAD_BIG_BUTTONS] = config.bigButtonCabMode
            prefs[KEY_TOOLS_PINNED] = config.pinnedToolRoutes
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(8)
                .joinToString(",")
            prefs[KEY_ROAD_FOCUS_NOTE] = config.cabFocusNote.trim().take(120)
        }
    }

    suspend fun togglePinnedToolRoute(route: String) {
        appContext.themePreferencesDataStore.edit { prefs ->
            val preset = RoadModePreset.fromRaw(prefs[KEY_ROAD_PRESET])
            val current = prefs[KEY_TOOLS_PINNED]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableSet()
                ?: preset.defaultPinnedTools.toMutableSet()
            if (route in current) {
                current.remove(route)
            } else {
                current.add(route)
            }
            prefs[KEY_TOOLS_PINNED] = current.take(8).joinToString(",")
        }
    }

    val iftaWorksheetEntriesFlow: Flow<List<IftaStateEntry>> = appContext.themePreferencesDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            IftaCalculatorEngine.decodeEntries(prefs[KEY_IFTA_WORKSHEET_ENTRIES])
        }

    suspend fun saveIftaWorksheetEntries(entries: List<IftaStateEntry>) {
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_IFTA_WORKSHEET_ENTRIES] = IftaCalculatorEngine.encodeEntries(entries)
        }
    }

    val detentionTimerStateFlow: Flow<DetentionTimerState> = appContext.themePreferencesDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            val startedRaw = prefs[KEY_DETENTION_STARTED_AT] ?: 0L
            DetentionTimerState(
                isRunning = prefs[KEY_DETENTION_IS_RUNNING] ?: false,
                startedAtMillis = startedRaw.takeIf { it > 0L },
                accumulatedMillis = (prefs[KEY_DETENTION_ACCUMULATED_MS] ?: 0L).coerceAtLeast(0L),
                facilityName = prefs[KEY_DETENTION_FACILITY].orEmpty(),
                brokerName = prefs[KEY_DETENTION_BROKER].orEmpty(),
                loadNumber = prefs[KEY_DETENTION_LOAD_NUM].orEmpty(),
                truckId = prefs[KEY_DETENTION_TRUCK_ID]?.takeIf { it.isNotBlank() },
                freeHours = (prefs[KEY_DETENTION_FREE_HOURS] ?: 2.0).coerceIn(0.0, 12.0),
                hourlyRateDollars = (prefs[KEY_DETENTION_HOURLY_RATE] ?: 75.0).coerceIn(0.0, 500.0),
            )
        }

    suspend fun saveDetentionTimerState(state: DetentionTimerState) {
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_DETENTION_IS_RUNNING] = state.isRunning
            prefs[KEY_DETENTION_STARTED_AT] = state.startedAtMillis ?: 0L
            prefs[KEY_DETENTION_ACCUMULATED_MS] = state.accumulatedMillis.coerceAtLeast(0L)
            prefs[KEY_DETENTION_FACILITY] = state.facilityName.trim().take(80)
            prefs[KEY_DETENTION_BROKER] = state.brokerName.trim().take(64)
            prefs[KEY_DETENTION_LOAD_NUM] = state.loadNumber.trim().take(32)
            prefs[KEY_DETENTION_TRUCK_ID] = state.truckId.orEmpty().trim().take(64)
            prefs[KEY_DETENTION_FREE_HOURS] = state.freeHours.coerceIn(0.0, 12.0)
            prefs[KEY_DETENTION_HOURLY_RATE] = state.hourlyRateDollars.coerceIn(0.0, 500.0)
        }
    }

    val quickFuelDefaultsFlow: Flow<QuickFuelDefaults> = appContext.themePreferencesDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            QuickFuelDefaults(
                lastFuelCardProgram = prefs[KEY_QUICK_FUEL_CARD]?.takeIf { it.isNotBlank() },
                lastStateCode = prefs[KEY_QUICK_FUEL_STATE]?.takeIf { it.isNotBlank() },
                autoLogCleanOcr = prefs[KEY_QUICK_FUEL_AUTO_LOG] ?: true,
            )
        }

    suspend fun saveQuickFuelDefaults(fuelCardProgram: String?, stateCode: String?) {
        appContext.themePreferencesDataStore.edit { prefs ->
            fuelCardProgram?.trim()?.takeIf { it.isNotEmpty() }?.let {
                prefs[KEY_QUICK_FUEL_CARD] = it.take(40)
            }
            stateCode?.trim()?.uppercase()?.takeIf { it.length == 2 }?.let {
                prefs[KEY_QUICK_FUEL_STATE] = it
            }
        }
    }

    suspend fun setQuickFuelAutoLog(enabled: Boolean) {
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_QUICK_FUEL_AUTO_LOG] = enabled
        }
    }

    val activeTripStateFlow: Flow<ActiveTripState> = appContext.themePreferencesDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            ActiveTripEngine.decode(prefs[KEY_ACTIVE_TRIP_STATE])
        }

    suspend fun saveActiveTripState(state: ActiveTripState) {
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_ACTIVE_TRIP_STATE] = ActiveTripEngine.encode(state)
        }
    }

    suspend fun clearActiveTripState() {
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_ACTIVE_TRIP_STATE] = ""
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_ACCENT_PALETTE = stringPreferencesKey("theme_accent_palette")
        val KEY_USE_DYNAMIC_COLOR = androidx.datastore.preferences.core.booleanPreferencesKey("theme_use_dynamic_color")
        val KEY_FONT_PRESET = stringPreferencesKey("theme_font_preset")
        val KEY_TEXT_SCALE = stringPreferencesKey("theme_text_scale")
        val KEY_CORNER_STYLE = stringPreferencesKey("theme_corner_style")
        val KEY_HIGH_CONTRAST = androidx.datastore.preferences.core.booleanPreferencesKey("theme_high_contrast")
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

        val KEY_ROAD_PRESET = stringPreferencesKey("road_mode_preset")
        val KEY_ROAD_ACTIONS = stringPreferencesKey("road_mode_actions")
        val KEY_ROAD_WIDGETS = stringPreferencesKey("road_mode_widgets")
        val KEY_ROAD_BIG_BUTTONS = androidx.datastore.preferences.core.booleanPreferencesKey("road_mode_big_buttons")
        val KEY_TOOLS_PINNED = stringPreferencesKey("tools_hub_pinned")
        val KEY_ROAD_FOCUS_NOTE = stringPreferencesKey("road_mode_focus_note")

        val KEY_SETTINGS_DRIVER_SPLIT = androidx.datastore.preferences.core.doublePreferencesKey("app_settings_driver_split")
        val KEY_SETTINGS_DISTANCE_UNIT = stringPreferencesKey("app_settings_distance_unit")
        val KEY_SETTINGS_ALERT_LEAD_DAYS = androidx.datastore.preferences.core.intPreferencesKey("app_settings_alert_lead_days")
        val KEY_SETTINGS_AUTO_OPEN_SCAN = androidx.datastore.preferences.core.booleanPreferencesKey("app_settings_auto_open_scan")
        val KEY_SETTINGS_CONFIRM_DELETE = androidx.datastore.preferences.core.booleanPreferencesKey("app_settings_confirm_delete")
        val KEY_IFTA_WORKSHEET_ENTRIES = stringPreferencesKey("ifta_worksheet_entries")

        val KEY_DETENTION_IS_RUNNING = androidx.datastore.preferences.core.booleanPreferencesKey("detention_timer_running")
        val KEY_DETENTION_STARTED_AT = androidx.datastore.preferences.core.longPreferencesKey("detention_timer_started_at")
        val KEY_DETENTION_ACCUMULATED_MS = androidx.datastore.preferences.core.longPreferencesKey("detention_timer_accumulated_ms")
        val KEY_DETENTION_FACILITY = stringPreferencesKey("detention_timer_facility")
        val KEY_DETENTION_BROKER = stringPreferencesKey("detention_timer_broker")
        val KEY_DETENTION_LOAD_NUM = stringPreferencesKey("detention_timer_load_num")
        val KEY_DETENTION_TRUCK_ID = stringPreferencesKey("detention_timer_truck_id")
        val KEY_DETENTION_FREE_HOURS = androidx.datastore.preferences.core.doublePreferencesKey("detention_timer_free_hours")
        val KEY_DETENTION_HOURLY_RATE = androidx.datastore.preferences.core.doublePreferencesKey("detention_timer_hourly_rate")

        val KEY_QUICK_FUEL_CARD = stringPreferencesKey("quick_fuel_last_card")
        val KEY_QUICK_FUEL_STATE = stringPreferencesKey("quick_fuel_last_state")
        val KEY_QUICK_FUEL_AUTO_LOG = androidx.datastore.preferences.core.booleanPreferencesKey("quick_fuel_auto_log_ocr")
        val KEY_ACTIVE_TRIP_STATE = stringPreferencesKey("active_trip_state_json")
    }
}
