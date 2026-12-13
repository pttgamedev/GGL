# Google Play Console — Määritysopas (`PLAY_CONSOLE_SETUP.md`)

Tässä tiedostossa on kaikki tarkat asetukset, jotka tulee määrittää Google Play Consolessa sovellukselle **Go Get Love (`com.ggl.girlguylove`)**.

---

## 1. Perustiedot & Kaupan asetukset
- **Sovelluksen nimi:** `Go Get Love`
- **Pakkausnimi (`applicationId`):** `com.ggl.girlguylove`
- **Tyyppi / Luokka:** Peli (`Game`) → Ajanviete (`Casual`), Maksuton (`Free`)
- **Tukisähköposti:** `pttgamedev@gmail.com`
- **Verkkosivusto:** `https://pttgamedev.github.io/GGL/`
- **Tietosuojakäytäntö:** `https://pttgamedev.github.io/GGL/privacy.html`

---

## 2. Sovelluksen sisäiset tuotteet (*Kaupallista Playn avulla → Sovelluksen sisäiset tuotteet*)
Luo kaikki seuraavat **Managed / Consumable** -tuotteet (Google Play Billing 8.0):

| Product ID ([AppConfig.kt](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/app/src/main/java/com/ggl/girlguylove/config/AppConfig.kt)) | Suositeltu nimi | Hinta | Huomio |
|---|---|---|---|
| `currency_pack_10_1eur` | `+10 💰 Kolikkopaketti` | 1,00 € | Kulutettava (*consumable*), käytössä `InsufficientCoinsDialog`:ssa |
| `streak_restore_1eur` | `48 h Streakin palautus` | 1,00 € | Kulutettava |
| `support_dev_ios_5eur` | `Tue kehitystä & iOS-versiota (+50 💰)` | 5,00 € | Kulutettava (vapaaehtoinen tuki Profiili-näkymässä) |
| `digital_flower_1eur` | `Ekologinen digikukka` | 1,00 € | Kulutettava / yhteensopivuus |
| `digital_pint_1eur` | `Bromance-digituoppi` | 1,00 € | Kulutettava / yhteensopivuus |

---

## 3. Google Play Games Services v2
Kun Play Games -projekti luodaan ja yhdistetään sovellukseen:
1. Ota käyttöön **Saved Games** (`ggl_progress_v1`).
2. Kopioi numeerinen Play Games Project ID tiedostoon [games_ids.xml](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/app/src/main/res/values/games_ids.xml) (`game_services_project_id`).
3. Luo alla olevat **6 Leaderboardia** ja **31 Saavutusta**, ja liitä niiden `CgkI...`-tunnukset tiedostoon [AppConfig.kt](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/app/src/main/java/com/ggl/girlguylove/config/AppConfig.kt). **Älä lähetä paikkamerkki-ID:tä (`CgkI_REPLACE_*`) julkaisuun.**

### A. 6 Leaderboardia (suurin ensin, kokonaisluku)
| Vakio (`AppConfig.kt`) | Nimi | Moodi |
|---|---|---|
| `LEADERBOARD_GUY_ID` | `GGL Guy League` | Guy |
| `LEADERBOARD_GIRL_ID` | `GGL Girl League` | Girl |
| `LEADERBOARD_GAY_ID` | `GGL Gay League` | Gay |
| `LEADERBOARD_SINGLE_ID` | `GGL Single League` | Single |
| `LEADERBOARD_BROMANCE_ID` | `GGL Bromance League` | Bromance |
| `LEADERBOARD_FAMILY_ID` | `GGL Family League` | Perhe |

### B. 31 Saavutusta ([Achievements.kt](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/app/src/main/java/com/ggl/girlguylove/domain/Achievements.kt))
| ID-vakio (`AppConfig.kt`) | Nimi | Tyyppi (askeleet) | Näkyvyys |
|---|---|---|---|
| `ACHIEVEMENT_NEON_SPARK_ID` | Neon Spark | Incremental (5) | Näkyvä |
| `ACHIEVEMENT_VICE_CHARMER_ID` | Vice Charmer | Incremental (15) | Näkyvä |
| `ACHIEVEMENT_DATE_NIGHT_PRO_ID` | Date Night Pro | Incremental (30) | Näkyvä |
| `ACHIEVEMENT_NEON_ROMANTIC_ID` | Neon Romantic | Incremental (50) | Näkyvä |
| `ACHIEVEMENT_SUPER_LOVER_ID` | Super Lover | Incremental (100) | Näkyvä |
| `ACHIEVEMENT_LEONIDA_LEGEND_ID` | Leonida Legend | Incremental (250) | Näkyvä |
| `ACHIEVEMENT_FIRST_MISSION_ID` | Mission Passed | Standard | Näkyvä |
| `ACHIEVEMENT_HAT_TRICK_ID` | Hat Trick | Standard | Näkyvä |
| `ACHIEVEMENT_GPS_SNIPER_ID` | GPS Sniper | Standard | Näkyvä |
| `ACHIEVEMENT_VICE_BOSS_ID` | Vice Boss | Incremental (5) | Näkyvä |
| `ACHIEVEMENT_STREET_VETERAN_ID` | Street Veteran | Incremental (25) | Näkyvä |
| `ACHIEVEMENT_FIRST_PAIR_ID` | Power Couple | Standard | Näkyvä |
| `ACHIEVEMENT_LOYAL_HEART_ID` | Loyal Heart | Incremental (7) | Näkyvä |
| `ACHIEVEMENT_STREAK_7_ID` | Week on Fire | Incremental (7) | Näkyvä |
| `ACHIEVEMENT_STREAK_30_ID` | Unbreakable Month | Incremental (30) | Näkyvä |
| `ACHIEVEMENT_STREAK_SAVED_ID` | Second Chance | Standard | Näkyvä |
| `ACHIEVEMENT_JEWELRY_NECKLACE_ID` | First Sparkle | Standard | Näkyvä |
| `ACHIEVEMENT_JEWELRY_GOLD_RING_ID` | Golden Promise | Standard | Näkyvä |
| `ACHIEVEMENT_JEWELRY_DIAMOND_RING_ID` | Forever Diamond | Standard | Näkyvä |
| `ACHIEVEMENT_FAMILY_BOND_ID` | Family Team | Standard | Näkyvä |
| `ACHIEVEMENT_BONUS_HERO_ID` | Bonus Hero | Incremental (5) | Näkyvä |
| `ACHIEVEMENT_FLOWERS_UNLOCKED_ID` | VIP Access | Standard | Näkyvä |
| `ACHIEVEMENT_ECO_BOUQUET_ID` | Eco Florist | Standard | Näkyvä |
| `ACHIEVEMENT_BIG_SPENDER_ID` | Big Spender | Standard | Näkyvä |
| `ACHIEVEMENT_SELF_MADE_ID` | Self-Made | Incremental (10) | Näkyvä |
| `ACHIEVEMENT_CURRENCY_TYCOON_ID` | Vice Tycoon | Incremental (100) | Näkyvä |
| `ACHIEVEMENT_ZERO_HANGOVER_ID` | Zero Hangover | Standard | Näkyvä |
| `ACHIEVEMENT_IRON_BRO_ID` | Iron Bro | Incremental (10) | Näkyvä |
| `ACHIEVEMENT_NIGHT_OWL_ID` | Night Owl | Standard | **Salainen (Hidden)** |
| `ACHIEVEMENT_RADIO_DJ_ID` | Radio DJ | Incremental (5) | **Salainen (Hidden)** |
| `ACHIEVEMENT_DOUBLE_LIFE_ID` | Double Life | Standard | **Salainen (Hidden)** |

---

## 4. Android App Links (`assetlinks.json`) & Play App Signing SHA-256
Jotta `https://pttgamedev.github.io/GGL/m/#d=...` avaa suoraan GGL-sovelluksen ilman selainvälilehteä:
1. Avaa Google Play Consolessa **Testaa ja julkaise → Määritys → Sovelluksen allekirjoitus (*App integrity / App signing*)**.
2. Kopioi **App signing key certificate → SHA-256 certificate fingerprint**.
3. Päivitä kopioitu todellinen SHA-256-sormenjälki tiedostoon [assetlinks.json](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/docs/.well-known/assetlinks.json) paikkamerkin `REPLACE_WITH_PLAY_APP_SIGNING_SHA256_FINGERPRINT` tilalle.
4. Huomaa, että Android App Links tarkistaa `assetlinks.json`-tiedoston domainin juuresta (`https://pttgamedev.github.io/.well-known/assetlinks.json`), joten julkaise sama tiedosto myös käyttäjä-/organisaatiosivun (`pttgamedev.github.io`) juureen.
