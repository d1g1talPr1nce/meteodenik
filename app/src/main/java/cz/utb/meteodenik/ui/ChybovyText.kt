package cz.utb.meteodenik.ui

import androidx.annotation.StringRes
import cz.utb.meteodenik.R
import cz.utb.meteodenik.data.DuvodSelhani
import cz.utb.meteodenik.model.StavPocasi

/** Jediné místo, kde se z důvodu selhání stává text pro uživatele. when BEZ else. */
@StringRes
fun DuvodSelhani.textProUzivatele(): Int = when (this) {
    DuvodSelhani.BEZ_PRIPOJENI -> R.string.chyba_bez_pripojeni
    DuvodSelhani.SERVER_NEODPOVIDA -> R.string.chyba_server_neodpovida
    DuvodSelhani.PRILIS_MNOHO_DOTAZU -> R.string.chyba_prilis_mnoho_dotazu
    DuvodSelhani.CHYBA_POZADAVKU -> R.string.chyba_pozadavku
    DuvodSelhani.CHYBA_SERVERU -> R.string.chyba_serveru
    DuvodSelhani.NEPLATNA_ODPOVED -> R.string.chyba_neplatna_odpoved
    DuvodSelhani.JINA_CHYBA_SITE -> R.string.chyba_jina_site
}

@StringRes
fun StavPocasi.textRes(): Int = when (this) {
    StavPocasi.JASNO -> R.string.pocasi_jasno
    StavPocasi.POLOJASNO -> R.string.pocasi_polojasno
    StavPocasi.ZATAZENO -> R.string.pocasi_zatazeno
    StavPocasi.MLHA -> R.string.pocasi_mlha
    StavPocasi.MRHOLENI -> R.string.pocasi_mrholeni
    StavPocasi.DEST -> R.string.pocasi_dest
    StavPocasi.SNEZENI -> R.string.pocasi_snezeni
    StavPocasi.PREHANKY -> R.string.pocasi_prehanky
    StavPocasi.BOURKA -> R.string.pocasi_bourka
    StavPocasi.NEZNAMY -> R.string.pocasi_nezname
}