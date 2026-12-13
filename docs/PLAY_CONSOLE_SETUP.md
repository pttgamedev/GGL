# Google Play Console — Määritysopas (`PLAY_CONSOLE_SETUP.md`)

Tässä oppaassa erotellaan selkeästi **maksuttomaan julkaisuun 1.0.0 (`free`)** tarvittavat määritykset sekä **tulevaa maksuversiota (`monetized`)** varten odottavat toimet.

---

## Osa 1: VAADITAAN MAKSUTTOMAAN JULKAISUUN 1.0.0 (FREE)

### 1. Perustiedot & Kaupan asetukset
- **Sovelluksen nimi:** `Go Get Love`
- **Pakkausnimi (`applicationId`):** `com.ggl.girlguylove`
- **Tyyppi / Luokka:** Peli (`Game`) → Ajanviete (`Casual`), **Maksuton (`Free`)**
- **Tukisähköposti:** `pttgamedev@gmail.com`
- **Verkkosivusto:** `https://pttgamedev.github.io/GGL/`
- **Tietosuojakäytäntö:** `https://pttgamedev.github.io/GGL/privacy.html`

### 2. Kaupan grafiikat (*Sovelluksen oletustietosivu*)
Lataa selaimella Play Consoleen valmiit grafiikat (`ggl-play-store-assets`-kansiosta):
- **Sovelluskuvake:** `icon_512x512.png`
- **Feature Graphic:** `feature_graphic_1024x500.png`
- **Puhelinkuvakaappaukset:** `screenshot_1_intro.png` … `screenshot_6_profile.png`

### 3. Data Safety & Sovelluksen sisältö
- Sovellus ei käytä kehittäjän omia taustapalvelimia.
- Jos käyttäjä käyttää GPS-tehtäviä, sovellus lukee likimääräistä / tarkkaa sijaintia **vain etualalla käyttäjän pyynnöstä** (koodataan jaettuun URL-fragmenttiin `#d=`, ei palvelinlähetystä).
- Jos **Google Play Games Services v2** liitetään mukaan, ilmoita Play Games -tunnisteiden ja peliedistyksen käyttö Data Safetyssa.
- Maksuttomassa 1.0.0-versiossa **ei ole sovelluksen sisäisiä ostoja eikä mainoksia**.

### 4. Julkaisupaketti (`.aab`) & Allekirjoitus
- Rakenna allekirjoitettu **free**-paketti (`bundleFreeRelease` / `GoGetLove-v1.0.0-free-release.aab`), jossa `REAL_MONEY_PURCHASES_ENABLED = false` ja `com.android.vending.BILLING` on pois manifestista.
- Lataa paketti ensin **Sisäinen testaus (*Internal Testing*)** -kanavalle.

### 5. Android App Links (`assetlinks.json`)
1. Avaa Play Consolessa **Suojattu Playlla → Sovelluksen allekirjoittaminen**.
2. Kopioi todellinen **Play App Signing SHA-256** -sormenjälki tiedostoon [docs/.well-known/assetlinks.json](../docs/.well-known/assetlinks.json) sekä domainin juureen `https://pttgamedev.github.io/.well-known/assetlinks.json`.
3. Älä koskaan keksi tai kovakoodaa arvaamalla saatua sormenjälkeä. Tähän asti linkit toimivat selaimen `ggl://open#d=...`-painikkeella.

### 6. Vapaaehtoinen: Google Play Games Services v2
Sovellus toimii täysin ilman Play Games -tunnuksia paikallisilla tilastoilla ja saavutuksilla. Jos haluat aktivoida Play-liigat (6 kpl) ja Play-saavutukset (31 kpl):
1. Ota käyttöön **Saved Games** (`ggl_progress_v1`).
2. Lisää projektin numeerinen ID tiedostoon [app/src/main/res/values/games_ids.xml](../app/src/main/res/values/games_ids.xml) (`game_services_project_id`).
3. Korvaa alla olevat `CgkI_REPLACE_*`-tunnukset tiedostossa [app/src/main/java/com/ggl/girlguylove/config/AppConfig.kt](../app/src/main/java/com/ggl/girlguylove/config/AppConfig.kt).

#### A. 6 Leaderboardia
- `LEADERBOARD_GUY_ID` (`GGL Guy League`)
- `LEADERBOARD_GIRL_ID` (`GGL Girl League`)
- `LEADERBOARD_GAY_ID` (`GGL Gay League`)
- `LEADERBOARD_SINGLE_ID` (`GGL Single League`)
- `LEADERBOARD_BROMANCE_ID` (`GGL Bromance League`)
- `LEADERBOARD_FAMILY_ID` (`GGL Family League`)

#### B. 31 Saavutusta ([Achievements.kt](../app/src/main/java/com/ggl/girlguylove/domain/Achievements.kt))
`ACHIEVEMENT_NEON_SPARK_ID` … `ACHIEVEMENT_DOUBLE_LIFE_ID` (28 näkyvää + 3 salaista: *Night Owl*, *Radio DJ*, *Double Life*).

---

## Osa 2: VAADITAAN TULEVAAN MAKSUVERSIOON (EI ESTÄ FREE 1.0.0 -JULKAISUA)

1. **Google Play -kauppiastilin aktivointi** (*Asetukset → Maksuprofiili*) ja henkilö-/pankkitilivarmennus.
2. **Sovelluksen sisäiset tuotteet** (Managed / Consumable, Google Play Billing 8.x):
   - `currency_pack_10_1eur` (`+10 💰 Kolikkopaketti`, 1,00 €)
   - `streak_restore_1eur` (`48 h Streakin palautus`, 1,00 €)
   - `support_dev_ios_5eur` (`Tue kehitystä & iOS-versiota (+50 💰)`, 5,00 €)
   - `digital_flower_1eur` (`Ekologinen digikukka`, 1,00 €)
   - `digital_pint_1eur` (`Bromance-digituoppi`, 1,00 €)
3. Käännä tuleva päivitys `monetized`-flavorilla (`ENABLE_MONETIZATION.md`) ja testaa `BILLING_TEST_PLAN.md`-ohjeen mukaisesti.
