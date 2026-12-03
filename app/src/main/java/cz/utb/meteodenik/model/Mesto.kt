package cz.utb.meteodenik.model

/** Sledované město. Teplota tu není – není to vlastnost města, ale měření, které přijde ze sítě. */
data class Mesto(
    val id: Int,
    val nazev: String,
    val sirka: Double,
    val delka: Double
)

val UKAZKOVA_MESTA = listOf(
    Mesto(id = 1, nazev = "Zlín", sirka = 49.2265, delka = 17.6683),
    Mesto(id = 2, nazev = "Brno", sirka = 49.1951, delka = 16.6068),
    Mesto(id = 3, nazev = "Ostrava", sirka = 49.8209, delka = 18.2625)
)