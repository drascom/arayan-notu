package com.drascom.arayannotu

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class CallerSettings(val showWhileRinging: Boolean = true, val showWhenAnswered: Boolean = true)

object AppSettings {
    private val KEY_RINGING = booleanPreferencesKey("show_while_ringing")
    private val KEY_ANSWERED = booleanPreferencesKey("show_when_answered")

    private fun Preferences.toSettings() = CallerSettings(
        showWhileRinging = this[KEY_RINGING] ?: true,
        showWhenAnswered = this[KEY_ANSWERED] ?: true,
    )

    fun flow(context: Context): Flow<CallerSettings> =
        context.applicationContext.dataStore.data.map { it.toSettings() }

    suspend fun get(context: Context): CallerSettings = flow(context).first()

    suspend fun setShowWhileRinging(context: Context, value: Boolean) {
        context.applicationContext.dataStore.edit { it[KEY_RINGING] = value }
    }

    suspend fun setShowWhenAnswered(context: Context, value: Boolean) {
        context.applicationContext.dataStore.edit { it[KEY_ANSWERED] = value }
    }
}
