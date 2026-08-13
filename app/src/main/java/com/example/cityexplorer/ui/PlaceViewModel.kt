package com.example.cityexplorer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.cityexplorer.data.PlaceRepository
import com.example.cityexplorer.model.Place
import com.example.cityexplorer.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel che gestisce la logica di business e mantiene lo stato dell'interfaccia (MVVM).
 * * @property repository La fonte dei dati locali (Room) e, idealmente, remoti.
 */
class PlaceViewModel(private val repository: PlaceRepository) : ViewModel() {

    /**
     * Trasforma il Flow proveniente da Room in uno [StateFlow], che è la struttura
     * ottimale per essere letta da Jetpack Compose.
     * 'stateIn' assicura che i dati vengano mantenuti in memoria finché l'app è attiva.
     */
    val favoritePlaces: StateFlow<List<Place>> = repository.favoritePlaces
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Variabile "privata e mutabile" per aggiornare la lista, e "pubblica immutabile" per farla leggere alla UI
    private val _searchResults = MutableStateFlow<List<Place>>(emptyList())
    val searchResults: StateFlow<List<Place>> = _searchResults.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private val _searchQuery = MutableStateFlow("")

    private val _searchRadius = MutableStateFlow(5000f)
    val searchRadius: StateFlow<Float> = _searchRadius.asStateFlow()

    fun updateSearchRadius(newRadius: Float) {
        _searchRadius.value = newRadius
    }
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val filteredResults: StateFlow<List<Place>> = kotlinx.coroutines.flow.combine(
        _searchResults,
        _searchQuery
    ) { places, query ->
        if (query.isBlank()) {
            places // Se non cerchi nulla, mostra tutto
        } else {
            places.filter { it.name.contains(query, ignoreCase = true) } // Filtra per nome
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    /**
     * Aggiorna la stringa di ricerca corrente.
     * Questo metodo viene invocato ogni volta che l'utente digita un carattere nella UI,
     * innescando l'operatore 'combine' che filtra la lista istantaneamente.
     *
     * @param newQuery Il nuovo testo digitato dall'utente.
     */
    fun updateSearchQuery(newQuery: String) {
        _searchQuery.value = newQuery
    }

    /**
     * Cambia lo stato "Preferito" di un luogo e lo salva nel DB locale usando le Coroutines.
     */
    fun toggleFavorite(place: Place) {
        viewModelScope.launch {
            // 1. Controlla se il luogo è già salvato nei preferiti
            val isAlreadyFav = favoritePlaces.value.any { it.id == place.id }

            if (isAlreadyFav) {
                // Se era già preferito, lo eliminiamo dal Database Room
                repository.delete(place)
            } else {
                // Altrimenti, lo aggiungiamo al Database Room con isFavorite = true
                val favPlace = place.copy(isFavorite = true)
                repository.insert(favPlace)
            }

            _searchResults.value = _searchResults.value.map { currentPlace ->
                if (currentPlace.id == place.id) {
                    currentPlace.copy(isFavorite = !isAlreadyFav)
                } else {
                    currentPlace
                }
            }
        }
    }

    /**
     * Esegue la chiamata di rete all'API di Wikipedia in base alla posizione GPS.
     * Sfrutta le Coroutines (viewModelScope.launch) per fare il download asincrono.
     * * @param lat La latitudine corrente del dispositivo.
     * @param lon La longitudine corrente del dispositivo.
     */
    fun searchNearbyPlaces(lat: Double, lon: Double) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                _isOffline.value = false
                val coordString = "$lat|$lon"
                val response = RetrofitClient.apiService.getNearbyPlaces(
                    coordinate = coordString,
                    radius = _searchRadius.value.toInt()
                )

                val pagesMap = response.query?.pages ?: emptyMap()

                val placesList = pagesMap.values.mapNotNull { wikiPage ->

                    if (wikiPage.thumbnail?.source == null || wikiPage.coordinates.isNullOrEmpty()) {
                        return@mapNotNull null
                    }

                    val coord = wikiPage.coordinates.first()
                    Place(
                        id = wikiPage.pageid.toString(),
                        name = wikiPage.title,
                        description = wikiPage.extract ?: "Distanza: ${coord.dist.toInt()} metri",
                        latitude = coord.lat,
                        longitude = coord.lon,
                        imageUrl = wikiPage.thumbnail.source, // Ora la foto VERA viene passata!
                        isFavorite = false
                    )
                }.sortedBy { it.name }

                _searchResults.value = placesList

            } catch (e: Exception) {
                e.printStackTrace()
                _isOffline.value = true;
                _searchResults.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Cerca un luogo specifico tramite ID per mostrarlo nella schermata di dettaglio.
     */
    fun getPlaceById(placeId: String): Place? {
        val inSearch = _searchResults.value.find { it.id == placeId }
        val inFavs = favoritePlaces.value.find { it.id == placeId }
        return inSearch ?: inFavs
    }
}

/**
 * Factory richiesta dal sistema Android per creare il [PlaceViewModel]
 * passandogli un parametro (il [PlaceRepository]) nel costruttore.
 */
class PlaceViewModelFactory(private val repository: PlaceRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PlaceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PlaceViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}