package cstjean.mobile2.carnetrando.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object ListeRoute

@Serializable
object AjoutRoute

@Serializable
data class DetailsRoute(val idRando: Int)
