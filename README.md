# GGL: Go Get Love (`ggl-android`)

**Leonida Tropical Twilight + Vice Street Pop** -henkinen Android-sovellus (Kotlin, Jetpack Compose, Material 3, Room, Google Play Billing 8.0 & Google Play Games Services v2), jossa ystäväparit, kumppanit, kaveriporukat ja perheet voivat jakaa keikkoja WhatsApp-/SMS-linkeillä, tägätä paikallisia GPS-kohteita, seurata suhteen streakeja, kuunnella 18 FM-radiokanavaa ja kasvattaa omaa kehitystään ajastinlukituilla Solo-keikoilla.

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
- **Suhteiden hallinta:** Pyyhkäistävä suhdekortti profiilikuvalla (`PickVisualMedia`), uudelleennimeäminen, suhteen piilotus, partnerin vahvistuksen + 48 tunnin harkinta-ajan vaativa poisto, **48 h streak** (+ 50 💰 streakin palautus) ja **Uskollisuusbonus** (+1 ❤️ joka 3. keikka, kun pelaajalla on täsmälleen yksi Girl/Guy-suhde).
- **Kolikkopohjainen talous (`💰 → ❤️`):**
  - Jokainen **Solo-keikka** palkitsee **+1 💰** valuutalla.
  - **10 💰 = 1 ekodigikukka tai -tuoppi (+1 ❤️)** molemmille; lahjakauppa avautuu **5 keikan** jälkeen; max **3 suoritettua keikkaa / pv / moodi** ja **3 lahjaostoa / pv**.
  - Kaikki kaupat käydään kolikoilla; jos kolikot eivät riitä, `InsufficientCoinsDialog` ohjaa joko tienaamaan +1 💰 Kehitys-välilehdellä tai hankkimaan valinnaisen `+10 💰` (1 €) kolikkopaketin Play Billingillä.
- **Parisuhdekorut:** *Kaulakoru* (30 pv streak, 250 💰), *Kultainen sormus* (60 pv, 500 💰) ja *Iso timanttisormus* (90 pv, 1000 💰).
- **Solo-keikan monotooninen ajastinlukitus:** Lukitsee sovelluksen sisäisesti suorituksen ajaksi `SystemClock.elapsedRealtime()`-ajastimella (kestää kierron, taustalla käynnin, prosessin uudelleenkäynnistyksen ja kellonajan muutokset).
- **Paikallinen GPS-tägäys & haku:** Kokonäytön kartta (`MapLibre`) hakee oletuksena käyttäjän nykyisestä kaupungista ja maasta (50–300 m hyväksymissäde).
- **Vice Radio — 18 FM-kanavaa + OFF:** Jatkuvat OGG-radiokanavat (`Vice Sunset`, `Neon Disco`, `Palm House`, `Starlight Pop`, `Tropic Dub`, `Velvet Lounge`, `Midnight Sax`, `Boulevard Beats`, `Cyber Drift`, `Leonida Heat`, `Ocean Waves`, `Arcade 88`, `Golden Acoustic`, `Iron Pump`, `Afterhours Club`, `Funk Avenue`, `Flashback Rock`, `Liquid Sky`) AudioFocus- ja Bluetooth-/kuuloketunnistuksella.
- **Google Play Liigat (6 kpl) & 31 saavutusta:** Jokaiselle moodille oma Leaderboard, 31 saavutusta arvonimineen (`Neon Spark` → `Leonida Legend`) sekä Play Saved Games -pilvisynkkaus.
- **Ei omia palvelimia:** Jaetut keikat, kutsut ja lahjat kulkevat URL-fragmentissa (`https://pttgamedev.github.io/GGL/m/#d=...` ja `ggl://open#d=...`).

## Sovelluksen sisäiset tuotteet (Google Play Billing 8.0)
| Product ID | Kuvaus | Hinta |
|---|---|---|
| `currency_pack_10_1eur` | +10 💰 kolikkopaketti (kulutettava) | 1,00 € |
| `streak_restore_1eur` | 48 h katkenneen streakin palautus | 1,00 € |
| `support_dev_ios_5eur` | Vapaaehtoinen tuki kehitykselle & iOS-versiolle (+50 💰) | 5,00 € |
| `digital_flower_1eur` | Ekodigikukka (kulutettava / yhteensopivuus) | 1,00 € |
| `digital_pint_1eur` | Digituoppi (kulutettava / yhteensopivuus) | 1,00 € |

## Käyttöönotto kehitysympäristössä
1. Avaa projekti Android Studiossa (JDK 21, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`).
2. Lisää Play Consolesta saadut tunnukset tiedostoihin [games_ids.xml](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/app/src/main/res/values/games_ids.xml) (`game_services_project_id`) ja [AppConfig.kt](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/app/src/main/java/com/ggl/girlguylove/config/AppConfig.kt) (Leaderboard- ja Achievement-ID:t).
3. Tarkista tarkemmat ohjeet tiedostoista:
   - [ARCHITECTURE.md](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/docs/ARCHITECTURE.md)
   - [PLAY_CONSOLE_SETUP.md](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/docs/PLAY_CONSOLE_SETUP.md)
   - [RELEASE_CHECKLIST.md](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/docs/RELEASE_CHECKLIST.md)
   - [BUGFIX_REPORT.md](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/docs/BUGFIX_REPORT.md)
   - [TEST_REPORT.md](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/docs/TEST_REPORT.md)
