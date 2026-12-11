package cstjean.mobile2.carnetrando.repository

import cstjean.mobile2.carnetrando.data.Randonnee
import cstjean.mobile2.carnetrando.database.RandoDao
import cstjean.mobile2.carnetrando.database.toEntity
import cstjean.mobile2.carnetrando.database.toModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class RoomRandoRepository(private val dao: RandoDao) : IRandoRepository {

    // TODO 4.4 (fiche 06) : implémenter les 4 méthodes avec le DAO
    // Indice : le DAO retourne des RandoEntity ; convertis avec toModel() et toEntity()
    // Écris ton code ici ↓
    override fun observerRandos(): Flow<List<Randonnee>> = flowOf(emptyList())

    override suspend fun trouverRando(id: Int): Randonnee? = null

    override suspend fun ajouterRando(rando: Randonnee) {}

    override suspend fun supprimerRando(id: Int) {}
}
