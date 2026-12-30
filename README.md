# Tlakopis

**A free, open-source blood pressure app for Windows – and a modern replacement for the outdated Microlife software
(Blood Pressure Analyzer, BPA) for the Microlife BP A6 PC / BP A6 PC AFIB monitor.**
No ads, no account, nothing is sent to the internet. English and Croatian user interface.

🇭🇷 [Na hrvatskom ↓](#na-hrvatskom)

![Overview](docs/screenshots/overview.png)

## Download
1. Open [Releases → test-build](https://github.com/filiprozic-dev/Tlakopis/releases/tag/test-build) and download `Tlakopis-setup.msi`.
2. Run the installer. Windows may warn about an unknown publisher: click "More info" → "Run anyway".
3. Connect the monitor with its USB cable and click **Download from monitor**. Close the old Microlife software first.

The language follows Windows (Croatian or English) and can be changed in **Settings → Language**.
A new version installs over the old one; your readings are kept.

## Do you own a Microlife BP A6 PC?
The original Microlife BPA software is outdated and still needs .NET 2.0. Tlakopis does the job on Windows 10/11:

- downloads all readings from the monitor over USB (several readings a day, each on its own row),
- sets the monitor's date and time from your computer,
- fixes readings with a wrong year (e.g. 2049 after the clock was set wrong) – also for every future download,
- never imports the same reading twice, not even after you delete it,
- shows the latest reading, 7- and 30-day averages, averages by time of day and month, and a trend chart,
- rates blood pressure according to European (ESC/ESH) or American (AHA) guidelines,
- exports to Excel (one sheet per year plus a summary) or CSV, and can keep a Google Sheet up to date automatically ([how-to](tools/google-sheets/README.md)),
- keeps your data only on your computer.

Tested with the **Microlife BP A6 PC AFIB**. Other Microlife monitors that use the same USB protocol might work but
are untested – please tell us in [Issues](https://github.com/filiprozic-dev/Tlakopis/issues) whether yours does.
The USB protocol is documented in [docs/MICROLIFE_PROTOCOL.md](docs/MICROLIFE_PROTOCOL.md).

| Readings | Monthly overview |
|---|---|
| ![Readings](docs/screenshots/readings.png) | ![Monthly](docs/screenshots/monthly.png) |

<sub>Screenshots show invented readings.</sub>

## Status
- **Windows 1.5 (2026-12-30):** readings grouped by year, month and day (day header with average; time-of-day icons), Excel export with a summary sheet and one sheet per year.
- **Windows 1.4 (2026-12-28):** readings are kept when installing a new version (database moved to `%APPDATA%\Tlakopis`); choosing an existing Google Sheets sync file loads its readings instead of overwriting it.
- **Windows 1.3 (2026-12-27):** English user interface, language choice in Settings, English CSV export.
- **Windows 1.2 (2026-12-27):** new design – sidebar, overview with latest reading, 7/30-day averages and a chart with hover values.
- **Windows 1.1 (2026-12-27):** download from the Microlife BP A6 PC (verified on a real device), set monitor clock, year correction,
  manual entry and editing, monthly overview, CSV export, automatic Google Sheets sync.
- **Android (2026-12-11):** MVP for manual entry (test APK in the same release; not on Google Play yet).
- Next: decode the AFIB/MAM fields from raw data, second user of the monitor, PDF report, Google Play. See [docs/ROADMAP.md](docs/ROADMAP.md).
- Battery level: not available – no known command in the protocol, and Tlakopis does not send undocumented commands to a medical device.

## Development
- Kotlin, Compose Multiplatform (Windows), Jetpack Compose (Android), SQLite. Build: `./gradlew :core:test :app:assembleDebug :desktop:test`.
- Windows app: `./gradlew :desktop:run`; installer: `./gradlew :desktop:packageMsi` (on Windows).
- Modules: `core/` (logic and monitor protocol, no Android), `app/` (Android), `desktop/` (Windows).
- GitHub Actions builds the APK and MSI on every push to `main` and publishes them as the `test-build` release.
- Project documentation in `docs/` (decision log, roadmap, tech spec) is written in Croatian.

| Path | Content |
|---|---|
| `core/`, `app/`, `desktop/` | Code |
| `docs/MICROLIFE_PROTOCOL.md` | USB protocol of the Microlife BP A6 PC (English) |
| `docs/TECH_SPEC.md` | Technical specification |
| `docs/DECISIONS.md` | Decision log |
| `docs/ROADMAP.md`, `docs/OPEN_QUESTIONS.md` | Roadmap and open questions |
| `docs/SHEETS_ANALYSIS.md` | Analysis of the original Google Sheets log |
| `tools/google-sheets/` | Apps Script for Google Sheets sync |
| `CLAUDE.md` | Instructions for AI coding sessions |

## Principles
1. **Privacy first** – data stays on your device; no server, analytics or ads.
2. **Easy for older users** – large numbers, few steps.
3. **Not a medical device** – Tlakopis records and displays readings; it does not diagnose. Ask your doctor.

## Credits
Communication with the monitor is based on the open-source work of
[joergmlpts/blood-pressure-monitor](https://github.com/joergmlpts/blood-pressure-monitor) and [phako/bpm](https://github.com/phako/bpm).
Icons: [Lucide](https://lucide.dev) (ISC). Font: [Figtree](https://github.com/erikdkennedy/figtree) (OFL).
Tlakopis is not affiliated with Microlife; "Microlife" is a trademark of its owner. License: MIT.

---

## Na hrvatskom
**Tlakopis je besplatan program za praćenje krvnog tlaka za Windows i otvorena zamjena za stari Microlife program
za tlakomjer Microlife BP A6 PC (AFIB).** Bez oglasa, bez računa, bez slanja podataka na internet.

1. Otvori [Releases → test-build](https://github.com/filiprozic-dev/Tlakopis/releases/tag/test-build) i skini `Tlakopis-setup.msi`.
2. Pokreni instalaciju (ako Windows upozori na nepoznatog izdavača: "Više informacija" → "Svejedno pokreni").
3. Spoji tlakomjer USB kabelom i klikni **Preuzmi s tlakomjera**. Stari Microlife program mora biti zatvoren.

Program preuzima sva mjerenja, postavlja sat tlakomjera, ispravlja krivu godinu, ne uvozi ista mjerenja dvaput,
prikazuje prosjeke i graf, izvozi u CSV i sinkronizira s Google Sheetsom. Jezik se bira u **Postavke → Jezik**.

![Pregled](docs/screenshots/pregled.png)
