# GGL: Go Get Love — Korjausraportti (`BUGFIX_REPORT.md`)

Tässä raportissa dokumentoidaan vahvistetut ongelmat sekä aiemmat ja nyt 1.0.0 Free -julkaisua varten tehdyt korjaukset.

---

## Osa A: Aiemmin toteutetut tuotantokorjaukset
1. **Billing-konfiguraation eriyttäminen Play Gamesista (`AppConfig.kt`):** Poistettu virheellinen riippuvuus `LEADERBOARD_GUY_ID`-paikkamerkistä.
2. **Idempotentti ostokirjanpito (`PurchaseProcessor.kt`, `PurchaseLedgerEntity.kt`):** Palkinnot kirjataan ennen kulutusta Room v3 `purchase_ledger` -tauluun, `PENDING`-ostot eivät anna palkintoja, ja täysiä ostotokeneita ei lokiteta.
3. **Destruktiivisen Room-migraation poisto (`GglDatabase.kt`):** Korvattu eksplisiittisillä migraatioilla `MIGRATION_1_2` ja `MIGRATION_2_3`.
4. **Tuplakuittaukset ja ylivuoto (`MissionDao.kt`, `GameRules.kt`, koordinaattorit):** Atominen `markCompletedIfPending`, `Mutex`-lukot ja `safeAdd`/`safeMultiply`.
5. **Syvälinkkien validointi ja HTML-linkit (`DeepLinkCodec.kt`, `docs/*.html`):** Payload-kokoraja, GPS-rajojen tarkistus ja suhteellisten tietosuojalinkkien korjaus.
6. **Monotooninen Solo-ajastin (`Models.kt`, `GameRules.kt`, `SoloMissionLockScreen.kt`):** `SystemClock.elapsedRealtime()`-pohjainen lukko kestää kellon siirrot ja kierron.
7. **Play Games -saavutukset & pilvisynkkaus (`PlayGamesManager.kt`):** Eriytetty `isAchievementConfigured` ja suoritettu `mergeProgress` atomisen `updateProgress`-lohkon sisällä.
8. **Äänenhallinta & suorituskyky (`GglSoundManager.kt`, `VicePopComponents.kt`, `FlowersScreen.kt`):** `AudioFocusRequest`, kuulokkeiden irrotuksen käsittely, `WeakReference<Activity>` ja kuvien dekoodaus `Dispatchers.IO`:lla.
9. **AAB-kielipilkkominen (`app/build.gradle.kts`):** `bundle { language { enableSplit = false } }` varmistaa FI+EN-resurssien säilymisen.
10. **Mission Passed -juhlakokemus (`DialogsAndOverlays.kt`, `GglSoundManager.kt`):** Moodikohtaiset kuvat, molemmat ilotulitusäänet sekä animoitu Canvas-ilotulitus.

---

## Osa B: Nyt 1.0.0 Free -julkaisua varten tehdyt korjaukset
11. **Keskitetty julkaisukytkin ja maksuriippuvuuden eristys (`app/build.gradle.kts`, `DisabledBillingManager.kt`):**
    - *Ongelma:* Maksukirjasto `billing-ktx:8.0.0`, `com.android.vending.BILLING`-lupa, `PlayBillingManager.startConnection()` sekä euromaksupainikkeet olivat aina aktiivisia ilman kauppiastiliä.
    - *Korjaus:* Lisätty `distribution`-flavorit `free` (`REAL_MONEY_PURCHASES_ENABLED = false`, `billing-ktx` jätetty kokonaan pois) ja `monetized` (`REAL_MONEY_PURCHASES_ENABLED = true`). Luotu passiivinen `DisabledBillingManager` ja ehdollinen alustus `GglApplication.kt`:ssa.
12. **Kaikkien eurohintojen ja ostokehotteiden poisto ilmaisesta UI:sta (`SettingsScreen.kt`, `DialogsAndOverlays.kt`, `ShopCoordinator.kt`, `strings.xml`):**
    - *Korjaus:* Piilotettu 5 € *Tue kehitystä* -kortti Asetuksista ja 1 € kolikkopaketit `InsufficientCoinsDialog`:sta; päivitetty riittämättömien kolikoiden dialogi, kukkien/tuoppien pyyntöviestit (`*_free`) ja `intro_tip_1` pelin sisäiseen kolikkotalouteen sopiviksi sekä päivitetty `docs/privacy.html`.
13. **Tulevan maksuversion luotettavuuskorjaukset (Vaihe 14, eristetty `monetized`-flavoriin):**
    - *Streak-palautuksen kohdehäviö (`GglApplication.kt`, `PurchaseProcessor.kt`):* Poistettu vaarallinen `?: p.activeRelationship()`-varapolku `STREAK_RESTORE`-toimituksesta ja otettu käyttöön eksplisiittinen `RewardDeliveryResult` (`Granted`, `AlreadyGranted`, `MissingTarget`, `NeedsUserResolution`, `RetryableFailure`) sekä oma `redeemedBillingOrderIds`-deduplikointi (`Models.kt`).
    - *Reaktiivinen laskutustila & kontekstin säilytys (`GglViewModel.kt`, `PlayBillingManager.kt`):* Korvattu `billing.isConnected.value` reaktiivisella `combine(...)`-virralla, tallennettu SKU-kohtaiset kohdetiedot `SharedPreferences`:iin prosessikuoleman varalle, rajoitettu uudelleenyhdistäminen (max 5) ja haettu lokalisoidut Play-hinnat (`formattedPrices`).
14. **Syvälinkkipolun kavennus & Android Lint -siistiminen (`AndroidManifest.xml`, Kotlin-lähdekoodi):**
    - *Korjaus:* Jaettu `<data>`-tagit yksittäisiin attribuutteihin (`IntentFilterUniqueDataAttributes` 2 → 0), kavennettu `pathPrefix` arvoihin `/GGL/m` ja `/ggl/m` (jotta `/GGL/privacy.html` aukeaa selaimessa), korjattu `UseKtx` (5 → 0), `ModifierParameter` (1 → 0) sekä `Icons.AutoMirrored.Filled.Send`, ja lisätty `ANIMATOR_DURATION_SCALE`-tuki ilotulitusanimaatiolle.
