package cz.utb.meteodenik.ui

import android.content.ContentUris
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.utb.meteodenik.data.MestaKontrakt
import cz.utb.meteodenik.data.MestaProviderKlient
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** ViewModel nedostává Context ani ContentResolver – jen klienta z datové vrstvy. */
@HiltViewModel
class ProviderTestViewModel @Inject constructor(
    private val klient: MestaProviderKlient
) : ViewModel() {

    private val _vysledek = MutableStateFlow("")
    val vysledek: StateFlow<String> = _vysledek.asStateFlow()

    init {
        Log.d("Provider", "Typ seznamu: ${klient.typ(MestaKontrakt.URI_MESTA)}")
        Log.d("Provider", "Typ jednoho: ${klient.typ(ContentUris.withAppendedId(MestaKontrakt.URI_MESTA, 3))}")
    }

    fun vsechnaMesta() = nacti(MestaKontrakt.URI_MESTA)
    fun mestoCislo2() = nacti(ContentUris.withAppendedId(MestaKontrakt.URI_MESTA, 2))
    fun neznamaCesta() = nacti(Uri.parse("content://${MestaKontrakt.AUTHORITY}/pocasi"))

    private fun nacti(uri: Uri) {
        viewModelScope.launch {
            _vysledek.value = try {
                val mesta = klient.precti(uri)
                if (mesta.isEmpty()) "(žádný řádek)"
                else mesta.joinToString("\n") { m ->
                    m.teplota?.let { "${m.id}: ${m.nazev} ($it °C)" } ?: "${m.id}: ${m.nazev} (bez měření)"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.message ?: e.toString()          // neznámá cesta → text výjimky z provideru
            }
        }
    }
}