package com.example.cityexplorer.data

import com.example.cityexplorer.model.Place
import kotlinx.coroutines.flow.Flow

/**
 * Repository per la gestione dei dati dei luoghi.
 * * Come da pattern architetturale, il Repository astrae le sorgenti dei dati (es. Room o Rete).
 * Il ViewModel parlerà solo con il Repository, ignorando se i dati vengono dal DB o dal Web.
 * * @property placeDao Il DAO per l'accesso ai dati in locale.
 */
class PlaceRepository(private val placeDao: PlaceDao) {

    /**
     * Flusso reattivo (Flow) contenente i luoghi preferiti estratti dal database locale.
     */
    val favoritePlaces: Flow<List<Place>> = placeDao.getFavoritePlaces()

    /**
     * Esegue l'inserimento o l'aggiornamento di un luogo nel database tramite il DAO.
     * Questa è una suspend function, quindi compatibile con le Coroutines.
     * * @param place L'oggetto Place da inserire.
     */
    suspend fun insert(place: Place) {
        placeDao.insertPlace(place)
    }

    suspend fun delete(place: Place) {
        placeDao.deletePlace(place)
    }
}