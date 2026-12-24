package com.zulhanpedia.hardiskquu.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulhanpedia.hardiskquu.BuildConfig
import com.zulhanpedia.hardiskquu.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ScanTab(
    disks: List<HardDisk>,
    settings: AppSettings,
    defaultTargetId: String,
    defaultParentFolderId: String,
    onOpenSettings: () -> Unit,
    onNotify: (String, Boolean) -> Unit,
    onCreateDisk: (String) -> String,
    onSaveResult: (String, String, String, ScanResult, Uri?, Uri?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var shotUri by remember { mutableStateOf<Uri?>(null) }
    var driveUri by remember { mutableStateOf<Uri?>(null) }
    var targetId by remember { mutableStateOf(defaultTargetId) }
    var targetParentFolderId by remember { mutableStateOf(defaultParentFolderId) }
    var newSheetName by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var scanResult by remember { mutableStateOf<ScanResult?>(null) }

    LaunchedEffect(disks) {
        if (targetId != "NEW" && disks.none { it.id == targetId }) {
            targetId = disks.firstOrNull()?.id ?: "NEW"
            targetParentFolderId = ""
        }
    }
    val selectedDisk = disks.find { it.id == targetId }
    LaunchedEffect(targetId, selectedDisk?.folders) {
        if (selectedDisk == null || selectedDisk.folders.none { it.id == targetParentFolderId }) {
            targetParentFolderId = ""
        }
    }

    val pickShot = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) shotUri = it }
    val pickDrive = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) driveUri = it }
    val hasKey = settings.geminiApiKey.isNotBlank() || BuildConfig.GEMINI_API_KEY.isNotBlank()

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Text("Scan Foto & Screenshot AI", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Slate900)
        Text("Unggah screenshot daftar folder dan foto hardisk, Gemini AI otomatis membaca nama foldernya.", fontSize = 13.sp, color = Slate500)

        if (!hasKey) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFEF3C7))
                    .border(1.dp, Color(0xFFFCD34D), RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Text("Gemini API Key belum diatur.", fontSize = 12.sp, color = Color(0xFF92400E), modifier = Modifier.weight(1f))
                TextButton(onClick = onOpenSettings) {
                    Text("Isi Key", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Slate900)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MediaCard("1. Screenshot Folder", shotUri?.toString() ?: "", false, { pickShot.launch("image/*") }, Modifier.weight(1f))
                MediaCard("2. Foto Hardisk", driveUri?.toString() ?: "", true, { pickDrive.launch("image/*") }, Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))
            Text("Masukkan ke Sheet:", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Slate700)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = targetId == "NEW",
                    onClick = { targetId = "NEW" },
                    leadingIcon = if (targetId == "NEW") {
                        { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else {
                        { Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFECFDF5),
                        selectedLabelColor = Emerald700,
                        selectedLeadingIconColor = Emerald700
                    ),
                    label = { Text("Sheet Baru", fontSize = 12.sp) }
                )
                disks.forEach { d ->
                    FilterChip(
                        selected = targetId == d.id,
                        onClick = { targetId = d.id },
                        leadingIcon = if (targetId == d.id) {
                            { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFECFDF5),
                            selectedLabelColor = Emerald700,
                            selectedLeadingIconColor = Emerald700
                        ),
                        label = { Text(d.name, fontSize = 12.sp) }
                    )
                }
            }

            if (targetId == "NEW") {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newSheetName,
                        onValueChange = { newSheetName = it },
                        placeholder = { Text("Nama sheet baru (opsional)", fontSize = 12.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = RowAlt,
                            focusedBorderColor = Emerald600,
                            unfocusedBorderColor = BorderColor
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val createdId = onCreateDisk(newSheetName)
                            targetId = createdId
                            newSheetName = ""
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Buat Sheet", fontSize = 12.sp)
                    }
                }
                Text("Kosongkan jika ingin nama hardisk dibaca otomatis dari foto.", fontSize = 11.sp, color = Slate500, modifier = Modifier.padding(top = 4.dp))
            }

            if (selectedDisk != null && selectedDisk.folders.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Masukkan ke Folder (opsional untuk subfolder):", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Slate700)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = targetParentFolderId.isBlank(),
                        onClick = { targetParentFolderId = "" },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFECFDF5),
                            selectedLabelColor = Emerald700
                        ),
                        label = { Text("Folder Utama (Root)", fontSize = 12.sp) }
                    )
                    selectedDisk.folders.forEach { folder ->
                        val fullPath = buildFolderPath(selectedDisk.folders, folder.id)
                        FilterChip(
                            selected = targetParentFolderId == folder.id,
                            onClick = { targetParentFolderId = folder.id },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFECFDF5),
                                selectedLabelColor = Emerald700
                            ),
                            label = { Text(fullPath.ifBlank { folder.name }, fontSize = 12.sp) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                enabled = !loading && (shotUri != null || driveUri != null),
                onClick = {
                    loading = true
                    scope.launch {
                        val res = GeminiScannerService.scanImages(context, shotUri, driveUri, settings)
                        loading = false
                        res.onSuccess {
                            scanResult = it
                            onNotify("${it.folders.size} folder berhasil dibaca dari gambar.", false)
                        }.onFailure {
                            onNotify(it.message ?: "Gagal memindai screenshot.", true)
                        }
                    }
                },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (loading) "Membaca Screenshot..." else "Analisa dengan Gemini AI", fontSize = 14.sp)
            }
            Text(
                "Model aktif: ${settings.geminiModel} (auto-fallback jika sibuk)",
                fontSize = 11.sp,
                color = Slate500,
                modifier = Modifier.padding(top = 6.dp)
            )
            if (loading) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Emerald600)
            }
        }

        scanResult?.let { result ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hasil Pembacaan (${result.folders.size} folder)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Slate900)
                        if (result.summary.isNotBlank()) Text(result.summary, fontSize = 12.sp, color = Slate500)
                    }
                    Button(
                        onClick = { onSaveResult(targetId, targetParentFolderId, newSheetName, result, shotUri, driveUri) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Slate900)
                    ) { Text("Simpan", fontSize = 12.sp) }
                }
                HorizontalDivider(color = BorderColor)
                result.folders.forEachIndexed { idx, f ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().background(if (idx % 2 == 1) RowAlt else Color.White).padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Icon(Icons.Outlined.Folder, contentDescription = null, tint = Emerald600, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(f.name, fontSize = 13.sp, color = Slate900, modifier = Modifier.weight(1f))
                        Text(f.category, fontSize = 11.sp, color = Slate500)
                    }
                    HorizontalDivider(color = BorderColor)
                }
            }
        }
    }
}

@Composable
internal fun SpreadsheetSettingsTab(
    disks: List<HardDisk>,
    settings: AppSettings,
    isSyncing: Boolean,
    onSaveSettings: (AppSettings) -> Unit,
    onSyncSheets: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var apiKey by remember { mutableStateOf(settings.geminiApiKey) }
    var geminiModel by remember { mutableStateOf(settings.geminiModel) }
    var autoSync by remember { mutableStateOf(settings.autoSyncSheets) }
    var showKey by remember { mutableStateOf(false) }
    var sheetName by remember { mutableStateOf(settings.spreadsheetName) }
    var sheetId by remember { mutableStateOf(settings.spreadsheetId) }
    var webhook by remember { mutableStateOf(settings.webhookUrl) }
    var prefix by remember { mutableStateOf(settings.sheetNamePrefix) }
    var prompt by remember { mutableStateOf(settings.geminiCustomPrompt) }
    var justSaved by remember { mutableStateOf(false) }
    var lastSavedTime by remember { mutableStateOf<String?>(null) }

    val hasUnsavedChanges =
        apiKey.trim() != settings.geminiApiKey.trim() ||
            geminiModel != settings.geminiModel ||
            autoSync != settings.autoSyncSheets ||
            sheetName.trim() != settings.spreadsheetName.trim() ||
            sheetId.trim() != settings.spreadsheetId.trim() ||
            webhook.trim() != settings.webhookUrl.trim() ||
            prefix.trim() != settings.sheetNamePrefix.trim() ||
            prompt.trim() != settings.geminiCustomPrompt.trim()

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp)
    ) {
        Text("Pengaturan Spreadsheet & AI", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Slate900)
        Text("Simpan Gemini API Key dan atur URL Google Sheets Anda.", fontSize = 13.sp, color = Slate500)

        Button(
            enabled = !isSyncing,
            onClick = onSyncSheets,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isSyncing) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Mengirim ke Google Sheets...")
            } else {
                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Kirim ${disks.size} Sheet ke Google Sheets")
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Text("Kunci & Model Gemini AI", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Slate900)
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("Gemini API Key") },
                placeholder = { Text("Tempel key dari aistudio.google.com") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = "Tampilkan/Sembunyikan")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Text("Model Default:", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Slate700)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                FilterChip(
                    selected = geminiModel == "gemini-3.5-flash-lite",
                    onClick = { geminiModel = "gemini-3.5-flash-lite" },
                    label = { Text("gemini-3.5-flash-lite (Cepat)", fontSize = 12.sp) }
                )
                FilterChip(
                    selected = geminiModel == "gemini-helium",
                    onClick = { geminiModel = "gemini-helium" },
                    label = { Text("gemini-helium (Flash)", fontSize = 12.sp) }
                )
            }
            Text("Tersimpan lokal di perangkat ini. Otomatis fallback ke model kedua jika timeout.", fontSize = 11.sp, color = Slate500)

            HorizontalDivider(color = BorderColor, modifier = Modifier.padding(vertical = 4.dp))
            Text("Koneksi Google Sheets", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Slate900)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (autoSync) Color(0xFFECFDF5) else RowAlt)
                    .border(1.dp, if (autoSync) Color(0xFFA7F3D0) else BorderColor, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-kirim ke Google Sheets", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Slate900)
                    Text(
                        if (autoSync) "Aktif: setiap tambah/ubah/hapus langsung dikirim." else "Nonaktif: kirim manual lewat tombol hijau di atas.",
                        fontSize = 11.sp,
                        color = if (autoSync) Emerald700 else Slate500
                    )
                }
                Switch(
                    checked = autoSync,
                    onCheckedChange = { autoSync = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = Emerald600)
                )
            }
            OutlinedTextField(sheetName, { sheetName = it }, label = { Text("Nama Database") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(sheetId, { sheetId = it }, label = { Text("Google Sheet ID (opsional, ID saja)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(webhook, { webhook = it }, label = { Text("URL Web App Apps Script") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(prefix, { prefix = it }, label = { Text("Awalan Nama Sheet") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(prompt, { prompt = it }, label = { Text("Aturan Gemini Penamaan Folder") }, maxLines = 3, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    onSaveSettings(
                        settings.copy(
                            geminiApiKey = apiKey.trim(),
                            geminiModel = geminiModel,
                            autoSyncSheets = autoSync,
                            spreadsheetName = sheetName.trim(),
                            spreadsheetId = sheetId.trim(),
                            webhookUrl = webhook.trim(),
                            sheetNamePrefix = prefix.trim(),
                            geminiCustomPrompt = prompt.trim()
                        )
                    )
                    lastSavedTime = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                    justSaved = true
                    scope.launch {
                        delay(3000)
                        justSaved = false
                    }
                },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        justSaved -> Emerald600
                        hasUnsavedChanges -> Slate900
                        else -> Color(0xFF475569)
                    }
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(
                    if (justSaved) Icons.Outlined.Check else Icons.Outlined.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    when {
                        justSaved -> "Pengaturan Tersimpan"
                        hasUnsavedChanges -> "Simpan Perubahan"
                        else -> "Simpan Pengaturan"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (lastSavedTime != null) {
                Text(
                    "✓ Terakhir disimpan pukul $lastSavedTime",
                    fontSize = 11.sp,
                    color = Emerald700,
                    fontWeight = FontWeight.Medium
                )
            } else if (hasUnsavedChanges) {
                Text(
                    "Ada perubahan yang belum disimpan.",
                    fontSize = 11.sp,
                    color = Color(0xFFB45309),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
