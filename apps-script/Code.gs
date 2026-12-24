/**
 * HardiskQuu — Google Apps Script (Sync + Gemini AI Auto-Scan)
 *
 * Fitur Utama:
 * 1. Menu "HardiskQuu AI" langsung di Google Sheets:
 *    - Scan Screenshot (Sidebar): unggah screenshot folder/foto hardisk langsung dari Sheets.
 *    - Scan Folder Drive (HardiskQuu_Inbox): otomatis baca semua screenshot dari folder Drive.
 *    - Perbarui Ringkasan Hardisk: hitung ulang tab Ringkasan_Hardisk.
 *    - Atur Gemini API Key: simpan API key dengan aman di Script Properties (bukan di kode).
 * 2. Web App Webhook (doPost):
 *    - Sinkronisasi penuh dari aplikasi HardiskQuu Web & Android.
 *    - Mode "scan_and_insert": terima gambar base64, baca via Gemini AI, langsung simpan ke sheet.
 *
 * Cara Pasang:
 * 1. Buka Google Sheets baru (mis. "HardiskQuu_Database").
 * 2. Klik Ekstensi > Apps Script.
 * 3. Hapus kode lama, tempel seluruh kode ini, lalu klik Simpan.
 * 4. Muat ulang (refresh) tab Google Sheets Anda -> muncul menu "HardiskQuu AI".
 * 5. Klik menu HardiskQuu AI > Atur Gemini API Key, lalu masukkan API key Anda.
 * 6. (Opsional untuk sync Web/Android) Klik Terapkan > Deployment baru > Aplikasi Web
 *    - Jalankan sebagai: Saya | Yang memiliki akses: Siapa saja (Anyone)
 *    - Salin URL Aplikasi Web ke menu Pengaturan di HardiskQuu Web & Android.
 */

// Spreadsheet ID terpasang: https://docs.google.com/spreadsheets/d/1twY5qlRldHfMqFJ9fFpnQj6UsAsufcRs7JsZw-t1Jl8/edit?hl=id&gid=0#gid=0
const TARGET_SPREADSHEET_ID = 'https://docs.google.com/spreadsheets/d/1twY5qlRldHfMqFJ9fFpnQj6UsAsufcRs7JsZw-t1Jl8/edit?hl=id&gid=0#gid=0';
const SHEET_PREFIX = 'Ai Disk';
const DEFAULT_NAMING_STYLE = 'clean_title';
const DEFAULT_CUSTOM_PROMPT = 'Prioritaskan nama folder utama, abaikan folder sistem seperti $RECYCLE.BIN dan System Volume Information.';
const GEMINI_MODEL = 'gemini-3.5-flash-lite';
const GEMINI_FALLBACK_MODEL = 'gemini-helium';
const INDEX_SHEET_NAME = 'Ringkasan_Hardisk';
const INBOX_FOLDER_NAME = 'HardiskQuu_Inbox';
const DONE_FOLDER_NAME = 'Selesai';
const FOLDER_HEADER = ['No', 'Nama Folder', 'Nama Asli', 'Lokasi Folder', 'Kategori', 'Ukuran', 'Sumber', 'Catatan Isi', 'Tanggal'];

function onOpen() {
  SpreadsheetApp.getUi()
    .createMenu('HardiskQuu AI')
    .addItem('Scan Screenshot (Sidebar)', 'showScanSidebar')
    .addItem('Scan Folder Drive (HardiskQuu_Inbox)', 'scanDriveInboxFolder')
    .addItem('Perbarui Ringkasan Hardisk', 'rebuildIndexSheet')
    .addSeparator()
    .addItem('Atur Gemini API Key', 'setGeminiApiKeyPrompt')
    .addItem('Buat Folder Inbox di Drive', 'ensureInboxFolder')
    .addToUi();
}

function getWorkbook(overrideId) {
  const id = String(overrideId || TARGET_SPREADSHEET_ID || '').trim();
  if (id) {
    return SpreadsheetApp.openById(id);
  }
  return SpreadsheetApp.getActiveSpreadsheet();
}

function cleanSheetName(name) {
  const cleaned = String(name || 'Hardisk')
    .replace(/[:\\/?*[\]]/g, '_')
    .replace(/\s+/g, '_')
    .replace(/_+/g, '_')
    .replace(/^_|_$/g, '');
  return (cleaned || 'Hardisk').slice(0, 90);
}

function getTodayIso() {
  return Utilities.formatDate(new Date(), Session.getScriptTimeZone() || 'Asia/Jakarta', 'yyyy-MM-dd');
}

function getGeminiApiKey() {
  return (PropertiesService.getScriptProperties().getProperty('GEMINI_API_KEY') || '').trim();
}

function setGeminiApiKeyPrompt() {
  const ui = SpreadsheetApp.getUi();
  const current = getGeminiApiKey();
  const hint = current ? ' (saat ini sudah tersimpan, isi ulang untuk mengganti)' : '';
  const res = ui.prompt(
    'Atur Gemini API Key',
    'Tempel Gemini API Key dari Google AI Studio' + hint + ':\nKey disimpan aman di Script Properties.',
    ui.ButtonSet.OK_CANCEL
  );
  if (res.getSelectedButton() !== ui.Button.OK) return;
  const key = (res.getResponseText() || '').trim();
  if (!key) {
    ui.alert('API Key tidak boleh kosong.');
    return;
  }
  PropertiesService.getScriptProperties().setProperty('GEMINI_API_KEY', key);
  ui.alert('Gemini API Key berhasil disimpan.');
}

function getHardiskSheetNames() {
  const ss = getWorkbook();
  return ss.getSheets()
    .map(function (s) { return s.getName(); })
    .filter(function (name) { return name !== INDEX_SHEET_NAME; });
}

function showScanSidebar() {
  const html =
    '<!DOCTYPE html>' +
    '<html><head><base target="_top"><meta charset="utf-8">' +
    '<style>' +
    'body{font-family:system-ui,-apple-system,sans-serif;padding:12px;color:#0f172a;font-size:13px;background:#f8fafc;}' +
    'h3{margin:0 0 6px;font-size:15px;}' +
    'p{margin:0 0 10px;color:#64748b;font-size:12px;line-height:1.4;}' +
    'label{display:block;font-weight:600;margin:10px 0 4px;font-size:12px;}' +
    'select,input[type=text],input[type=file]{width:100%;box-sizing:border-box;padding:7px;border:1px solid #cbd5e1;border-radius:8px;background:#fff;font-size:12px;}' +
    'button{margin-top:14px;width:100%;padding:10px;border:0;border-radius:8px;background:#059669;color:#fff;font-weight:600;font-size:13px;cursor:pointer;}' +
    'button:disabled{opacity:.55;cursor:wait;}' +
    '#status{margin-top:12px;padding:9px;border-radius:8px;font-size:12px;display:none;white-space:pre-wrap;line-height:1.4;}' +
    '.ok{background:#ecfdf5;color:#065f46;border:1px solid #a7f3d0;}' +
    '.err{background:#fef2f2;color:#991b1b;border:1px solid #fecaca;}' +
    '</style></head><body>' +
    '<h3>Scan Screenshot AI</h3>' +
    '<p>Unggah screenshot daftar folder dan/atau foto hardisk. Gemini AI akan membaca otomatis lalu memasukkannya ke tab sheet.</p>' +
    '<label>Target Sheet Hardisk</label>' +
    '<select id="target"><option value="__NEW__">+ Buat Sheet Baru Otomatis</option></select>' +
    '<label>Nama Hardisk (opsional jika baru)</label>' +
    '<input type="text" id="diskName" placeholder="Mis. WD My Passport 2TB">' +
    '<label>1. Screenshot Isi Folder</label>' +
    '<input type="file" id="shot" accept="image/*">' +
    '<label>2. Foto Hardisk (opsional)</label>' +
    '<input type="file" id="drive" accept="image/*">' +
    '<button id="btn" type="button">Analisa &amp; Simpan ke Sheets</button>' +
    '<div id="status"></div>' +
    '<script>' +
    'var statusEl = document.getElementById("status");' +
    'var btn = document.getElementById("btn");' +
    'function show(msg, isErr) {' +
    '  statusEl.style.display = "block";' +
    '  statusEl.className = isErr ? "err" : "ok";' +
    '  statusEl.textContent = msg;' +
    '}' +
    'function compressImage(file, maxDim, cb) {' +
    '  if (!file) { cb(null); return; }' +
    '  var reader = new FileReader();' +
    '  reader.onload = function(ev) {' +
    '    var img = new Image();' +
    '    img.onload = function() {' +
    '      var w = img.width, h = img.height;' +
    '      if (w > maxDim || h > maxDim) {' +
    '        var ratio = Math.min(maxDim / w, maxDim / h);' +
    '        w = Math.round(w * ratio); h = Math.round(h * ratio);' +
    '      }' +
    '      var c = document.createElement("canvas");' +
    '      c.width = w; c.height = h;' +
    '      c.getContext("2d").drawImage(img, 0, 0, w, h);' +
    '      var url = c.toDataURL("image/jpeg", 0.84);' +
    '      cb({ mimeType: "image/jpeg", data: url.split(",")[1] });' +
    '    };' +
    '    img.onerror = function() { cb(null); };' +
    '    img.src = ev.target.result;' +
    '  };' +
    '  reader.onerror = function() { cb(null); };' +
    '  reader.readAsDataURL(file);' +
    '}' +
    'google.script.run.withSuccessHandler(function(names) {' +
    '  var sel = document.getElementById("target");' +
    '  (names || []).forEach(function(n) {' +
    '    var opt = document.createElement("option");' +
    '    opt.value = n; opt.textContent = n;' +
    '    sel.appendChild(opt);' +
    '  });' +
    '}).getHardiskSheetNames();' +
    'btn.addEventListener("click", function() {' +
    '  var shotFile = document.getElementById("shot").files[0] || null;' +
    '  var driveFile = document.getElementById("drive").files[0] || null;' +
    '  if (!shotFile && !driveFile) { show("Pilih minimal 1 gambar terlebih dahulu.", true); return; }' +
    '  btn.disabled = true;' +
    '  btn.textContent = "Membaca dengan Gemini AI...";' +
    '  show("Mengompres gambar dan mengirim ke Gemini AI...", false);' +
    '  compressImage(shotFile, 1400, function(shotObj) {' +
    '    compressImage(driveFile, 1200, function(driveObj) {' +
    '      var payload = {' +
    '        targetSheet: document.getElementById("target").value,' +
    '        diskName: document.getElementById("diskName").value.trim(),' +
    '        screenshot: shotObj,' +
    '        drivePhoto: driveObj' +
    '      };' +
    '      google.script.run' +
    '        .withSuccessHandler(function(res) {' +
    '          btn.disabled = false;' +
    '          btn.textContent = "Analisa & Simpan ke Sheets";' +
    '          if (res && res.ok) {' +
    '            show("Selesai! Sheet: " + res.sheetName + "\\nFolder ditambahkan: " + res.addedCount + "\\nDuplikat dilewati: " + res.skippedCount + (res.summary ? "\\nRingkasan: " + res.summary : ""), false);' +
    '          } else {' +
    '            show((res && res.error) || "Gagal memproses gambar.", true);' +
    '          }' +
    '        })' +
    '        .withFailureHandler(function(err) {' +
    '          btn.disabled = false;' +
    '          btn.textContent = "Analisa & Simpan ke Sheets";' +
    '          show(String(err && err.message ? err.message : err), true);' +
    '        })' +
    '        .processSidebarScan(payload);' +
    '    });' +
    '  });' +
    '});' +
    '</script></body></html>';
  const output = HtmlService.createHtmlOutput(html)
    .setTitle('HardiskQuu — Scan AI')
    .setWidth(320);
  SpreadsheetApp.getUi().showSidebar(output);
}

function buildNamingInstruction() {
  if (DEFAULT_NAMING_STYLE === 'original') {
    return 'Pertahankan nama folder persis seperti tertulis di gambar.';
  }
  if (DEFAULT_NAMING_STYLE === 'snake_numbered') {
    return 'Format dengan nomor urut dan underscore, contoh 01_Wedding_2025.';
  }
  if (DEFAULT_NAMING_STYLE === 'kebab_lowercase') {
    return 'Format huruf kecil dengan tanda strip, contoh wedding-2025.';
  }
  return 'Rapikan menjadi Title Case yang bersih dan mudah dibaca.';
}

function stripMarkdownFences(text) {
  const t = String(text || '').trim();
  const match = t.match(/^```(?:json)?\s*([\s\S]*?)\s*```$/i);
  return match ? match[1].trim() : t;
}

function extractInteractionText(root) {
  if (root && root.output_text) return String(root.output_text);
  const steps = root && Array.isArray(root.steps) ? root.steps : [];
  for (let i = steps.length - 1; i >= 0; i--) {
    const content = steps[i] && Array.isArray(steps[i].content) ? steps[i].content : [];
    let collected = '';
    for (let j = 0; j < content.length; j++) {
      if (content[j] && content[j].type === 'text' && content[j].text) {
        collected += content[j].text;
      }
    }
    if (collected.trim()) return collected;
  }
  return '{}';
}

function callGeminiScan(images, hintName) {
  const apiKey = getGeminiApiKey();
  if (!apiKey) {
    throw new Error('Gemini API Key belum diatur. Klik menu HardiskQuu AI > Atur Gemini API Key.');
  }
  if (!images || images.length === 0) {
    throw new Error('Tidak ada gambar untuk dianalisa.');
  }

  const inputParts = images.map(function (img) {
    return {
      type: 'image',
      mime_type: img.mimeType || 'image/jpeg',
      data: img.data
    };
  });

  const promptText = [
    'Anda adalah asisten pencatat katalog hardisk eksternal HardiskQuu.',
    'Baca semua nama folder dari screenshot explorer/file manager dan kenali merek/kapasitas/nama hardisk dari foto jika tersedia.',
    'Abaikan folder sistem seperti $RECYCLE.BIN atau System Volume Information.',
    'Aturan penamaan: ' + buildNamingInstruction(),
    DEFAULT_CUSTOM_PROMPT ? ('Instruksi tambahan: ' + DEFAULT_CUSTOM_PROMPT) : '',
    hintName ? ('Petunjuk nama hardisk dari pengguna/nama file: ' + hintName) : '',
    'Kategorikan setiap folder dalam Bahasa Indonesia (contoh: Foto & Video, Dokumen, Proyek, Software, Film, Musik, Backup, Lainnya).',
    'Balas HANYA JSON valid sesuai skema.'
  ].filter(Boolean).join('\n');

  inputParts.push({ type: 'text', text: promptText });

  const models = [GEMINI_MODEL, GEMINI_FALLBACK_MODEL];
  const url = 'https://generativelanguage.googleapis.com/v1beta/interactions';
  let code = 0;
  let body = '';

  for (let i = 0; i < models.length; i++) {
    const payload = {
      model: models[i],
      input: inputParts,
      store: false,
      generation_config: { thinking_level: 'minimal' },
      response_format: {
        type: 'text',
        mime_type: 'application/json',
        schema: {
          type: 'object',
          properties: {
            detectedDriveName: { type: 'string' },
            detectedBrand: { type: 'string' },
            detectedCapacity: { type: 'string' },
            summary: { type: 'string' },
            folders: {
              type: 'array',
              items: {
                type: 'object',
                properties: {
                  name: { type: 'string' },
                  rawName: { type: 'string' },
                  category: { type: 'string' },
                  sizeText: { type: 'string' },
                  itemNote: { type: 'string' }
                },
                required: ['name']
              }
            }
          },
          required: ['folders']
        }
      }
    };

    const resp = UrlFetchApp.fetch(url, {
      method: 'post',
      contentType: 'application/json',
      headers: { 'x-goog-api-key': apiKey },
      payload: JSON.stringify(payload),
      muteHttpExceptions: true
    });

    code = resp.getResponseCode();
    body = resp.getContentText();
    if (code >= 200 && code < 300) break;
    if ((code === 404 || code === 429 || code >= 500) && i < models.length - 1) {
      continue;
    }
    break;
  }

  if (code < 200 || code >= 300) {
    if (code === 400 || code === 401 || code === 403) {
      throw new Error('API Key Gemini tidak valid atau ditolak (HTTP ' + code + '). Periksa menu Atur Gemini API Key.');
    }
    if (code === 429) {
      throw new Error('Kuota Gemini API habis (HTTP 429). Coba lagi beberapa saat atau cek kuota billing.');
    }
    throw new Error('Gemini API error (HTTP ' + code + '): ' + body.slice(0, 220));
  }

  const root = JSON.parse(body);
  const rawText = stripMarkdownFences(extractInteractionText(root));
  const parsed = JSON.parse(rawText || '{}');
  return {
    detectedDriveName: String(parsed.detectedDriveName || '').trim(),
    detectedBrand: String(parsed.detectedBrand || '').trim(),
    detectedCapacity: String(parsed.detectedCapacity || '').trim(),
    summary: String(parsed.summary || '').trim(),
    folders: Array.isArray(parsed.folders) ? parsed.folders : []
  };
}

function ensureDiskSheetHeader(sheet, meta) {
  const today = getTodayIso();
  const metaRows = [
    ['Hardisk', meta.name || sheet.getName(), 'Merek', meta.brand || '-', 'Kapasitas', meta.capacity || '-'],
    ['Lokasi Fisik', meta.physicalLocation || '-', 'Koneksi', meta.connectionType || '-', 'Diperbarui', meta.updatedAt || today],
    ['Foto Hardisk', meta.hasDrivePhoto ? 'Ada' : '-', 'Screenshot', meta.hasScreenshot ? 'Ada' : '-', 'Total Folder', meta.folderCount || 0]
  ];
  sheet.getRange(1, 1, 3, 6).setValues(metaRows).setBackground('#F1F5F9');
  sheet.getRange(5, 1, 1, FOLDER_HEADER.length)
    .setValues([FOLDER_HEADER])
    .setFontWeight('bold')
    .setBackground('#059669')
    .setFontColor('#FFFFFF');
}

function appendFoldersDeduplicated(sheetName, meta, folders, sourceLabel) {
  const ss = getWorkbook();
  const safeName = cleanSheetName(sheetName);
  let sheet = ss.getSheetByName(safeName);
  const isNew = !sheet;
  if (!sheet) {
    sheet = ss.insertSheet(safeName);
  }

  const existingKeys = {};
  let existingCount = 0;
  let existingBrand = '-';
  let existingCapacity = '-';
  let existingLocation = '-';
  let existingConn = '-';
  let existingPhoto = false;
  let existingShot = false;

  if (!isNew) {
    const existingMeta = sheet.getRange(1, 1, 3, 6).getValues();
    if (existingMeta[0] && existingMeta[0][3]) existingBrand = String(existingMeta[0][3]);
    if (existingMeta[0] && existingMeta[0][5]) existingCapacity = String(existingMeta[0][5]);
    if (existingMeta[1] && existingMeta[1][1]) existingLocation = String(existingMeta[1][1]);
    if (existingMeta[1] && existingMeta[1][3]) existingConn = String(existingMeta[1][3]);
    existingPhoto = existingMeta[2] && String(existingMeta[2][1]) === 'Ada';
    existingShot = existingMeta[2] && String(existingMeta[2][3]) === 'Ada';

    const lastRow = sheet.getLastRow();
    if (lastRow >= 6) {
      existingCount = lastRow - 5;
      const existingValues = sheet.getRange(6, 2, existingCount, 2).getValues();
      existingValues.forEach(function (row) {
        const k1 = String(row[0] || '').trim().toLowerCase();
        const k2 = String(row[1] || '').trim().toLowerCase();
        if (k1) existingKeys[k1] = true;
        if (k2) existingKeys[k2] = true;
      });
    }
  }

  const today = getTodayIso();
  const newRows = [];
  let skippedCount = 0;

  (folders || []).forEach(function (f) {
    const name = String(f.name || f.rawName || '').trim();
    if (!name) return;
    const rawName = String(f.rawName || name).trim();
    const k1 = name.toLowerCase();
    const k2 = rawName.toLowerCase();
    if (existingKeys[k1] || existingKeys[k2]) {
      skippedCount += 1;
      return;
    }
    existingKeys[k1] = true;
    existingKeys[k2] = true;
    newRows.push([
      existingCount + newRows.length + 1,
      name,
      rawName,
      String(f.parentPath || 'Utama').trim() || 'Utama',
      String(f.category || 'Lainnya').trim(),
      String(f.sizeText || '-').trim() || '-',
      String(f.addedVia || sourceLabel || 'gemini'),
      String(f.itemNote || '').trim(),
      String(f.addedAt || today)
    ]);
  });

  if (newRows.length > 0) {
    sheet.getRange(6 + existingCount, 1, newRows.length, FOLDER_HEADER.length).setValues(newRows);
  }

  const totalCount = existingCount + newRows.length;
  ensureDiskSheetHeader(sheet, {
    name: meta.name || safeName,
    brand: meta.brand || (existingBrand !== '-' ? existingBrand : ''),
    capacity: meta.capacity || (existingCapacity !== '-' ? existingCapacity : ''),
    physicalLocation: meta.physicalLocation || (existingLocation !== '-' ? existingLocation : ''),
    connectionType: meta.connectionType || (existingConn !== '-' ? existingConn : ''),
    updatedAt: today,
    hasDrivePhoto: Boolean(meta.hasDrivePhoto || existingPhoto),
    hasScreenshot: Boolean(meta.hasScreenshot || existingShot),
    folderCount: totalCount
  });
  sheet.autoResizeColumns(1, FOLDER_HEADER.length);
  rebuildIndexSheet();

  return {
    sheetName: safeName,
    addedCount: newRows.length,
    skippedCount: skippedCount,
    totalCount: totalCount
  };
}

function processSidebarScan(payload) {
  try {
    const images = [];
    if (payload && payload.screenshot && payload.screenshot.data) {
      images.push(payload.screenshot);
    }
    if (payload && payload.drivePhoto && payload.drivePhoto.data) {
      images.push(payload.drivePhoto);
    }
    if (images.length === 0) {
      return { ok: false, error: 'Pilih minimal 1 gambar screenshot atau foto hardisk.' };
    }

    const hintName = (payload.diskName || (payload.targetSheet && payload.targetSheet !== '__NEW__' ? payload.targetSheet : '')).trim();
    const scan = callGeminiScan(images, hintName);

    let targetSheetName;
    let displayName;
    if (payload.targetSheet && payload.targetSheet !== '__NEW__') {
      targetSheetName = payload.targetSheet;
      displayName = payload.diskName || payload.targetSheet;
    } else {
      displayName = payload.diskName || scan.detectedDriveName || ('Hardisk_' + (getHardiskSheetNames().length + 1));
      targetSheetName = cleanSheetName(SHEET_PREFIX + displayName);
    }

    const writeRes = appendFoldersDeduplicated(
      targetSheetName,
      {
        name: displayName,
        brand: scan.detectedBrand,
        capacity: scan.detectedCapacity,
        hasDrivePhoto: Boolean(payload.drivePhoto && payload.drivePhoto.data),
        hasScreenshot: Boolean(payload.screenshot && payload.screenshot.data)
      },
      scan.folders,
      'gemini_sheets'
    );

    return {
      ok: true,
      sheetName: writeRes.sheetName,
      addedCount: writeRes.addedCount,
      skippedCount: writeRes.skippedCount,
      totalCount: writeRes.totalCount,
      summary: scan.summary
    };
  } catch (err) {
    return { ok: false, error: String(err && err.message ? err.message : err) };
  }
}

function ensureInboxFolder() {
  const existing = DriveApp.getFoldersByName(INBOX_FOLDER_NAME);
  const inbox = existing.hasNext() ? existing.next() : DriveApp.createFolder(INBOX_FOLDER_NAME);
  const doneIter = inbox.getFoldersByName(DONE_FOLDER_NAME);
  if (!doneIter.hasNext()) {
    inbox.createFolder(DONE_FOLDER_NAME);
  }
  try {
    SpreadsheetApp.getUi().alert(
      'Folder Drive siap!\n\nUnggah screenshot folder ke folder Google Drive: "' + INBOX_FOLDER_NAME + '"\nTip nama file: "WD_2TB__foto1.jpg" agar otomatis masuk ke sheet WD_2TB.'
    );
  } catch (e) {
    // Dipanggil dari trigger non-UI
  }
  return inbox;
}

function scanDriveInboxFolder() {
  const inboxIter = DriveApp.getFoldersByName(INBOX_FOLDER_NAME);
  const inbox = inboxIter.hasNext() ? inboxIter.next() : DriveApp.createFolder(INBOX_FOLDER_NAME);
  const doneIter = inbox.getFoldersByName(DONE_FOLDER_NAME);
  const doneFolder = doneIter.hasNext() ? doneIter.next() : inbox.createFolder(DONE_FOLDER_NAME);

  const files = inbox.getFiles();
  let processedFiles = 0;
  let totalAdded = 0;
  const errors = [];

  while (files.hasNext()) {
    const file = files.next();
    const mime = file.getMimeType() || '';
    if (mime.indexOf('image/') !== 0) continue;

    try {
      const baseName = file.getName().replace(/\.[^.]+$/, '');
      const hintParts = baseName.split('__');
      const hintName = hintParts.length > 1 ? hintParts[0].trim() : '';

      const b64 = Utilities.base64Encode(file.getBlob().getBytes());
      const scan = callGeminiScan([{ mimeType: mime, data: b64 }], hintName);

      const displayName = hintName || scan.detectedDriveName || baseName;
      const targetSheetName = cleanSheetName(SHEET_PREFIX + displayName);
      const res = appendFoldersDeduplicated(
        targetSheetName,
        {
          name: displayName,
          brand: scan.detectedBrand,
          capacity: scan.detectedCapacity,
          hasScreenshot: true
        },
        scan.folders,
        'gemini_drive'
      );

      totalAdded += res.addedCount;
      processedFiles += 1;
      file.moveTo(doneFolder);
    } catch (err) {
      errors.push(file.getName() + ': ' + String(err && err.message ? err.message : err));
    }
  }

  try {
    const msg = processedFiles === 0 && errors.length === 0
      ? 'Tidak ada gambar baru di folder "' + INBOX_FOLDER_NAME + '".'
      : 'Selesai memindai ' + processedFiles + ' gambar.\nFolder baru ditambahkan: ' + totalAdded + (errors.length ? '\n\nError:\n' + errors.join('\n') : '');
    SpreadsheetApp.getUi().alert(msg);
  } catch (e) {
    // Dipanggil dari trigger waktu otomatis
  }
}

function rebuildIndexSheet() {
  const ss = getWorkbook();
  let idxSheet = ss.getSheetByName(INDEX_SHEET_NAME);
  if (!idxSheet) {
    idxSheet = ss.insertSheet(INDEX_SHEET_NAME, 0);
  } else {
    idxSheet.clear();
  }

  const header = [
    'No', 'Nama Hardisk', 'Nama Sheet', 'Merek / Model',
    'Kapasitas', 'Lokasi Fisik', 'Jumlah Folder', 'Diperbarui'
  ];
  const diskSheets = ss.getSheets().filter(function (s) {
    return s.getName() !== INDEX_SHEET_NAME;
  });

  const rows = diskSheets.map(function (s, i) {
    const meta = s.getRange(1, 1, 2, 6).getValues();
    const lastRow = s.getLastRow();
    const count = lastRow >= 6 ? (lastRow - 5) : 0;
    return [
      i + 1,
      (meta[0] && meta[0][1]) || s.getName(),
      s.getName(),
      (meta[0] && meta[0][3] && meta[0][3] !== '-') ? meta[0][3] : '',
      (meta[0] && meta[0][5] && meta[0][5] !== '-') ? meta[0][5] : '',
      (meta[1] && meta[1][1] && meta[1][1] !== '-') ? meta[1][1] : '',
      count,
      (meta[1] && meta[1][5] && meta[1][5] !== '-') ? meta[1][5] : ''
    ];
  });

  idxSheet.getRange(1, 1, 1, header.length)
    .setValues([header])
    .setFontWeight('bold')
    .setBackground('#0F172A')
    .setFontColor('#FFFFFF');

  if (rows.length > 0) {
    idxSheet.getRange(2, 1, rows.length, header.length).setValues(rows);
  }
  idxSheet.autoResizeColumns(1, header.length);
}

function doPost(e) {
  try {
    const data = JSON.parse(e.postData.contents);

    // Mode 1: Kirim screenshot base64 langsung agar dibaca Gemini & masuk ke sheet
    if (data.action === 'scan_and_insert') {
      const images = [];
      if (data.screenshotBase64) {
        images.push({ mimeType: data.mimeType || 'image/jpeg', data: data.screenshotBase64 });
      }
      if (data.drivePhotoBase64) {
        images.push({ mimeType: data.drivePhotoMimeType || 'image/jpeg', data: data.drivePhotoBase64 });
      }
      const scan = callGeminiScan(images, data.diskName || '');
      const displayName = data.diskName || scan.detectedDriveName || ('Hardisk_' + (getHardiskSheetNames().length + 1));
      const targetSheet = cleanSheetName(data.sheetName || (SHEET_PREFIX + displayName));
      const res = appendFoldersDeduplicated(
        targetSheet,
        {
          name: displayName,
          brand: scan.detectedBrand,
          capacity: scan.detectedCapacity,
          hasDrivePhoto: Boolean(data.drivePhotoBase64),
          hasScreenshot: Boolean(data.screenshotBase64)
        },
        scan.folders,
        'gemini_webhook'
      );
      return ContentService
        .createTextOutput(JSON.stringify({
          ok: true,
          sheetName: res.sheetName,
          addedCount: res.addedCount,
          skippedCount: res.skippedCount,
          totalCount: res.totalCount,
          detectedDriveName: scan.detectedDriveName,
          summary: scan.summary,
          folders: scan.folders
        }))
        .setMimeType(ContentService.MimeType.JSON);
    }

    // Mode 2: Sinkronisasi penuh dari HardiskQuu Web & Android
    const ss = getWorkbook(data.spreadsheetId);
    const disks = Array.isArray(data.disks) ? data.disks : [];

    disks.forEach(function (disk) {
      const sheetName = cleanSheetName(disk.sheetName || disk.name);
      let sheet = ss.getSheetByName(sheetName);
      if (!sheet) {
        sheet = ss.insertSheet(sheetName);
      } else {
        sheet.clear();
      }

      const folders = Array.isArray(disk.folders) ? disk.folders : [];
      ensureDiskSheetHeader(sheet, {
        name: disk.name || sheetName,
        brand: disk.brand || '',
        capacity: disk.capacity || '',
        physicalLocation: disk.physicalLocation || '',
        connectionType: disk.connectionType || '',
        updatedAt: disk.updatedAt || getTodayIso(),
        hasDrivePhoto: Boolean(disk.hasDrivePhoto),
        hasScreenshot: Boolean(disk.hasScreenshot),
        folderCount: folders.length
      });

      if (folders.length > 0) {
        const rows = folders.map(function (f, i) {
          return [
            i + 1,
            f.name || '',
            f.rawName || f.name || '',
            f.parentPath ? String(f.parentPath) : 'Utama',
            f.category || 'Lainnya',
            f.sizeText || '-',
            f.addedVia || 'manual',
            f.itemNote || '',
            f.addedAt || ''
          ];
        });
        sheet.getRange(6, 1, rows.length, FOLDER_HEADER.length).setValues(rows);
      }
      sheet.autoResizeColumns(1, FOLDER_HEADER.length);
    });

    if (data.includeIndexSheet !== false) {
      rebuildIndexSheet();
    }

    return ContentService
      .createTextOutput(JSON.stringify({ ok: true, sheetsUpdated: disks.length }))
      .setMimeType(ContentService.MimeType.JSON);
  } catch (err) {
    return ContentService
      .createTextOutput(JSON.stringify({ ok: false, error: String(err && err.message ? err.message : err) }))
      .setMimeType(ContentService.MimeType.JSON);
  }
}

function doGet() {
  return ContentService
    .createTextOutput(JSON.stringify({
      ok: true,
      service: 'HardiskQuu Sheets Sync + Gemini AI Auto-Scan',
      geminiConfigured: Boolean(getGeminiApiKey())
    }))
    .setMimeType(ContentService.MimeType.JSON);
}