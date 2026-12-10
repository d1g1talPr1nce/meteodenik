package cz.utb.meteodenik.model

/** Sledované město. Teplota tu není – není to vlastnost města, ale měření, které přijde ze sítě. */
data class Mesto(
    val id: Int,
    val nazev: String,
    val sirka: Double,
    val delka: Double
)
