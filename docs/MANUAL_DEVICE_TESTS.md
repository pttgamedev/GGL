# Manuaalinen laitetestausopas (`MANUAL_DEVICE_TESTS.md`)

Tämä tarkistuslista kattaa kahden Android-puhelimen (**Laite A** ja **Laite B**) todellisen testauksen maksuttomalla **GGL 1.0.0 Free** -julkaisuversiolla (`assembleFreeRelease` / `bundleFreeRelease` tai `assembleFreeDebug`).

> Tulevan maksuversion ostotestit pidetään erillään tiedostossa [BILLING_TEST_PLAN.md](./BILLING_TEST_PLAN.md).

---

## 1. Kahden laitteen peruskierto (WhatsApp / SMS-jakaminen)

### Laite A (Lähettäjä)
- [ ] Asenna GGL 1.0.0 Free -versio puhelimeen.
- [ ] Suorita alkuesittely (*Onboarding*) loppuun ja valitse rooli (esim. `Guy`, `Girl`, `Bromance`, `Perhe`).
- [ ] Luo uusi parisuhde ja lähetä kutsulinkki Laitteelle B.
- [ ] Luo uusi kumppanikeikka ja jaa se **WhatsAppilla**.
- [ ] Vastaanota keikan kuittauslinkki Laitteelta B ja hyväksy se.
- [ ] Tarkista, että sydämet (`+1 ❤️`), suhteen streak, saavutukset ja Mission Passed -animaatio/ääni päivittyvät oikein.
- [ ] Ansaitse vähintään 10 kolikkoa (`💰`) Solo-keikoilla, osta digikukka tai digituoppi ja lähetä digilahjalinkki Laitteelle B.

### Laite B (Vastaanottaja)
- [ ] Asenna GGL 1.0.0 Free -versio toiseen puhelimeen ja suorita alkuesittely.
- [ ] Napauta Laitteen A lähettämää parikutsulinkkiä ja vahvista liittyminen.
- [ ] Napauta Laitteen A lähettämää keikkalinkkiä → hyväksy keikka vahvistusikkunassa → varmista keikka ja lähetä kuittauslinkki takaisin.
- [ ] Tarkista, että palkinto kirjautuu tarkalleen kerran.
- [ ] Napauta Laitteen A lähettämää digilahjalinkkiä → tarkista että digikukka/digituoppi näkyy historiassa ja nostaa sydämiä ilman duplikaatteja.

---

## 2. Kaikkien pelimekaniikkojen ja reunatapausten testaus
- [ ] **SMS-jakaminen:** Testaa jakamista myös oletustekstiviestisovelluksella WhatsAppin lisäksi.
- [ ] **Tuplalinkin avaaminen:** Avaa täsmälleen sama keikka-, kuittaus- tai lahjalinkki kahdesti peräkkäin → toinen kerta estyy virheettä (*jo lunastettu*), eikä kolikot/sydämet tuplaannu.
- [ ] **GPS-keikat & luvat evätty:** Testaa GPS-keikka ensin lupa myönnettynä (säde täyttyy) ja uudelleen sijaintilupa evättynä (näyttää selkeän ohjeen eikä kaadu).
- [ ] **Offline-toiminta:** Kytke lentotila päälle → sovellus käynnistyy, Solo-keikat, virtuaalikauppa, radio ja paikalliset saavutukset toimivat ilman verkkoa.
- [ ] **Uudelleenkäynnistys & kierto:** Sulje sovellus kesken Solo-ajastimen, kierrä näyttöä vaaka-/pystyasentoon → ajastin palautuu tarkkana.
- [ ] **Siirrä laitteen kelloa:** Varmista Solo-lukon aikana, ettei kellon siirto eteenpäin anna huijata ajastinta etuajassa.
- [ ] **Suhteen vaihto & piilotus:** Vaihda usean suhteen välillä, nimeä suhde uudelleen, piilota ja palauta suhde.
- [ ] **Kaikki pelimoodit:** Kytke Asetuksista päälle `Girl`, `Guy`, `Single`, `Gay`, `Bromance`, `Perhe` → varmista että **Family** ja **Bromance** eivät näytä pariskuntakuvaa Mission Passed -ruudussa.
- [ ] **Radio & ääniasetukset:** Kokeile useita Vice Radio -kanavia, mykistä äänet asetuksista, irrota kuulokkeet/Bluetooth ja simuloi saapuva puhelu.
- [ ] **Ilotulitus & vähennetty liike:** Varmista että ilotulitus soi kerran keikan suorituksessa eikä käynnistä duplikaattipalkintoa käännettäessä näyttöä.
- [ ] **Virtuaaliostot & riittämättömät kolikot:** Yritä ostaa kukka/tuoppi/koru kun kolikoita on alle vaatimuksen → varmista ettei näy mitään `1 €` / `5 €` ostonappeja vaan opastetaan Solo-keikkoihin.
- [ ] **Kielenvaihto (FI / EN):** Vaihda kieli Asetuksista → kaikki ruudut ja ilmoitukset kääntyvät ilman Play-resurssien puutetta.
- [ ] **Päivitys vanhan päälle:** Asenna uudempi versio vanhemman päälle (`adb install -r`) → varmista että kaikki keikat, suhteet, kukat, sydämet ja kolikot säilyvät.
