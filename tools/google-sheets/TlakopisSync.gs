/**
 * Tlakopis → Google Sheets
 *
 * Učitava CSV koji Windows program Tlakopis zapisuje u Google Drive mapu (Postavke → Sinkronizacija)
 * i upisuje mjerenja u list ove tablice. Sinkronizacija je jednosmjerna: program → tablica.
 *
 * Postavljanje (jednom):
 *  1. U Google Sheetu: Proširenja → Apps Script, obriši sadržaj i zalijepi ovu datoteku. Spremi.
 *  2. Po potrebi promijeni CONFIG ispod.
 *  3. Osvježi tablicu – pojavi se izbornik "Tlakopis". Klikni "Sinkroniziraj sada" i odobri pristup Driveu.
 *  4. Za automatsku sinkronizaciju: Tlakopis → "Uključi automatsku sinkronizaciju".
 */
const CONFIG = {
  /** Ime datoteke koju zapisuje program (mora biti jedinstveno na tvom Driveu). */
  FILE_NAME: 'tlakopis-sync.csv',
  /** List u koji se upisuju mjerenja. */
  TARGET_SHEET: 'Arhiva',
  /**
   * true: format starog lista "Arhiva" (Datum, Vrijeme, Period, Sistolički, Dijastolički, Puls, Napomena, Mjesec),
   * doba dana svedeno na "Jutro"/"Podne" jer na to računaju formule u listu "Pregled".
   * false: sva 4 doba dana (Noć, Jutro, Popodne, Večer), bez stupca Mjesec.
   */
  ARHIVA_FORMAT: true,
};

function onOpen() {
  SpreadsheetApp.getUi()
    .createMenu('Tlakopis')
    .addItem('Sinkroniziraj sada', 'syncTlakopis')
    .addItem('Uključi automatsku sinkronizaciju (svaki sat)', 'installHourlyTrigger')
    .addItem('Isključi automatsku sinkronizaciju', 'removeTriggers')
    .addToUi();
}

function syncTlakopis() {
  const file = findSyncFile_();
  const rows = parseCsv_(file.getBlob().getDataAsString('UTF-8'));
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const sheet = ss.getSheetByName(CONFIG.TARGET_SHEET) || ss.insertSheet(CONFIG.TARGET_SHEET);

  const header = CONFIG.ARHIVA_FORMAT
    ? ['Datum', 'Vrijeme', 'Period', 'Sistolički', 'Dijastolički', 'Puls', 'Napomena', 'Mjesec']
    : ['Datum', 'Vrijeme', 'Doba dana', 'Sistolički', 'Dijastolički', 'Puls', 'Napomena'];
  const width = header.length;

  const values = rows.map(function (r) {
    const period = CONFIG.ARHIVA_FORMAT ? toArhivaPeriod_(r.period) : r.period;
    const row = [r.date, r.time, period, r.sys, r.dia, r.pulse, r.note];
    if (CONFIG.ARHIVA_FORMAT) row.push(null); // formula za Mjesec dolazi ispod
    return row;
  });

  // Sigurnost: prazna datoteka nikad ne briše postojeća mjerenja u Sheetu.
  if (!values.length) {
    ss.toast('Datoteka nema mjerenja – Sheet nije mijenjan.', 'Tlakopis');
    return;
  }

  sheet.getRange(1, 1, 1, width).setValues([header]).setFontWeight('bold');
  const last = Math.max(sheet.getLastRow(), 2);
  sheet.getRange(2, 1, last - 1, width).clearContent();

  if (values.length) {
    sheet.getRange(2, 1, values.length, width).setValues(values);
    sheet.getRange(2, 1, values.length, 1).setNumberFormat('dd.mm.yyyy.');
    sheet.getRange(2, 2, values.length, 1).setNumberFormat('HH:mm');
    if (CONFIG.ARHIVA_FORMAT) {
      sheet.getRange(2, 8, values.length, 1).setFormulaR1C1('=IF(RC1="", "", TEXT(RC1, "yyyy.mm."))');
    }
  }
  sheet.setFrozenRows(1);
  ss.toast(values.length + ' mjerenja učitano iz ' + CONFIG.FILE_NAME, 'Tlakopis');
}

function installHourlyTrigger() {
  removeTriggers();
  ScriptApp.newTrigger('syncTlakopis').timeBased().everyHours(1).create();
  SpreadsheetApp.getActiveSpreadsheet().toast('Automatska sinkronizacija uključena (svaki sat).', 'Tlakopis');
}

function removeTriggers() {
  ScriptApp.getProjectTriggers()
    .filter(function (t) { return t.getHandlerFunction() === 'syncTlakopis'; })
    .forEach(function (t) { ScriptApp.deleteTrigger(t); });
}

/** Najnovija datoteka zadanog imena (ako ih ima više). */
function findSyncFile_() {
  const it = DriveApp.getFilesByName(CONFIG.FILE_NAME);
  let newest = null;
  while (it.hasNext()) {
    const f = it.next();
    if (!newest || f.getLastUpdated() > newest.getLastUpdated()) newest = f;
  }
  if (!newest) throw new Error('Datoteka "' + CONFIG.FILE_NAME + '" nije pronađena na Google Driveu.');
  return newest;
}

/** CSV iz programa: datum,vrijeme,doba_dana,sistolicki,dijastolicki,puls,napomena */
function parseCsv_(text) {
  const data = Utilities.parseCsv(text.replace(/^\uFEFF/, ''));
  if (!data.length || data[0][0] !== 'datum') throw new Error('Neočekivan format datoteke.');
  return data.slice(1).filter(function (r) { return r.length >= 6 && r[0]; }).map(function (r) {
    const d = r[0].split('-').map(Number);
    const t = r[1].split(':').map(Number);
    return {
      // Serijski brojevi kao u Sheetsu (dani od 30.12.1899.), neovisno o vremenskoj zoni skripte.
      date: (Date.UTC(d[0], d[1] - 1, d[2]) - Date.UTC(1899, 11, 30)) / 86400000,
      time: (t[0] * 60 + t[1]) / 1440,
      period: r[2],
      sys: Number(r[3]),
      dia: Number(r[4]),
      pulse: r[5] === '' ? '' : Number(r[5]),
      note: r[6] || '',
    };
  });
}

function toArhivaPeriod_(p) {
  return (p === 'Noć' || p === 'Jutro') ? 'Jutro' : 'Podne';
}
