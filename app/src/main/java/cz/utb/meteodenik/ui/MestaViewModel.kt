package cz.utb.meteodenik.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.utb.meteodenik.data.DuvodSelhani
import cz.utb.meteodenik.data.MeteoRepository
import cz.utb.meteodenik.data.VysledekPridani
import cz.utb.meteodenik.model.MestoSPocasim
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ChybaPridani { UZ_EXISTUJE, NENALEZENO }

/** Všechno, co obrazovka vidí. Seznam z databáze + stav akcí. */
data class MestaUiState(
    val nacteno: Boolean = false,                 // false = Room ještě neposlal první seznam
    val mesta: List<MestoSPocasim> = emptyList(),
    val nacitaSe: Boolean = false,
    val pridavaSe: Boolean = false,
    val chyba: DuvodSelhani? = null,
    val chybaPridani: ChybaPridani? = null
)

/** Jediné, co ViewModel drží sám: co se právě děje. DATA drží databáze. */
private data class StavAkci(
    val nacitaSe: Boolean = false,
    val pridavaSe: Boolean = false,
    val chyba: DuvodSelhani? = null,
    val chybaPridani: ChybaPridani? = null
)

@HiltViewModel
class MestaViewModel @Inject constructor(
    private val repository: MeteoRepository       // rozhraní – Hilt dosadí MeteoRepositoryImpl
) : ViewModel() {

    private val akce = MutableStateFlow(StavAkci())

    val stav: StateFlow<MestaUiState> =
        combine(repository.sledujMesta(), akce) { mesta, a ->
            MestaUiState(
                nacteno = true,
                mesta = mesta,
                nacitaSe = a.nacitaSe,
                pridavaSe = a.pridavaSe,
                chyba = a.chyba,
                chybaPridani = a.chybaPridani
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MestaUiState())

    init {
        obnov()
    }

    /** Síť → databáze. Seznam NEUPRAVUJEME: Room ho po zápisu pošle sám. */
    fun obnov() {
        if (akce.value.nacitaSe) return
        viewModelScope.launch {
            akce.update { it.copy(nacitaSe = true, chyba = null) }
            try {
                val duvod = repository.obnovPocasi()
                akce.update { it.copy(chyba = duvod) }
            } finally {
                akce.update { it.copy(nacitaSe = false) }
            }
        }
    }

    /** poPridani zavolá UI, aby vyprázdnilo pole – jen když se město opravdu přidalo. */
    fun pridej(nazev: String, poPridani: () -> Unit) {
        val cisty = nazev.trim()
        if (cisty.isEmpty() || akce.value.pridavaSe) return
        viewModelScope.launch {
            akce.update { it.copy(pridavaSe = true, chybaPridani = null, chyba = null) }
            try {
                when (val v = repository.pridejMesto(cisty)) {
                    VysledekPridani.Pridano -> {
                        poPridani()
                        obnov()                   // dotáhne počasí i pro nové město
                    }
                    VysledekPridani.UzExistuje -> akce.update { it.copy(chybaPridani = ChybaPridani.UZ_EXISTUJE) }
                    VysledekPridani.Nenalezeno -> akce.update { it.copy(chybaPridani = ChybaPridani.NENALEZENO) }
                    is VysledekPridani.Selhani -> akce.update { it.copy(chyba = v.duvod) }
                }
            } finally {
                akce.update { it.copy(pridavaSe = false) }
            }
        }
    }

    fun smaz(id: Int) {
        viewModelScope.launch { repository.smazMesto(id) }
    }

    fun zrusChybuPridani() {
        akce.update { if (it.chybaPridani != null) it.copy(chybaPridani = null) else it }
    }

    override fun onCleared() {
        Log.d("Stav", "onCleared")
        super.onCleared()
    }
}