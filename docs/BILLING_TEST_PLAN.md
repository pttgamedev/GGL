# Tulevan maksuversion ostotestisuunnitelma (`BILLING_TEST_PLAN.md`)

> **Tärkeää:** Tämä testisuunnitelma **ei koske** maksutonta `1.0.0`-julkaisua (`free`-flavor). Suorita nämä testit vasta kauppiastilin aktivoinnin ja `monetized`-flavorin käyttöönoton jälkeen ([ENABLE_MONETIZATION.md](./ENABLE_MONETIZATION.md)).

## Esivaatimukset
1. Kauppiastili aktiivinen Google Play Consolessa ja 5 tuotetta luotu/aktivoitu.
2. Google-testitili lisätty Play Consolen **Lisenssitestaus (*License testing*)** -listalle.
3. Allekirjoitettu `monetized` Release AAB ladattu Google Play Consolen *Sisäiseen testaukseen*.

## Testitapaukset
1. **Perusosto (`currency_pack_10_1eur`):** Tee testiosto *Test card, always approves* -kortilla → `+10 💰` lisätään kerran ja osto kulutetaan.
2. **Hidas hyväksyntä (`PENDING`):** Valitse *Slow test card, approves after a few minutes* → vahvista ettei kolikoita myönnetä `PENDING`-tilassa; kun maksu hyväksytään muutaman minuutin päästä, `+10 💰` lisätään automaattisesti ilman duplikaattia.
3. **Peruutus ja virhe:** Peruuta Play-maksulomake tai käytä *Test card, always declines* → `0 💰` lisätään, asiallinen lokalisoitu ilmoitus näkyy.
4. **Katkaistu osto & uudelleenkäynnistys:** Katkaise verkkoyhteys heti maksun jälkeen tai tapa sovellus kesken kulutuksen → käynnistä uudelleen verkon kanssa → `PurchaseProcessor.syncAndRecoverActivePurchases()` kuluttaa ostoksen loppuun ilman tuplakolikoita.
5. **Streakin palautus (`streak_restore_1eur`):** Katkaise yhden suhteen 48 h streak, valitse suhde X, vaihda aktiivinen suhde testissä toiseksi (tai varmista prosessin uudelleenkäynnistys) → varmista että kohdesuhde pysyy oikeana eikä väärää suhdetta palauteta. Jos kohdesuhde on poistettu, `MissingTarget` estää virheellisen kulutuksen.
6. **Monikappaleosto:** Jos Playssa sallitaan useampi yksikkö (`Purchase.quantity > 1`), varmista että `10 * Purchase.quantity` lisätään täsmälleen ladatun määrän mukaisesti.
7. **Tukipaketti (`support_dev_ios_5eur`):** Varmista `+50 💰` palkinto kerran ja kiitosviesti.
