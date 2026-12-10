# Lekce 09 – Korutiny a práce na pozadí

## Příprava
- WorkManager 2.11.2, `hilt-work` + `hilt-compiler` (androidx.hilt 1.4.0, přes `ksp`).
- `MeteoAplikace`: StrictMode jen v debug buildu (`penaltyLog`, `penaltyDeathOnNetwork`),
  `Configuration.Provider` s `HiltWorkerFactory`.
- Manifest: odebraný `WorkManagerInitializer` (`tools:node="remove"`), jinak by WorkManager
  vznikl dřív než naše konfigurace a Hilt Worker by nešel vyrobit.

## Cvičení 9.1: blokující načtení → main-safe korutina

- `HistorieZdroj.tydenniHistorie()` je `suspend` a tělo běží ve `withContext(ioDispatcher)`.
  `Thread.sleep(2000)` simuluje blokující knihovnu třetí strany.
- Dispatcher dodává Hilt (`DispatcherModul`, `@Named("io")`), v testu jde vyměnit.
- `HistorieViewModel` (`@HiltViewModel`), `HistorieUiState(nacitaSe, hodnoty, chyba)`.
  `CancellationException` se chytá první a posílá dál; `nacitaSe = false` v obou větvích.
- `HistorieSekce` je nad seznamem měst; tlačítko `enabled = !nacitaSe`, kolečko, hodnoty nebo chyba.

### Důkaz: fáze A (blokující, před opravou)
```
21:15:04.456 12204-12204 Vlakna  ViewModel před voláním: main
21:15:06.457 12204-12204 Vlakna  ViewModel po volání: main
```
Dvě sekundy na hlavním vlákně (TID = PID). Kolečko se nikdy nevykreslilo a vstup čekal ve frontě.

### Důkaz: fáze B (main-safe)
```
21:16:40.786 12409-12409 Vlakna  ViewModel před voláním: main
21:16:40.787 12409-12450 Vlakna  withContext začátek: DefaultDispatcher-worker-1
21:16:42.788 12409-12450 Vlakna  withContext konec: DefaultDispatcher-worker-1
21:16:42.827 12409-12409 Vlakna  ViewModel po volání: main
```
Blokace běží na vlákně 12450 (IO). Hlavní vlákno je volné: kolečko se točí a do pole jde psát průběžně.
Chybová větev (1 : 4) zobrazí „Chyba: Historie není k dispozici“ a kolečko zmizí.

![Načítání historie: kolečko a UI reaguje](lekce-09-main-safe.png)