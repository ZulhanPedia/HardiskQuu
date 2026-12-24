/**
 * HardiskQuu — Google Apps Script Backend
 * Membuat halaman (sheet tab) terpisah untuk setiap hardisk secara otomatis.
 *
 * Cara Pasang:
 * 1. Buka Google Sheets baru (mis. "HardiskQuu_Database").
 * 2. Klik Ekstensi > Apps Script.
 * 3. Hapus kode lama, tempel seluruh kode ini, lalu Simpan.
 * 4. Klik Terapkan (Deploy) > Deployment baru > Aplikasi Web.
 *    - Jalankan sebagai: Saya
 *    - Yang memiliki akses: Siapa saja (Anyone)
 * 5. Salin URL Aplikasi Web lalu tempel ke menu Pengaturan HardiskQuu (Web & Android).
 */

// Biarkan kosong untuk memakai Spreadsheet tempat script ini ditempel
const TARGET_SPREADSHEET_ID = '';

function getWorkbook() {
  if (TARGET_SPREADSHEET_ID) {
    return SpreadsheetApp.openById(TARGET_SPREADSHEET_ID);
  }
  return SpreadsheetApp.getActiveSpreadsheet();
}

function cleanSheetName(name) {
  return String(name || 'Hardisk')
    .replace(/[:\\/?*[\]]/g, '_')
    .replace(/\s+/g, '_')
    .slice(0, 90);
}

function doPost(e) {
  try {
    const data = JSON.parse(e.postData.contents);
    const ss = getWorkbook();
    const disks = Array.isArray(data.disks) ? data.disks : [];

    // 1. Buat / perbarui sheet Ringkasan
    if (data.includeIndexSheet !== false) {
      let idxSheet = ss.getSheetByName('Ringkasan_Hardisk');
      if (!idxSheet) {
        idxSheet = ss.insertSheet('Ringkasan_Hardisk', 0);
      } else {
        idxSheet.clear();
      }
      const idxHeader = [
        'No', 'Nama Hardisk', 'Nama Sheet', 'Merek / Model',
        'Kapasitas', 'Lokasi Fisik', 'Jumlah Folder', 'Diperbarui', 'Catatan'
      ];
      const idxRows = disks.map(function (d, i) {
        return [
          i + 1,
          d.name || '',
          cleanSheetName(d.sheetName || d.name),
          d.brand || '',
          d.capacity || '',
          d.physicalLocation || '',
          Array.isArray(d.folders) ? d.folders.length : 0,
          d.updatedAt || '',
          d.notes || ''
        ];
      });
      idxSheet.getRange(1, 1, 1, idxHeader.length).setValues([idxHeader]).setFontWeight('bold').setBackground('#0F172A').setFontColor('#FFFFFF');
      if (idxRows.length > 0) {
        idxSheet.getRange(2, 1, idxRows.length, idxHeader.length).setValues(idxRows);
      }
      idxSheet.autoResizeColumns(1, idxHeader.length);
    }

    // 2. Buat / perbarui sheet terpisah untuk setiap hardisk
    disks.forEach(function (disk) {
      const sheetName = cleanSheetName(disk.sheetName || disk.name);
      let sheet = ss.getSheetByName(sheetName);
      if (!sheet) {
        sheet = ss.insertSheet(sheetName);
      } else {
        sheet.clear();
      }

      const metaRows = [
        ['Hardisk', disk.name || '', 'Merek', disk.brand || '-', 'Kapasitas', disk.capacity || '-'],
        ['Lokasi Fisik', disk.physicalLocation || '-', 'Koneksi', disk.connectionType || '-', 'Diperbarui', disk.updatedAt || '-'],
        ['Foto Hardisk', disk.hasDrivePhoto ? 'Ada' : '-', 'Screenshot', disk.hasScreenshot ? 'Ada' : '-', 'Total Folder', (disk.folders || []).length]
      ];
      sheet.getRange(1, 1, metaRows.length, 6).setValues(metaRows).setBackground('#F1F5F9');

      const header = ['No', 'Nama Folder', 'Nama Asli', 'Kategori', 'Ukuran', 'Sumber', 'Catatan Isi', 'Tanggal'];
      sheet.getRange(5, 1, 1, header.length).setValues([header]).setFontWeight('bold').setBackground('#059669').setFontColor('#FFFFFF');

      const folders = Array.isArray(disk.folders) ? disk.folders : [];
      if (folders.length > 0) {
        const rows = folders.map(function (f, i) {
          return [
            i + 1,
            f.name || '',
            f.rawName || f.name || '',
            f.category || 'Lainnya',
            f.sizeText || '-',
            f.addedVia || 'manual',
            f.itemNote || '',
            f.addedAt || ''
          ];
        });
        sheet.getRange(6, 1, rows.length, header.length).setValues(rows);
      }
      sheet.autoResizeColumns(1, header.length);
    });

    return ContentService
      .createTextOutput(JSON.stringify({ ok: true, sheetsUpdated: disks.length }))
      .setMimeType(ContentService.MimeType.JSON);
  } catch (err) {
    return ContentService
      .createTextOutput(JSON.stringify({ ok: false, error: String(err) }))
      .setMimeType(ContentService.MimeType.JSON);
  }
}

function doGet() {
  return ContentService
    .createTextOutput(JSON.stringify({ ok: true, service: 'HardiskQuu Sheets Sync' }))
    .setMimeType(ContentService.MimeType.JSON);
}