# Analiza postojećeg Google Sheets rješenja ("Tlak")

Izvor: Google Sheet "Tlak" (locale en_GB, datumi u formatu dd.mm.yyyy.). Analizirano 11.12.2026.

## List "Arhiva" – sirovi podaci (1 red = 1 mjerenje)
| Stupac | Naziv | Tip | Napomena |
|---|---|---|---|
| A | Datum | datum | |
| B | Vrijeme | vrijeme (HH:mm) | |
| C | Period | tekst: `Jutro` / `Podne` | "Podne" se koristi i za popodnevna/večernja mjerenja (npr. 17:30, 18:00) |
| D | Sistolički | broj (mmHg) | |
| E | Dijastolički | broj (mmHg) | |
| F | Puls | broj (otk/min) | |
| G | Napomena | tekst, opcionalno | |
| H | Mjesec | formula `TEXT(A, "yyyy.mm.")` | ključ za mjesečno filtriranje |

Unos ide preko forme na listu "Pregled" (polja Sist/Dija/Puls/Napomena + checkbox "Spremi (označi)"),
vjerojatno Apps Script koji upisuje red u Arhivu s trenutnim datumom/vremenom i određuje Period.
Opaženo u podacima: moguć testni unos (1/1/1) i dupli unosi u razmaku od minute → aplikaciji treba
**validacija raspona** i **zaštita od duplog spremanja**.

## List "Pregled" – mjesečni pregled
- **Odabrani mjesec** (L3, format `yyyy.mm.`).
- **Statistika mjeseca:** prosjek jutarnjeg tlaka, prosjek popodnevnog tlaka, ukupni mjesečni prosjek
  (sist/dija, zaokruženo), prosječni puls, broj mjerenja.
- **Tablica po danima** (svi dani mjeseca): Jutro (vrijeme, sist, dija, puls), Podne (isto),
  Dnevni sažetak (prosj. sist, prosj. dija = prosjek jutarnjeg i popodnevnog), Status, Napomene (spojene s "; ").
  Ako u jednom periodu ima više mjerenja – uzima se prosjek (AVERAGEIFS); vrijeme = prvo mjerenje.
- **Graf:** linijski "Mjesečni trend krvnog tlaka", X = datum, Y = 0–200 mmHg, dvije serije
  (prosj. sist, prosj. dija po danu).

## Klasifikacija (stupac Status) – odgovara AHA/ACC 2017
Redoslijed provjere (prvo što vrijedi):
1. `sist > 180` ILI `dija > 120` → **Hipertenzivna kriza**
2. `sist ≥ 140` ILI `dija ≥ 90` → **Visoki tlak (2. st.)**
3. `sist ≥ 130` ILI `dija ≥ 80` → **Visoki tlak (1. st.)**
4. `sist ≥ 120` I `dija < 80` → **Povišen**
5. inače → **Normalan**

## Bojanje (uvjetno oblikovanje)
| Raspon | Sistolički | Dijastolički | Boja |
|---|---|---|---|
| normalno | < 120 | < 80 | zelena |
| povišeno | 120–129 | – | žuta |
| 1. stupanj | 130–139 | 80–89 | narančasta |
| 2. stupanj+ | ≥ 140 | ≥ 90 | crvena/ružičasta, bold |

## Ograničenja Sheets rješenja (što app treba popraviti)
- Formule pokrivaju samo redove 2–100 Arhive (≈ 50 dana s 2 mjerenja).
- Samo dva perioda (Jutro/Podne); nema večernjeg.
- Nema podsjetnika, izvoza za liječnika, ni rada bez interneta na mobitelu.
