# GGL: Go Get Love (`ggl-android`)

[English](#english) · [Suomi](#suomi)

---

## English

A **Leonida Tropical Twilight + Vice Street Pop** Android application (Kotlin, Jetpack Compose, Material 3, Room, DataStore & Google Play Games Services v2) where partners, friends, and families can share missions via WhatsApp/SMS deep links, tag local GPS targets, track relationship streaks, listen to 18 built-in FM radio stations, and build self-improvement habits through timer-locked Solo missions — **with zero tracking or custom servers**.

> **Release 1.0.0 (Free Release):** The first public release (`free` flavor, `REAL_MONEY_PURCHASES_ENABLED = false`) is completely free to use and does not contain real-money purchases or the `com.android.vending.BILLING` permission. The future Play Billing implementation remains isolated in the `monetized` flavor ([ENABLE_MONETIZATION.md](docs/ENABLE_MONETIZATION.md)).

### Game Modes (6 Modes)
The core roles **Girl** and **Guy** are chosen at onboarding, and four additional modes can be enabled in Profile settings:
1. **Girl** (*Vice Pink*) – creates missions, confirms completions, and receives eco digital flowers & jewelry.
2. **Guy** (*Vice Sky Blue*) – completes missions, earns coins from Solo missions, and sends eco digital flowers & jewelry.
3. **Single** (*Neon Sunset*, opt-in) – self-improvement Solo challenges.
4. **Gay** (*Vice Duo*, opt-in) – either player can act as giver or doer with a selectable theme.
5. **Bromance** (*Vice Amber*, opt-in) – workout challenges, exercise timer, and hangover-free digital pints.
6. **Family (`Parent–Teen 13+` & `Stepdad/Mom`)** (*opt-in*) – household chores, errands, and appreciation inside parent–teen (13+) or step-parent bonds.

### Key Features
- **6-Tab Navigation:** `Intro → Bond [🚩 Missions | 💐 Gifts/🍻 Pints] → Self → Radio → League → Profile`.
- **Private Relationship Management:** Swipeable bond card with custom profile photo (`PickVisualMedia`), renaming, hiding, deletion requiring partner confirmation + 48-hour cooldown, **48 h streak** (+ 50 💰 coin streak restore), and **Loyalty Bonus** (+1 ❤️ every 3rd mission when the player has exactly one Girl/Guy bond).
- **Coin-Based Virtual Economy (`💰 → ❤️`):**
  - Every **Solo mission** rewards **+1 💰**.
  - **10 💰 = 1 eco digital flower or pint (+1 ❤️)** for both sides; the gift shop unlocks after **5 missions**; limits are **3 completed missions / day / mode** and **3 gift purchases / day**.
  - All gifts are purchased exclusively with coins earned in gameplay; if coins run low, `InsufficientCoinsDialog` guides players to earn more by completing Solo missions.
- **Milestone Jewelry:** *Necklace* (30-day streak, 250 💰), *Gold Ring* (60 days, 500 💰), and *Big Diamond Ring* (90 days, 1000 💰).
- **Mission Passed Celebration:** Mode-specific celebration artwork (3 illustrations; Family and Bromance do not show the couple illustration), 2 stereo fireworks sound effects, and a Compose Canvas fireworks overlay (respecting `ANIMATOR_DURATION_SCALE`).
- **Monotonic Solo Mission Lock:** Locks the app UI during the challenge timer using `SystemClock.elapsedRealtime()` (survives rotation, backgrounding, process recreation, and wall-clock changes).
- **Local GPS Tagging & Search:** Fullscreen map (`MapLibre`) defaults searches to the user's current city and country (50–300 m completion radius).
- **Vice Radio — 18 FM Stations + OFF:** Seamless OGG radio channels with `AudioFocus` and Bluetooth/headset disconnect handling.
- **Google Play Leagues (6) & 31 Achievements:** Dedicated Leaderboard per mode, 31 tiered achievements (`Neon Spark` → `Leonida Legend`), and Play Saved Games cloud sync (fully playable offline or without Play Games sign-in).
- **Zero Tracking or Custom Servers:** Shared missions, invites, and gifts travel inside URL fragments (`https://pttgamedev.github.io/GGL/m/#d=...` and `ggl://open#d=...`). See the bilingual [Privacy Policy](https://pttgamedev.github.io/GGL/privacy.html).

### Development Setup
1. Open the project in Android Studio (JDK 21, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`).
2. The default build variant for the free release is `freeDebug` / `freeRelease` (`bundleFreeRelease`).
3. Documentation (in Finnish) is located under `docs/`.

---

## Suomi

**Leonida Tropical Twilight + Vice Street Pop** -henkinen Android-sovellus (Kotlin, Jetpack Compose, Material 3, Room, DataStore & Google Play Games Services v2), jossa ystäväparit, kumppanit, kaveriporukat ja perheet voivat jakaa keikkoja WhatsApp-/SMS-linkeillä, tägätä paikallisia GPS-kohteita, seurata suhteen streakeja, kuunnella 18 FM-radiokanavaa ja kasvattaa omaa kehitystään ajastinlukituilla Solo-keikoilla — **täysin ilman seurantaa tai omia palvelimia**.

> **Julkaisu 1.0.0 (Free Release):** Ensimmäinen julkinen versio (`free`-flavor, `REAL_MONEY_PURCHASES_ENABLED = false`) on täysin maksuton eikä sisällä oikean rahan maksuja tai `com.android.vending.BILLING`-lupaa. Koko tuleva Play Billing -toteutus säilyy koodipohjassa eristettynä `monetized`-flavoriin ([ENABLE_MONETIZATION.md](docs/ENABLE_MONETIZATION.md)).

### Pelimuodot (6 tilaa)
Pääroolit **Girl** ja **Guy** valitaan alussa, ja neljä lisämoodia voidaan aktivoida Profiili-asetuksista:
1. **Girl** (*Vice Pink*) – antaa keikkoja, vahvistaa suoritukset ja vastaanottaa ekodigikukkia & koruja.
2. **Guy** (*Vice Sky Blue*) – suorittaa keikkoja, ansaitsee kolikoita Solo-keikoista ja ostaa ekodigikukkia & koruja.
3. **Single** (*Neon Sunset*, opt-in) – puhtaasti itsensä kehittämisen Solo-haasteet.
4. **Gay** (*Vice Duo*, opt-in) – kumpikin pelaaja voi toimia antajana tai suorittajana; valittava teema.
5. **Bromance** (*Vice Amber*, opt-in) – fyysiset jumppahaasteet, treenikello ja krapulattomat digituopit.
6. **Perhe (`Vanhempi–Nuori 13+` & `Varavanhempi`)** (*opt-in*) – kotitöitä, asiointia ja kiitoksia vanhempi–nuori (13+) tai varaisä/varaäiti-suhteessa.

### Keskeiset ominaisuudet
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
- **Ei seurantaa tai omia palvelimia:** Jaetut keikat, kutsut ja lahjat kulkevat URL-fragmentissa (`https://pttgamedev.github.io/GGL/m/#d=...` ja `ggl://open#d=...`). Katso [tietosuojaseloste](https://pttgamedev.github.io/GGL/privacy.html).

### Käyttöönotto kehitysympäristössä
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
