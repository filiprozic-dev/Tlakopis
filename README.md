# Tlakopis

Besplatna Android aplikacija za praćenje krvnog tlaka. Bez oglasa, bez računa, bez praćenja korisnika.
Cilj: zamijeniti postojeći Google Sheets dnevnik ("Tlak") i ponuditi ga svima preko Google Playa.

## Kome je namijenjena
- Prvenstveno Filipu za osobnu upotrebu, ali tako da je može podijeliti s prijateljima i bilo kim drugim (javno na Google Playu).
- Samo mobitel (Android). Projekt kreće od nule: postoji samo Google Sheets dnevnik, nema postojećeg koda.

## Status
- **Faza:** MVP u izradi (2026-12-11). Radi: unos/uređivanje/brisanje mjerenja, automatski period dana, procjena tlaka (ESC/ESH ili AHA), mjesečni pregled, postavke.
- Sljedeće: graf, podsjetnici, izvoz CSV/PDF, uvoz iz tablice. Vidi [docs/ROADMAP.md](docs/ROADMAP.md).

## Testna verzija na mobitelu
1. Na mobitelu otvori [Releases → test-build](https://github.com/filiprozic-dev/Tlakopis/releases/tag/test-build) i skini `tlakopis-test.apk`.
2. Otvori datoteku; Android će tražiti dopuštenje za instalaciju iz nepoznatih izvora (za preglednik ili Datoteke) – dopusti.
3. Nova verzija se instalira preko stare, podaci ostaju.

## Razvoj
- Otvori mapu projekta u Android Studiju, ili iz terminala: `./gradlew :core:test :app:assembleDebug`.
- Moduli: `core/` (logika, bez Androida), `app/` (aplikacija).

## Struktura mape
| Putanja | Sadržaj |
|---|---|
| `logo/` | Izvorni logo i ikona za Play (512×512) |
| `core/`, `app/` | Kod (vidi Razvoj) |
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
