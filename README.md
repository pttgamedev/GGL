# GGL: Go Get Love (`ggl-android`)

**Leonida Tropical Twilight + Vice Street Pop** -tyylinen Android-sovellus (Kotlin + Jetpack Compose + Material 3), jossa voi antaa ja suorittaa GTA-henkisiä keikkoja WhatsApp-/tekstiviestilinkeillä, tägätä GPS-kohteita, tehdä Solo-itsensäkehityskeikkoja ajastinlukituksella, kuunnella 18 FM-radiokanavaa ja lähettää ekodigikukkia tai digituoppeja (*0 oikeaa kukkaa vahingoitettu / 0 krapulaa aiheutettu*).

## Ominaisuudet
- **Pääroolit + asetuksista aktivoitavat lisämoodit:**
  - **Girl** (*Vice Pink*) – antaa keikkoja, vahvistaa suoritukset ja pyytää digikukkia
  - **Guy** (*Vice Sky Blue*) – suorittaa keikkoja ja ostaa digikukkia
  - **Single** *(aktivoitavissa Profiilista)* – itsensä kehittämisen Solo-keikat puhtaassa näkymässä
  - **Gay** *(aktivoitavissa Profiilista)* – Vice Duo, molemmat roolit + valittava teema
  - **Bromance** *(aktivoitavissa Profiilista)* – fyysiset jumppahaasteet, treenikello & digituopit
- **Solo-keikan sovelluslukitus:** Aloitettu Solo-haaste lukitsee sovelluksen oletetun keston ajaksi näkyvällä lähtölaskentakellolla ennen kuittausta (`+1 ❤️`).
- **Vice Radio (18 FM-kanavaa + OFF):** Jatkuva taustamusiikki (gapless OGG) ja syntetisoidut ääniefektit; näyttö pysyy aktiivisena (`FLAG_KEEP_SCREEN_ON`).
- **20 saavutusta & arvonimet:** Edistyvät sydänarvonimet (`Neon Spark` 5 ❤️ → `Super Lover` 100 ❤️ → `Leonida Legend` 250 ❤️), GPS-/hat-trick-pokaalit, salaiset saavutukset ja Google Play Achievements -synkkaus.
- **Ei omia palvelimia:** Keikat, kuittaukset ja lahjakortit jaetaan WhatsAppilla tai SMS:llä URL-fragmentissa (`#d=...`), joka ei lähde verkkopalvelimelle.
- **Säännöt & talous:** Kiinteä **+1 ❤️ / keikka**, max **3 suoritettua keikkaa / päivä per moodi**, joka **10. Solo-keikka** tuo **+1 💰** kukkien/tuoppien ostoon, digikukat/tuopit avautuvat **5 keikan** jälkeen, max **3 ostoa / päivä**.
- **Kevyet luvat:** Vain valinnainen käytön aikainen sijaintilupa (`ACCESS_FINE_LOCATION`) GPS-keikoille. Ei `SEND_SMS`-, yhteystieto- tai taustasijaintilupia.

## GitHub Pages & linkit (`pttgamedev/GGL`)
- **Aloitussivu & syvälinkit:** `https://pttgamedev.github.io/GGL/` ja `https://pttgamedev.github.io/GGL/m/`
- **Tietosuojaseloste (Play Console):** `https://pttgamedev.github.io/GGL/privacy.html`

## Käyttöönotto & Google Play Console -määritykset
1. Avaa projekti **Android Studio**ssa ja synkronoi Gradle (JDK 21, `compileSdk = 36`, `targetSdk = 36`).
2. Luo Google Play Consolessa:
   - **Play Games Services:** 5 Leaderboardia (`Guy`, `Girl`, `Gay`, `Single`, `Bromance`), 20 Achievementtia ja **Saved Games** päälle.
   - **In-App Products:** Kertakäyttöiset (*consumable*) tuotteet `digital_flower_1eur` (1,00 €) ja `digital_pint_1eur` (1,00 €) **Multi-quantity** päällä.
3. Päivitä Play Console -tunnukset tiedostoihin:
   - `app/src/main/res/values/games_ids.xml` (`game_services_project_id`)
   - `app/src/main/java/com/ggl/girlguylove/config/AppConfig.kt`
4. Ota GitHub Pages käyttöön repossa `pttgamedev/GGL` (`Settings → Pages → Deploy from a branch → main / /docs`).
5. Kun Play App Signing SHA-256 on saatavilla Play Consolesta, lisää se tiedostoon `docs/.well-known/assetlinks.json` (ja vie sama `.well-known/assetlinks.json` juurirepoon `pttgamedev.github.io` suoraa Android App Links -vahvistusta varten).
