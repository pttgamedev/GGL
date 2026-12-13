# Julkaisun tarkistuslista (`RELEASE_CHECKLIST.md`)

Tila ennen Google Play -julkaisua sovellukselle **Go Get Love (`com.ggl.girlguylove`)**, versio `1.0.0` (`versionCode = 1`).

## Koodi & Laatu
- [x] `applicationId = com.ggl.girlguylove`, `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`
- [x] Room-tietokantamigraatiot `MIGRATION_1_2` ja `MIGRATION_2_3` ilman destruktiivista palautusta
- [x] Room-skeema viety hakemistoon `app/schemas/`
- [x] Idempotentti Play Billing -pääkirja (`PurchaseProcessor` + `purchase_ledger`)
- [x] Demokaupat estetty Release-versiossa (`allowDebugDemoPurchases` palauttaa `false`)
- [x] R8-kutistus ja resurssien tiivistys (`isMinifyEnabled = true`, `isShrinkResources = true`)
- [x] Yksikkötestit (`testDebugUnitTest`), `lintDebug`, `assembleRelease` ja `bundleRelease` ajettu ilman virheitä
- [x] Allekirjoitusavaimet ja salasanat pidetty versionhallinnan ulkopuolella (`ggl-release-keys` + Credential Manager)

## Manuaaliset toimet Play Consolessa ennen Tuotanto-julkaisua
- [x] Sovelluksen luonti, kaupan asetukset, FI+EN-kuvaukset ja kaikki 10 *Sovelluksen sisältö* -lomaketta täytetty
- [ ] **Grafiikat ladattava Play Consoleen:** `icon_512x512.png`, `feature_graphic_1024x500.png` ja 6 puhelinkuvakaappausta (*Sovelluksen tietosivun luominen*)
- [ ] **Sovelluksen sisäiset tuotteet luotava:** `currency_pack_10_1eur`, `streak_restore_1eur`, `support_dev_ios_5eur`, `digital_flower_1eur`, `digital_pint_1eur`
- [ ] **Play Games Services -tunnukset korvattava** ([games_ids.xml](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/app/src/main/res/values/games_ids.xml) & [AppConfig.kt](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/app/src/main/java/com/ggl/girlguylove/config/AppConfig.kt)) ennen lopullista AAB-julkaisua, mikäli haluat Play-liigat/saavutukset aktiivisiksi v1.0.0:ssa
- [ ] **Play App Signing SHA-256** liitettävä tiedostoon [assetlinks.json](file:///C:/Users/PauliTakanen/.gemini/antigravity/scratch/ggl-android/docs/.well-known/assetlinks.json) sekä domainin juureen `pttgamedev.github.io/.well-known/assetlinks.json`
- [ ] **Allekirjoitetun `.aab`-paketin lataus** suljetun testauksen / tuotannon julkaisuraidalle ja lopullinen lähetys tarkistettavaksi
