package cz.utb.meteodenik.data

import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.UKAZKOVA_MESTA
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Jediný zdroj pravdy o tom, KTERÁ města sledujeme. Počasí nedrží – to je MeteoRepository.
 * pridej(nazev) zmizelo: z názvu souřadnice nezjistíme (geokódování = bonus 11.3).
 */
object MestaRepozitar {

    private val _mesta = MutableStateFlow(UKAZKOVA_MESTA)
    val mesta: StateFlow<List<Mesto>> = _mesta.asStateFlow()

    fun podleId(id: Int): Mesto? = _mesta.value.firstOrNull { it.id == id }

    fun smaz(id: Int) {
        _mesta.update { seznam -> seznam.filterNot { it.id == id } }
    }
}