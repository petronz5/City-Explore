package com.example.cityexplorer.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.cityexplorer.model.Place
import kotlinx.coroutines.flow.Flow

/**
 * Interfaccia Data Access Object (DAO) per l'entità [Place].
 * * Fornisce i metodi per leggere, inserire ed eliminare i luoghi nel database SQLite locale.
 * Sfrutta le Coroutines (suspend) per operazioni asincrone e Flow per l'osservazione reattiva.
 */
@Dao
interface PlaceDao {

    /**
     * Recupera tutti i luoghi salvati come preferiti.
     * * Ritorna un [Flow], ovvero un flusso continuo di dati. Se il database cambia,
     * la UI verrà aggiornata automaticamente senza dover richiamare questa funzione.
     * * @return Flow contenente la lista dei luoghi preferiti.
     */
    @Query("SELECT * FROM places_table WHERE isFavorite = 1")
    fun getFavoritePlaces(): Flow<List<Place>>

    /**
     * Inserisce un nuovo luogo nel database o lo aggiorna se esiste già.
     * * La parola chiave 'suspend' indica che questa funzione deve girare
     * su un thread secondario (Background) per non bloccare l'interfaccia utente.
     * * @param place Il luogo da salvare.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlace(place: Place)

    /**
     * Elimina un luogo specifico dal database locale.
     * * @param place Il luogo da eliminare.
     */
    @Delete
    suspend fun deletePlace(place: Place)
}