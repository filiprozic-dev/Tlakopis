# Dnevnik odluka

Format: `## D-xxx – naslov` · datum · status (prijedlog / prihvaćeno / odbačeno) · razlog.

## D-001 – Android aplikacija umjesto Google Sheetsa
2026-12-11 · prihvaćeno · Filip želi besplatnu aplikaciju bez oglasa dostupnu svima preko Google Playa.

## D-002 – Bez oglasa, besplatno
2026-12-11 · prihvaćeno · Cilj projekta je pomoć ljudima, ne zarada.

## D-003 – Klasifikacija tlaka preuzeta iz Sheetsa (AHA 2017)
2026-12-11 · prijedlog · Već se koristi; ESC/ESH kao opcija čeka odluku (OPEN_QUESTIONS #6).

## D-004 – Kotlin + Jetpack Compose, lokalna Room baza, bez interneta
2026-12-11 · prijedlog · Nativno, najbolja podrška za Android, najmanje problema s privatnošću i Play pravilima.

## Odluke 2026-12-11 (Filipovi odgovori na OPEN_QUESTIONS)
- **D-004 prihvaćeno:** Kotlin + Jetpack Compose, samo Android. minSdk 26 (Android 8.0).
- **D-005 – Uloge:** Claude piše kod, Filip testira na svom Android mobitelu.
- **D-006 – Repozitorij:** javni GitHub repo `filiprozic-dev/tlakopis` (Filip ga otvara), licenca MIT. Kod izvan Google Drive mape; docs se drže i u repou.
- **D-007 – Četiri perioda dana, automatski po vremenu mjerenja:** Noć 00–06, Jutro 06–12, Popodne 12–18, Večer 18–24. Granice podesive u postavkama, period se može ručno promijeniti na unosu.
- **D-003 izmijenjeno – Klasifikacija:** europska ESC/ESH zadano, AHA 2017 (kao u Sheetsu) opcija u postavkama.
- **D-008 – Polja mjerenja:** sist, dija, puls, napomena. Ruka/položaj/lijekovi zasad ne.
- **D-009 – Podsjetnici** za mjerenje da; lijekovi kasnije.
- **D-010 – Izvoz** CSV + PDF izvještaj za liječnika.
- **D-011 – Uvoz:** iz bilo koje tablice (CSV/XLSX s mapiranjem stupaca). Kasnija faza: uvoz fotografijom ručno pisanog dnevnika (OCR na uređaju, ML Kit, bez interneta; uz obaveznu ručnu provjeru prije spremanja). Uvoz Filipove Sheets tablice nije prioritet (malo podataka).
- **D-012 – Jedan korisnik** po instalaciji. Osobni cilj tlaka kasnije.
- **D-013 – Privatnost:** samo lokalno, bez interneta i računa; Android Auto Backup + ručni izvoz/uvoz; bez Health Connecta u MVP-u; PIN/biometrija kasnije.
- **D-014 – Dizajn:** HR + EN, tamna tema prati sustav, ciljano i za starije (velika slova, malo koraka). Ikonu bez teksta Claude izrađuje iz postojećeg loga.
- **D-015 – Objava:** politika privatnosti na GitHub Pages.
- **D-016 – Objava samo za Hrvatsku**, nekomercijalno, bez donacija i bez ikakve zarade. Ime "Tlakopis".
- **D-017 – Google Play račun** ne postoji još; otvara se (osobni, 25 USD) kad MVP bude spreman. Testeri (12 × 14 dana): Filip možda može skupiti – riješiti prije objave.
- **D-015/D-006 potvrđeno** prema prijedlogu: politika privatnosti na GitHub Pages, licenca MIT.

## Odluke 2026-12-11 (postavljanje koda)
- **D-018 – Struktura:** `:core` (čisti Kotlin: klasifikacija, periodi, validacija, statistika – testira se bez Androida) i `:app` (Compose UI, Room, DataStore). Ručni DI preko `TlakopisApp` umjesto Hilta (manje složenosti).
- **D-019 – Vrijeme mjerenja** sprema se kao lokalni datum-vrijeme (ISO string, bez sekundi). Vremenske zone se ne prate – za osobni dnevnik nije potrebno.
- **D-020 – Verzije:** AGP 9.5.3 (ugrađeni Kotlin), Kotlin 2.4.21, Gradle 9.9.4, compileSdk 37.1, targetSdk 37, minSdk 26, Compose BOM 2026.12.00, Room 2.8.5.
- **D-021 – Testne verzije:** GitHub Actions na svaki push na `main` pokreće testove i objavljuje APK kao pre-release `test-build`. Zajednički debug keystore je u repou (`app/debug.keystore`, nije tajna) da se novi APK može instalirati preko staroga.
- **D-022 – Ikona:** adaptive icon iz loga bez teksta (srce + EKG), bijela pozadina. `logo/play-store-icon-512.png` za Play.
- **D-023 – UI tekstovi** zasad su hrvatski izravno u kodu; prije dodavanja engleskog prebaciti u `strings.xml`.

## Odluke 2026-12-27 (Windows program i tlakomjer)
- **D-024 – Windows program `:desktop`** (Compose Multiplatform Desktop) koristi isti `:core` kao Android aplikacija. Razlog: Filipov mobitel je službeni i ne dopušta instalaciju APK-a, a stari Microlife BPA program (.NET 2.0) je zastario.
- **D-025 – Uvoz s tlakomjera Microlife BP A6 PC** (USB HID 04b4:5500) preko hid4java. Protokol je u `core/.../microlife/MicrolifeProtocol.kt`, prema otvorenom kodu (MIT) joergmlpts/blood-pressure-monitor i phako/bpm. Tlakomjer se samo čita (ne mijenjamo sat ni ID korisnika na uređaju). Isti kod se kasnije može koristiti za Android (USB OTG).
- **D-026 – Pohrana na PC-ju:** SQLite u `%LOCALAPPDATA%\Tlakopis\tlakopis.db`. Ponovno preuzimanje istih mjerenja ne stvara duplikate (UNIQUE na vrijeme + vrijednosti).
- **D-027 – Izvoz CSV** u formatu za hrvatski Excel: točka-zarez, UTF-8 s BOM-om.
- **D-028 – Instalacija:** GitHub Actions (windows-latest) gradi `Tlakopis-setup.msi` (s ugrađenom Javom, instalacija po korisniku) i objavljuje ga u release `test-build` uz APK.
- **Otvoreno:** BP A6 PC ima 2 korisnika; nije provjereno vraća li protokol mjerenja oba korisnika.

## Odluke 2026-12-27 (Windows v1.1)
- **D-029 – Postavljanje sata tlakomjera** (CMD 0x27, kao u joergmlpts/bpm_usb.py): gumb + opcija "kod svakog preuzimanja". Jedina naredba koja mijenja uređaj; samo na zahtjev korisnika.
- **D-030 – Cijeli zapis s tlakomjera** (32 znaka) sprema se u stupac `raw`. Polja 10–15 i 24–31 još nisu dekodirana (vjerojatno AFIB/IHB/MAM). Postavke → "Spremi sirove podatke" daje dump za analizu.
- **D-031 – Bez ponovnog prijenosa:** zapis s tlakomjera se ne uvozi ponovno ako postoji isti `raw`, isto vrijeme+vrijednosti, ili ga je korisnik obrisao (tablica `deleted_raw`).
- **D-032 – Ispravak godine:** tlakomjer je imao krivo podešen sat (godina 2049). Pravilo `year_fix` (npr. 2049 → 2026) ispravlja postojeća mjerenja i primjenjuje se na svako sljedeće preuzimanje. Popis prikazuje upozorenje za mjerenja s godinom u budućnosti. Datum pojedinog mjerenja može se ručno urediti.
- **D-033 – Sinkronizacija s Google Sheetsom (jednosmjerno, program → Sheet):** program kod pokretanja i nakon svake promjene zapisuje `tlakopis-sync.csv` (zarez, ISO datum) u odabranu datoteku u Drive mapi; Apps Script `tools/google-sheets/TlakopisSync.gs` je učitava (ručno ili svaki sat). Zadano piše u list "Arhiva" u starom formatu (Noć+Jutro → "Jutro", Popodne+Večer → "Podne") da formule u "Pregled" rade dalje.
- **D-034 – Popis mjerenja** u stilu tlakomjera: zasebni stupci SYS, DIA, Puls; svako mjerenje je zaseban red.
- **D-035 – Novi izgled Windows programa (2026-12-27):** bočni izbornik (Pregled, Mjerenja, Mjesečno, Postavke), početni pregled (zadnje mjerenje, prosjeci 7/30 dana, graf 30 dana), bijele kartice s tankim rubom, font Figtree (OFL, u resources), ikone Lucide (ISC, SVG). Graf: SYS puna, DIA isprekidana linija, vrijednosti pod mišem – serije se ne razlikuju samo bojom. Statusi kao pločice s točkom i tekstom. Smjernice iz ui-ux-pro-max (healthcare, minimalizam, kontrast ≥ 4.5:1).
- **D-036 – Stanje baterije se ne čita:** ni jedan poznati izvor protokola nema naredbu za bateriju; Tlakopis ne šalje nedokumentirane naredbe medicinskom uređaju.
- **D-037 – Javno predstavljanje:** README predstavlja Tlakopis kao otvorenu zamjenu za Microlife BPA program za BP A6 PC (s engleskim sažetkom), protokol je opisan u `docs/MICROLIFE_PROTOCOL.md`. Snimke zaslona s izmišljenim podacima u `docs/screenshots/`.
- **D-038 – Engleski jezik (2026-12-27):** Windows program ima hrvatski i engleski. Zadano prema jeziku Windowsa (hr/bs/sr → hrvatski, ostalo engleski), promjena u Postavke → Jezik (spremljeno u `setting.language`). Tekstovi su uz mjesto upotrebe kao `tr("hr", "en")`; jezik je Compose state pa se prozor odmah osvježi. Core enumi imaju `labelEn`. Engleski CSV: zarez i ISO datum. Datoteka za Google Sheets ostaje na hrvatskom (fiksni format za skriptu). README na GitHubu je na engleskom s hrvatskim sažetkom; interni dokumenti u `docs/` ostaju na hrvatskom.
- **D-039 – Baza izvan mape programa (2026-12-28):** MSI (jpackage, perUserInstall) instalira program u `%LOCALAPPDATA%\Tlakopis` i kod nadogradnje briše cijelu mapu – s njom se brisala i baza. Od v1.4 baza je u `%APPDATA%\Tlakopis\tlakopis.db` (ako stara postoji, kopira se). Odabir datoteke za Sheets (JFileChooser umjesto "Spremi kao") sad prvo **učita** mjerenja iz postojeće datoteke pa je tek onda zapiše; prazna baza nikad ne prepisuje datoteku s mjerenjima, a kod pokretanja s praznom bazom mjerenja se vraćaju iz datoteke. Apps Script ne briše Sheet ako je datoteka prazna. Ispravljen i duplikat kod mjerenja bez pulsa (NULL u UNIQUE).
- **D-040 – Popis po godinama i danima (2026-12-30):** Filip ima i 5–6 mjerenja dnevno, pa popis grupira godina → mjesec → dan (zaglavlje dana s danom u tjednu, prosjekom i statusom; mjerenja u danu od jutra prema večeri). Tekuća godina otvorena, ostale sklopljene. Doba dana prikazano neutralnom pločicom s ikonom (izlazak sunca, sunce, mjesec, mjesec sa zvijezdom) – boja ostaje samo za visinu tlaka. Mjesečni pregled po danu prikazuje sva mjerenja s vremenom, najviše podebljano. Samo prikaz – baza i uvozi nepromijenjeni.
- **D-041 – Excel izvoz (2026-12-30, Filip odabrao):** `.xlsx` s listom "Sažetak" (prosjeci po godini i mjesecu) i listom za svaku godinu; biblioteka fastexcel 0.20.4 (Apache 2.0, mala). CSV izvoz ostaje (Postavke).
