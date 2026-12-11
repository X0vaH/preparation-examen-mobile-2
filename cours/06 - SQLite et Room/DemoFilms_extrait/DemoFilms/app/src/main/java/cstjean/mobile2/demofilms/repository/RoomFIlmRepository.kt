package cstjean.mobile2.demofilms.repository

import cstjean.mobile2.demofilms.data.Film
import cstjean.mobile2.demofilms.database.FilmDao
import cstjean.mobile2.demofilms.database.toEntity
import cstjean.mobile2.demofilms.database.toModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomFilmRepository(
    private val filmDao: FilmDao
) : IFilmRepository {
    override suspend fun chargerFilms(): List<Film> {
        return filmDao.chargerTousLesFilms().map { entity ->
            entity.toModel()
        }
    }

    override fun observerFilms(): Flow<List<Film>> {
        return filmDao.obtenirTousLesFilms().map { listeEntities ->
            listeEntities.map { entity -> entity.toModel() }
        }
    }

    override suspend fun trouverFilm(id: Int): Film? {
        return filmDao.trouverParId(id)?.toModel()
    }

    override suspend fun supprimerFilm(id: Int) {
        filmDao.supprimerParId(id)
    }

    override suspend fun ajouterFilm(film: Film) {
        filmDao.insererFilm(film.toEntity())
    }
}
