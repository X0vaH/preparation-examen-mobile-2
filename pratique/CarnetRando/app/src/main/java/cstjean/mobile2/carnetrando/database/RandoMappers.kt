package cstjean.mobile2.carnetrando.database

import cstjean.mobile2.carnetrando.data.Randonnee

fun RandoEntity.toModel() = Randonnee(id, nom, distanceKm, latitude, longitude)

fun Randonnee.toEntity() = RandoEntity(id, nom, distanceKm, latitude, longitude)
