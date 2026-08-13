package com.example.cityexplorer.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Questa data class rappresenta un singolo Luogo o Evento all'interno dell'applicazione.
 * * L'annotazione @Entity indica al database Room che questa classe deve essere
 * trasformata in una tabella SQLite chiamata "places_table".
 * * @param id Identificativo univoco del luogo (es. fornito dall'API di Wikipedia).
 * @param name Il nome ufficiale del luogo.
 * @param description Breve descrizione o distanza dal punto in cui ci si trova.
 * @param latitude Coordinata di latitudine per aprire Google Maps.
 * @param longitude Coordinata di longitudine per aprire Google Maps.
 * @param isFavorite Flag booleano: true se l'utente ha salvato il luogo offline, false altrimenti.
 */
@Entity(tableName = "places_table")
data class Place(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String?,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String?,
    val isFavorite: Boolean = false
)