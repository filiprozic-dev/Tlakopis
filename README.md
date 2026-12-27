# Tlakopis

**Besplatan program za Windows i Android za praćenje krvnog tlaka – i otvorena zamjena za stari Microlife program
za tlakomjer Microlife BP A6 PC (AFIB).** Bez oglasa, bez računa, bez slanja podataka na internet.

> **English:** Tlakopis is a free, open-source (MIT) Windows app that downloads readings from the
> **Microlife BP A6 PC / BP A6 PC AFIB** blood pressure monitor over USB – a modern replacement for the outdated
> *Microlife Blood Pressure Analyzer* (BPA) software that still needs .NET 2.0. It also sets the monitor's clock,
> fixes readings with a wrong year, shows monthly averages and trends, and exports to CSV / Google Sheets.
> The UI is currently in Croatian. The USB protocol is documented in [docs/MICROLIFE_PROTOCOL.md](docs/MICROLIFE_PROTOCOL.md).
> Download: [Releases → test-build](https://github.com/filiprozic-dev/Tlakopis/releases/tag/test-build) → `Tlakopis-setup.msi`.

![Pregled](docs/screenshots/pregled.png)

## Imaš Microlife BP A6 PC?
Originalni Microlife program (BPA) je zastario i traži .NET 2.0. Tlakopis je moderna, besplatna zamjena:

- preuzima sva mjerenja s tlakomjera preko USB-a (više mjerenja dnevno, svako u svom redu),
- postavlja datum i sat tlakomjera prema računalu,
- ispravlja mjerenja s krivom godinom (npr. 2049 zbog krivo podešenog sata), i za sva buduća preuzimanja,
- ne uvozi dva puta ono što je već preneseno, čak ni nakon brisanja,
- prikazuje zadnje mjerenje, prosjeke 7 i 30 dana, prosjeke po dobu dana i mjesecu te graf,
- procjenjuje tlak prema europskim (ESC/ESH) ili američkim (AHA) smjernicama,
- izvozi u CSV za Excel i automatski sinkronizira s Google Sheetsom,
- radi na Windows 10/11, podaci ostaju samo na tvom računalu.

Provjereno s tlakomjerom **Microlife BP A6 PC AFIB**. Drugi Microlife tlakomjeri s istim USB protokolom
mogli bi raditi, ali nisu testirani – javi u
[Issues](https://github.com/filiprozic-dev/Tlakopis/issues) radi li tvoj model.

| Mjerenja | Mjesečni pregled |
|---|---|
| ![Mjerenja](docs/screenshots/mjerenja.png) | ![Mjesečno](docs/screenshots/mjesecno.png) |

<sub>Slike prikazuju izmišljena mjerenja.</sub>

## Kome je namijenjena
- Prvenstveno Filipu za osobnu upotrebu, ali tako da je može podijeliti s prijateljima i bilo kim drugim (javno na Google Playu).
- Android aplikacija za unos mjerenja, Windows program za tlakomjere Microlife s USB-om.

## Status
- **Android (2026-12-11):** MVP – unos/uređivanje/brisanje mjerenja, automatsko doba dana, procjena tlaka (ESC/ESH ili AHA), mjesečni pregled, postavke.
- **Windows v1.1 (2026-12-27):** preuzimanje s tlakomjera Microlife BP A6 PC (provjereno s pravim uređajem), postavljanje sata tlakomjera, ispravak krive godine, ručni unos i uređivanje, popis, mjesečni pregled s grafom, izvoz CSV, automatska sinkronizacija s Google Sheetsom ([upute](tools/google-sheets/README.md)).
- **Windows v1.2 (2026-12-27):** novi izgled (bočni izbornik, početni pregled sa zadnjim mjerenjem, prosjecima 7/30 dana i grafom s vrijednostima pod mišem).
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
| `docs/MICROLIFE_PROTOCOL.md` | USB protokol tlakomjera Microlife BP A6 PC |
| `docs/TECH_SPEC.md` | Tehnička specifikacija: model podataka, klasifikacija, ekrani, arhitektura |
| `docs/SHEETS_ANALYSIS.md` | Analiza postojećeg Google Sheets rješenja |
| `docs/DECISIONS.md` | Dnevnik odluka (ADR stil) |
| `docs/OPEN_QUESTIONS.md` | Otvorena pitanja i odgovori |
| `docs/ROADMAP.md` | Faze razvoja i objave |

## Ključna načela
1. **Privatnost prije svega** – podaci ostaju na uređaju; nema servera, analitike ni oglasa.
2. **Jednostavno za starije korisnike** – veliki brojevi, malo koraka do unosa.
3. **Nije medicinski uređaj** – aplikacija bilježi i prikazuje, ne dijagnosticira.

## Zahvale
Komunikacija s tlakomjerom temelji se na otvorenom radu projekata
[joergmlpts/blood-pressure-monitor](https://github.com/joergmlpts/blood-pressure-monitor) i [phako/bpm](https://github.com/phako/bpm).
Ikone: [Lucide](https://lucide.dev) (ISC). Font: [Figtree](https://github.com/erikdkennedy/figtree) (OFL).
Tlakopis nije povezan s tvrtkom Microlife; "Microlife" je zaštitni znak svog vlasnika.
