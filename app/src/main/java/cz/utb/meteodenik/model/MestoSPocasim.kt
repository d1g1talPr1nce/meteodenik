package cz.utb.meteodenik.model

/** Město + jeho poslední počasí. pocasi == null → pro toto město ještě nemáme měření. */
data class MestoSPocasim(
    val mesto: Mesto,
    val pocasi: MeteoZaznam? = null
)