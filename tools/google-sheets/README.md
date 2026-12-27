# Sinkronizacija s Google Sheetsom

`TlakopisSync.gs` je Apps Script za Google Sheet. Učitava datoteku koju Windows program Tlakopis
zapisuje u Google Drive mapu i upisuje mjerenja u list tablice. Upute za postavljanje su na vrhu skripte.

Tok podataka (jednosmjerno): tlakomjer → Tlakopis (PC) → `tlakopis-sync.csv` u Drive mapi → Google Drive → skripta → list u Sheetu.
