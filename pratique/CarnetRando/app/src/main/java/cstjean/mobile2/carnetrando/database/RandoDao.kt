package cstjean.mobile2.carnetrando.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// TODO 4.2 (fiche 06) : annoter le DAO et chacune de ses méthodes
// Indice : @Dao, @Query("SELECT ..."), @Insert, @Query("DELETE ... WHERE id = :id")
// Écris ton code ici ↓
interface RandoDao {
    fun observerRandos(): Flow<List<RandoEntity>>

    suspend fun trouverRando(id: Int): RandoEntity?

    suspend fun ajouterRando(rando: RandoEntity)

    suspend fun supprimerRando(id: Int)
}
