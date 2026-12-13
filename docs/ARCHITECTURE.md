# GGL: Go Get Love — Arkkitehtuuri

## 1. Yleisrakenne ja tietovirta
Sovellus noudattaa yksisuuntaista tietovirtaa (*Single Source of Truth*):
- **Pysyvä tila:**
  - `PreferencesRepository` (Jetpack DataStore + `kotlinx.serialization`) säilyttää pelaajan profiilin, kolikot (`currencyBalance`), suhteet (`relationships`), streakin aikaleimat, lukitun Solo-haasteen (`activeSoloLock`) sekä avatut saavutukset.
  - `GglDatabase` (Room v3, skeema viety hakemistoon `app/schemas/`) säilyttää taulut:
    - `missions` (`MissionEntity`) — keikat ja atomiset tilasiirtymät (`markCompletedIfPending`)
    - `flowers` (`FlowerRecordEntity`) — lähetettyjen ja vastaanotettujen digilahjojen historia
    - `purchase_ledger` (`PurchaseLedgerEntity`) — idempotentti ostokirjanpitopöytäkirja (säilytetty tulevaa maksuversiota varten)
- **Julkinen UI-tila:** `GglViewModel` yhdistää DataStore-, Room- ja reaktiivisen `AppBillingController`-tilan muuttumattomaksi `StateFlow<GglUiState>`-tilaksi (`SharingStarted.WhileSubscribed(5_000)`).

## 2. Jakeluvariantit ja maksueristys (`free` vs. `monetized`)
`app/build.gradle.kts` määrittelee `flavorDimensions += "distribution"`:
- **`free` (oletus julkaisuun 1.0.0):**
  - `BuildConfig.REAL_MONEY_PURCHASES_ENABLED = false`
  - Ei sisällä `com.android.billingclient:billing-ktx`-riippuvuutta eikä `com.android.vending.BILLING`-lupaa.
  - `BillingControllerFactory` luo täysin passiivisen `DisabledBillingManager`-toteutuksen (`app/src/free/`).
  - Kaikki oikean rahan ostonapit, eurohinnat, 5 € tukikortti ja Billing-virheilmoitukset on kätketty UI:sta.
- **`monetized` (säilytetty tulevaan päivitykseen):**
  - `BuildConfig.REAL_MONEY_PURCHASES_ENABLED = true`
  - Sisältää `monetizedImplementation("com.android.billingclient:billing-ktx:8.0.0")` ja `PlayBillingManager`-toteutuksen (`app/src/monetized/`).

## 3. Modulaariset koordinaattorit (`ui/feature/`)
`GglViewModel` toimii kevyenä julkisivuna (`WeakReference<Activity>` ilman Activity-vuotoja) kuuden koordinaattorin edessä:
- `MissionCoordinator` — kumppanikeikkojen lähetys, GPS-sädetarkistus, Mutex + atomisen DB-tilasiirtymän varmistama kuittaus (`+1 ❤️` / uskollisuusbonus) sekä moodikohtainen juhlagrafiikka & ääniefekti.
- `SoloMissionCoordinator` — Solo- ja treenihaasteiden luonti, monotoonisen ajastinlukituksen aloitus (`SystemClock.elapsedRealtime()`) ja keskeytys/suoritus.
- `RelationshipCoordinator` — suhteiden luonti ja kutsulinkit, profiilikuvien kutistus & I/O-tallennus, piilotus, uudelleennimeäminen, 48 h harkinta-ajalla suojattu poisto sekä streakin kolikkopalautus (`50 💰`).
- `ShopCoordinator` — kolikkopohjaiset lahja- ja koruostot (`Mutex`), ja tulevan maksuversion Billing-käynnistykset (`AppConfig.isRealMoneyMonetizationEnabled()`-suojalla).
- `RadioCoordinator` — Vice Radion kanavavaihto, äänenvoimakkuus ja *Radio DJ* -saavutuksen seuranta.
- `ProfileCoordinator` — käyttöönotto, kieli- ja teema-asetukset, saavutusten evaluointi sekä Play Games -liigojen, saavutusten ja pilvitallennuksen synkkaus.

## 4. Tietokantamigraatiot (`GglDatabase`)
- Tuotannossa ei käytetä destruktiivista migraatiota.
- `MIGRATION_1_2`: lisää `giftKind TEXT NOT NULL DEFAULT 'FLOWER'` -sarakkeen `flowers`-tauluun.
- `MIGRATION_2_3`: luo `purchase_ledger`-taulun olemassa olevien käyttäjien keikkoja, kukkia, suhteita tai pisteitä hävittämättä.

## 5. Ääniarkkitehtuuri (`GglSoundManager`)
- Käyttää `AudioFocusRequest` + `OnAudioFocusChangeListener`-kuuntelijaa (tauottaa puhelun ajaksi ja jatkaa `AUDIOFOCUS_GAIN`:ssa, vaimentaa navigaatioilmoitusten sekä juhlaääniefektien ajaksi).
- Rekisteröi `AudioManager.ACTION_AUDIO_BECOMING_NOISY` -vastaanottimen Bluetooth- ja langallisten kuulokkeiden irrotuksen varalle.
- Toistaa moodikohtaiset ilotulitusäänet (`sfx_mission_passed_lyria.ogg`, `sfx_mission_passed_fanfare.ogg`) ja vaimentaa radion hetkellisesti 25 %:iin soiton ajaksi.
