package cstjean.mobile2.carnetrando.repository

import cstjean.mobile2.carnetrando.data.Randonnee
import cstjean.mobile2.carnetrando.data.randonneesExemple
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Repository en mémoire : tout est perdu quand l'app se ferme. */
class FakeRandoRepository : IRandoRepository {
    private val randos = MutableStateFlow(randonneesExemple)

    override fun observerRandos(): Flow<List<Randonnee>> = randos

    override suspend fun trouverRando(id: Int) = randos.value.find { it.id == id }

    override suspend fun ajouterRando(rando: Randonnee) {
        randos.update { liste -> liste + rando.copy(id = (liste.maxOfOrNull { it.id } ?: 0) + 1) }
    }

    override suspend fun supprimerRando(id: Int) {
        randos.update { liste -> liste.filter { it.id != id } }
    }
}
