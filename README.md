# Tlakopis

Besplatna Android aplikacija za praćenje krvnog tlaka. Bez oglasa, bez računa, bez praćenja korisnika.
Cilj: zamijeniti postojeći Google Sheets dnevnik ("Tlak") i ponuditi ga svima preko Google Playa.

## Kome je namijenjena
- Prvenstveno Filipu za osobnu upotrebu, ali tako da je može podijeliti s prijateljima i bilo kim drugim (javno na Google Playu).
- Samo mobitel (Android). Projekt kreće od nule: postoji samo Google Sheets dnevnik, nema postojećeg koda.

## Status
- **Faza:** planiranje završeno 2026-12-11; sljedeće je postavljanje Android projekta.
- Čeka se GitHub repo `filiprozic-dev/tlakopis` i odgovori na preostala pitanja: [docs/OPEN_QUESTIONS.md](docs/OPEN_QUESTIONS.md)

## Struktura mape
| Putanja | Sadržaj |
|---|---|
| `logo/` | Izvorni logo (1254×1254 PNG) |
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
