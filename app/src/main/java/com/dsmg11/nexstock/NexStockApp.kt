package com.dsmg11.nexstock

import android.app.Application
import com.dsmg11.nexstock.data.notification.LogisticAlertsNotifier
import com.dsmg11.nexstock.data.sync.ProductSyncWorker
import com.dsmg11.nexstock.data.sync.ReceptionSyncWorker
import com.dsmg11.nexstock.data.sync.StockReviewWorker
import com.dsmg11.nexstock.data.sync.PendingOrdersReminderWorker
import com.dsmg11.nexstock.data.sync.ReturnDeadlineWorker
import com.dsmg11.nexstock.data.sync.ReturnPickupReminderWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class NexStockApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // IA: App Check protege a Firebase AI Logic para que solo esta app pueda usar Gemini.
        // Debug usa un token de depuración; release usa Play Integrity (ver src/debug y src/release).
        AppCheckSetup.install()
        // Si quedaron cambios sin subir de una sesión anterior, se programan de nuevo
        ProductSyncWorker.enqueue(this)
        ReceptionSyncWorker.enqueue(this)
        PendingOrdersReminderWorker.schedule(this)
        StockReviewWorker.schedule(this)   // MOV-69: revisión de stock cada 6 horas
        LogisticAlertsNotifier.createChannel(this)   // MOV-70: canal de los push
        ReturnDeadlineWorker.schedule(this)   // HU09 MOV-63: control diario del plazo de 7 días
        ReturnPickupReminderWorker.schedule(this)   // HU09 MOV-62: recordatorio de los viernes
    }
}