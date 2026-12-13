# Oikean rahan ostojen käyttöönotto tulevassa päivityksessä (`ENABLE_MONETIZATION.md`)

Versio **1.0.0** julkaistaan täysin maksuttomana (`free`-flavor, `BuildConfig.REAL_MONEY_PURCHASES_ENABLED = false`). Kaikki Google Play Billing -logiikka on säilytetty koodipohjassa ja eristetty `monetized`-flavoriin.

## Tarkka kytkentäkohta koodissa
- **Keskitetty kytkin:** [app/build.gradle.kts](../app/build.gradle.kts) → `flavorDimensions += "distribution"` (`free` asettaa `REAL_MONEY_PURCHASES_ENABLED = false` ja jättää `billing-ktx`-riippuvuuden pois; `monetized` asettaa `REAL_MONEY_PURCHASES_ENABLED = true` ja ottaa mukaan `monetizedImplementation("com.android.billingclient:billing-ktx:8.0.0")`).
- **Sovellustason alustus & palkintologikka:** [GglApplication.kt](../app/src/main/java/com/ggl/girlguylove/GglApplication.kt), [AppConfig.kt](../app/src/main/java/com/ggl/girlguylove/config/AppConfig.kt), [PurchaseProcessor.kt](../app/src/main/java/com/ggl/girlguylove/domain/PurchaseProcessor.kt), [PlayBillingManager.kt](../app/src/monetized/java/com/ggl/girlguylove/play/PlayBillingManager.kt).
- **UI-näkyvyys:** [SettingsScreen.kt](../app/src/main/java/com/ggl/girlguylove/ui/screens/SettingsScreen.kt), [DialogsAndOverlays.kt](../app/src/main/java/com/ggl/girlguylove/ui/components/DialogsAndOverlays.kt), [ShopCoordinator.kt](../app/src/main/java/com/ggl/girlguylove/ui/feature/ShopCoordinator.kt).

---

## 23 vaihetta maksujen aktivoimiseksi tulevassa päivityksessä

1. **Aktivoi Google Play -kauppiastili** Play Consolessa (*Asetukset → Maksuprofiili*).
2. **Suorita vaaditut henkilö- ja pankkitilivarmennukset**, kunnes kauppiastili on tilassa *Aktiivinen*.
3. **Tarkista Google Play Billing -vaatimukset** (vähintään Billing Library 8.x ja Google Playn ajantasaiset käytännöt).
4. **Luo Google Play -tuotteet** (*Kaupallista Playn avulla → Sovelluksen sisäiset tuotteet*, tyyppi Managed/Consumable).
5. **Varmista tuote-ID:t** täsmälleen [AppConfig.kt](../app/src/main/java/com/ggl/girlguylove/config/AppConfig.kt):n mukaisiksi:
   - `currency_pack_10_1eur` (`+10 💰 Kolikkopaketti`, 1,00 €)
   - `streak_restore_1eur` (`48 h Streakin palautus`, 1,00 €)
   - `support_dev_ios_5eur` (`Tue kehitystä & iOS-versiota (+50 💰)`, 5,00 €)
   - Historiallinen yhteensopivuus / varatut SKU:t: `digital_flower_1eur`, `digital_pint_1eur`.
6. **Tarkista kaikkien tuotteiden otsikot, kuvaukset ja verolliset hinnat** kohdealueilla, sekä aktivoi tuotteet Play Consolessa.
7. **Varmista tulevan maksuversion korjausten tila** ([PurchaseProcessor.kt](../app/src/main/java/com/ggl/girlguylove/domain/PurchaseProcessor.kt), [PlayBillingManager.kt](../app/src/monetized/java/com/ggl/girlguylove/play/PlayBillingManager.kt), `RewardDeliveryResult` ja `redeemedBillingOrderIds`).
8. **Ota käyttöön `REAL_MONEY_PURCHASES_ENABLED`:** julkaise päivitys käyttämällä `monetized`-flavoria (tai muuttamalla [app/build.gradle.kts](../app/build.gradle.kts):ssa oletusflavoriksi `monetized` / määrittämällä julkaisuskriptin rakentamaan `bundleMonetizedRelease`).
9. **Varmista Billing-riippuvuuden sisältyminen** (`com.android.billingclient:billing-ktx:8.0.0` mukana vain `monetized`-koosteessa).
10. **Tarkista yhdistetty manifesti** (`app/build/intermediates/merged_manifest/monetizedRelease/.../AndroidManifest.xml`), että `com.android.vending.BILLING` on läsnä.
11. **Käännä maksullinen kokoonpano** (`.\gradlew.bat assembleMonetizedRelease bundleMonetizedRelease`).
12. **Aja Billing-yksikkötestit** (`.\gradlew.bat testMonetizedDebugUnitTest`) ja varmista 100 % läpäisy.
13. **Testaa oikeat ostot Google Play -lisenssitestaajilla** sisäisessä testauksessa ([BILLING_TEST_PLAN.md](./BILLING_TEST_PLAN.md)).
14. **Testaa `PENDING`-ostot** (hidas maksuväline → 0 kolikkoa ennen hyväksyntää → automaattinen toimitus hyväksynnän jälkeen).
15. **Testaa katkenneiden ostojen palautus** (tapahtuman keskeytys / sovelluksen sammutus ennen kulutusta → ei tuplakolikoita).
16. **Testaa streakin palautus** (`streak_restore_1eur`: kohdesuhde säilyy, puuttuvaa kohdetta ei kuluteta).
17. **Testaa monikappaleostot** (varmista, että `Purchase.quantity` vastaa ladattua kolikkomäärää `10 * quantity`).
18. **Varmista lokalisoidut Play-hinnat** (`ProductDetails.oneTimePurchaseOfferDetails.formattedPrice`).
19. **Päivitä tietosuojaseloste** ([docs/privacy.html](../docs/privacy.html)) mainitsemaan jälleen Google Play Billing -käsittely.
20. **Päivitä Play Consolen ilmoitukset** (Data Safety: *Taloudelliset tiedot / Ostohistoria*, maininta sovelluksen sisäisistä ostoista).
21. **Nosta `versionCode` (esim. `1` -> `2`) ja `versionName`** tiedostossa [app/build.gradle.kts](../app/build.gradle.kts).
22. **Rakenna uusi allekirjoitettu Release `.aab`** (`bundleMonetizedRelease`) julkaisuavaimella.
23. **Julkaise päivitys Google Playssa** ensin Internal Testing -kanavan läpi ja sen jälkeen Productioniin.

---

## Maksujen kytkeminen takaisin pois päältä turvallisesti
Jos haluat myöhemmin palauttaa sovelluksen takaisin täysin maksuttomaksi:
1. Vaihda julkaisuvariantti takaisin `free`-flavoriin (`REAL_MONEY_PURCHASES_ENABLED = false`) ja nosta `versionCode`.
2. **Älä poista** `PlayerProgress.currencyBalance`, `relationships`, `Flowers` tai `purchase_ledger`-taulua (`MIGRATION_*` säilyttää tietokannan täysin ennallaan). Kaikki pelaajan aiemmin ostamat kolikot, suhteet, kukat, tuopit, korut ja palautetut streakit säilyvät 100 % käyttökelpoisina ilmaispelissä.
