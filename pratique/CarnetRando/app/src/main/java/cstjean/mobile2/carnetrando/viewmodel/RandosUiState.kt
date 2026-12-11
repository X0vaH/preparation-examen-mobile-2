package cstjean.mobile2.carnetrando.viewmodel

import cstjean.mobile2.carnetrando.data.Randonnee

data class RandosUiState(
    val randos: List<Randonnee> = emptyList(),
    val isLoading: Boolean = false,
    val erreur: String? = null
)
