# Tlakopis

Besplatna aplikacija za praćenje krvnog tlaka za Android i Windows. Bez oglasa, bez računa, bez praćenja korisnika.
Cilj: zamijeniti postojeći Google Sheets dnevnik ("Tlak") i ponuditi ga svima preko Google Playa.

## Kome je namijenjena
- Prvenstveno Filipu za osobnu upotrebu, ali tako da je može podijeliti s prijateljima i bilo kim drugim (javno na Google Playu).
- Samo mobitel (Android). Projekt kreće od nule: postoji samo Google Sheets dnevnik, nema postojećeg koda.

## Status
- **Android (2026-12-11):** MVP – unos/uređivanje/brisanje mjerenja, automatsko doba dana, procjena tlaka (ESC/ESH ili AHA), mjesečni pregled, postavke.
- **Windows v1.1 (2026-12-27):** preuzimanje s tlakomjera Microlife BP A6 PC (provjereno s pravim uređajem), postavljanje sata tlakomjera, ispravak krive godine, ručni unos i uređivanje, popis, mjesečni pregled s grafom, izvoz CSV, automatska sinkronizacija s Google Sheetsom ([upute](tools/google-sheets/README.md)).
- Sljedeće: dekodirati AFIB/MAM polja iz sirovih podataka, oba korisnika tlakomjera, PDF izvještaj, Play trgovina. Vidi [docs/ROADMAP.md](docs/ROADMAP.md).

## Windows program
1. Otvori [Releases → test-build](https://github.com/filiprozic-dev/Tlakopis/releases/tag/test-build) i skini `Tlakopis-setup.msi`.
2. Pokreni instalaciju (Windows može upozoriti da je izdavač nepoznat: "Više informacija" → "Svejedno pokreni").
3. Spoji tlakomjer USB kabelom i klikni **Preuzmi s tlakomjera**. Stari Microlife program mora biti zatvoren.

## Testna verzija na mobitelu
1. Na mobitelu otvori [Releases → test-build](https://github.com/filiprozic-dev/Tlakopis/releases/tag/test-build) i skini `tlakopis-test.apk`.
2. Otvori datoteku; Android će tražiti dopuštenje za instalaciju iz nepoznatih izvora (za preglednik ili Datoteke) – dopusti.
3. Nova verzija se instalira preko stare, podaci ostaju.

## Razvoj
- Otvori mapu projekta u Android Studiju / IntelliJ IDEA, ili iz terminala: `./gradlew :core:test :app:assembleDebug`.
- Windows program: `./gradlew :desktop:run`, instalacija: `./gradlew :desktop:packageMsi` (na Windowsima).
- Moduli: `core/` (logika i protokol tlakomjera, bez Androida), `app/` (Android), `desktop/` (Windows).

## Struktura mape
| Putanja | Sadržaj |
|---|---|
| `logo/` | Izvorni logo i ikona za Play (512×512) |
| `core/`, `app/`, `desktop/` | Kod (vidi Razvoj) |
| `CLAUDE.md` | Upute za AI sesije (čitati prvo) |
| `docs/TECH_SPEC.md` | Tehnička specifikacija: model podataka, klasifikacija, ekrani, arhitektura |
| `docs/SHEETS_ANALYSIS.md` | Analiza postojećeg Google Sheets rješenja |
| `docs/DECISIONS.md` | Dnevnik odluka (ADR stil) |
| `docs/OPEN_QUESTIONS.md` | Otvorena pitanja i odgovori |
| `docs/ROADMAP.md` | Faze razvoja i objave |

## Ključna načela
1. **Privatnost prije svega** – podaci ostaju na uređaju; nema servera, analitike ni oglasa.
2. **Jednostavno za starije korisnike** – veliki brojevi, malo koraka do unosa.
3. **Nije medicinski uređaj** – aplikacija bilježi i prikazuje, ne dijagnosticira.
