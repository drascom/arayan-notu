package com.natchatt.callerinfo

import android.content.Context
import androidx.core.content.edit

/**
 * Arama süresince küçük durum bilgisi (son gelen numara + önceki telefon durumu).
 * Receiver her yayında yeniden oluşturulduğu için SharedPreferences'ta tutulur. Cihazdan çıkmaz.
 */
object CallStore {
    private const val PREFS = "call_state"
    private const val KEY_NUMBER = "last_number"
    private const val KEY_NUMBER_TIME = "last_number_time"
    private const val KEY_PREV_STATE = "prev_state"

    /** Numara bu süreden eskiyse yok sayılır. */
    private const val NUMBER_TTL_MS = 2 * 60 * 1000L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun saveIncomingNumber(context: Context, number: String) {
        prefs(context).edit {
            putString(KEY_NUMBER, number)
            putLong(KEY_NUMBER_TIME, System.currentTimeMillis())
        }
    }

    /** Süresi geçmemiş son numara; süresi geçmişse kaydı siler ve null döner. */
    fun recentIncomingNumber(context: Context): String? {
        val p = prefs(context)
        val number = p.getString(KEY_NUMBER, null) ?: return null
        val age = System.currentTimeMillis() - p.getLong(KEY_NUMBER_TIME, 0L)
        if (age in 0..NUMBER_TTL_MS) return number
        clearNumber(context)
        return null
    }

    fun clearNumber(context: Context) {
        prefs(context).edit { remove(KEY_NUMBER); remove(KEY_NUMBER_TIME) }
    }

    fun prevState(context: Context): String? = prefs(context).getString(KEY_PREV_STATE, null)

    fun setPrevState(context: Context, state: String) {
        prefs(context).edit { putString(KEY_PREV_STATE, state) }
    }
}
