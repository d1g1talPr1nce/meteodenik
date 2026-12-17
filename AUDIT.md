# Bezpečnostní audit – MeteoDeník (lekce 13)

Kontrolní seznam 13 bodů z lekce 13, koncept 5. Nejdřív celá tabulka, pak opravy.
Závažnost = co útočník získá × jak snadno to získá.

| # | Bod | Nález | Závažnost | Oprava | Stav |
|---|-----|-------|-----------|--------|------|
| 1 | Tajemství v kódu | `git grep -n -i -E "api[_-]?key\|secret\|password\|token\|Bearer "` nic nenašel. Open-Meteo klíč nepotřebuje. Demo klíč z 13.2 je jen v `local.properties` → `BuildConfig.METEO_API_KLIC` (`di/SitModul.kt`), posílá se jen hostiteli, který ho vydal. V release APK je ale čitelný (viz 13.2). | nízká | Klíč mimo Git (13.2). Skutečné řešení: serverová proxy. | přijaté riziko |
| 2 | Tajemství v historii Gitu | `git log -p --all \| grep -i -E "api[_-]?key *=\|secret *=\|password *="` nic. `git log --oneline -- local.properties` nic. `git check-ignore -v local.properties` → `.gitignore:15`. | N/A | – | ok (bez nálezu) |
| 3 | Exportovaná komponenta | Merged Manifest (release), prošlý celý: `exported="true"` má jen `.MainActivity` (LAUNCHER – zamýšlený vstupní bod), `SystemJobService` (`permission=BIND_JOB_SERVICE`, má jen systém), `DiagnosticsReceiver` a `ProfileInstallReceiver` (`permission=DUMP`, jen systém/adb). `MestaProvider` `exported="false"`, ověřeno: `adb shell content query` → SecurityException … not exported from UID 10217. `FileProvider` `exported="false"` + `grantUriPermissions`, `file_paths.xml` jen `<files-path name="export" path="export/" />`. `InitializationProvider` `exported="false"`, bez `WorkManagerInitializer`. Ostatní služby a přijímače knihoven (Room, WorkManager): `exported="false"`. Knihovna core navíc přidává oprávnění `…DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` s `protectionLevel="signature"`. | N/A | Ověřeno, dokumentované komponenty knihoven WorkManager / profileinstaller / App Startup. | ok (bez nálezu) |
| 4 | Intent redirection | Žádné `getParcelableExtra` + `startActivity`. Jediný `startActivity` (`ui/TlacitkoExportCsv.kt:34`) spouští intent, který si aplikace sama sestaví v `CsvExport.sdilejIntent()`. | N/A | – | ok (bez nálezu) |
| 5 | WebView s JavaScriptem | Aplikace WebView nepoužívá (jediný výskyt je komentář v `keepRules/rules.keep`). | N/A | – | netýká se |
| 6 | addJavascriptInterface | Nepoužito – bez WebView není most. | N/A | – | netýká se |
| 7 | SQL injekce | Žádné `rawQuery`, `execSQL`, `@RawQuery`. Room dotazy mají parametry `:id`. `MestaProvider.query()` (`data/MestaProvider.kt:53`) parametry `selection`, `selectionArgs`, `sortOrder` nikam neskládá – ignoruje je, id bere z URI přes `ContentUris.parseId` jako číslo. | N/A | – | ok (bez nálezu) |
| 8 | Osobní údaje v logu | `prace/HistorieWorker.kt` logoval název města (`Log.i`, `Log.w`) i v release. `data/VysledekSite.kt` logoval `e.message` (může nést URL se souřadnicemi) v release. `HttpLoggingInterceptor` BODY je jen pod `BuildConfig.DEBUG` a nově s `redactHeader("X-Api-Key")`. `inputData` (`prace/Planovac.kt:25`) nese jen název města, žádné tajemství. Zbylé ladicí `Log.d` (tagy Vlakna, Provider, Cyklus, Databaze, Stav) osobní údaje neobsahují. | nízká | Logy s městem a `e.message` jen pod `if (BuildConfig.DEBUG)` – v release se blok do kódu vůbec nedostane. | opraveno |
| 9 | debuggable v release | Merged Manifest release varianty atribut `debuggable` neobsahuje, ručně nenastavený. | N/A | – | ok (bez nálezu) |
| 10 | Nevalidovaný vstup | Open-Meteo: neznámý WMO kód → `NEZNAMY`, chybný JSON/datum chytá `bezpecneVolani()` (`VysledekSite.kt`). Rozsah teploty/vlhkosti se ale neověřuje – nesmyslná hodnota (9999 °C) se uloží do Room a zobrazí; proti podvržení ze sítě chrání HTTPS. Navigace: `Detail(mestoId: Int)` je typovaný, neexistující id → „neznámé město“ (`ui/detail/DetailObrazovka.kt:64`). Intent extra: `MainActivity` žádné nečte. `MestaProvider.insert()` (`data/MestaProvider.kt:91`) neověřuje rozsah `sirka`/`delka` ani délku názvu – provider ale není exportovaný. | nízká | Validace rozsahu (−90..90, −180..180, délka názvu, rozumný rozsah teploty) na vstupu. | odloženo |
| 11 | Task hijacking | V manifestu není `taskAffinity`, `allowTaskReparenting` ani `launchMode`. Při minSdk 26 zůstává na Androidu < 11 zbytkové riziko (Google doporučuje minSdk 30). | nízká | Zvýšit minSdk na 30, až to dovolí cílová skupina. | přijaté riziko |
| 12 | Nezabezpečený deep link | Žádný intent-filter s `VIEW` / `BROWSABLE` a schématem http(s). | N/A | – | netýká se |
| 13 | Zastaralé závislosti | `gradle/libs.versions.toml` deklaroval `coreKtx = 1.10.1`, `lifecycleRuntimeKtx = 2.6.1` vedle `lifecycle = 2.9.0`, `junitVersion = 1.1.5`, `espressoCore = 3.5.1` – zbytky šablony. Merged Manifest ale ukázal, že Gradle reálně používá `core 1.18.0` a `lifecycle 2.11.0` (řešení konfliktů bere nejvyšší verzi). Riziko je tedy hlavně v tom, že deklarace neodpovídá realitě. Pokus o hromadný upgrade včetně Kotlinu 2.5 rozbil build (Hilt neumí metadata Kotlinu 2.5) → vráceno, toolchain (AGP, Kotlin, KSP, Hilt, Room, Compose BOM) se aktualizuje jen celý najednou. | střední | `coreKtx = 1.18.0`, `lifecycle = 2.11.0` (jedna verze pro všechny lifecycle knihovny), `junitVersion = 1.3.0`, `espressoCore = 3.7.0`. Upgrade toolchainu jako samostatný úkol. | opraveno |

## Doplňující řádky (mimo 13 bodů)

| # | Bod | Nález | Závažnost | Oprava | Stav |
|---|-----|-------|-----------|--------|------|
| Z1 | Zálohy | `AndroidManifest.xml` měl `android:allowBackup="true"`, `data_extraction_rules.xml` i `backup_rules.xml` byly nevyplněné šablony → do cloudové zálohy i při přenosu na nové zařízení odcházelo `meteo.db`, DataStore i `files/export/*.csv`. | střední | `allowBackup="false"` + vyloučení všech domén v `cloud-backup` i `device-transfer` (od Androidu 12 `allowBackup="false"` device-transfer nevypíná) + `backup_rules.xml` pro Android 8–11. Ověřeno: `adb shell dumpsys package cz.utb.meteodenik` – před opravou `pkgFlags` obsahuje `ALLOW_BACKUP`, po opravě ne. (Pozor: `bmgr backupnow` hlásil `Backup is not allowed` i před opravou, protože emulátor nemá nastavený přenos záloh – jako důkaz tedy neplatí. Atribut v manifestu se do prvního commitu opravy omylem nedostal, doplněn samostatným commitem.) | opraveno |
| Z2 | Sdílené soubory | Rozsah `file_paths.xml` je minimální (jen `files/export/`). Export ale po sdílení zůstává v `files/export/meteodenik.csv` (vždy jeden, přepisovaný soubor). | nízká | Po opravě Z1 neodchází do zálohy. Mazat hned po sdílení nejde – nevíme, kdy si ho cílová aplikace dočte. | přijaté riziko |

## Tři opravené nálezy

1. **Z1 – zálohy** (střední): commit „Cviceni 13.1 oprava Z1“.
2. **Bod 13 – závislosti** (střední): commit `05cdc53`.
3. **Bod 8 – logy** (nízká): commit `63ad07e`.

## Cvičení 13.2 – klíč z kódu do local.properties

- `local.properties`: `meteoApiKlic=demo-neni-to-pravy-klic-1234567890`
- `app/build.gradle.kts`: čtení přes `java.util.Properties` z `rootProject.file("local.properties")`, chybějící soubor nebo klíč → prázdná hodnota, ne pád; `buildConfigField("String", "METEO_API_KLIC", …)`.
- V Kotlinu jen `BuildConfig.METEO_API_KLIC` (`di/SitModul.kt`), hlavička `X-Api-Key` jen pro hostitele `HOST_S_KLICEM`. Open-Meteo na cizí hlavičku odpovídal `HTTP 400 Bad Request` – klíč se nemá posílat serveru, který ho nevydal.
- `git check-ignore -v local.properties` → `.gitignore:15`, `git log --oneline -- local.properties` → nic.
- Release APK (`./gradlew assembleRelease`, R8 zapnutý), rozbaleno `unzip`, hledáno `grep -a`:

![Klíč v release APK](docs/lekce-13-klic-v-apk.png)

## Proč to stále není bezpečné

Přesunem do `local.properties` jsem vyřešil jen to, že klíč není v Gitu – nikdo ho nenajde v repozitáři ani v historii commitů, a to je reálný a velmi častý únik. Nevyřešil jsem ale to, že klíč je v aplikaci: `buildConfigField` ho při sestavení vloží do třídy `BuildConfig` a odtud jako řetězcovou konstantu do `classes.dex`. Release APK s R8 jsem rozbalil obyčejným `unzip` a `grep` klíč našel čitelně za pár sekund, bez dekompilátoru a bez rootu. Obfuskace nepomůže, protože R8 přejmenovává třídy, metody a pole, ale obsah řetězců nemění – aplikace ho za běhu potřebuje v původní podobě, takže v původní podobě musí v APK být. Ani šifrování klíče v aplikaci nepomůže, protože klíč k dešifrování by musel být také v APK. Jediné skutečné řešení je, aby tajný klíč vůbec neopustil server: aplikace volá vlastní serverovou proxy, server si klíč drží u sebe a cizí API volá sám, a o přístupu rozhoduje podle přihlášení uživatele, ne podle něčeho, co je zabalené v klientovi.

## Co bych doplnil v produkci

1. **Vlastní server jako jediné místo pro tajemství.** Klíče ke cizím API drží server, klient volá jen jeho proxy endpoint.
2. **Přihlašování s krátkodobými tokeny.** Server ke každému požadavku ověří, kdo volá a co smí. Token se ukládá šifrovaně (Keystore) a nikdy nejde do logu ani do `inputData`.
3. **Play Integrity API.** Server ověří, že požadavek přichází z neupravené aplikace z Google Play na nekompromitovaném zařízení. Klientská kontrola sama nestačí, protože ji útočník z APK odstraní.