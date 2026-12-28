package app.zornslemma.mypricelog.domain

import android.content.Context
import android.os.Parcelable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.zornslemma.mypricelog.app.AppScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize

const val defaultStalePriceThresholdDays = 30
const val defaultAncientPriceThresholdDays = 180
const val defaultAnnualInflationPercent = 5
const val defaultMinorUnitPriceEntry = false
const val defaultShoppingListEnabled = true
const val defaultShoppingListAddOpensEditDialog = true
const val defaultSourceSelectionAcrossDataSets = false

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Parcelize
data class Settings(
    val stalePriceThresholdDays: Int,
    val ancientPriceThresholdDays: Int,
    val annualInflationPercent: Int,
    val minorUnitPriceEntry: Boolean,
    val shoppingListEnabled: Boolean,
    val shoppingListAddOpensEditDialog: Boolean,
    val sourceSelectionAcrossDataSets: Boolean,
) : Parcelable

private object SettingsKeys {
    val STALE_PRICE_THRESHOLD_DAYS = intPreferencesKey("stale_price_threshold_days")

    val ANCIENT_PRICE_THRESHOLD_DAYS = intPreferencesKey("ancient_price_threshold_days")

    val ANNUAL_INFLATION_PERCENT = intPreferencesKey("annual_inflation_percent")

    val MINOR_UNIT_PRICE_ENTRY = booleanPreferencesKey("minor_unit_price_entry")

    val SHOPPING_LIST_ENABLED = booleanPreferencesKey("shopping_list_enabled")

    val SHOPPING_LIST_ADD_OPENS_EDIT_DIALOG =
        booleanPreferencesKey("shopping_list_add_opens_edit_dialog")

    val SOURCE_SELECTION_ACROSS_DATA_SETS =
        booleanPreferencesKey("source_selection_across_data_sets")
}

private fun Preferences.toSettings(): Settings {
    return Settings(
        stalePriceThresholdDays =
            this[SettingsKeys.STALE_PRICE_THRESHOLD_DAYS] ?: defaultStalePriceThresholdDays,
        ancientPriceThresholdDays =
            this[SettingsKeys.ANCIENT_PRICE_THRESHOLD_DAYS] ?: defaultAncientPriceThresholdDays,
        annualInflationPercent =
            this[SettingsKeys.ANNUAL_INFLATION_PERCENT] ?: defaultAnnualInflationPercent,
        minorUnitPriceEntry =
            this[SettingsKeys.MINOR_UNIT_PRICE_ENTRY] ?: defaultMinorUnitPriceEntry,
        shoppingListEnabled =
            this[SettingsKeys.SHOPPING_LIST_ENABLED] ?: defaultShoppingListEnabled,
        shoppingListAddOpensEditDialog =
            this[SettingsKeys.SHOPPING_LIST_ADD_OPENS_EDIT_DIALOG]
                ?: defaultShoppingListAddOpensEditDialog,
        sourceSelectionAcrossDataSets =
            this[SettingsKeys.SOURCE_SELECTION_ACROSS_DATA_SETS]
                ?: defaultSourceSelectionAcrossDataSets,
    )
}

class SettingsRepository(private val dataStore: DataStore<Preferences>) {
    val settingsFlow: Flow<Settings> =
        dataStore.data.map { prefs -> prefs.toSettings() }.distinctUntilChanged()

    fun setStalePriceThresholdAsync(stalePriceThreshold: Int) {
        setValueAsync(SettingsKeys.STALE_PRICE_THRESHOLD_DAYS, stalePriceThreshold)
    }

    fun setAncientPriceThresholdDaysAsync(ancientPriceThresholdDays: Int) {
        setValueAsync(SettingsKeys.ANCIENT_PRICE_THRESHOLD_DAYS, ancientPriceThresholdDays)
    }

    fun setAnnualInflationPercentAsync(annualInflationPercent: Int) {
        setValueAsync(SettingsKeys.ANNUAL_INFLATION_PERCENT, annualInflationPercent)
    }

    fun setMinorUnitPriceEntryAsync(enabled: Boolean) {
        setValueAsync(SettingsKeys.MINOR_UNIT_PRICE_ENTRY, enabled)
    }

    fun setShoppingListEnabledAsync(enabled: Boolean) {
        setValueAsync(SettingsKeys.SHOPPING_LIST_ENABLED, enabled)
    }

    fun setShoppingListAddOpensEditDialogAsync(enabled: Boolean) {
        setValueAsync(SettingsKeys.SHOPPING_LIST_ADD_OPENS_EDIT_DIALOG, enabled)
    }

    fun setSourceSelectionAcrossDataSetsAsync(enabled: Boolean) {
        setValueAsync(SettingsKeys.SOURCE_SELECTION_ACROSS_DATA_SETS, enabled)
    }

    private fun <T> setValueAsync(key: Preferences.Key<T>, value: T) {
        AppScope.io.launch { dataStore.edit { it[key] = value } }
    }
}
