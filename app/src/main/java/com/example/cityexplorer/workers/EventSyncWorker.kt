package com.example.cityexplorer.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Worker asincrono gestito dal [androidx.work.WorkManager] per l'esecuzione di task in background.
 * * Estende [CoroutineWorker] per eseguire operazioni fuori dal Main Thread in modo sicuro.
 * * Il suo scopo è simulare una sincronizzazione dei dati periodica (es. ogni 24 ore)
 * e avvisare l'utente tramite una Notifica Locale (NotificationChannel) della presenza
 * di nuovi punti di interesse. Sopravvive alla chiusura dell'app e al riavvio del dispositivo.
 */
class EventSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // Questo codice viene eseguito in background!
        showNotification("City Explorer", "Ci sono nuovi luoghi interessanti vicino a te da scoprire!")
        return Result.success()
    }

    private fun showNotification(title: String, message: String) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "city_explorer_channel"

        // Per Android 8.0 e superiori serve un NotificationChannel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Notifiche Eventi", NotificationManager.IMPORTANCE_DEFAULT)
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1, notification)
    }
}