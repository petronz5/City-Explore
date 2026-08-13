package com.example.cityexplorer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.cityexplorer.data.AppDatabase
import com.example.cityexplorer.data.PlaceRepository
import com.example.cityexplorer.ui.CityExplorerApp
import com.example.cityexplorer.ui.PlaceViewModel
import com.example.cityexplorer.ui.PlaceViewModelFactory
import com.example.cityexplorer.ui.theme.CityExplorerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // Rende l'app fullscreen moderna

        // 1. Inizializziamo il Database Locale (Room)
        val database = AppDatabase.getDatabase(this)

        // 2. Creiamo il Repository
        val repository = PlaceRepository(database.placeDao())

        // 3. Creiamo il ViewModel usando la Factory creata in precedenza
        val viewModelFactory = PlaceViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, viewModelFactory)[PlaceViewModel::class.java]

        val workRequest = androidx.work.PeriodicWorkRequestBuilder<com.example.cityexplorer.workers.EventSyncWorker>(24, java.util.concurrent.TimeUnit.HOURS).build()
        androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "EventSync",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
        // 4. Avviamo l'interfaccia Jetpack Compose passandogli il ViewModel
        setContent {
            CityExplorerTheme {
                CityExplorerApp(viewModel = viewModel)
            }
        }
    }
}