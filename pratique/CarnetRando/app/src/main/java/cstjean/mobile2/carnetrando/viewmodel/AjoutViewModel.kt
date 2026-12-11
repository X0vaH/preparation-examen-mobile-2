package cstjean.mobile2.carnetrando.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cstjean.mobile2.carnetrando.data.Randonnee
import cstjean.mobile2.carnetrando.location.ILocalisationClient
import cstjean.mobile2.carnetrando.repository.IRandoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AjoutViewModel(
    private val repository: IRandoRepository,
    private val localisation: ILocalisationClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(AjoutUiState())
    val uiState = _uiState.asStateFlow()

    fun modifierNom(nom: String) {
        // TODO 2.3 (fiche 04) : mettre à jour le nom et effacer son erreur
        // Indice : _uiState.update { it.copy(...) }
        // Écris ton code ici ↓

    }

    fun modifierDistance(distance: String) {
        // TODO 2.4 (fiche 04) : même chose pour la distance
        // Écris ton code ici ↓

    }

    fun obtenirPosition() {
        // TODO 7.6 (fiche 11) : demander la position et la mettre dans l'état
        // Indice : viewModelScope.launch, localisation.obtenirPosition()
        // Écris ton code ici ↓

    }

    fun creerRando(onSuccess: () -> Unit) {
        // TODO 2.5 (fiche 04) : valider le formulaire, enregistrer, puis appeler onSuccess()
        // Indice : nom non vide (isBlank), distance > 0 (toDoubleOrNull)
        // Indice : repository.ajouterRando(...) dans viewModelScope.launch
        // Écris ton code ici ↓

    }
}
