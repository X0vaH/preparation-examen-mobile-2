package cstjean.mobile2.carnetrando.viewmodel

data class AjoutUiState(
    val nom: String = "",
    val distance: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val erreurNom: String? = null,
    val erreurDistance: String? = null,
    val isSaving: Boolean = false
)
