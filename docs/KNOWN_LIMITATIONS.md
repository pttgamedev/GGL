# Tunnetut rajoitukset (`KNOWN_LIMITATIONS.md`)

Tässä tiedostossa kuvataan **GGL 1.0.0 (Free)** -julkaisun ja koodipohjan tunnetut rajoitukset läpinäkyvästi.

1. **Oikean rahan maksut pois käytöstä v1.0.0:ssa:**
   - Google Play -kauppiastiliä ei ole vielä aktivoitu. Koko `free`-julkaisu toimii 100 % maksutta virtuaalikolikoilla (`BuildConfig.REAL_MONEY_PURCHASES_ENABLED = false`), eikä sisällä `com.android.vending.BILLING`-lupaa tai Billing-kirjastoa.
2. **Asiakaspuolen Play Billing -varmennus (tuleva `monetized`-versio):**
   - Koska sovelluksessa ei ole omaa taustapalvelinta, tulevan maksuversion kuittitarkistus perustuu Google Play Billing 8.0 SDK:hon ja paikalliseen Room `purchase_ledger` -tauluun ilman palvelintason Google Play Developer API -varmennusta.
3. **Android App Links -automaattiavaus vaatii todellisen SHA-256-sormenjäljen:**
   - Tiedostossa [docs/.well-known/assetlinks.json](../docs/.well-known/assetlinks.json) on edelleen paikkamerkki `REPLACE_WITH_PLAY_APP_SIGNING_SHA256_FINGERPRINT` kunnes Play App Signing -avain varmistetaan ja julkaistaan myös osoitteeseen `https://pttgamedev.github.io/.well-known/assetlinks.json`. Tähän asti linkit toimivat täysin selainsivun *"Avaa GGL-sovelluksessa"* (`ggl://open#d=...`) -painikkeen kautta.
4. **Google Play Games Services v2 -tunnukset:**
   - Ennen kuin Play Consolen Play Games -projektin numeerinen ID ja `CgkI...`-tunnukset lisätään tiedostoihin [games_ids.xml](../app/src/main/res/values/games_ids.xml) ja [AppConfig.kt](../app/src/main/java/com/ggl/girlguylove/config/AppConfig.kt), sovellus käyttää paikallisia leaderboardeja ja paikallisia saavutuksia ilman Play-pilvitallennusta.
5. **Historiallisten Room-skeemojen v1/v2 saatavuus:**
   - KSP `room.schemaLocation`-export lisättiin versiossa 3 ([3.json](../app/schemas/com.ggl.girlguylove.data.local.GglDatabase/3.json)). Koska sovelluksen alkuperäinen Git-commit (`e023384`) oli jo versiossa 2 ilman tallennettuja JSON-skeemoja, instrumentoitujen migraatiotestien v1-taulurakenne on rekonstruoitu `MIGRATION_1_2`-määrityksestä ja v2 suoraan commitin `e023384` `Entities.kt`-määrittelystä.
6. **Ei taustapalvelinta kumppanien reaaliaikaiselle tilalle:**
   - Suhteiden, keikkojen ja lahjojen jako tapahtuu URL-fragmenttilinkkien (`#d=...`) kautta WhatsAppilla tai SMS:llä. Vastaanottajan kuittaus vaatii hänen oman napautuksensa paluulinkkiin.
