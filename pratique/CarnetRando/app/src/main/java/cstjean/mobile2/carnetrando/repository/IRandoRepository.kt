package cstjean.mobile2.carnetrando.repository

import cstjean.mobile2.carnetrando.data.Randonnee
import kotlinx.coroutines.flow.Flow

interface IRandoRepository {
    fun observerRandos(): Flow<List<Randonnee>>
    suspend fun trouverRando(id: Int): Randonnee?
    suspend fun ajouterRando(rando: Randonnee)
    suspend fun supprimerRando(id: Int)
}
