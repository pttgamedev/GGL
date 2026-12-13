# GGL: Go Get Love (`ggl-android`)

**Leonida Tropical Twilight + Vice Street Pop** -henkinen Android-sovellus (Kotlin, Jetpack Compose, Material 3, Room, DataStore & Google Play Games Services v2), jossa ystäväparit, kumppanit, kaveriporukat ja perheet voivat jakaa keikkoja WhatsApp-/SMS-linkeillä, tägätä paikallisia GPS-kohteita, seurata suhteen streakeja, kuunnella 18 FM-radiokanavaa ja kasvattaa omaa kehitystään ajastinlukituilla Solo-keikoilla.

> **Julkaisu 1.0.0 (Free Release):** Ensimmäinen julkinen versio (`free`-flavor, `REAL_MONEY_PURCHASES_ENABLED = false`) on täysin maksuton eikä sisällä oikean rahan maksuja tai `com.android.vending.BILLING`-lupaa. Koko tuleva Play Billing -toteutus säilyy koodipohjassa eristettynä `monetized`-flavoriin ([ENABLE_MONETIZATION.md](docs/ENABLE_MONETIZATION.md)).

---

## Pelimuodot (6 tilaa)
Pääroolit **Girl** ja **Guy** valitaan alussa, ja neljä lisämoodia voidaan aktivoida Profiili-asetuksista:
1. **Girl** (*Vice Pink*) – antaa keikkoja, vahvistaa suoritukset ja vastaanottaa ekodigikukkia & koruja.
2. **Guy** (*Vice Sky Blue*) – suorittaa keikkoja, ansaitsee kolikoita Solo-keikoista ja ostaa ekodigikukkia & koruja.
3. **Single** (*Neon Sunset*, opt-in) – puhtaasti itsensä kehittämisen Solo-haasteet.
4. **Gay** (*Vice Duo*, opt-in) – kumpikin pelaaja voi toimia antajana tai suorittajana; valittava teema.
5. **Bromance** (*Vice Amber*, opt-in) – fyysiset jumppahaasteet, treenikello ja krapulattomat digituopit.
6. **Perhe (`Vanhempi–Nuori 13+` & `Varavanhempi`)** (*opt-in*) – kotitöitä, asiointia ja kiitoksia vanhempi–nuori (13+) tai varaisä/varaäiti-suhteessa.

## Keskeiset ominaisuudet
- **6-välilehden käyttöliittymä:** `Intro → Suhde [🚩 Keikat | 💐 Lahjat/🍻 Tuopit] → Kehitys → Radio → Liiga → Profiili`.
- **Suhteiden hallinta:** Pyyhkäistävä suhdekortti profiilikuvalla (`PickVisualMedia`), uudelleennimeäminen, suhteen piilotus, partnerin vahvistuksen + 48 tunnin harkinta-ajan vaativa poisto, **48 h streak** (+ 50 💰 streakin kolikkopalautus) ja **Uskollisuusbonus** (+1 ❤️ joka 3. keikka, kun pelaajalla on täsmälleen yksi Girl/Guy-suhde).
- **Kolikkopohjainen virtuaalitalous (`💰 → ❤️`):**
  - Jokainen **Solo-keikka** palkitsee **+1 💰** valuutalla.
  - **10 💰 = 1 ekodigikukka tai -tuoppi (+1 ❤️)** molemmille; lahjakauppa avautuu **5 keikan** jälkeen; max **3 suoritettua keikkaa / pv / moodi** ja **3 lahjaostoa / pv**.
  - Kaikki kaupat käydään pelissä ansaituilla kolikoilla; jos kolikot eivät riitä, `InsufficientCoinsDialog` ohjaa tienaamaan lisää Solo-keikkoja suorittamalla.
- **Parisuhdekorut:** *Kaulakoru* (30 pv streak, 250 💰), *Kultainen sormus* (60 pv, 500 💰) ja *Iso timanttisormus* (90 pv, 1000 💰).
- **Mission Passed -juhlanäkymä:** Moodikohtaiset juhlagrafiikat (3 kuvaa; Perhe ja Bromance eivät käytä pariskuntakuvaa), 2 stereoilotulitusääniefektiä sekä Compose Canvas -ilotulitusanimaatio (`ANIMATOR_DURATION_SCALE` -tuella).
- **Solo-keikan monotooninen ajastinlukitus:** Lukitsee sovelluksen sisäisesti suorituksen ajaksi `SystemClock.elapsedRealtime()`-ajastimella (kestää kierron, taustalla käynnin, prosessin uudelleenkäynnistyksen ja kellonajan muutokset).
- **Paikallinen GPS-tägäys & haku:** Kokonäytön kartta (`MapLibre`) hakee oletuksena käyttäjän nykyisestä kaupungista ja maasta (50–300 m hyväksymissäde).
- **Vice Radio — 18 FM-kanavaa + OFF:** Jatkuvat OGG-radiokanavat AudioFocus- ja Bluetooth-/kuuloketunnistuksella.
- **Google Play Liigat (6 kpl) & 31 saavutusta:** Jokaiselle moodille oma Leaderboard, 31 saavutusta arvonimineen (`Neon Spark` → `Leonida Legend`) sekä Play Saved Games -pilvisynkkaus (toimii täysin myös ilman Play Games -kirjautumista).
- **Ei omia palvelimia:** Jaetut keikat, kutsut ja lahjat kulkevat URL-fragmentissa (`https://pttgamedev.github.io/GGL/m/#d=...` ja `ggl://open#d=...`).

## Käyttöönotto kehitysympäristössä
1. Avaa projekti Android Studiossa (JDK 21, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`).
2. Oletusvariantti maksuttomaan julkaisuun on `freeDebug` / `freeRelease` (`bundleFreeRelease`).
3. Tarkista tarkemmat oppaat ja dokumentit hakemistosta `docs/`:
   - [ARCHITECTURE.md](docs/ARCHITECTURE.md)
   - [PLAY_CONSOLE_SETUP.md](docs/PLAY_CONSOLE_SETUP.md)
   - [RELEASE_CHECKLIST.md](docs/RELEASE_CHECKLIST.md)
   - [BUGFIX_REPORT.md](docs/BUGFIX_REPORT.md)
   - [TEST_REPORT.md](docs/TEST_REPORT.md)
   - [ENABLE_MONETIZATION.md](docs/ENABLE_MONETIZATION.md)
   - [MANUAL_DEVICE_TESTS.md](docs/MANUAL_DEVICE_TESTS.md)
   - [BILLING_TEST_PLAN.md](docs/BILLING_TEST_PLAN.md)
   - [KNOWN_LIMITATIONS.md](docs/KNOWN_LIMITATIONS.md)
