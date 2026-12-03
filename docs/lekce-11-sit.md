# Lekce 11 – Síť (Open-Meteo)

## 11.1 Skutečná data

- Seznam: Zlín, Brno, Ostrava – teplota a stav počasí z Open-Meteo (`/v1/forecast`).
- Detail: vlhkost, vítr, čas měření – z cache `MeteoRepositoryImpl` (10 min), bez dalšího požadavku.
- Network Inspector: 3 požadavky, všechny 200; po otevření detailu nepřibyl čtvrtý.

![Network Inspector](lekce-11-network-inspector.png)

Tok dat: JSON → `PredpovedDto` → `toDomain()` → `MeteoZaznam` → `MestoSPocasim` → `MestaUiState` → obrazovka.
Cache je sdílená, protože seznam i detail používají stejnou instanci `Repozitare.meteo`.