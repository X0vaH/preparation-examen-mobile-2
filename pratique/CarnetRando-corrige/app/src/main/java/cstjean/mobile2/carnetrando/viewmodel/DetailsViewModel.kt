package cstjean.mobile2.carnetrando.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cstjean.mobile2.carnetrando.network.IMeteoRepository
import cstjean.mobile2.carnetrando.repository.IRandoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DetailsViewModel(
    private val repository: IRandoRepository,
    private val meteoRepository: IMeteoRepository,
    private val idRando: Int
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetailsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        chargerRando()
    }

    private fun chargerRando() {
        // TODO 2.6 (fiche 03) : charger la randonnée avec isLoading et try/catch
        // Indice : viewModelScope.launch, repository.trouverRando(idRando)
        // TODO 5.5 (fiche 07) : si la rando a une position, charger aussi la météo
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val rando = repository.trouverRando(idRando)
                _uiState.update { it.copy(rando = rando, isLoading = false) }

                val latitude = rando?.latitude
                val longitude = rando?.longitude
                if (latitude != null && longitude != null) {
                    val meteo = meteoRepository.obtenirMeteo(latitude, longitude)
                    _uiState.update { it.copy(meteo = meteo) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, erreur = e.message) }
            }
        }
    }

    fun supprimerRando(onSuccess: () -> Unit) {
        // TODO 2.7 (fiche 04) : supprimer la randonnée puis appeler onSuccess()
        viewModelScope.launch {
            repository.supprimerRando(idRando)
            onSuccess()
        }
    }
}
