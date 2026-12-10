package com.drascom.arayannotu

import android.telecom.Call
import android.telecom.CallScreeningService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Gelen aramanın numarasını almak için kullanılır. Aramalar ASLA engellenmez:
 * her zaman varsayılan (izin veren) CallResponse döner.
 */
class CallerScreeningService : CallScreeningService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onScreenCall(callDetails: Call.Details) {
        // Önce aramayı hiç dokunmadan geçir.
        respondToCall(callDetails, CallResponse.Builder().build())

        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) return
        val number = callDetails.handle?.schemeSpecificPart ?: return
        CallStore.saveIncomingNumber(this, number)

        val ctx = applicationContext
        scope.launch {
            val settings = AppSettings.get(ctx)
            if (!settings.showWhileRinging) return@launch
            val note = withContext(Dispatchers.IO) { ContactNotes.forNumber(ctx, number, settings) } ?: return@launch
            // Arama bu arada bittiyse gösterme
            if (CallStore.recentIncomingNumber(ctx) == number) OverlayBanner.show(ctx, note)
        }
    }

    override fun onDestroy() {
        // Banner uygulama sürecinde yaşar; burada yalnızca coroutine'ler iptal edilir
        // ama başlamış gösterim tamamlanmış olur.
        scope.cancel()
        super.onDestroy()
    }
}
