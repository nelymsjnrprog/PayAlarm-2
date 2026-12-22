package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AlarmSoundMode
import com.example.domain.model.AppSettings
import com.example.domain.model.CurrencyOption
import com.example.domain.model.LeadTimeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.payAlarmDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "payalarm_settings"
)

class AppSettingsStore(private val context: Context) {

    private object Keys {
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val LEAD_TIME = stringPreferencesKey("default_lead_time")
        val SOUND_MODE = stringPreferencesKey("alarm_sound_mode")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check_millis")
    }

    val settingsFlow: Flow<AppSettings> = context.payAlarmDataStore.data.map { prefs ->
        AppSettings(
            currency = prefs[Keys.CURRENCY_CODE]
                ?.let { code -> CurrencyOption.entries.firstOrNull { it.code == code } }
                ?: CurrencyOption.USD,
            defaultLeadTime = prefs[Keys.LEAD_TIME]
                ?.let { name -> LeadTimeOption.entries.firstOrNull { it.name == name } }
                ?: LeadTimeOption.ONE_HOUR,
            soundMode = prefs[Keys.SOUND_MODE]
                ?.let { name -> AlarmSoundMode.entries.firstOrNull { it.name == name } }
                ?: AlarmSoundMode.SYSTEM_ALARM,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: false,
            lastUpdateCheckMillis = prefs[Keys.LAST_UPDATE_CHECK] ?: 0L
        )
    }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun setCurrency(currency: CurrencyOption) {
        context.payAlarmDataStore.edit { it[Keys.CURRENCY_CODE] = currency.code }
    }

    suspend fun setLeadTime(leadTime: LeadTimeOption) {
        context.payAlarmDataStore.edit { it[Keys.LEAD_TIME] = leadTime.name }
    }

    suspend fun setSoundMode(mode: AlarmSoundMode) {
        context.payAlarmDataStore.edit { it[Keys.SOUND_MODE] = mode.name }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.payAlarmDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.payAlarmDataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setLastUpdateCheckMillis(millis: Long) {
        context.payAlarmDataStore.edit { it[Keys.LAST_UPDATE_CHECK] = millis }
    }
}
