package cstjean.mobile2.carnetrando.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cstjean.mobile2.carnetrando.repository.FakeRandoRepository
import cstjean.mobile2.carnetrando.repository.IRandoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class Tri { NOM, DISTANCE }

class RandosViewModel(
    private val repository: IRandoRepository = FakeRandoRepository()
) : ViewModel() {

    private val tri = MutableStateFlow(Tri.NOM)

    // TODO 2.1 (fiche 04) : exposer uiState à partir de la liste du repository et du tri
    // Indice : combine(repository.observerRandos(), tri) { randos, choix -> RandosUiState(...) }
    // Indice : .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RandosUiState(isLoading = true))
    val uiState = combine(repository.observerRandos(), tri) { randos, choix ->
        val triees = when (choix) {
            Tri.NOM -> randos.sortedBy { it.nom }
            Tri.DISTANCE -> randos.sortedBy { it.distanceKm }
        }
        RandosUiState(randos = triees)
    }
        .catch { emit(RandosUiState(erreur = it.message)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = RandosUiState(isLoading = true)
        )

    fun trierPar(choix: Tri) {
        // TODO 2.2 (fiche 04) : changer le tri
        tri.value = choix
    }
}
