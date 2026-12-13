# Julkaisun tarkistuslista (`RELEASE_CHECKLIST.md`)

Tila julkaisulle **Go Get Love (`com.ggl.girlguylove`)**, versio `1.0.0` (`versionCode = 1`), tyyppi **Maksuton (Free)**.

---

## Osa A: Maksuttomaan julkaisuun 1.0.0 vaadittava (Free)

### Koodi & Laatu
- [x] `applicationId = com.ggl.girlguylove`, `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`
- [x] Maksuton jakelukonfiguraatio (`free`-flavor, `REAL_MONEY_PURCHASES_ENABLED = false`)
- [x] Google Play Billing SDK (`billing-ktx`) ja `com.android.vending.BILLING`-lupa jätetty pois `free`-koosteesta
- [x] Kaikki oikean rahan ostonapit, eurohinnat ja maksukehotteet piilotettu `free`-UI:sta
- [x] Virtuaalinen kolikkotalous (`Solo -> 💰 -> Kukat/Tuopit/Korut/Streak`) täysin toiminnassa
- [x] Room-tietokantamigraatiot `MIGRATION_1_2` ja `MIGRATION_2_3` ilman destruktiivista palautusta + instrumentoidut Room-migraatiotestit luotu
- [x] Yksikkötestit (`testFreeDebugUnitTest` & `testMonetizedDebugUnitTest`), `lintFreeDebug`, `assembleFreeDebug`, `assembleFreeRelease`, `bundleFreeRelease` ja `compileFreeDebugAndroidTestKotlin` varmistettu

### Manuaaliset toimet Play Consolessa ennen Tuotanto-julkaisua
- [x] Sovelluksen luonti, FI+EN-kuvaukset ja perustietolomakkeet täytetty
- [ ] **Grafiikat ladattava Play Consoleen:** `icon_512x512.png`, `feature_graphic_1024x500.png` ja `screenshot_1..6.png` (*Sovelluksen oletustietosivu*)
- [ ] **Allekirjoitetun Free `.aab`:n lataus:** Lataa `GoGetLove-v1.0.0-free-release.aab` *Sisäiseen testaukseen* ja testaa ohjeen [MANUAL_DEVICE_TESTS.md](./MANUAL_DEVICE_TESTS.md) mukaan
- [ ] **Data Safety & sisältöluokitus:** Tarkista että maksuton v1.0.0-tieto (ei ostoja, ei omia palvelimia) vastaa Play Consolen Data Safety -vastausta
- [ ] **Play App Signing SHA-256:** Kopioi todellinen SHA-256 tiedostoon [docs/.well-known/assetlinks.json](../docs/.well-known/assetlinks.json) ja julkaise `pttgamedev.github.io/.well-known/assetlinks.json`
- [ ] *(Valinnainen)* **Play Games Services v2 -tunnukset:** Lisää tiedostoihin [games_ids.xml](../app/src/main/res/values/games_ids.xml) & [AppConfig.kt](../app/src/main/java/com/ggl/girlguylove/config/AppConfig.kt) tai jätä v1.0.0 paikallisilla liigoilla

> **Huom:** Google Play -kauppiastilin puuttuminen **ei estä** maksuttoman 1.0.0-sovelluksen sisäistä tai julkista julkaisua.

---

## Osa B: Vaaditaan vasta tulevassa maksuversiossa (ei estä 1.0.0 Free -julkaisua)
- [ ] Google Play -kauppiastilin ja maksuprofiilin aktivointi
- [ ] 5 kulutettavan tuotteen luonti Play Consolessa (`currency_pack_10_1eur`, `streak_restore_1eur`, `support_dev_ios_5eur`, `digital_flower_1eur`, `digital_pint_1eur`)
- [ ] Lisenssitestaus suunnitelman [BILLING_TEST_PLAN.md](./BILLING_TEST_PLAN.md) mukaan ja julkaisu `monetized`-flavorilla ([ENABLE_MONETIZATION.md](./ENABLE_MONETIZATION.md))
