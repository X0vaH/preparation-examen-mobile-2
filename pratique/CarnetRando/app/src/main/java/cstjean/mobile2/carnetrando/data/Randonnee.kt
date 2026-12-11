package cstjean.mobile2.carnetrando.data

data class Randonnee(
    val id: Int = 0,
    val nom: String,
    val distanceKm: Double,
    val latitude: Double? = null,
    val longitude: Double? = null
)

val randonneesExemple = listOf(
    Randonnee(1, "Mont Saint-Hilaire", 7.5, 45.55, -73.15),
    Randonnee(2, "Parc de la Mauricie", 11.0, 46.74, -72.97),
    Randonnee(3, "Mont Royal", 4.2, 45.50, -73.59)
)
