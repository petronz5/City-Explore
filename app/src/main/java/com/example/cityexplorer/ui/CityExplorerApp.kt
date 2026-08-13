package com.example.cityexplorer.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.cityexplorer.model.Place
import com.google.android.gms.location.LocationServices
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share

/**
 * Composable radice (Root) dell'applicazione.
 * Gestisce l'impalcatura principale (Scaffold) con la TopAppBar e la BottomNavigationBar.
 * Inoltre, inizializza il [NavHost] per orchestrare la navigazione tra le diverse schermate.
 *
 * @param viewModel Il ViewModel condiviso che mantiene lo stato dell'intera applicazione.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityExplorerApp(viewModel: PlaceViewModel) {
    val navController = rememberNavController()

    // Osserviamo la rotta corrente per illuminare il tasto giusto nella BottomBar
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("City Explorer", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Place, contentDescription = "Esplora") },
                    label = { Text("Esplora") },
                    selected = currentRoute == "dashboard",
                    onClick = {
                        if (currentRoute != "dashboard") {
                            navController.navigate("dashboard") { popUpTo("dashboard") { inclusive = true } }
                        }
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Favorite, contentDescription = "Preferiti") },
                    label = { Text("Preferiti") },
                    selected = currentRoute == "favorites",
                    onClick = {
                        if (currentRoute != "favorites") {
                            navController.navigate("favorites")
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(innerPadding)
        ) {
            // Rotta 1: Dashboard Principale (GPS e API)
            composable("dashboard") {
                DashboardScreen(viewModel, navController)
            }

            // Rotta 2: Preferiti (Offline Database Room)
            composable("favorites") {
                FavoritesScreen(viewModel, navController)
            }

            // Rotta 3: Schermata di Dettaglio del singolo luogo
            composable("detail/{placeId}") { backStackEntry ->
                val placeId = backStackEntry.arguments?.getString("placeId")
                DetailScreen(
                    viewModel = viewModel,
                    placeId = placeId,
                    onBack = { navController.popBackStack() } // Torna indietro
                )
            }
        }
    }
}


/**
 * Schermata principale (Dashboard) dell'app.
 * Gestisce la richiesta dei permessi GPS a runtime, ottiene la posizione dell'utente
 * e mostra la lista reattiva dei luoghi recuperati da Wikipedia.
 * Include una barra di ricerca per filtrare i risultati in tempo reale tramite StateFlow.
 *
 * @param viewModel Il ViewModel per accedere ai dati e inviare intenti utente.
 * @param navController Il controller per navigare verso la schermata di dettaglio.
 */
@Composable
fun DashboardScreen(viewModel: PlaceViewModel, navController: NavHostController) {
    // Ora ascoltiamo FILTERED results, non più search results base!
    val filteredResults by viewModel.filteredResults.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isOffline by viewModel.isOffline.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val isGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (isGranted) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                location?.let { viewModel.searchNearbyPlaces(it.latitude, it.longitude) }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Button(
            onClick = {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                        if (location != null) {
                            viewModel.searchNearbyPlaces(location.latitude, location.longitude)
                        } else {
                            viewModel.searchNearbyPlaces(45.0, 7.0)
                        }
                    }
                } else {
                    permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Trova Punti di Interesse (GPS Reale)")
        }

        Spacer(modifier = Modifier.height(8.dp))

        // NUOVA BARRA DI RICERCA REATTIVA
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) }, // Invia ogni lettera al ViewModel
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Filtra i risultati...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        val searchRadius by viewModel.searchRadius.collectAsStateWithLifecycle()

        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(
                text = "Raggio di ricerca: ${(searchRadius / 1000).toInt()} km",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Slider(
                value = searchRadius,
                onValueChange = { viewModel.updateSearchRadius(it) },
                valueRange = 1000f..10000f,
                steps = 8
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Passiamo la lista filtrata (che si aggiorna istantaneamente)
                items(filteredResults) { place ->
                    PlaceCard(
                        place = place,
                        onFavoriteClick = { viewModel.toggleFavorite(place) },
                        onClick = { navController.navigate("detail/${place.id}") }
                    )
                }
            }
        }
    }
}


/**
 * Schermata dei Preferiti (Offline).
 * Osserva il flusso di dati (Flow) proveniente dal database Room e mostra i luoghi salvati.
 * I dati sono persistenti e accessibili anche senza connessione Internet.
 *
 * @param viewModel Il ViewModel per leggere i dati dal Repository locale.
 * @param navController Il controller per navigare al dettaglio del luogo salvato.
 */
@Composable
fun FavoritesScreen(viewModel: PlaceViewModel, navController: NavHostController) {
    val favoritePlaces by viewModel.favoritePlaces.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "I tuoi Luoghi Offline",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (favoritePlaces.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Non hai ancora salvato nulla.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(favoritePlaces) { place ->
                    PlaceCard(
                        place = place,
                        onFavoriteClick = { viewModel.toggleFavorite(place) },
                        onClick = { navController.navigate("detail/${place.id}") } // Naviga al dettaglio
                    )
                }
            }
        }
    }
}

/**
 * Composable che rappresenta la Schermata di Dettaglio per un singolo [Place].
 * * Mostra l'immagine di copertina del luogo, il titolo e l'estratto/descrizione forniti da Wikipedia,
 * il Floating Action Button per gestire lo stato dei preferiti (persistenza locale con Room)
 * e due pulsanti d'azione basati su Implicit Intent:
 * 1. Avvio della navigazione o visualizzazione del luogo tramite Google Maps (`geo:` URI scheme).
 * 2. Condivisione delle informazioni del luogo verso altre applicazioni di sistema ([Intent.ACTION_SEND]).
 *
 * @param viewModel Il [PlaceViewModel] da cui recuperare lo stato e i dettagli del luogo.
 * @param placeId L'identificativo univoco (pageid) del luogo selezionato.
 * @param onBack Callback per gestire la navigazione all'indietro nello stack delle rotte Compose.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    viewModel: PlaceViewModel,
    placeId: String?,
    onBack: () -> Unit
) {
    // Recupera il luogo corrispondente dall'ID passato come parametro
    val place = placeId?.let { viewModel.getPlaceById(it) }
    val context = LocalContext.current

    if (place == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("Errore: Luogo non trovato")
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dettaglio Luogo") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Indietro")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.toggleFavorite(place) },
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = if (place.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Preferito",
                    tint = if (place.isFavorite) Color.Red else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Caricamento asincrono dell'immagine tramite Coil
            AsyncImage(
                model = place.imageUrl ?: "https://images.unsplash.com/photo-1479839672679-a46483c0e7c8?q=80&w=800&auto=format&fit=crop",
                contentDescription = place.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            )

            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .weight(1f)
            ) {
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = place.description ?: "Nessuna descrizione disponibile.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Sezione Pulsanti con Implicit Intent (Google Maps + Condivisione)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Pulsante 1: Google Maps Intent
                    Button(
                        onClick = {
                            val gmmIntentUri = Uri.parse("geo:${place.latitude},${place.longitude}?q=${place.latitude},${place.longitude}(${Uri.encode(place.name)})")
                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
                                setPackage("com.google.android.apps.maps")
                            }
                            try {
                                context.startActivity(mapIntent)
                            } catch (e: Exception) {
                                val webUri = Uri.parse("http://maps.google.com/maps?q=loc:$${place.latitude},${place.longitude}")
                                context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Mappa", style = MaterialTheme.typography.titleMedium)
                    }

                    // Pulsante 2: Implicit Intent per Condividere
                    FilledTonalButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Guarda questo posto!")
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Ehi! Ho scoperto '${place.name}' usando City Explorer!\nEcco dove si trova: https://www.google.com/maps/search/?api=1&query=$${place.latitude},${place.longitude}"
                                )
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "Condividi luogo con...")
                            context.startActivity(shareIntent)
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Condividi")
                    }
                }
            }
        }
    }
}

/**
 * Componente UI riutilizzabile (ElevatedCard) che rappresenta un singolo luogo nella lista.
 * Mostra l'immagine, il nome e fornisce un pulsante per salvare/rimuovere il luogo dai preferiti.
 *
 * @param place L'oggetto [Place] contenente i dati da mostrare.
 * @param onFavoriteClick Callback invocato quando l'utente clicca sull'icona del cuore.
 * @param onClick Callback invocato quando l'utente clicca sull'intera card.
 */
@Composable
fun PlaceCard(place: Place, onFavoriteClick: () -> Unit, onClick: () -> Unit) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Immaginetta quadrata a sinistra
            AsyncImage(
                model = "https://images.unsplash.com/photo-1479839672679-a46483c0e7c8?q=80&w=150&auto=format&fit=crop",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tocca per i dettagli e la mappa",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Pulsante cuoricino per il database Room
            IconButton(onClick = onFavoriteClick) {
                Icon(
                    imageVector = if (place.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Preferito",
                    tint = if (place.isFavorite) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}