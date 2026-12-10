package cz.utb.meteodenik.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.utb.meteodenik.data.HistorieZdroj
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistorieUiState(
    val nacitaSe: Boolean = false,
    val hodnoty: List<Double> = emptyList(),
    val chyba: String? = null
)

@HiltViewModel
class HistorieViewModel @Inject constructor(
    private val zdroj: HistorieZdroj
) : ViewModel() {

    private val _stav = MutableStateFlow(HistorieUiState())
    val stav: StateFlow<HistorieUiState> = _stav.asStateFlow()

    fun nactiHistorii(nazevMesta: String = "Zlín") {
        if (_stav.value.nacitaSe) return
        _stav.update { it.copy(nacitaSe = true, chyba = null) }

        viewModelScope.launch {
            Log.d("Vlakna", "ViewModel před voláním: ${Thread.currentThread().name}")
            try {
                val hodnoty = zdroj.tydenniHistorie(nazevMesta)
                _stav.update { it.copy(nacitaSe = false, hodnoty = hodnoty) }
            } catch (e: CancellationException) {
                throw e                      // zrušení se NESMÍ spolknout – musí jít dál
            } catch (e: Exception) {
                _stav.update {
                    it.copy(nacitaSe = false, hodnoty = emptyList(), chyba = e.message ?: "?")
                }
            }
            Log.d("Vlakna", "ViewModel po volání: ${Thread.currentThread().name}")
        }
    }
}