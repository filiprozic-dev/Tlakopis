# CLAUDE.md – upute za AI sesije na projektu Tlakopis

Pročitaj prvo ovo, zatim `docs/DECISIONS.md` i `docs/OPEN_QUESTIONS.md`.

## O projektu
- Aplikacija za praćenje krvnog tlaka: Android (`:app`, za Google Play) i Windows (`:desktop`, s uvozom s tlakomjera Microlife BP A6 PC). Besplatno, bez oglasa.
- Filipov mobitel je službeni (APK blokiran) – Windows program mu je glavni alat.
- Vlasnik: Filip. Komunikacija na **hrvatskom**. UI: Windows program hrvatski + engleski (D-038), Android zasad hrvatski. GitHub README na engleskom.
- Nastala kao zamjena za Google Sheets dnevnik – logika je opisana u `docs/SHEETS_ANALYSIS.md`.
- Dokumentacija se drži i u Drive mapi `F:\My Drive\IT\Development\Tlakopis`, kod je u GitHub repou.
- Lokalni build: `./gradlew :core:test :app:assembleDebug :desktop:test`. CI (GitHub Actions) objavljuje APK i Windows MSI kao release `test-build`.

## Pravila rada
- Ne brisati ni prepisivati postojeće datoteke bez pitanja.
- Svaku važnu tehničku odluku upisati u `docs/DECISIONS.md` (datum, odluka, razlog).
- Kad se pitanje iz `docs/OPEN_QUESTIONS.md` riješi, premjesti odgovor u DECISIONS.
- Ažuriraj "Status" u `README.md` na kraju sesije.
- Ne upisivati stvarna mjerenja korisnika u dokumentaciju ili testne podatke – koristiti izmišljene vrijednosti.
- Napomena: mapa je na Google Driveu – build artefakti (`build/`, `.gradle/`) ne bi trebali biti u njoj
  (spor sync, konflikti). Kod živi u git repou izvan Drivea.

## Tehnički okvir (potvrđeno 2026-12-11)
Kotlin + Jetpack Compose, Room (SQLite), MVVM, ručni DI (`TlakopisApp`), WorkManager/AlarmManager za podsjetnike,
bez INTERNET dozvole. Claude piše kod, Filip testira na mobitelu.
Kod: GitHub `filiprozic-dev/tlakopis` (javni, MIT). Detalji u `docs/TECH_SPEC.md`.
