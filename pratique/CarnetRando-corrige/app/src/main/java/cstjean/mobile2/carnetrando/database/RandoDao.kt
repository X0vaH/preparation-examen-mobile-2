package cstjean.mobile2.carnetrando.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// TODO 4.2 (fiche 06) : annoter le DAO et chacune de ses méthodes
// Indice : @Dao, @Query("SELECT ..."), @Insert, @Query("DELETE ... WHERE id = :id")
@Dao
interface RandoDao {
    @Query("SELECT * FROM randonnees ORDER BY nom")
    fun observerRandos(): Flow<List<RandoEntity>>

    @Query("SELECT * FROM randonnees WHERE id = :id")
    suspend fun trouverRando(id: Int): RandoEntity?

    @Insert
    suspend fun ajouterRando(rando: RandoEntity)

    @Query("DELETE FROM randonnees WHERE id = :id")
    suspend fun supprimerRando(id: Int)
}
