package cstjean.mobile2.demofilms.database

import cstjean.mobile2.demofilms.data.Film

fun FilmEntity.toModel(): Film {
    return Film(
        id = this.id,
        titre = this.titre,
        annee = this.annee,
        note = this.note
    )
}

fun Film.toEntity(): FilmEntity {
    return FilmEntity(
        id = this.id,
        titre = this.titre,
        annee = this.annee,
        note = this.note
    )
}
