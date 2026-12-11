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
        // Écris ton code ici ↓

    }

    fun supprimerRando(onSuccess: () -> Unit) {
        // TODO 2.7 (fiche 04) : supprimer la randonnée puis appeler onSuccess()
        // Écris ton code ici ↓

    }
}
