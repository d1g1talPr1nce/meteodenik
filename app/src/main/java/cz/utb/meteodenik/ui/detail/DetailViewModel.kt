package cz.utb.meteodenik.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cz.utb.meteodenik.data.MestaRepozitar
import cz.utb.meteodenik.data.MeteoRepository
import cz.utb.meteodenik.data.Repozitare
import cz.utb.meteodenik.data.VysledekSite
import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.MeteoZaznam
import cz.utb.meteodenik.navigace.Detail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetailViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val mestoId: Int = savedStateHandle.toRoute<Detail>().mestoId
    private val repository: MeteoRepository = Repozitare.meteo

    /** null = město s tímto id neexistuje (např. bylo smazáno). */
    val mesto: StateFlow<Mesto?> = MestaRepozitar.mesta
        .map { seznam -> seznam.firstOrNull { it.id == mestoId } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MestaRepozitar.podleId(mestoId)
        )

    private val _pocasi = MutableStateFlow<MeteoZaznam?>(null)
    val pocasi: StateFlow<MeteoZaznam?> = _pocasi.asStateFlow()

    init {
        val m = MestaRepozitar.podleId(mestoId)
        if (m != null) {
            viewModelScope.launch {
                // Seznam už počasí stáhl → Repository odpoví z cache, žádný 4. požadavek.
                val v = repository.aktualniPocasi(m)
                if (v is VysledekSite.Uspech) _pocasi.value = v.data
            }
        }
    }
}