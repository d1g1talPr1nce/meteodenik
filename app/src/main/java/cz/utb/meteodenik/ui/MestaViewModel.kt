package cz.utb.meteodenik.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.utb.meteodenik.data.DuvodSelhani
import cz.utb.meteodenik.data.MestaRepozitar
import cz.utb.meteodenik.data.MeteoRepository
import cz.utb.meteodenik.data.Repozitare
import cz.utb.meteodenik.data.VysledekSite
import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.MeteoZaznam
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Řádek seznamu: město + jeho počasí. pocasi == null → pro toto město ještě nemáme data. */
data class MestoSPocasim(
    val mesto: Mesto,
    val pocasi: MeteoZaznam? = null
)

/** Tři stavy obrazovky – a mohou platit SOUČASNĚ (stará data + načítání, stará data + chyba). */
data class MestaUiState(
    val mesta: List<MestoSPocasim> = emptyList(),
    val nacitaSe: Boolean = false,
    val chyba: DuvodSelhani? = null
)

class MestaViewModel : ViewModel() {

    // Dočasně přes singleton. V lekci 12 sem Hilt vloží Repository konstruktorem.
    private val repository: MeteoRepository = Repozitare.meteo

    private val _stav = MutableStateFlow(
        MestaUiState(mesta = MestaRepozitar.mesta.value.map { MestoSPocasim(it) })
    )
    val stav: StateFlow<MestaUiState> = _stav.asStateFlow()

    init {
        // Změny seznamu měst (smazání) promítneme do stavu – už stažené počasí si podržíme.
        viewModelScope.launch {
            MestaRepozitar.mesta.collect { mesta ->
                _stav.update { s ->
                    val pocasiPodleId = s.mesta.associate { it.mesto.id to it.pocasi }
                    s.copy(mesta = mesta.map { MestoSPocasim(it, pocasiPodleId[it.id]) })
                }
            }
        }
        obnov()
    }

    /** vynutit = true jen pro gesto uživatele (Obnovit) – obejde cache. */
    fun obnov(vynutit: Boolean = false) {
        if (_stav.value.nacitaSe) return    // dvojklik nespustí druhé souběžné načítání
        viewModelScope.launch {
            _stav.update { it.copy(nacitaSe = true, chyba = null) }
            try {
                var prvniChyba: DuvodSelhani? = null
                val stazene = mutableMapOf<Int, MeteoZaznam>()
                for (radek in _stav.value.mesta) {
                    when (val v = repository.aktualniPocasi(radek.mesto, vynutit)) {
                        is VysledekSite.Uspech -> stazene[radek.mesto.id] = v.data
                        is VysledekSite.Selhani -> if (prvniChyba == null) prvniChyba = v.duvod
                    }
                }
                // Slučujeme do AKTUÁLNÍHO stavu: co uživatel mezitím smazal, nevzkřísíme.
                // Co se nestáhlo, si ponechá stará data – chyba nesmaže, co už uživatel viděl.
                _stav.update { s ->
                    s.copy(
                        mesta = s.mesta.map { r -> stazene[r.mesto.id]?.let { r.copy(pocasi = it) } ?: r },
                        chyba = prvniChyba
                    )
                }
            } finally {
                _stav.update { it.copy(nacitaSe = false) }    // proběhne i při zrušení korutiny
            }
        }
    }

    fun smaz(id: Int) = MestaRepozitar.smaz(id)

    override fun onCleared() {
        Log.d("Stav", "onCleared")
        super.onCleared()
    }
}