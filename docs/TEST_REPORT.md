# GGL – Go Get Love: Testaus- ja build-raportti

Päivämäärä: 2026-12-13  
Kehityshaara: `fix/production-readiness`

---

## 1. Suoritetut komennot (viimeisimmän koodimuokkauksen jälkeen)

```powershell
$env:JAVA_HOME = "C:\Users\PauliTakanen\AppData\Local\Android\jdk-21"
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleRelease bundleRelease --no-daemon
```

- **Tulos:** `BUILD SUCCESSFUL in 2m 26s` (paluukoodi `0`, 114 Gradle-taskia: 81 suoritettu, 33 `UP-TO-DATE`).
- **`clean` + alkutarkistus (aiempi ajo ennen viimeisiä korjauksia):** `.\gradlew.bat clean testDebugUnitTest lintDebug --no-daemon` paljasti kolme kääntövirhettä (`DeepLinkCodec.kt`, `VicePopComponents.kt`, `FlowersScreen.kt`), jotka korjattiin ennen yllä olevaa täyttä ajoa.

---

## 2. Yksikkötestien tulokset (`testDebugUnitTest`)

Yhteensä **26 yksikkötestiä** viidessä testiluokassa — **26 läpäisty, 0 epäonnistui, 0 virhettä, 0 ohitettu**.

| Testiluokka | Testejä | Läpäisty | Ohitettu | Epäonnistui | Virheitä | Kesto |
|---|---:|---:|---:|---:|---:|---:|
| `com.ggl.girlguylove.AppConfigTest` | 4 | 4 | 0 | 0 | 0 | 0,036 s |
| `com.ggl.girlguylove.DatabaseMigrationTest` | 2 | 2 | 0 | 0 | 0 | 0,011 s |
| `com.ggl.girlguylove.DeepLinkCodecTest` | 3 | 3 | 0 | 0 | 0 | 0,079 s |
| `com.ggl.girlguylove.GameRulesTest` | 13 | 13 | 0 | 0 | 0 | 0,023 s |
| `com.ggl.girlguylove.PurchaseProcessorTest` | 4 | 4 | 0 | 0 | 0 | 0,113 s |
| **Yhteensä** | **26** | **26** | **0** | **0** | **0** | **0,262 s** |

### Testatut osa-alueet
- **Laskutuskonfiguraatio (`AppConfigTest`):** Play Billingin ja Play Gamesin riippumattomuus, tuote-ID:n validointi ja demo-ostojen esto release-buildeissa.
- **Ostotapahtumien elinkaari (`PurchaseProcessorTest`):** `PENDING`-ostot (ei palkintoa), idempotentti palkinnon myöntö ennen kulutusta (`PURCHASED` -> `REWARD_GRANTED` -> `CONSUMPTION_PENDING` -> `COMPLETED`), keskeytyneiden kulutusten palautus (`syncAndRecoverActivePurchases`) ilman tuplapalkintoja sekä tuplaostojen esto (`InMemoryPurchaseLedgerStore` + `FakeBillingGateway`).
- **Tietokantamigraatiot (`DatabaseMigrationTest`):** Room v1->v2 (`MIGRATION_1_2`) ja v2->v3 (`MIGRATION_2_3`) -migraatiologiikan ja v3-skeematiedoston (`app/schemas/com.ggl.girlguylove.data.local.GglDatabase/3.json`, 7 184 tavua) tarkistus.
- **Syvälinkit (`DeepLinkCodecTest`):** `https://pttgamedev.github.io/GGL/m/#d=...` ja `ggl://open#d=...` serialisointi, kohtuuttoman suurten / virheellisten syvälinkkien torjunta, GPS-koordinaattien ja lahjamäärien rajatarkistus.
- **Pelitalous ja ajastin (`GameRulesTest`):** Päivärajat, sydän- ja kolikkopalkinnot, lahja- ja koruvaatimukset, streak-laskenta ja -palautus, `safeAdd`/`safeMultiply`-ylivuotosuojaus, monotooninen solo-ajastin (`elapsedRealtime`) ja pilvitallennuksen konfliktinratkaisu.

---

## 3. Lint- ja kääntötulokset

- **`lintDebug`:** `0` Error-tason virhettä, `105` Warning-huomautusta.
  - `AppBundleLocaleChanges`-varoitus korjattiin lisäämällä `app/build.gradle.kts`-tiedostoon `bundle { language { enableSplit = false } }` (`0` jäljellä olevaa `AppBundleLocaleChanges`-varoitusta), jotta suomen- ja englanninkieliset tekstit säilyvät Play-jakelun AAB-paketissa.
  - Käännöksen Kotlin-varoitukset ovat olemassa olevia deprecation-ilmoituksia (`Icons.Filled.Send`, MapLibre `MarkerOptions`), eivät uusia kääntövirheitä.
- **`lintVitalRelease`:** Läpäisty osana `assembleRelease` / `bundleRelease` -ajoa ilman virheitä.

---

## 4. Build-tulokset ja tiedostokoot

| Artefakti | Tehtävä | Koko | Tila |
|---|---|---:|---|
| `app/build/outputs/apk/debug/app-debug.apk` | `assembleDebug` | 81,50 MB (85 457 605 B) | Rakennettu onnistuneesti |
| `app/build/outputs/apk/release/app-release-unsigned.apk` | `assembleRelease` (R8 + `isShrinkResources`) | 63,16 MB (66 227 061 B) | Rakennettu onnistuneesti (allekirjoittamaton ilman `GGL_KEYSTORE_*`-muuttujia) |
| `app/build/outputs/bundle/release/app-release.aab` | `bundleRelease` (R8 + `isShrinkResources`) | 38,55 MB (40 419 507 B) | Rakennettu onnistuneesti (Google Play -latausta varten allekirjoitettava julkaisuavaimella) |

- **Äänivarat (`app/src/main/res/raw`):** 23 tiedostoa, yhteensä `16,30 MB` (suurimmat: `radio_afterhours_club.ogg` 1,20 MB, `radio_iron_pump.ogg` 1,07 MB, `radio_tropic_dub.ogg` 0,97 MB). Alkuperäisiä tiedostoja ei pakattu uudelleen tuhoavasti.

---

## 5. Verifioimattomat kohteet ja testausrajoitteet

1. **Instrumentoidut Android-testit (`connectedDebugAndroidTest`):** Hakemistoa `app/src/androidTest` ei ole projektissa eikä laitteella ajettuja UI-/Room-laitetestejä suoritettu tässä ajossa.
2. **Oikeat Google Play Billing -ostot ja Play Games -palvelut:** Yksikkötestit käyttävät `FakeBillingGateway`-toteutusta; oikeaa maksuputkea ja Play Games -pilvitallennusta ei voi vahvistaa ennen kuin allekirjoitettu `.aab` ladataan Google Play Consolen sisäiseen testaukseen (Internal Testing) ja tuote-ID:t + Play Games -tunnukset on määritetty.
3. **Android App Links (`assetlinks.json`):** Vaatii Google Play App Signing -palvelun oikean SHA-256-sormenjäljen lisäämisen tiedostoon `docs/.well-known/assetlinks.json` ennen verkkotunnuksen automaattista linkkivahvistusta.
