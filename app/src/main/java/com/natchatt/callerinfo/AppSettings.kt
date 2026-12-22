package com.natchatt.callerinfo

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

/** Banner'da gösterilebilecek rehber alanları; banner'daki sıra bu sıradır. */
enum class BannerField(val key: String, @StringRes val labelRes: Int, val defaultOn: Boolean) {
    PHOTO("photo", R.string.field_photo, true),
    NAME("name", R.string.field_name, true),
    NOTE("note", R.string.field_note, true),
    COMPANY("company", R.string.field_company, true),
    JOB_TITLE("job_title", R.string.field_job_title, true),
    NICKNAME("nickname", R.string.field_nickname, false),
    GROUPS("groups", R.string.field_groups, false),
    EMAIL("email", R.string.field_email, false),
    ADDRESS("address", R.string.field_address, false),
    BIRTHDAY("birthday", R.string.field_birthday, false),
    WEBSITE("website", R.string.field_website, false),
    RELATION("relation", R.string.field_relation, false),
    PHONE_LABEL("phone_label", R.string.field_phone_label, false);

    internal val prefKey get() = booleanPreferencesKey("field_$key")

    /** Fotoğraf ve ad kimlik bilgisidir; banner'ın gösterilip gösterilmeyeceğine tek başına karar vermez. */
    val isInfo: Boolean get() = this != PHOTO && this != NAME
}

data class CallerSettings(
    val showWhileRinging: Boolean = true,
    val showWhenAnswered: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val onlyWithNote: Boolean = false,
    val fields: Set<BannerField> = BannerField.entries.filter { it.defaultOn }.toSet(),
    /** Banner üst kenarının ekran yüksekliğine oranı (dikey ekran); null ise varsayılan konum. */
    val bannerTop: Float? = null,
)

object AppSettings {
    private val KEY_RINGING = booleanPreferencesKey("show_while_ringing")
    private val KEY_ANSWERED = booleanPreferencesKey("show_when_answered")
    private val KEY_LOCK_SCREEN = booleanPreferencesKey("show_on_lock_screen")
    private val KEY_ONLY_WITH_NOTE = booleanPreferencesKey("only_with_note")
    private val KEY_BANNER_TOP = floatPreferencesKey("banner_top")

    private fun Preferences.toSettings() = CallerSettings(
        showWhileRinging = this[KEY_RINGING] ?: true,
        showWhenAnswered = this[KEY_ANSWERED] ?: true,
        showOnLockScreen = this[KEY_LOCK_SCREEN] ?: true,
        onlyWithNote = this[KEY_ONLY_WITH_NOTE] ?: false,
        fields = BannerField.entries.filter { this[it.prefKey] ?: it.defaultOn }.toSet(),
        bannerTop = this[KEY_BANNER_TOP],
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

    suspend fun setShowOnLockScreen(context: Context, value: Boolean) {
        context.applicationContext.dataStore.edit { it[KEY_LOCK_SCREEN] = value }
    }

    suspend fun setOnlyWithNote(context: Context, value: Boolean) {
        context.applicationContext.dataStore.edit { it[KEY_ONLY_WITH_NOTE] = value }
    }

    suspend fun setBannerTop(context: Context, value: Float) {
        context.applicationContext.dataStore.edit { it[KEY_BANNER_TOP] = value }
    }

    suspend fun setField(context: Context, field: BannerField, value: Boolean) {
        context.applicationContext.dataStore.edit { it[field.prefKey] = value }
    }
}
