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

// Spreadsheet ID terpasang: 1twY5qlRldHfMqFJ9fFpnQj6UsAsufcRs7JsZw-t1Jl8
const TARGET_SPREADSHEET_ID = '1twY5qlRldHfMqFJ9fFpnQj6UsAsufcRs7JsZw-t1Jl8';
const SHEET_PREFIX = 'Ai Disk';
const DEFAULT_NAMING_STYLE = 'clean_title';
const DEFAULT_CUSTOM_PROMPT = 'Prioritaskan nama folder utama, abaikan folder sistem seperti $RECYCLE.BIN dan System Volume Information.';
const GEMINI_MODEL = 'gemini-3.5-flash-lite';
const GEMINI_FALLBACK_MODEL = 'gemini-helium';
const INDEX_SHEET_NAME = 'Ringkasan_Hardisk';
const INBOX_FOLDER_NAME = 'HardiskQuu_Inbox';
const PHOTOS_FOLDER_NAME = 'HardiskQuu_Photos';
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

function extractSpreadsheetId(raw) {
  const s = String(raw || '').trim();
  const m = s.match(/\/spreadsheets\/d\/([a-zA-Z0-9_-]+)/);
  return m ? m[1] : s;
}

function getWorkbook(overrideId) {
  const safeOverride = (typeof overrideId === 'string') ? overrideId : '';
  const id = extractSpreadsheetId(safeOverride || TARGET_SPREADSHEET_ID || '');
  if (id) {
    return SpreadsheetApp.openById(id);
  }
  return SpreadsheetApp.getActiveSpreadsheet();
}

function joinSheetPrefix(prefix, name) {
  const p = String(prefix || '').trim().replace(/_+$/, '');
  const n = String(name || 'Hardisk').trim().replace(/^_+/, '');
  return p ? (p + '_' + n) : n;
}

function cleanSheetName(name) {
  const cleaned = String(name || 'Hardisk')
    .replace(/[:\\/?*[\]]/g, '_')
    .replace(/\s+/g, '_')
    .replace(/_+/g, '_')
    .replace(/^_|_$/g, '');
  return (cleaned || 'Hardisk').slice(0, 90);
}

function isHttpUrl(val) {
  const s = String(val || '').trim();
  return /^https?:\/\//i.test(s);
}

function getOrCreatePhotosFolder() {
  const iter = DriveApp.getFoldersByName(PHOTOS_FOLDER_NAME);
  return iter.hasNext() ? iter.next() : DriveApp.createFolder(PHOTOS_FOLDER_NAME);
}

function savePhotoToDrive(base64Data, mimeType, fileLabel) {
  const cleanB64 = String(base64Data || '').replace(/^data:[^;]+;base64,/, '').trim();
  if (!cleanB64) {
    throw new Error('Data gambar kosong.');
  }
  const safeMime = String(mimeType || 'image/jpeg').trim() || 'image/jpeg';
  const ext = safeMime.indexOf('png') >= 0 ? 'png' : safeMime.indexOf('webp') >= 0 ? 'webp' : 'jpg';
  const safeName = cleanSheetName(fileLabel || 'hardisk_photo') + '_' + Date.now() + '.' + ext;
  const bytes = Utilities.base64Decode(cleanB64);
  const blob = Utilities.newBlob(bytes, safeMime, safeName);
  const folder = getOrCreatePhotosFolder();
  const file = folder.createFile(blob);
  file.setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);
  const fileId = file.getId();
  return 'https://drive.google.com/thumbnail?id=' + fileId + '&sz=w800';
}

function findDiskSheet(ss, rawTab, sheetName, diskName) {
  const rTab = String(rawTab || '').trim();
  const sName = String(sheetName || '').trim();
  const dName = String(diskName || '').trim();

  if (rTab) {
    const exact = ss.getSheetByName(rTab);
    if (exact && exact.getName() !== INDEX_SHEET_NAME) return exact;
  }
  if (sName) {
    const exactClean = ss.getSheetByName(sName);
    if (exactClean && exactClean.getName() !== INDEX_SHEET_NAME) return exactClean;
  }

  const targetKeys = {};
  if (rTab) {
    targetKeys[rTab.toLowerCase()] = true;
    targetKeys[cleanSheetName(rTab).toLowerCase()] = true;
  }
  if (sName) {
    targetKeys[sName.toLowerCase()] = true;
    targetKeys[cleanSheetName(sName).toLowerCase()] = true;
  }
  if (dName) {
    targetKeys[dName.toLowerCase()] = true;
    targetKeys[cleanSheetName(dName).toLowerCase()] = true;
  }

  const sheets = ss.getSheets();
  for (let i = 0; i < sheets.length; i++) {
    const sh = sheets[i];
    const name = sh.getName();
    if (name === INDEX_SHEET_NAME) continue;
    const low = name.trim().toLowerCase();
    const cleanLow = cleanSheetName(name).toLowerCase();
    if (targetKeys[low] || targetKeys[cleanLow]) {
      return sh;
    }
    if (SHEET_PREFIX) {
      const prefixLow = (SHEET_PREFIX.replace(/_+$/, '') + '_').toLowerCase();
      const stripped = cleanLow.indexOf(prefixLow) === 0 ? cleanLow.slice(prefixLow.length) : '';
      if (stripped && targetKeys[stripped]) return sh;
    }
  }

  if (dName) {
    const dLow = dName.toLowerCase();
    for (let i = 0; i < sheets.length; i++) {
      const sh = sheets[i];
      if (sh.getName() === INDEX_SHEET_NAME) continue;
      try {
        const b1 = String(sh.getRange(1, 2).getValue() || '').trim().toLowerCase();
        if (b1 && b1 === dLow) return sh;
      } catch (err) {
        // ignore read error
      }
    }
  }
  return null;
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
  const photoCell = isHttpUrl(meta.drivePhotoUrl)
    ? String(meta.drivePhotoUrl).trim()
    : (meta.hasDrivePhoto ? 'Ada' : '-');
  const shotCell = isHttpUrl(meta.screenshotUrl)
    ? String(meta.screenshotUrl).trim()
    : (meta.hasScreenshot ? 'Ada' : '-');
  const metaRows = [
    ['Hardisk', meta.name || sheet.getName(), 'Merek', meta.brand || '-', 'Kapasitas', meta.capacity || '-'],
    ['Lokasi Fisik', meta.physicalLocation || '-', 'Koneksi', meta.connectionType || '-', 'Diperbarui', meta.updatedAt || today],
    ['Foto Hardisk', photoCell, 'Screenshot', shotCell, 'Total Folder', meta.folderCount || 0]
  ];
  sheet.getRange(1, 2, 1, 1).setNumberFormat('@');
  sheet.getRange(2, 6, 1, 1).setNumberFormat('@');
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

function rebuildIndexSheet(overrideId) {
  const ss = getWorkbook(overrideId);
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
    const name = s.getName();
    if (name === INDEX_SHEET_NAME) return false;
    if (name === 'Sheet1' && s.getLastRow() === 0) return false;
    return true;
  });

  const rows = [];
  const linkRichTexts = [];
  diskSheets.forEach(function (s, i) {
    const meta = s.getRange(1, 1, 2, 6).getValues();
    const lastRow = s.getLastRow();
    const count = lastRow >= 6 ? (lastRow - 5) : 0;
    const rawDisplay = String((meta[0] && meta[0][1]) || s.getName()).trim() || s.getName();
    rows.push([
      i + 1,
      rawDisplay,
      s.getName(),
      (meta[0] && meta[0][3] && meta[0][3] !== '-') ? meta[0][3] : '',
      (meta[0] && meta[0][5] && meta[0][5] !== '-') ? meta[0][5] : '',
      (meta[1] && meta[1][1] && meta[1][1] !== '-') ? meta[1][1] : '',
      count,
      (meta[1] && meta[1][5] && meta[1][5] !== '-') ? meta[1][5] : ''
    ]);
    linkRichTexts.push([
      SpreadsheetApp.newRichTextValue()
        .setText(rawDisplay)
        .setLinkUrl('#gid=' + s.getSheetId())
        .build()
    ]);
  });

  idxSheet.getRange(1, 1, 1, header.length)
    .setValues([header])
    .setFontWeight('bold')
    .setBackground('#0F172A')
    .setFontColor('#FFFFFF');

  if (rows.length > 0) {
    idxSheet.getRange(2, 1, rows.length, header.length).setValues(rows);
    idxSheet.getRange(2, 2, rows.length, 1)
      .setRichTextValues(linkRichTexts)
      .setFontColor('#059669')
      .setFontWeight('bold');
  }
  idxSheet.autoResizeColumns(1, header.length);
}

// ============================================================
// AUTENTIKASI AKUN & KONFIGURASI CLOUD (PropertiesService)
// ============================================================
const AUTH_PROP_USER = 'HQ_AUTH_USER';
const AUTH_PROP_SALT = 'HQ_AUTH_SALT';
const AUTH_PROP_HASH = 'HQ_AUTH_HASH';
const AUTH_PROP_TOKENS = 'HQ_AUTH_TOKENS';
const AUTH_PROP_CONFIG = 'HQ_CONFIG_JSON';
const SESSION_TTL_MS = 90 * 24 * 60 * 60 * 1000;

function jsonResponse(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function bytesToHex(bytes) {
  return bytes.map(function (b) {
    const v = (b < 0 ? b + 256 : b).toString(16);
    return v.length === 1 ? '0' + v : v;
  }).join('');
}

function hashPassword(password, salt) {
  let acc = String(salt) + ':' + String(password);
  for (let i = 0; i < 600; i++) {
    acc = bytesToHex(Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, acc, Utilities.Charset.UTF_8));
  }
  return acc;
}

function safeEquals(a, b) {
  const s1 = String(a || '');
  const s2 = String(b || '');
  if (s1.length !== s2.length) return false;
  let diff = 0;
  for (let i = 0; i < s1.length; i++) {
    diff |= s1.charCodeAt(i) ^ s2.charCodeAt(i);
  }
  return diff === 0;
}

function hasAuthAccount() {
  const p = PropertiesService.getScriptProperties();
  return Boolean(p.getProperty(AUTH_PROP_USER) && p.getProperty(AUTH_PROP_HASH));
}

function getAuthTokens() {
  const raw = PropertiesService.getScriptProperties().getProperty(AUTH_PROP_TOKENS) || '[]';
  const now = Date.now();
  try {
    const list = JSON.parse(raw);
    if (!Array.isArray(list)) return [];
    return list.filter(function (t) {
      return t && typeof t.token === 'string' && typeof t.exp === 'number' && t.exp > now;
    });
  } catch (err) {
    return [];
  }
}

function saveAuthTokens(tokens) {
  PropertiesService.getScriptProperties().setProperty(AUTH_PROP_TOKENS, JSON.stringify(tokens.slice(-8)));
}

function createSessionToken() {
  const token = Utilities.getUuid().replace(/-/g, '') + Utilities.getUuid().replace(/-/g, '');
  const tokens = getAuthTokens();
  tokens.push({ token: token, exp: Date.now() + SESSION_TTL_MS });
  saveAuthTokens(tokens);
  return token;
}

function isValidSessionToken(token) {
  const candidate = String(token || '').trim();
  if (!candidate) return false;
  const tokens = getAuthTokens();
  for (let i = 0; i < tokens.length; i++) {
    if (safeEquals(tokens[i].token, candidate)) return true;
  }
  return false;
}

function revokeSessionToken(token) {
  const candidate = String(token || '').trim();
  if (!candidate) return;
  const next = getAuthTokens().filter(function (t) {
    return !safeEquals(t.token, candidate);
  });
  saveAuthTokens(next);
}

function readCloudConfig() {
  const props = PropertiesService.getScriptProperties();
  let saved = {};
  try {
    saved = JSON.parse(props.getProperty(AUTH_PROP_CONFIG) || '{}') || {};
  } catch (err) {
    saved = {};
  }
  const cleanSavedId = extractSpreadsheetId(saved.spreadsheetId || '');
  const ss = getWorkbook(cleanSavedId);
  return {
    spreadsheetName: saved.spreadsheetName || ss.getName(),
    spreadsheetId: cleanSavedId || extractSpreadsheetId(TARGET_SPREADSHEET_ID) || ss.getId(),
    webhookUrl: saved.webhookUrl || '',
    sheetNamePrefix: saved.sheetNamePrefix != null ? String(saved.sheetNamePrefix) : SHEET_PREFIX,
    includeIndexSheet: saved.includeIndexSheet !== false,
    namingStyle: saved.namingStyle || DEFAULT_NAMING_STYLE,
    geminiApiKey: saved.geminiApiKey || props.getProperty('GEMINI_API_KEY') || '',
    geminiModel: saved.geminiModel || 'gemini-3.5-flash-lite',
    autoSyncSheets: saved.autoSyncSheets !== false,
    geminiCustomPrompt: saved.geminiCustomPrompt || DEFAULT_CUSTOM_PROMPT || ''
  };
}

function writeCloudConfig(cfg) {
  const props = PropertiesService.getScriptProperties();
  let existing = {};
  try {
    existing = JSON.parse(props.getProperty(AUTH_PROP_CONFIG) || '{}') || {};
  } catch (err) {
    existing = {};
  }
  const merged = {
    spreadsheetName: cfg.spreadsheetName != null ? String(cfg.spreadsheetName).trim() : (existing.spreadsheetName || ''),
    spreadsheetId: cfg.spreadsheetId != null ? extractSpreadsheetId(cfg.spreadsheetId) : extractSpreadsheetId(existing.spreadsheetId || ''),
    webhookUrl: cfg.webhookUrl != null ? String(cfg.webhookUrl).trim() : (existing.webhookUrl || ''),
    sheetNamePrefix: cfg.sheetNamePrefix != null ? String(cfg.sheetNamePrefix).trim() : (existing.sheetNamePrefix || ''),
    includeIndexSheet: cfg.includeIndexSheet != null ? Boolean(cfg.includeIndexSheet) : (existing.includeIndexSheet !== false),
    namingStyle: cfg.namingStyle != null ? String(cfg.namingStyle).trim() : (existing.namingStyle || DEFAULT_NAMING_STYLE),
    geminiApiKey: cfg.geminiApiKey != null && String(cfg.geminiApiKey).trim() !== ''
      ? String(cfg.geminiApiKey).trim()
      : (existing.geminiApiKey || ''),
    geminiModel: cfg.geminiModel != null ? String(cfg.geminiModel).trim() : (existing.geminiModel || 'gemini-3.5-flash-lite'),
    autoSyncSheets: cfg.autoSyncSheets != null ? Boolean(cfg.autoSyncSheets) : (existing.autoSyncSheets !== false),
    geminiCustomPrompt: cfg.geminiCustomPrompt != null ? String(cfg.geminiCustomPrompt) : (existing.geminiCustomPrompt || '')
  };
  props.setProperty(AUTH_PROP_CONFIG, JSON.stringify(merged));
  if (merged.geminiApiKey) {
    props.setProperty('GEMINI_API_KEY', merged.geminiApiKey);
  }
  return merged;
}

function extractExportPayload(overrideSpreadsheetId) {
  const ss = getWorkbook(overrideSpreadsheetId || '');
  const diskSheets = ss.getSheets().filter(function (s) {
    return s.getName() !== INDEX_SHEET_NAME;
  });

  const cleanVal = function (v) {
    if (v instanceof Date && !isNaN(v.getTime())) {
      return Utilities.formatDate(v, Session.getScriptTimeZone() || 'Asia/Jakarta', 'yyyy-MM-dd');
    }
    const s = String(v == null ? '' : v).trim();
    return s === '-' ? '' : s;
  };

  const formatDiskNameCell = function (v, fallbackSheetName) {
    if (v instanceof Date && !isNaN(v.getTime())) {
      const sheetClean = String(fallbackSheetName || '').replace(/^(?:HD|HDD|DISK)_+/i, '').replace(/_+/g, ' ').trim();
      if (sheetClean && !/^\d{4}-\d{2}-\d{2}$/.test(sheetClean)) {
        return sheetClean;
      }
      const months = ['Januari','Februari','Maret','April','Mei','Juni','Juli','Agustus','September','Oktober','November','Desember'];
      return months[v.getMonth()] + ' ' + v.getFullYear();
    }
    const s = cleanVal(v);
    if (/^\d{4}-\d{2}-\d{2}$/.test(s)) {
      const parts = s.split('-');
      const months = ['Januari','Februari','Maret','April','Mei','Juni','Juli','Agustus','September','Oktober','November','Desember'];
      const m = Number(parts[1]) - 1;
      if (m >= 0 && m < 12) return months[m] + ' ' + parts[0];
    }
    return s || fallbackSheetName;
  };

  const disks = diskSheets.map(function (s) {
    const meta = s.getRange(1, 1, 3, 6).getValues();
    const lastRow = s.getLastRow();
    const folders = [];
    if (lastRow >= 6) {
      const rows = s.getRange(6, 1, lastRow - 5, FOLDER_HEADER.length).getValues();
      rows.forEach(function (r) {
        const fname = cleanVal(r[1]);
        if (!fname) return;
        const loc = cleanVal(r[3]);
        folders.push({
          name: fname,
          rawName: cleanVal(r[2]) || fname,
          parentPath: (loc && loc.toLowerCase() !== 'utama') ? loc : '',
          category: cleanVal(r[4]) || 'Lainnya',
          sizeText: cleanVal(r[5]),
          addedVia: cleanVal(r[6]) || 'sheets_pull',
          itemNote: cleanVal(r[7]),
          addedAt: cleanVal(r[8])
        });
      });
    }
    const rawPhoto = meta[2] ? cleanVal(meta[2][1]) : '';
    const rawShot = meta[2] ? cleanVal(meta[2][3]) : '';
    return {
      name: formatDiskNameCell(meta[0] && meta[0][1], s.getName()),
      sheetName: s.getName(),
      brand: cleanVal(meta[0] && meta[0][3]),
      capacity: cleanVal(meta[0] && meta[0][5]),
      physicalLocation: cleanVal(meta[1] && meta[1][1]),
      connectionType: cleanVal(meta[1] && meta[1][3]) || 'USB 3.0',
      updatedAt: cleanVal(meta[1] && meta[1][5]),
      drivePhotoUrl: isHttpUrl(rawPhoto) ? rawPhoto : '',
      screenshotUrl: isHttpUrl(rawShot) ? rawShot : '',
      folders: folders
    };
  });

  return {
    spreadsheetName: ss.getName(),
    disks: disks
  };
}

function doPost(e) {
  try {
    const data = JSON.parse(e.postData.contents || '{}');
    const action = String(data.action || '');
    const props = PropertiesService.getScriptProperties();

    // --- Auth Endpoint 1: Cek status akun ---
    if (action === 'auth_status') {
      return jsonResponse({
        ok: true,
        hasAccount: hasAuthAccount(),
        username: props.getProperty(AUTH_PROP_USER) || ''
      });
    }

    // --- Auth Endpoint 2: Daftar akun pertama (satu kali saja) ---
    if (action === 'auth_register') {
      if (hasAuthAccount()) {
        return jsonResponse({ ok: false, error: 'Akun sudah terdaftar. Silakan masuk menggunakan akun Anda.' });
      }
      const username = String(data.username || '').trim().toLowerCase();
      const password = String(data.password || '');
      if (username.length < 3) {
        return jsonResponse({ ok: false, error: 'Username / email minimal 3 karakter.' });
      }
      if (password.length < 6) {
        return jsonResponse({ ok: false, error: 'Kata sandi minimal 6 karakter.' });
      }
      const salt = Utilities.getUuid();
      const hash = hashPassword(password, salt);
      props.setProperties({
        [AUTH_PROP_USER]: username,
        [AUTH_PROP_SALT]: salt,
        [AUTH_PROP_HASH]: hash
      });
      if (data.config && typeof data.config === 'object') {
        writeCloudConfig(data.config);
      }
      const token = createSessionToken();
      const config = readCloudConfig();
      const exp = extractExportPayload(config.spreadsheetId);
      return jsonResponse({
        ok: true,
        token: token,
        username: username,
        config: config,
        spreadsheetName: exp.spreadsheetName,
        disks: exp.disks
      });
    }

    // --- Auth Endpoint 3: Login & otomatis kirim semua config + data ---
    if (action === 'auth_login') {
      if (!hasAuthAccount()) {
        return jsonResponse({ ok: false, needSetup: true, error: 'Belum ada akun terdaftar. Buat akun pertama terlebih dahulu.' });
      }
      const username = String(data.username || '').trim().toLowerCase();
      const password = String(data.password || '');
      const savedUser = String(props.getProperty(AUTH_PROP_USER) || '').toLowerCase();
      const salt = props.getProperty(AUTH_PROP_SALT) || '';
      const savedHash = props.getProperty(AUTH_PROP_HASH) || '';
      const candidateHash = hashPassword(password, salt);
      if (!safeEquals(username, savedUser) || !safeEquals(candidateHash, savedHash)) {
        return jsonResponse({ ok: false, error: 'Username atau kata sandi salah.' });
      }
      const token = createSessionToken();
      const config = readCloudConfig();
      const exp = extractExportPayload(config.spreadsheetId);
      return jsonResponse({
        ok: true,
        token: token,
        username: savedUser,
        config: config,
        spreadsheetName: exp.spreadsheetName,
        disks: exp.disks
      });
    }

    // --- Auth Endpoint 4: Logout ---
    if (action === 'auth_logout') {
      revokeSessionToken(data.sessionToken);
      return jsonResponse({ ok: true });
    }

    // --- Auth Endpoint 5: Tarik ulang config + data dengan sesi aktif ---
    if (action === 'auth_pull') {
      if (hasAuthAccount() && !isValidSessionToken(data.sessionToken)) {
        return jsonResponse({ ok: false, unauthorized: true, error: 'Sesi login berakhir. Silakan masuk kembali.' });
      }
      const config = readCloudConfig();
      const exp = extractExportPayload(config.spreadsheetId);
      return jsonResponse({
        ok: true,
        username: props.getProperty(AUTH_PROP_USER) || '',
        config: config,
        spreadsheetName: exp.spreadsheetName,
        disks: exp.disks
      });
    }

    // --- Auth Endpoint 6: Simpan config (Sheet ID, Webhook URL, Gemini API Key, dll) ---
    if (action === 'auth_save_config') {
      if (!hasAuthAccount() || !isValidSessionToken(data.sessionToken)) {
        return jsonResponse({ ok: false, unauthorized: true, error: 'Login diperlukan untuk menyimpan pengaturan cloud.' });
      }
      const saved = writeCloudConfig(data.config || {});
      return jsonResponse({ ok: true, config: saved });
    }

    // --- Auth Endpoint 7: Ganti kata sandi ---
    if (action === 'auth_change_password') {
      if (!hasAuthAccount() || !isValidSessionToken(data.sessionToken)) {
        return jsonResponse({ ok: false, unauthorized: true, error: 'Login diperlukan untuk mengganti kata sandi.' });
      }
      const oldPassword = String(data.oldPassword || '');
      const newPassword = String(data.newPassword || '');
      if (newPassword.length < 6) {
        return jsonResponse({ ok: false, error: 'Kata sandi baru minimal 6 karakter.' });
      }
      const salt = props.getProperty(AUTH_PROP_SALT) || '';
      const savedHash = props.getProperty(AUTH_PROP_HASH) || '';
      if (!safeEquals(hashPassword(oldPassword, salt), savedHash)) {
        return jsonResponse({ ok: false, error: 'Kata sandi lama tidak cocok.' });
      }
      const newSalt = Utilities.getUuid();
      const newHash = hashPassword(newPassword, newSalt);
      props.setProperties({
        [AUTH_PROP_SALT]: newSalt,
        [AUTH_PROP_HASH]: newHash,
        [AUTH_PROP_TOKENS]: '[]'
      });
      const freshToken = createSessionToken();
      return jsonResponse({ ok: true, token: freshToken });
    }

    // Lindungi aksi mutasi bila akun login sudah dibuat
    if (hasAuthAccount() && !isValidSessionToken(data.sessionToken)) {
      return jsonResponse({ ok: false, unauthorized: true, error: 'Login diperlukan untuk menyinkronkan data.' });
    }

    // Mode 1: Kirim screenshot base64 langsung agar dibaca Gemini & masuk ke sheet
    if (action === 'scan_and_insert') {
      const images = [];
      if (data.screenshotBase64) {
        images.push({ mimeType: data.mimeType || 'image/jpeg', data: data.screenshotBase64 });
      }
      if (data.drivePhotoBase64) {
        images.push({ mimeType: data.drivePhotoMimeType || 'image/jpeg', data: data.drivePhotoBase64 });
      }
      const scan = callGeminiScan(images, data.diskName || '');
      const displayName = data.diskName || scan.detectedDriveName || ('Hardisk_' + (getHardiskSheetNames().length + 1));
      const targetSheet = cleanSheetName(data.sheetName || joinSheetPrefix(SHEET_PREFIX, displayName));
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
      return jsonResponse({
        ok: true,
        sheetName: res.sheetName,
        addedCount: res.addedCount,
        skippedCount: res.skippedCount,
        totalCount: res.totalCount,
        detectedDriveName: scan.detectedDriveName,
        summary: scan.summary,
        folders: scan.folders
      });
    }

    // Mode 1b: Upload / hapus foto fisik atau screenshot hardisk (hanya update 1 sel URL, tanpa buat tab baru)
    if (action === 'upload_disk_photo') {
      const ssPhoto = getWorkbook(data.spreadsheetId);
      const rawTargetTab = String(data.sheetName || '').trim();
      const targetName = String(data.diskName || rawTargetTab).trim();
      const targetSheetObj = findDiskSheet(ssPhoto, rawTargetTab, cleanSheetName(rawTargetTab || targetName), targetName);
      if (!targetSheetObj) {
        return jsonResponse({ ok: false, error: 'Tab sheet hardisk tidak ditemukan di Google Sheets. Sinkronkan hardisk terlebih dahulu.' });
      }
      const kind = String(data.kind || 'drive').toLowerCase() === 'screenshot' ? 'screenshot' : 'drive';
      const targetCol = kind === 'screenshot' ? 4 : 2;
      const labelCol = kind === 'screenshot' ? 3 : 1;
      targetSheetObj.getRange(3, labelCol).setValue(kind === 'screenshot' ? 'Screenshot' : 'Foto Hardisk');

      if (data.clear === true || !String(data.imageBase64 || '').trim()) {
        targetSheetObj.getRange(3, targetCol).setValue('-');
        targetSheetObj.getRange(2, 6).setNumberFormat('@').setValue(getTodayIso());
        return jsonResponse({
          ok: true,
          sheetName: targetSheetObj.getName(),
          kind: kind,
          url: ''
        });
      }

      const photoUrl = savePhotoToDrive(
        data.imageBase64,
        data.mimeType || 'image/jpeg',
        targetSheetObj.getName() + '_' + kind
      );
      targetSheetObj.getRange(3, targetCol).setValue(photoUrl);
      targetSheetObj.getRange(2, 6).setNumberFormat('@').setValue(getTodayIso());
      return jsonResponse({
        ok: true,
        sheetName: targetSheetObj.getName(),
        kind: kind,
        url: photoUrl
      });
    }

    // Mode 2: Sinkronisasi penuh dari HardiskQuu Web & Android
    const ss = getWorkbook(data.spreadsheetId);
    const disks = Array.isArray(data.disks) ? data.disks : [];

    disks.forEach(function (disk) {
      const rawTab = String(disk.sheetName || '').trim();
      const sheetName = cleanSheetName(disk.sheetName || disk.name);
      let sheet = findDiskSheet(ss, rawTab, sheetName, disk.name);
      let existingPhotoUrl = '';
      let existingShotUrl = '';
      if (!sheet) {
        sheet = ss.insertSheet(rawTab || sheetName);
      } else {
        try {
          const prevRow3 = sheet.getRange(3, 1, 1, 4).getValues()[0] || [];
          const prevPhoto = String(prevRow3[1] || '').trim();
          const prevShot = String(prevRow3[3] || '').trim();
          if (isHttpUrl(prevPhoto)) existingPhotoUrl = prevPhoto;
          if (isHttpUrl(prevShot)) existingShotUrl = prevShot;
        } catch (err) {
          // ignore
        }
        sheet.clear();
      }

      const resolvedPhotoUrl = isHttpUrl(disk.drivePhotoUrl)
        ? String(disk.drivePhotoUrl).trim()
        : (disk.clearDrivePhoto === true ? '' : existingPhotoUrl);
      const resolvedShotUrl = isHttpUrl(disk.screenshotUrl)
        ? String(disk.screenshotUrl).trim()
        : (disk.clearScreenshot === true ? '' : existingShotUrl);

      const folders = Array.isArray(disk.folders) ? disk.folders : [];
      ensureDiskSheetHeader(sheet, {
        name: disk.name || sheetName,
        brand: disk.brand || '',
        capacity: disk.capacity || '',
        physicalLocation: disk.physicalLocation || '',
        connectionType: disk.connectionType || '',
        updatedAt: disk.updatedAt || getTodayIso(),
        drivePhotoUrl: resolvedPhotoUrl,
        screenshotUrl: resolvedShotUrl,
        hasDrivePhoto: Boolean(disk.hasDrivePhoto || resolvedPhotoUrl),
        hasScreenshot: Boolean(disk.hasScreenshot || resolvedShotUrl),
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

    const deletedNames = Array.isArray(data.deletedSheetNames) ? data.deletedSheetNames : [];
    const activeSet = {};
    disks.forEach(function (d) {
      const rTab = String(d.sheetName || '').trim();
      const rName = String(d.name || '').trim();
      if (rTab) {
        activeSet[rTab.toLowerCase()] = true;
        activeSet[cleanSheetName(rTab).toLowerCase()] = true;
      }
      if (rName) {
        activeSet[rName.toLowerCase()] = true;
        activeSet[cleanSheetName(rName).toLowerCase()] = true;
      }
    });

    const deletedSet = {};
    deletedNames.forEach(function (delName) {
      const rawDel = String(delName || '').trim();
      if (!rawDel || rawDel === INDEX_SHEET_NAME) return;
      deletedSet[rawDel.toLowerCase()] = true;
      deletedSet[cleanSheetName(rawDel).toLowerCase()] = true;
      if (SHEET_PREFIX) {
        const prefixed = joinSheetPrefix(SHEET_PREFIX, rawDel);
        deletedSet[prefixed.toLowerCase()] = true;
        deletedSet[cleanSheetName(prefixed).toLowerCase()] = true;
      }
    });

    const deletedTabs = [];
    if (Object.keys(deletedSet).length > 0) {
      ss.getSheets().slice().forEach(function (sheetObj) {
        const sName = sheetObj.getName();
        if (sName === INDEX_SHEET_NAME) return;
        const sLow = sName.trim().toLowerCase();
        const sCleanLow = cleanSheetName(sName).toLowerCase();
        if (activeSet[sLow] || activeSet[sCleanLow]) return;

        let displayLow = '';
        try {
          displayLow = String(sheetObj.getRange(1, 2).getValue() || '').trim().toLowerCase();
        } catch (err) {
          displayLow = '';
        }
        const matches = Boolean(deletedSet[sLow] || deletedSet[sCleanLow] || (displayLow && deletedSet[displayLow] && !activeSet[displayLow]));
        if (!matches) return;

        if (ss.getSheets().length <= 1) {
          sheetObj.clear();
          deletedTabs.push(sName + ' (dikosongkan)');
        } else {
          ss.deleteSheet(sheetObj);
          deletedTabs.push(sName);
        }
      });
    }

    if (data.includeIndexSheet !== false) {
      rebuildIndexSheet(data.spreadsheetId);
    }

    return jsonResponse({
      ok: true,
      sheetsUpdated: disks.length,
      sheetsDeleted: deletedTabs.length,
      deletedTabs: deletedTabs
    });
  } catch (err) {
    return jsonResponse({ ok: false, error: String(err && err.message ? err.message : err) });
  }
}

function doGet(e) {
  try {
    const action = (e && e.parameter && e.parameter.action) ? String(e.parameter.action) : '';
    if (action === 'export') {
      if (hasAuthAccount()) {
        const token = (e && e.parameter && e.parameter.sessionToken) ? String(e.parameter.sessionToken) : '';
        if (!isValidSessionToken(token)) {
          return jsonResponse({ ok: false, unauthorized: true, error: 'Login diperlukan untuk mengambil data dari Google Sheets.' });
        }
      }
      const overrideId = (e && e.parameter && e.parameter.spreadsheetId) ? String(e.parameter.spreadsheetId) : '';
      const exp = extractExportPayload(overrideId);
      return jsonResponse({
        ok: true,
        spreadsheetName: exp.spreadsheetName,
        disks: exp.disks
      });
    }

    return jsonResponse({
      ok: true,
      service: 'HardiskQuu Sheets Sync + Gemini AI + Cloud Login',
      hasAccount: hasAuthAccount(),
      geminiConfigured: Boolean(getGeminiApiKey())
    });
  } catch (err) {
    return jsonResponse({ ok: false, error: String(err && err.message ? err.message : err) });
  }
}