# Lekce 10 – Sdílení dat ostatním aplikacím

## Cvičení 10.1: Export deníku do CSV a sdílení

- `data/CsvExport.vytvorCsv(context, mesta)` zapíše `files/export/meteodenik.csv` (UTF-8 s BOM,
  oddělovač `;`, názvy v uvozovkách se zdvojením vnitřních uvozovek, desetinná čárka, neměřené
  město = prázdná buňka) a vrátí `content://` adresu z `FileProvider.getUriForFile`.
- `CsvExport.sdilejIntent(uri)`: `ACTION_SEND`, `text/csv`, `EXTRA_STREAM`,
  `FLAG_GRANT_READ_URI_PERMISSION`; spuštěno přes `Intent.createChooser`.
- Zápis souboru běží ve `withContext(Dispatchers.IO)`, `startActivity` na hlavním vlákně.
- Manifest: `FileProvider` s `authorities="${applicationId}.fileprovider"`, `exported="false"`,
  `grantUriPermissions="true"`; `res/xml/file_paths.xml` zpřístupní jen `files/export/`.
- Ikona sdílení v horní liště, `contentDescription` ve `strings.xml` (cs + en).

### Proč ne `file://`
Soubor patří UID aplikace (10217); cizí aplikace ho kernel nenechá otevřít. `content://` adresa
s dočasným grantem znamená, že příjemce požádá přes systém náš proces a dostane otevřený
deskriptor – právo je udělené jedné aplikaci, na jednu adresu, dočasně.

### Ověření
Share sheet (cizí proces) přes grant načetl jméno souboru: „Sharing 1 file – meteodenik.csv“.

![Share sheet](lekce-10-share-sheet.png)

Obsah souboru (`adb shell run-as cz.utb.meteodenik cat files/export/meteodenik.csv`):
```
id;mesto;teplota
1;"Zlín";2,9
2;"Brno";2,6
3;"Ostrava";3,4
5;"Olomouc";2,7
```
Staženo přes `adb exec-out run-as … > meteodenik.csv` a otevřeno v LibreOffice Calc:
diakritika čitelná (BOM).

Cizí UID bez grantu (`adb shell content read --uri content://cz.utb.meteodenik.fileprovider/export/meteodenik.csv`):
```
java.lang.SecurityException: Permission Denial: opening provider androidx.core.content.FileProvider
from (null) (pid=15635, uid=2000) that is not exported from UID 10217
```
Odmítnutí proběhlo v system_serveru (`ContentProviderHelper.checkAssociationAndPermissionLocked`),
dřív než se dotaz dostal do aplikace.

Pozn.: emulátor nemá aplikaci, která by `text/csv` uložila do Downloads (Files v nabídce chybí,
Drive/Gmail vyžadují účet), proto ověření přes `run-as` a otevření na počítači.


## Cvičení 10.2: Vlastní ContentProvider se dvěma tvary URI

- `MestaKontrakt`: authority `cz.utb.meteodenik.provider`, cesta `mesta`, sloupce
  `_id, nazev, sirka, delka, teplota`, MIME typy `dir` / `item`.
- `MestaProvider` (`exported="false"`): `UriMatcher` rozliší `…/mesta` (kód 1) a `…/mesta/#` (kód 2),
  neznámá adresa → `IllegalArgumentException`. `query()` respektuje projekci (`MatrixCursor` nad
  vyžádanými sloupci), nastaví `setNotificationUri`; `insert()` jen na seznam (povinně nazev, sirka,
  delka, vrací `ContentUris.withAppendedId`), `delete()` jen na jedno město, oba volají `notifyChange`;
  `update()` vyhazuje `UnsupportedOperationException` (počasí zapisuje jen Repository).
- Data z Room: blokující metody v `MestoDao` (rozhraní provideru je synchronní, korutina tam nemá kde běžet).
  DAO přes Hilt `@EntryPoint` + `EntryPointAccessors.fromApplication`, líně – provider vzniká
  před `Application.onCreate()`, tedy dřív než graf Hiltu.
- Klient: `MestaProviderKlient` (`@ApplicationContext`, dotaz na `@Named("io")` dispatcheru, kurzor v `use { }`),
  `ProviderTestViewModel` (`@HiltViewModel`) bez Contextu, tři tlačítka v `ProviderTestSekce`.

### Ověření
Logcat (`package:mine tag:Provider`):
```
Typ seznamu: vnd.android.cursor.dir/vnd.cz.utb.meteodenik.mesto
Typ jednoho: vnd.android.cursor.item/vnd.cz.utb.meteodenik.mesto
```
Tlačítka:
```
Všechna města:  1: Zlín (2.9 °C) 2:Brno(2.6 °C) 3:Ostrava (3.4 °C) 4: Olomouc (2.8 °C)
Město č. 2:     2: Brno (2.6 °C)
Neznámá cesta:  Neznámé URI: content://cz.utb.meteodenik.provider/pocasi (kód -1)
```

![Provider přes ContentResolver](lekce-10-provider.png)

Cizí přístup (`adb shell content query --uri content://cz.utb.meteodenik.provider/mesta --projection _id:nazev`):
```
󰣇 ~/AndroidStudioProjects/MetoDenik  lekce-10-sdileni-dat ❯ adb shell content query --uri content://cz.utb.meteodenik.provider/mesta --projection _id:nazev
Error while accessing provider:cz.utb.meteodenik.provider
java.lang.SecurityException: Permission Denial: opening provider cz.utb.meteodenik.data.MestaProvider from (null) (pid=16362, uid=2000) that is not exported from UID 10217
        at android.os.Parcel.createExceptionOrNull(Parcel.java:3340)
        at android.os.Parcel.createException(Parcel.java:3324)
        at android.os.Parcel.readException(Parcel.java:3307)
        at android.os.Parcel.readException(Parcel.java:3249)
        at android.app.IActivityManager$Stub$Proxy.getContentProviderExternal(IActivityManager.java:8239)
        at com.android.commands.content.Content$Command.execute(Content.java:516)
        at com.android.commands.content.Content.main(Content.java:735)
        at com.android.internal.os.RuntimeInit.nativeFinishInit(Native Method)
        at com.android.internal.os.RuntimeInit.main(RuntimeInit.java:371)
Caused by: android.os.RemoteException: Remote stack trace:
        at com.android.server.am.ContentProviderHelper.checkAssociationAndPermissionLocked(ContentProviderHelper.java:726)
        at com.android.server.am.ContentProviderHelper.getContentProviderImpl(ContentProviderHelper.java:310)
        at com.android.server.am.ContentProviderHelper.getContentProviderExternalUnchecked(ContentProviderHelper.java:168)
        at com.android.server.am.ContentProviderHelper.getContentProviderExternal(ContentProviderHelper.java:162)
        at com.android.server.am.ActivityManagerService.getContentProviderExternal(ActivityManagerService.java:7090)

```