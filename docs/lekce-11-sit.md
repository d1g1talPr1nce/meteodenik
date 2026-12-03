# Lekce 11 – Síť (Open-Meteo)

## 11.1 Skutečná data

- Seznam: Zlín, Brno, Ostrava – teplota a stav počasí z Open-Meteo (`/v1/forecast`).
- Detail: vlhkost, vítr, čas měření – z cache `MeteoRepositoryImpl` (10 min), bez dalšího požadavku.
- Network Inspector: 3 požadavky, všechny 200; po otevření detailu nepřibyl čtvrtý.

![Network Inspector](lekce-11-network-inspector.png)

Tok dat: JSON → `PredpovedDto` → `toDomain()` → `MeteoZaznam` → `MestoSPocasim` → `MestaUiState` → obrazovka.
Cache je sdílená, protože seznam i detail používají stejnou instanci `Repozitare.meteo`.


## 11.2 Tři stavy a tři různé chyby

Stavy obrazovky (`MestaUiState`): `nacitaSe` (tenký pruh nad seznamem), `chyba: DuvodSelhani?`
(karta s textem ze strings.xml a tlačítkem Zkusit znovu) a `mesta` – data zůstávají vidět i při chybě.
Výjimky se chytají jen v `bezpecneVolani` (`VysledekSite.kt`); text vybírá `textProUzivatele()` – `when` bez `else`.

| # | Vyvolání (dočasná změna, vrácena) | Logcat (`tag:Sit`) | Důvod |
|---|---|---|---|
| 1 | letadlový režim + Obnovit | `UnknownHostException: Unable to resolve host "api.open-meteo.com"` | `BEZ_PRIPOJENI` |
| 2 | `Sit.kt`: `readTimeout(1, TimeUnit.MILLISECONDS)` | `SocketTimeoutException: Read timed out` | `SERVER_NEODPOVIDA` |
| 3 | `MeteoApi.kt`: `@GET("v1/neexistuje")` | `HttpException: HTTP 404 Not Found` | `CHYBA_POZADAVKU` |

![Bez připojení](lekce-11-chyba-1-offline.png)
![Timeout](lekce-11-chyba-2-timeout.png)
![404](lekce-11-chyba-3-404.png)

Pozorování: první pokus v letadlovém režimu skončil `ConnectException` (→ `JINA_CHYBA_SITE`),
protože IP adresa byla ještě v DNS cache – stejná příčina se projeví jinou výjimkou podle fáze, ve které kód selže.