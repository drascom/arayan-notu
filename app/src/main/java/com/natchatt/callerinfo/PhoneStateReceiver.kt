package com.natchatt.callerinfo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * PHONE_STATE yayını (READ_PHONE_STATE ile) arama durumunu izler.
 * Manifest receiver seçildi: sürekli çalışan foreground service/bildirim gerektirmez,
 * PHONE_STATE örtük yayın kısıtlamasından muaftır ve Play FGS politikasıyla uğraşmaz.
 * Numara buradan OKUNMAZ (READ_CALL_LOG gerekir); CallerScreeningService'in kaydettiği kullanılır.
 */
class PhoneStateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val ctx = context.applicationContext
        val prev = CallStore.prevState(ctx)
        // Aynı durum için birden fazla yayın gelebilir (ör. numaralı/numarasız)
        if (state == prev) return
        CallStore.setPrevState(ctx, state)

        when (state) {
            TelephonyManager.EXTRA_STATE_IDLE -> {
                OverlayBanner.hide()
                CallStore.clearNumber(ctx)
            }
            TelephonyManager.EXTRA_STATE_RINGING -> handle(ctx, ringing = true)
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                // Yalnızca çalan bir arama açıldıysa (giden aramalarda IDLE -> OFFHOOK olur)
                if (prev == TelephonyManager.EXTRA_STATE_RINGING) handle(ctx, ringing = false)
                else OverlayBanner.hide()
            }
        }
    }

    private fun handle(ctx: Context, ringing: Boolean) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val settings = AppSettings.get(ctx)
                val enabled = if (ringing) settings.showWhileRinging else settings.showWhenAnswered
                if (!enabled) {
                    OverlayBanner.hide()
                    return@launch
                }
                if (OverlayBanner.isShowing) return@launch
                val number = CallStore.recentIncomingNumber(ctx) ?: return@launch
                val note = withContext(Dispatchers.IO) { ContactNotes.forNumber(ctx, number, settings) } ?: return@launch
                OverlayBanner.show(ctx, note, settings.bannerTop, showWhenLocked = settings.showOnLockScreen)
            } finally {
                pending.finish()
            }
        }
    }
}
