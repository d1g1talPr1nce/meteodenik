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
Chybová větev (1 : 4) zobrazí „Chyba: Historie není k dispozici“ a kolečko zmizí; v Logcatu pak
chybí řádek `withContext konec`, protože výjimka vyletěla dřív.

![Načítání historie: kolečko a UI reaguje](lekce-09-main-safe.png)

## Cvičení 9.2: periodická úloha přes CoroutineWorker

- `prace/HistorieWorker`: `@HiltWorker` + `@AssistedInject`. `Context` a `WorkerParameters` dodá
  WorkManager (`@Assisted`), `HistorieZdroj` dodá Hilt. Vstup: město v `inputData`; výstup: počet dnů v `Data`.
  Chyba → `Result.retry()` dokud `runAttemptCount < 3`, pak `Result.failure()`.
- `prace/Planovac`: `enqueueUniquePeriodicWork("historie-aktualizace", UPDATE, …)`, interval 15 min,
  podmínky `NetworkType.CONNECTED` + `setRequiresBatteryNotLow(true)`, značka `meteo`,
  exponenciální backoff od 30 s.
- UI: tlačítko „Naplánovat aktualizaci“ (`LocalContext.current`, Context není ve ViewModelu) a text
  „Stav úlohy“ z `getWorkInfosForUniqueWorkFlow(...)` přes `collectAsStateWithLifecycle`.

### Background Task Inspector
Class `HistorieWorker`, Tags `meteo`, Constraints: Network must be connected + Requires battery not low,
Frequency Periodic, State Enqueued.

![Background Task Inspector](lekce-09-worker-inspector.png)

### Úloha v plánovači systému (`adb shell dumpsys jobscheduler cz.utb.meteodenik`)
```
#u0a217/0 @androidx.work.systemjobscheduler@cz.utb.meteodenik/...SystemJobService
Requires: charging=false batteryNotLow=true deviceIdle=false
Backoff: policy=1 initial=+30s0ms
Required constraints: BATTERY_NOT_LOW CONNECTIVITY FLEXIBILITY
Satisfied constraints: BATTERY_NOT_LOW CONNECTIVITY FLEXIBILITY DEVICE_NOT_DOZING ...
```
První běh: `START -4m01s`, `STOP -3m59s app called jobFinished` (2 s = `Thread.sleep(2000)`).

### Logcat (`tag:HistorieWorker`)
```
21:26:56.522  HistorieWorker  Historie pro Zlín: 7 dnů (pokus 1)   ← po kliknutí „Naplánovat aktualizaci“
21:43:01.361  HistorieWorker  Historie pro Zlín: 7 dnů (pokus 1)   ← spustil systém sám, aplikace na pozadí
```
Interval 15 min je nejdřívější čas, ne přesný termín: okno skončilo 21:41:56, systém úlohu spustil
21:43:01 (dávkování kvůli baterii). Vynucení `adb shell cmd jobscheduler run -f -u 0 -n
androidx.work.systemjobscheduler cz.utb.meteodenik 0` ve 21:34 nastartovalo proces, ale WorkManager
běh odmítl jako předčasný (v aktuálním okně už úloha proběhla).

### Poznatek: force-stop
Tlačítko Stop v Android Studiu dělá `am force-stop`, a to systém bere jako vůli uživatele: zruší
naplánované úlohy aplikace. WorkManager je má ve své databázi a po dalším otevření aplikace je
znovu zaregistruje. WorkManager tedy přežije zavření aplikace i restart telefonu, ne však force-stop.