package cz.utb.meteodenik.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cz.utb.meteodenik.data.MeteoRepository
import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.MeteoZaznam
import cz.utb.meteodenik.navigace.Detail
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class DetailUiState(
    val nacteno: Boolean = false,
    val mesto: Mesto? = null,              // null po načtení = město neexistuje (smazáno)
    val pocasi: MeteoZaznam? = null        // null = měření zatím není
)

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,    // Hilt dodá sám – s argumenty navigace
    repository: MeteoRepository
) : ViewModel() {

    private val mestoId: Int = savedStateHandle.toRoute<Detail>().mestoId

    // Čteme z databáze – žádná síť. Detail ukáže poslední uložené měření i offline.
    val stav: StateFlow<DetailUiState> = repository.sledujMesta()
        .map { seznam ->
            val radek = seznam.firstOrNull { it.mesto.id == mestoId }
            DetailUiState(nacteno = true, mesto = radek?.mesto, pocasi = radek?.pocasi)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())
}