package com.example.cityexplorer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.cityexplorer.data.AppDatabase
import com.example.cityexplorer.data.PlaceRepository
import com.example.cityexplorer.ui.CityExplorerApp
import com.example.cityexplorer.ui.PlaceViewModel
import com.example.cityexplorer.ui.PlaceViewModelFactory
import com.example.cityexplorer.ui.theme.CityExplorerTheme
import com.example.cityexplorer.workers.EventSyncWorker
import java.util.concurrent.TimeUnit

/**
 * Entry point principale dell'applicazione Android.
 * Si occupa di inizializzare i componenti fondamentali (Database, Repository, ViewModel),
 * schedulare i task in background tramite [WorkManager] e lanciare l'interfaccia
 * utente dichiarativa scritta in Jetpack Compose.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Inizializzazione Database SQLite (Room) e Repository
        val database = AppDatabase.getDatabase(this)
        val repository = PlaceRepository(database.placeDao())

        // 2. Inizializzazione del ViewModel tramite la Factory
        val factory = PlaceViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, factory)[PlaceViewModel::class.java]

        // 3. Schedulazione del WorkManager per le notifiche asincrone (ogni 24 ore)
        val workRequest = PeriodicWorkRequestBuilder<EventSyncWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "EventSyncWork",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )

        // 4. Avvio dell'Interfaccia Grafica (Jetpack Compose)
        setContent {
            CityExplorerTheme {
                CityExplorerApp(viewModel = viewModel)
            }
        }
    }
}