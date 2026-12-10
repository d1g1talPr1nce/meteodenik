# Lekce 12 – Room a Hilt

## Cvičení 12.1: Room s Flow, Hilt (DI)

### Architektura
- **Databáze** `meteo.db`, tabulka `mesta` (`MestoEntity`). Poslední známé počasí je ve stejném řádku přes `@Embedded(prefix = "pocasi_")`.
- **Unikátní index** na `nazev`: duplicitu odmítne databáze (`@Insert(onConflict = IGNORE)` vrátí `-1`), ne UI.
- **DAO** `MestoDao`: čtení vrací `Flow<List<MestoEntity>>`, zápisy jsou `suspend`.
- **Hilt**:
    - `@HiltAndroidApp MeteoAplikace`, `@AndroidEntryPoint MainActivity`
    - moduly `DatabazeModul` (Room, `@Singleton`), `SitModul` (OkHttp, Retrofit, API) a `RepositoryModul` (`@Binds` rozhraní → implementace)
    - `@HiltViewModel` pro seznam i detail
- **Offline-first repository**:
    - `sledujMesta()` čte výhradně z Room.
    - `obnovPocasi()` zapisuje do DB jen při úspěchu a data nevrací. UI se překreslí samo přes `Flow`.
- **Přidání města**: geokódování přes Open-Meteo Geocoding API. Ukládá se kanonický název ze serveru, takže `zlin` i `Zlín` jsou stejné město.
- **Export schématu**: `app/schemas/.../1.json`.

### Ověření
| Test | Výsledek |
|---|---|
| Vytvoření DB | Logcat: jediný řádek `Vytvářím MeteoDatabaze` (singleton) |
| První start | prázdný seznam, žádná zadrátovaná data |
| Přidání Zlín, Brno, Ostrava, Olomouc | objeví se bez ručního obnovení a počasí se doplní |
| `zlin` | „Toto město už sledujete“ (unikátní index) |
| `xyzxyz` | „Takové město jsme nenašli“ |
| Stop → Run | všechna města i poslední počasí zůstala |

### Database Inspector (Live updates)
![Database Inspector](lekce-12-database-inspector.png)