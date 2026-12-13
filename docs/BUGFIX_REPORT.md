# GGL: Go Get Love — Korjausraportti (`BUGFIX_REPORT.md`)

Tässä raportissa dokumentoidaan koodikatselmoinnissa löydetyt ja korjatut virheet ennen Google Play -julkaisua.

## 1. Kriittiset Play Billing -bugit (Vaihe 1)
1. **Billing-tila riippui Play Games -paikkamerkistä (`AppConfig.kt`):**
   - *Ongelma:* `isBillingConfigured()` tarkisti `!LEADERBOARD_GUY_ID.contains("REPLACE")`, mikä esti oikean Play Billingin, jos Play Games -tunnuksia ei ollut vielä liitetty, eikä erotellut SKU-kohtaista kelpoisuutta.
   - *Korjaus:* Eriytetty täysin itsenäisiksi tarkistuksiksi (`isBillingConfigured`, `isValidProductId`, `isPlayGamesConfigured`, `isLeaderboardConfigured`, `isAchievementConfigured`) sekä eläväksi `BillingClient`-tilaseurannaksi (`isConnected`, `availableProductIds`). Demokaupat estetty Release-versiossa (`allowDebugDemoPurchases`).
2. **Osto kulutettiin ennen palkinnon pysyvää tallennusta & puuttuva elinkaaripuskuri (`PlayBillingManager.kt`):**
   - *Ongelma:* `consumeAsync` kutsuttiin ennen palkinnon myöntämistä, tapahtumat välitettiin vain tilapäisellä `MutableSharedFlow`:lla (vailla takuuta katoamattomuudesta näytön kierrossa tai prosessin kaatuessa), `PENDING`-ostoja ei seurattu eikä katkenneita kulutuksia palautettu.
   - *Korjaus:* Luotu Room v3 `purchase_ledger` ja `PurchaseProcessor`-tilakone (`PENDING → PURCHASED → REWARD_GRANTED → CONSUMPTION_PENDING → COMPLETED`). Palkinto tallennetaan pysyvästi ennen Play-kulutusta, ja keskeneräiset tapahtumat palautetaan automaattisesti käynnistyksessä sekä reconnectin jälkeen. Tokenit säilötään SHA-256-tiivisteellä eikä raakoja tokeneita lokiteta.

## 2. Pelitalous, syvälinkit, Solo-ajastin & Play Games (Vaiheet 2–5)
3. **Tuplapainallusten ja ylivuotojen riski (`MissionDao.kt`, `GameRules.kt`, koordinatorit):**
   - *Ongelma:* Keikan kuittaus, kolikko-ostot ja koruostot saattoivat rinnakkaisilla napautuksilla suorittaa päivityksen kahdesti ennen tilapäivitystä; kokonaislukuyhteenlaskuissa ei ollut ylivuotosuojaa.
   - *Korjaus:* Lisätty atominen `MissionDao.markCompletedIfPending`, korutiinilukot (`Mutex`) kaikkiin taloustoimintoihin sekä `GameRules.safeAdd` / `safeMultiply` (estävät negatiiviset saldot ja `Int.MAX_VALUE`-ylivuodon).
4. **Puutteellinen syvälinkkien kenttävalidointi & rikki mennyt suhteellinen linkki (`DeepLinkCodec.kt`, `docs/m/index.html`):**
   - *Ongelma:* Vialliset GPS-koordinaatit (`lat > 90`), ylipitkät kentät tai virheellinen lahjamäärä pääsivät läpi ilman virheilmoitusta; `docs/m/index.html` ja `docs/ggl/m/index.html` osoittivat virheellisesti `./privacy.html`-polkuun (404).
   - *Korjaus:* Lisätty merkkijono- ja koordinaattirajavalidointi `validatePayload`:ssa, yli 8 Kt tokenien hylkäys ennen purkua, lokalisoitu virhe-toast virheellisille linkeille (`msg_invalid_deep_link`), sekä korjattu suhteelliset tietosuojapolut (`../privacy.html` & `../../privacy.html`) ja lisätty `er`/`ec`-korttien esikatselu.
5. **Solo-ajastin oli alttiina järjestelmäkellon muutoksille (`SoloMissionLockScreen.kt`, `Models.kt`, `GameRules.kt`):**
   - *Ongelma:* Ajastin nojasi pelkästään seinäkelloon (`System.currentTimeMillis()`), joten kellon siirtäminen saattoi päättää haasteen etuajassa tai venyttää sitä.
   - *Korjaus:* `ActiveSoloLock` tallentaa nyt `startedAtElapsedRealtimeMillis`-arvon ja `GameRules.remainingLockSeconds` käyttää monotoonista `SystemClock.elapsedRealtime()`-erotusta (turvallisella rajatulla seinäkellovarmistuksella uudelleenkäynnistyksen varalta).
6. **Play Games -saavutusten ID-tarkistus & pilvitallennuksen kilpailutilanne (`PlayGamesManager.kt`):**
   - *Ongelma:* Saavutukset kutsuivat `isLeaderboardConfigured`:a, ja pilvisynkkaus luki paikallisen tilan ennen `updateProgress`-lohkoa.
   - *Korjaus:* Eriytetty `AppConfig.isAchievementConfigured` ja suoritettu `GameRules.mergeProgress` suoraan atomisen `prefsRepo.updateProgress`-muunnoksen sisällä.

## 3. Arkkitehtuuri, suorituskyky, ääni & tietokanta (Vaiheet 6–9)
7. **Tuotannon destruktiivinen tietokantamigraatio (`GglDatabase.kt`):**
   - *Ongelma:* `fallbackToDestructiveMigration(true)` olisi voinut tyhjentää käyttäjän tietokannan versiomuutoksissa.
   - *Korjaus:* Poistettu ja korvattu eksplisiittisillä migraatioilla `MIGRATION_1_2` ja `MIGRATION_2_3`.
8. **Activity-vuotoriski & pääsäikeen levy-I/O (`GglViewModel.kt`, `VicePopComponents.kt`, `FlowersScreen.kt`):**
   - *Ongelma:* `ViewModel` piti Activity-tarjoajalambdaa suoraan ja profiilikuvien bittikartat dekoodattiin pääsäikeessä.
   - *Korjaus:* Käytössä `WeakReference<Activity>` ja asynkroninen `produceState` + `Dispatchers.IO` kuvien lataukseen.
9. **Puuttunut AudioFocus & kuulokkeiden irrotus (`GglSoundManager.kt`):**
   - *Ongelma:* Radio ei pysähtynyt puhelun saapuessa eikä Bluetooth-kuulokkeiden irrotessa.
   - *Korjaus:* Lisätty `AudioFocusRequest`, transientti pysäytys/palautus, vaimennus (*duck*) sekä `ACTION_AUDIO_BECOMING_NOISY`-vastaanotin ja `playerLock`-synkronointi.
10. **Koodiin kovakoodatut UI-merkkijonot:**
    - *Korjaus:* Korvattu `"OK"`, `" pv"`, ja `.replace("+1 ❤️", "+1 💰")` -viritykset lokalisoiduilla resursseilla (`btn_ok`, `unit_days_short`, `solo_lock_complete_currency_btn`, `solo_lock_abandon_currency_btn`, `msg_billing_*`).
