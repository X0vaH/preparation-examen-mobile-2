package cstjean.mobile2.carnetrando.database

import androidx.room.Entity
import androidx.room.PrimaryKey

// TODO 4.1 (fiche 06) : faire de cette classe une entité Room, table "randonnees"
// Indice : @Entity(tableName = ...) et @PrimaryKey(autoGenerate = true) sur id
@Entity(tableName = "randonnees")
data class RandoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nom: String,
    val distanceKm: Double,
    // Colonnes ajoutées à la version 2 (voir la migration)
    val latitude: Double? = null,
    val longitude: Double? = null
)
