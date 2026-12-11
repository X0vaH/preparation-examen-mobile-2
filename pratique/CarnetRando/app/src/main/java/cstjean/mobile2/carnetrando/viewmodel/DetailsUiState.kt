package cstjean.mobile2.carnetrando.viewmodel

import cstjean.mobile2.carnetrando.data.Randonnee

data class DetailsUiState(
    val rando: Randonnee? = null,
    val meteo: String? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
