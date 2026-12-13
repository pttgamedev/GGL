# GGL – Go Get Love 1.0.0 (Free): Testaus- ja build-raportti

Päivämäärä: 2026-12-13  
Kehityshaara: `release/1.0.0-free`  
Kohdeversio: `1.0.0` (`versionCode = 1`, `free`-jakeluvariantti, `REAL_MONEY_PURCHASES_ENABLED = false`)

---

## 1. Yksikkötestit (`testFreeDebugUnitTest` & `testMonetizedDebugUnitTest`)

Yksikkötestit on ajettu molemmille jakeluvarianteille (`free` ja `monetized`) ilman ohitettuja tai heikennettyjä väittämiä:

- **`testFreeDebugUnitTest`:** **30 / 30 PASSED** (`0` epäonnistui, `0` virhettä, `0` ohitettu)
- **`testMonetizedDebugUnitTest`:** **30 / 30 PASSED** (`0` epäonnistui, `0` virhettä, `0` ohitettu)

| Testiluokka | Testejä | Free | Monetized | Sisältö |
|---|---:|---|---|---|
| `AppConfigTest` | 4 | PASSED | PASSED | Billing- ja Play Games -tarkistusten erottaminen, SKU-validointi, demo-ostojen esto |
| `DatabaseMigrationTest` | 2 | PASSED | PASSED | `MIGRATION_1_2` & `MIGRATION_2_3`, TypeConverterit, SHA-256 token-hajautus |
| `DeepLinkCodecTest` | 3 | PASSED | PASSED | `https://pttgamedev.github.io/GGL/m/#d=...` & `ggl://open#d=...`, koko-/GPS-/määrärajat |
| `FreeReleaseConfigTest` | 1 | PASSED | PASSED | `REAL_MONEY_PURCHASES_ENABLED = false` tarkistus, inertti palautus, demo-ostojen esto |
| `GameRulesTest` | 14 | PASSED | PASSED | Pelitalous, päivärajat, lahja-/koruvaatimukset, streak, monotooninen Solo-ajastin, Mission Passed -kuvat & äänet |
| `PurchaseProcessorTest` | 6 | PASSED | PASSED | `PENDING` → `PURCHASED` → `REWARD_GRANTED` → `CONSUMPTION_PENDING` → `COMPLETED`, monikappaleostot, `MissingTarget` ilman väärää kulutusta, duplikaattisuojaus |

---

## 2. Instrumentoidut Android-testit (`CPH2747` — Android 17)

Suoritettu yhdistetyssä Android-laitteessa (`3B15CW00QFE00000`, `CPH2747`, Android 17):

- **`assembleFreeDebugAndroidTest` / `compileFreeDebugAndroidTestKotlin`:** **PASSED**
- **`GglDatabaseMigrationInstrumentedTest` (`MigrationTestHelper` + `3.json`):** **2 / 2 PASSED** (`0,158 s` yhdessä alla olevan kanssa)
  - `migrate1To3_preservesHistoricalMissionsAndFlowersWithDefaults`: **PASSED** (säilyttää tehtävät, GPS-koordinaatit, lahjamäärät ja asettaa `giftKind = 'FLOWER'`; Room v3 -skeematarkistus ok)
  - `migrate2To3_preservesPintsAndAddsPurchaseLedger`: **PASSED** (säilyttää PINT-lahjat ja luo `purchase_ledger`-taulun)
- **`GglPreferencesAndRulesInstrumentedTest`:** **2 / 2 PASSED**
  - `freeBuildApplicationStateAndLocalizationPersistOnDevice`: **PASSED** (varmistaa `REAL_MONEY_PURCHASES_ENABLED == false`, `billingController.isConnected == false` ja FI/EN-lokalisoinnin tallennuksen)
  - `atomicMissionCompletionAndDeepLinkValidationWorkOnRealRoomDb`: **PASSED** (varmistaa Room-tietokannassa atomisen `markCompletedIfPending`:n, syvälinkkikoodauksen ja Solo-ajastimen)
- **`GglFreeReleaseInstrumentedTest` (Compose / Espresso UI -testi):** **FAILED** laiteajossa
  - Syy: puhelimen näyttö oli lukittu (`mDreamingLockscreen=true`) ja Android 17:llä transitiivinen Espresso-kutsu aiheutti virheen `NoSuchMethodException: android.hardware.input.InputManager.getInstance []` (`androidx.test.espresso.Espresso.onIdle`). Käännös läpäisty (`PASSED`), mutta UI-interaktiotesti vaatii avatun näytön / Android 17 -yhteensopivan Espresso-julkaisun tai manuaalisen tarkistuksen ([MANUAL_DEVICE_TESTS.md](./MANUAL_DEVICE_TESTS.md)).

---

## 3. Android Lint (`lintFreeDebug` & `lintVitalFreeRelease`)

- **`lintFreeDebug`:** **0 Error-virhettä**, **105 Warning-huomautusta**.
- **`lintVitalFreeRelease`:** **PASSED** (`0` virhettä).
- Korjatut kooditason varoitukset `0`:aan: `IntentFilterUniqueDataAttributes` (2 → 0), `UseKtx` (5 → 0), `ModifierParameter` (1 → 0), `AppBundleLocaleChanges` (1 → 0).
- Jäljellä olevat 105 varoitusta jakautuvat seuraavasti:
  - `UnusedResources` (44): pääosin tarkoituksella säilytettyjä `monetized`-flavorin maksu-/euro-merkkijonoja sekä vaihtoehtoisia tekstivariantteja
  - `PluralsCandidate` (25): kielioppitarkistus `%d`-muuttujilla
  - `GradleDependency` (18) & `NewerVersionAvailable` (4) & `AndroidGradlePluginVersion` (1): versionhallintavihjeitä (nykyiset versiot pidetty yhteensopivuuden vuoksi)
  - `IconLocation` (8): JPEG/PNG-kuvia `drawable/`-kansiossa
  - `MonochromeLauncherIcon` (2) & `IconLauncherShape` (1) & `DataExtractionRules` (1) & `ObsoleteSdkInt` (1): ikoni- ja XML-suosituksia

---

## 4. Yhdistetyn manifestin tarkistus (`freeRelease` vs. `monetizedRelease`)

- **`freeRelease` (`app/build/intermediates/merged_manifest/freeRelease/processFreeReleaseMainManifest/AndroidManifest.xml`):**
  - `package="com.ggl.girlguylove"`, `android:versionCode="1"`
  - `com.android.vending.BILLING` -lupaa **EI OLE** (`0` Billing-lupaa, `0` `ProxyBillingActivity`-aktiviteettia).
  - App Links `pathPrefix` kavennettu polkuihin `/GGL/m` ja `/ggl/m`.
- **`monetizedRelease`:** sisältää odotetusti `<uses-permission android:name="com.android.vending.BILLING" />`, `InAppBillingService.BIND` ja `ProxyBillingActivity` -määritykset.

---

## 5. Käännetyt ja allekirjoitetut artefaktit (`free`)

| Artefakti | Koko nyt (Free v1.0.0) | Edellinen vertailu | Allekirjoitus / Tila |
|---|---:|---:|---|
| `app/build/outputs/apk/free/debug/app-free-debug.apk` | **82,14 MB** (`86 134 943` B) | 81,50 MB | **PASSED** (debug-allekirjoitettu, asennettu `CPH2747`:ään) |
| `app/build/outputs/apk/free/release/app-free-release.apk` | **63,93 MB** (`67 031 037` B) | 63,16 MB | **PASSED** (R8 + `isShrinkResources`, upload-avaimella allekirjoitettu) |
| `app/build/outputs/bundle/freeRelease/app-free-release.aab` (sekä `GoGetLove-v1.0.0-free-release.aab`) | **39,15 MB** (`41 056 224` B) | 38,55 MB | **PASSED** (`jarsigner -verify` läpäisty, allekirjoitettu upload-avaimella) |

*(Koon pieni ~0,6–0,75 MB kasvu edelliseen raporttiin johtuu yksinomaan lisätyistä 3 Mission Passed -grafiikasta `drawable-nodpi/` ja 2 ilotulitusääniefektistä `res/raw/`.)*

- **`compileMonetizedReleaseKotlin`:** **PASSED** (tuleva `monetized`-kokoonpano kääntyy itsenäisesti ilman virheitä).
