# Tehnička specifikacija – Tlakopis (v0.2, 2026-12-11)

> Odluke u `DECISIONS.md`. Stavke označene ❓ još čekaju odgovor.

## 1. Platforma i stack (prijedlog)
- **Jezik/UI:** Kotlin + Jetpack Compose, Material 3 (dinamičke boje isključene – brand boje iz loga).
- **minSdk 26** (Android 8.0), **targetSdk** = najnoviji koji Play traži u trenutku objave.
- **Arhitektura:** MVVM + Repository, jedan `:app` modul na početku.
- **Pohrana:** Room (SQLite) lokalno. Bez dodatnog šifriranja (Android FBE).
- **Grafovi:** Vico (Compose-native) ili vlastiti Canvas.
- **Podsjetnici:** AlarmManager (točno vrijeme) / WorkManager, notifikacije (POST_NOTIFICATIONS na 13+).
- **Izvoz:** CSV (Storage Access Framework) i PDF izvještaj za liječnika (android.graphics.pdf).
- **Bez INTERNET dozvole** → jak argument privatnosti u opisu na Playu i u Data safety obrascu.
- **Backup:** Android Auto Backup (Google Drive korisnika) + ručni izvoz/uvoz datoteke.

## 2. Model podataka
```kotlin
@Entity(tableName = "reading")
data class Reading(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val measuredAt: Instant,          // datum + vrijeme mjerenja
    val zoneId: String,               // vremenska zona pri unosu
    val systolic: Int,                // mmHg
    val diastolic: Int,               // mmHg
    val pulse: Int?,                  // otk/min, opcionalno
    val period: DayPeriod,            // NIGHT / MORNING / AFTERNOON / EVENING – izračunato iz vremena, može se ručno promijeniti
    val note: String? = null,
    val createdAt: Instant,
)
```
Validacija: sist 60–260, dija 30–160, puls 30–220, sist > dija; upozorenje (ne blokada) za neobične vrijednosti.
Duplikat: isto mjerenje unutar 2 min → pitati korisnika.

## 3. Domenska logika
- **Klasifikacija:** zadano ESC/ESH (optimalan < 120/80, normalan 120–129/80–84, visoko-normalan 130–139/85–89,
  hipertenzija 1. st. 140–159/90–99, 2. st. 160–179/100–109, 3. st. ≥ 180/≥ 110; viša od dvije kategorije odlučuje).
  Opcija: AHA 2017 kao u Sheetsu (vidi `SHEETS_ANALYSIS.md`). Čiste Kotlin funkcije s unit testovima.
- **Period:** Noć 00–06, Jutro 06–12, Popodne 12–18, Večer 18–24 (granice podesive), automatski iz vremena mjerenja.
- **Dnevni sažetak:** prosjek svih mjerenja dana; status iz dnevnog prosjeka.
- **Mjesečna statistika:** prosjek po periodu, ukupni prosjek, prosj. puls, broj mjerenja, min/max.

## 4. Ekrani (MVP)
1. **Početna** – zadnje mjerenje s bojom statusa, gumb "+ Novo mjerenje", kratki 7-dnevni trend.
2. **Unos** – tri velika numerička polja (sist/dija/puls), datum/vrijeme (zadano sada), napomena, Spremi.
3. **Mjesec** – odabir mjeseca, statistika, tablica po danima (jutro/popodne/status) kao u Sheetsu.
4. **Graf** – linijski trend (7 / 30 / 90 dana / mjesec), zone boja u pozadini.
5. **Povijest** – popis svih mjerenja, uređivanje/brisanje.
6. **Postavke** – podsjetnici, granice perioda, izvoz/uvoz, jezik, o aplikaciji + medicinska izjava.

## 5. Uvoz
- **Iz tablice:** CSV/XLSX iz bilo kojeg alata; korisnik mapira stupce (datum, vrijeme, sist, dija, puls, napomena), pregled prije spremanja.
- **Fotografijom (kasnija faza):** ML Kit Text Recognition (bundled model, radi bez interneta) čita ručno pisani dnevnik;
  rezultat se prikazuje u tablici za ispravak prije spremanja. Rukopis je nepouzdan – obavezna ručna provjera.

## 6. Dizajn
- Logo: tamno-tirkizno srce s crvenom EKG linijom, tekst "Tlakopis", bijela zaobljena podloga.
- Za launcher ikonu treba **adaptive icon** (foreground bez teksta + pozadina) i monokromna verzija (Android 13+).
- Brand boje (procjena iz loga, potvrditi): tamna tirkizna ~#1F4E5A, crvena ~#E53935.
- Pristupačnost: velika slova, kontrast, status ne samo bojom nego i tekstom.

## 7. Objava na Google Play
- Developer račun (jednokratno 25 USD). Novi **osobni** računi moraju proći zatvoreno testiranje s
  ≥ 12 testera kroz 14 dana prije produkcije.
- **Health apps declaration** + **Data safety** obrazac + javna **politika privatnosti** (URL) – obavezno.
- Medicinska izjava: "nije medicinski uređaj, ne zamjenjuje liječnika".
- Potpisivanje: Play App Signing, upload key čuvati izvan Drivea (ili sigurno).
