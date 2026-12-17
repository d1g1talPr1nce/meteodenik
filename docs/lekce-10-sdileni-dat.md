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