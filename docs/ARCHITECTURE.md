# GGL: Go Get Love — Arkkitehtuuri

## 1. Yleisrakenne ja tietovirta
Sovellus noudattaa yksisuuntaista tietovirtaa (*Single Source of Truth*):
- **Pysyvä tila:**
  - `PreferencesRepository` (Jetpack DataStore + `kotlinx.serialization`) säilyttää pelaajan profiilin, kolikot (`currencyBalance`), suhteet (`relationships`), streakin aikaleimat, lukitun Solo-haasteen (`activeSoloLock`) sekä avatut saavutukset.
  - `GglDatabase` (Room v3, skeema viety hakemistoon `app/schemas/`) säilyttää taulut:
    - `missions` (`MissionEntity`) — keikat ja atomiset tilasiirtymät (`markCompletedIfPending`)
    - `flowers` (`FlowerRecordEntity`) — lähetettyjen ja vastaanotettujen digilahjojen historia
    - `purchase_ledger` (`PurchaseLedgerEntity`) — idempotentti Google Play Billing -kirjanpitopöytäkirja
- **Julkinen UI-tila:** `GglViewModel` yhdistää DataStore- ja Room-virrat yhdeksi muuttumattomaksi `StateFlow<GglUiState>`-tilaksi (`SharingStarted.WhileSubscribed(5_000)`). Compose-näkymät keräävät tilan elinkaari-tietoisesti (`collectAsStateWithLifecycle`) eivätkä sisällä liiketoimintalogiikkaa.

## 2. Modulaariset koordinaattorit (`ui/feature/`)
Monoliittinen `GglViewModel` on jaettu kuuteen vastuualueeltaan rajattuun koordinaattoriin, joiden edessä `GglViewModel` toimii kevyenä ViewModel-julkisivuna (`WeakReference<Activity>` ilman Activity-vuotoja):
- `MissionCoordinator` — kumppanikeikkojen lähetys, GPS-sädetarkistus, Mutex + atomisen DB-tilasiirtymän varmistama keikan kuittaus (`+1 ❤️` / uskollisuusbonus).
- `SoloMissionCoordinator` — Solo- ja treenihaasteiden luonti, monotoonisen ajastinlukituksen aloitus (`SystemClock.elapsedRealtime()`) ja keskeytys/suoritus.
- `RelationshipCoordinator` — suhteiden luonti ja kutsulinkit, profiilikuvien kutistus & I/O-tallennus, piilotus, uudelleennimeäminen, 48 h harkinta-ajalla suojattu poisto sekä streakin kolikkopalautus.
- `ShopCoordinator` — kolikkopohjaiset lahja- ja koruostot (suojattu `Mutex`-lukolla), Play Billing -ostovirtojen käynnistys ja `PurchaseProcessor`-palautteiden esittäminen.
- `RadioCoordinator` — Vice Radion kanavavaihto, äänenvoimakkuus ja *Radio DJ* -saavutuksen seuranta.
- `ProfileCoordinator` — käyttöönotto, kieli- ja teema-asetukset, saavutusten evaluointi sekä Play Games -liigojen, saavutusten ja pilvitallennuksen synkkaus.

## 3. Idempotentti Play Billing -putki (`PurchaseProcessor` & `PlayBillingManager`)
- **Konfiguraation eriyttäminen (`AppConfig.kt`):** Google Play Billingin kelpoisuus (`isBillingConfigured`, `isValidProductId`) on täysin erillinen Google Play Games -tunnuksista. Oikea ostovalmius määräytyy `BillingClient`-yhteyden ja haettujen SKU-tietojen perusteella (`isConnected`, `availableProductIds`). Demokaupat ovat mahdollisia vain Debug-käännöksessä erikseen kytkettynä (`allowDebugDemoPurchases`), ja Release estää ne aina.
- **Ostotapahtuman elinkaari (`PurchaseProcessor.kt` + Room `purchase_ledger`):**
  1. `PENDING` → kirjataan `PENDING`-tilaan; palkintoa ei myönnetä ennen hyväksyntää.
  2. `PURCHASED` → validoidaan SKU, määrä ja `orderId` + tokenin SHA-256-tiiviste (`rawToken` ei koskaan kirjaudu lokiin).
  3. Palkinto lisätään pysyvästi `RewardGranter`:n (`GglApplication`) kautta **ennen** Play-kulutusta ja tilaksi päivitetään `REWARD_GRANTED`.
  4. Tila siirretään `CONSUMPTION_PENDING` → kutsutaan `BillingGateway.consumePurchase()`. Onnistuessa tilaksi `COMPLETED`.
  5. Jos sovellus sulkeutuu tai verkko katkeaa ennen kulutuksen vahvistusta, käynnistyksen ja reconnectin yhteydessä ajettava `syncAndRecoverActivePurchases()` viimeistelee kulutuksen myöntämättä palkintoa toistamiseen.
- **Turvallisuusrajoitus:** Koska sovelluksella ei ole omaa taustapalvelinta, ostojen varmennus on asiakaspuolen (`client-side` Play Billing SDK + Room-pääkirja) tasoista eikä vastaa palvelinpohjaista Play Developer API -allekirjoitustarkistusta.

## 4. Tietokantamigraatiot (`GglDatabase`)
- Tuotannossa ei käytetä destruktiivista migraatiota.
- `MIGRATION_1_2`: lisää `giftKind TEXT NOT NULL DEFAULT 'FLOWER'` -sarakkeen `flowers`-tauluun.
- `MIGRATION_2_3`: luo `purchase_ledger`-taulun olemassa olevien käyttäjien keikkoja, kukkia, suhteita tai pisteitä hävittämättä.

## 5. Ääniarkkitehtuuri (`GglSoundManager`)
- Käyttää `AudioFocusRequest` + `OnAudioFocusChangeListener`-kuuntelijaa (tauottaa puhelun ajaksi ja jatkaa automaattisesti `AUDIOFOCUS_GAIN`:ssa, vaimentaa navigaatioilmoitusten ajaksi).
- Rekisteröi `AudioManager.ACTION_AUDIO_BECOMING_NOISY` -vastaanottimen Bluetooth- ja langallisten kuulokkeiden irrotuksen varalle.
- Synkronoi `MediaPlayer`-siirtymät `playerLock`-lukolla estäen päällekkäiset radiotoistimet ja muistivuodot.
