package cz.utb.meteodenik.data.local

import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.MestoSPocasim
import cz.utb.meteodenik.model.MeteoZaznam
import java.time.LocalDateTime

/** Entita → doména. Jediné místo, kde se text z databáze mění zpět na datum. */
internal fun MestoEntity.toDomain(): MestoSPocasim = MestoSPocasim(
    mesto = Mesto(id = id, nazev = nazev, sirka = sirka, delka = delka),
    pocasi = pocasi?.toDomain()
)

internal fun PocasiEntity.toDomain(): MeteoZaznam = MeteoZaznam(
    cas = LocalDateTime.parse(zmereno),
    teplotaC = teplotaC,
    vlhkostProcent = vlhkostProcent,
    rychlostVetruKmH = rychlostVetruKmH,
    stav = stav
)

/** Doména → entita. */
internal fun MeteoZaznam.toEntity(): PocasiEntity = PocasiEntity(
    teplotaC = teplotaC,
    vlhkostProcent = vlhkostProcent,
    rychlostVetruKmH = rychlostVetruKmH,
    stav = stav,
    zmereno = cas.toString()      // LocalDateTime.toString() = ISO 8601
)