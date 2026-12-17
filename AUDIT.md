# Bezpečnostní audit – MeteoDeník (lekce 13)

Kontrolní seznam 13 bodů z lekce 13, koncept 5. Nejdřív celá tabulka, pak opravy.
Závažnost = co útočník získá × jak snadno to získá.

| # | Bod | Nález | Závažnost | Oprava | Stav |
|---|-----|-------|-----------|--------|------|
| 1 | Tajemství v kódu | `git grep -n -i -E "api[_-]?key\|secret\|password\|token\|Bearer "` nic nenašel. Open-Meteo klíč nepotřebuje. Demo klíč z 13.2 je jen v `local.properties` → `BuildConfig.METEO_API_KLIC`. | nízká | Klíč mimo Git (13.2). V APK ale zůstává – skutečné řešení je serverová proxy. | přijaté riziko |
| 2 | Tajemství v historii Gitu | `git log -p --all \| grep -i -E "api[_-]?key *=\|secret *=\|password *="` nic. `git log --oneline -- local.properties` nic. `.gitignore` obsahuje `/local.properties`. | N/A | – | ok (bez nálezu) |
| 3 | Exportovaná komponenta | Merged Manifest (release): `exported="true"` má jen `.MainActivity` (LAUNCHER – zamýšlený vstupní bod), `SystemJobService` (chráněno `BIND_JOB_SERVICE`, má jen systém), `DiagnosticsReceiver` a `ProfileInstallReceiver` (chráněno `DUMP`, jen systém/adb). `MestaProvider` (`AndroidManifest.xml:65`) `exported="false"`, ověřeno: `adb shell content query` → SecurityException … not exported from UID 10217. `FileProvider` `exported="false"` + `grantUriPermissions`, `file_paths.xml` jen `<files-path name="export" path="export/" />`. `InitializationProvider` `exported="false"`, bez `WorkManagerInitializer` (lekce 09, kvůli HiltWorkerFactory). Ostatní služby a přijímače knihoven: `exported="false"`. | N/A | Ověřeno, dokumentované komponenty knihoven WorkManager / profileinstaller / App Startup. | ok (bez nálezu) |
| 4 | Intent redirection | Žádné `getParcelableExtra` + `startActivity`. Jediný `startActivity` (`ui/TlacitkoExportCsv.kt:34`) spouští intent, který si aplikace sama sestaví v `CsvExport.sdilejIntent()`. | N/A | – | ok (bez nálezu) |
| 5 | WebView s JavaScriptem | Aplikace WebView nepoužívá (jediný výskyt je komentář v `keepRules/rules.keep`). | N/A | – | netýká se |
| 6 | addJavascriptInterface | Nepoužito – bez WebView není most. | N/A | – | netýká se |
| 7 | SQL injekce | Žádné `rawQuery`, `execSQL`, `@RawQuery`. Room dotazy mají parametry `:id`. `MestaProvider.query()` (`data/MestaProvider.kt:53`) parametry `selection`, `selectionArgs`, `sortOrder` nikam neskládá – ignoruje je, id bere z URI přes `ContentUris.parseId` jako číslo. | N/A | – | ok (bez nálezu) |
| 8 | Osobní údaje v logu | `prace/HistorieWorker.kt:26,31` loguje název města (`Log.i`, `Log.w`) i v release. `data/VysledekSite.kt:33` loguje `e.message` v release. Ladicí `Log.d` (tagy Vlakna, Provider, Cyklus, Databaze, Stav) běží i v release. `HttpLoggingInterceptor` BODY je správně jen pod `BuildConfig.DEBUG` (`di/SitModul.kt:39`). `inputData` (`prace/Planovac.kt:25`) nese jen název města, žádné tajemství. | nízká | Logy jen pod `if (BuildConfig.DEBUG)`, bez názvu města. | k opravě |
| 9 | debuggable v release | Merged Manifest release varianty atribut `debuggable` neobsahuje, ručně nenastavený. | N/A | – | ok (bez nálezu) |
| 10 | Nevalidovaný vstup | Open-Meteo: neznámý WMO kód → `NEZNAMY`, chybný JSON/datum chytá `bezpecneVolani()` (`VysledekSite.kt`). Rozsah teploty/vlhkosti se ale neověřuje – nesmyslná hodnota (9999 °C) se uloží do Room a zobrazí; proti podvržení ze sítě chrání HTTPS. Navigace: `Detail(mestoId: Int)` je typovaný, neexistující id → „neznámé město“ (`ui/detail/DetailObrazovka.kt:64`). Intent extra: `MainActivity` žádné nečte. `MestaProvider.insert()` (`data/MestaProvider.kt:91`) neověřuje rozsah `sirka`/`delka` ani délku názvu – provider ale není exportovaný. | nízká | Validace rozsahu (−90..90, −180..180, délka názvu, rozumný rozsah teploty) na vstupu. | odloženo |
| 11 | Task hijacking | V manifestu není `taskAffinity`, `allowTaskReparenting` ani `launchMode`. Při minSdk 26 zůstává na Androidu < 11 zbytkové riziko (Google doporučuje minSdk 30). | nízká | Zvýšit minSdk na 30, až to dovolí cílová skupina. | přijaté riziko |
| 12 | Nezabezpečený deep link | Žádný intent-filter s `VIEW` / `BROWSABLE` a schématem http(s). | N/A | – | netýká se |
| 13 | Zastaralé závislosti | `gradle/libs.versions.toml`: `coreKtx = 1.10.1`, `lifecycleRuntimeKtx = 2.6.1` (zároveň `lifecycle = 2.9.0` – dvě verze téže rodiny), `junitVersion = 1.1.5`, `espressoCore = 3.5.1` – zbytky šablony. | střední | Aktualizovat, lifecycle sjednotit na jednu verzi. | k opravě |

## Doplňující řádky (mimo 13 bodů)

| # | Bod | Nález | Závažnost | Oprava | Stav |
|---|-----|-------|-----------|--------|------|
| Z1 | Zálohy | `AndroidManifest.xml:13` `android:allowBackup="true"`, `data_extraction_rules.xml` i `backup_rules.xml` jsou nevyplněné šablony → do cloudové zálohy i při přenosu na nové zařízení odchází `meteo.db`, DataStore i `files/export/*.csv`. | střední | `allowBackup="false"` + pravidla, která vyloučí vše i z device-transfer (od Androidu 12 ho `allowBackup="false"` sám nevypne). | k opravě |
| Z2 | Sdílené soubory | Rozsah `file_paths.xml` je minimální (jen `files/export/`). Export ale po sdílení zůstává v `files/export/meteodenik.csv` (vždy jeden, přepisovaný soubor). | nízká | Po opravě Z1 neodchází do zálohy. Mazat hned po sdílení nejde – nevíme, kdy si ho cílová aplikace dočte. | přijaté riziko |

## Co bych doplnil v produkci

1. **Vlastní server jako jediné místo pro tajemství.** Klíče ke cizím API drží server, klient volá jen jeho proxy endpoint.
2. **Přihlašování s krátkodobými tokeny.** Server ke každému požadavku ověří, kdo volá a co smí. Token se ukládá šifrovaně (Keystore) a nikdy nejde do logu ani do `inputData`.
3. **Play Integrity API.** Server ověří, že požadavek přichází z neupravené aplikace z Google Play na necompromitovaném zařízení. Klientská kontrola sama nestačí, protože ji útočník z APK odstraní.