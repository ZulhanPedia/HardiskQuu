package com.zulhanpedia.hardiskquu.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.zulhanpedia.hardiskquu.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

internal val CanvasBg = Color(0xFFF6F8F9)
internal val Slate900 = Color(0xFF0F172A)
internal val Slate700 = Color(0xFF334155)
internal val Slate500 = Color(0xFF64748B)
internal val Slate400 = Color(0xFF94A3B8)
internal val BorderColor = Color(0xFFE2E8F0)
internal val RowAlt = Color(0xFFF8FAFC)
internal val Emerald600 = Color(0xFF059669)
internal val Emerald700 = Color(0xFF047857)

private enum class AppTab(val label: String) {
    CATALOG("Katalog"),
    SCAN("Scan AI"),
    SPREADSHEET("Spreadsheet")
}

@Composable
fun HomeScreen(repository: DiskRepository) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(AppTab.CATALOG) }
    var disks by remember { mutableStateOf(repository.loadDisks()) }
    var settings by remember { mutableStateOf(repository.loadSettings()) }
    var activeSheetId by remember { mutableStateOf("ALL") }
    var currentFolderId by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDisk by remember { mutableStateOf(false) }
    var editingDisk by remember { mutableStateOf<HardDisk?>(null) }
    var snackbarIsError by remember { mutableStateOf(false) }
    var isSyncingSheets by remember { mutableStateOf(false) }
    var pendingSync by remember { mutableStateOf<Pair<List<HardDisk>, AppSettings>?>(null) }

    val activeDisk = disks.find { it.id == activeSheetId }

    fun notify(msg: String, error: Boolean = false) {
        snackbarIsError = error
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = msg,
                duration = if (error) SnackbarDuration.Long else SnackbarDuration.Short
            )
        }
    }

    fun runSync(targetDisks: List<HardDisk>, targetSettings: AppSettings, isAuto: Boolean) {
        val webhook = targetSettings.webhookUrl.trim()
        if (!webhook.startsWith("https://script.google.com/")) {
            if (!isAuto) notify("Isi URL Web App Google Apps Script terlebih dahulu.", true)
            return
        }
        if (isSyncingSheets) {
            pendingSync = targetDisks to targetSettings
            return
        }
        isSyncingSheets = true
        scope.launch {
            val res = SheetsSyncService.syncAllDisks(targetDisks, targetSettings)
            isSyncingSheets = false
            res.onSuccess {
                notify(if (isAuto) "Auto-sync: tersimpan di Google Sheets." else it, false)
            }.onFailure {
                notify(
                    (if (isAuto) "Auto-sync gagal: " else "") + (it.message ?: "Gagal sync ke Google Sheets."),
                    true
                )
            }
            val queued = pendingSync
            if (queued != null) {
                pendingSync = null
                runSync(queued.first, queued.second, isAuto = true)
            }
        }
    }

    fun persist(next: List<HardDisk>, autoSync: Boolean = true) {
        disks = next
        repository.saveDisks(next)
        if (autoSync && settings.autoSyncSheets && settings.webhookUrl.trim().startsWith("https://script.google.com/")) {
            runSync(next, settings, isAuto = true)
        }
    }

    LaunchedEffect(Unit) {
        if (settings.autoSyncSheets && settings.webhookUrl.trim().startsWith("https://script.google.com/") && disks.isNotEmpty()) {
            runSync(disks, settings, isAuto = true)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && activeDisk != null) {
            persist(disks.map { if (it.id == activeDisk.id) it.copy(drivePhotoUri = uri.toString()) else it })
            notify("Foto hardisk diperbarui.")
        }
    }

    val screenshotPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && activeDisk != null) {
            persist(disks.map { if (it.id == activeDisk.id) it.copy(screenshotUri = uri.toString()) else it })
            notify("Screenshot isi folder diperbarui.")
        }
    }

    Scaffold(
        containerColor = CanvasBg,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = if (snackbarIsError) Color(0xFFB91C1C) else Slate900,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        },
        topBar = {
            Surface(color = Color.White, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 16.dp)
                    ) {
                        Text("HardiskQuu", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Slate900)
                    }
                    HorizontalDivider(color = BorderColor, thickness = 1.dp)
                }
            }
        },
        bottomBar = {
            Surface(color = Color.White) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = BorderColor, thickness = 1.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth().height(58.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val icon = when (tab) {
                                AppTab.CATALOG -> Icons.Outlined.Storage
                                AppTab.SCAN -> Icons.Outlined.DocumentScanner
                                AppTab.SPREADSHEET -> Icons.Outlined.TableChart
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.weight(1f).fillMaxHeight().clickable { currentTab = tab }
                            ) {
                                Icon(icon, contentDescription = tab.label, tint = if (selected) Emerald600 else Slate500, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.height(2.dp))
                                Text(tab.label, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = if (selected) Emerald700 else Slate500)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
        ) {

            when (currentTab) {
                AppTab.CATALOG -> CatalogTab(
                    disks = disks,
                    activeSheetId = activeSheetId,
                    currentFolderId = currentFolderId,
                    activeDisk = activeDisk,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    onSelectSheet = { id ->
                        activeSheetId = id
                        currentFolderId = ""
                    },
                    onOpenFolder = { diskId, folderId ->
                        activeSheetId = diskId
                        currentFolderId = folderId
                    },
                    onAddDisk = { editingDisk = null; showAddDisk = true },
                    onEditDisk = { d -> editingDisk = d; showAddDisk = true },
                    onDeleteDisk = { id ->
                        val next = disks.filterNot { it.id == id }
                        persist(next)
                        activeSheetId = "ALL"
                        currentFolderId = ""
                        notify("Sheet hardisk dihapus.")
                    },
                    onOpenScan = { currentTab = AppTab.SCAN },
                    onPickPhoto = { photoPicker.launch("image/*") },
                    onPickScreenshot = { screenshotPicker.launch("image/*") },
                    onAddFolder = { diskId, parentId, folderName, sizeText ->
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        val entry = FolderEntry(
                            id = "f-${UUID.randomUUID()}",
                            name = folderName.trim(),
                            rawName = folderName.trim(),
                            category = "Lainnya",
                            sizeText = sizeText.trim(),
                            addedVia = "manual",
                            addedAt = today,
                            parentId = parentId
                        )
                        persist(disks.map { if (it.id == diskId) it.copy(folders = it.folders + entry, updatedAt = today) else it })
                    },
                    onDeleteFolder = { diskId, folderId ->
                        persist(disks.map { d ->
                            if (d.id != diskId) d else {
                                val toRemove = mutableSetOf(folderId)
                                var added = true
                                while (added) {
                                    added = false
                                    d.folders.forEach { f ->
                                        if (f.parentId in toRemove && toRemove.add(f.id)) added = true
                                    }
                                }
                                d.copy(folders = d.folders.filterNot { it.id in toRemove })
                            }
                        })
                    }
                )

                AppTab.SCAN -> ScanTab(
                    disks = disks,
                    settings = settings,
                    defaultTargetId = if (activeSheetId != "ALL") activeSheetId else (disks.firstOrNull()?.id ?: "NEW"),
                    defaultParentFolderId = currentFolderId,
                    onOpenSettings = { currentTab = AppTab.SPREADSHEET },
                    onNotify = { m, e -> notify(m, e) },
                    onCreateDisk = { rawName ->
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        val newId = "hdd-${UUID.randomUUID()}"
                        val cleanName = rawName.trim().ifBlank { "Hardisk-${disks.size + 1}" }
                        val created = HardDisk(
                            id = newId,
                            name = cleanName,
                            sheetName = cleanName.replace(Regex("[^A-Za-z0-9_]"), "_").take(28),
                            updatedAt = today
                        )
                        persist(disks + created)
                        activeSheetId = newId
                        currentFolderId = ""
                        notify("Sheet baru '$cleanName' berhasil dibuat.")
                        newId
                    },
                    onSaveResult = { targetId, targetParentId, customName, res, shotUri, driveUri ->
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        if (targetId == "NEW" || disks.none { it.id == targetId }) {
                            val newId = "hdd-${UUID.randomUUID()}"
                            val newName = customName.trim()
                                .ifBlank { res.detectedDriveName }
                                .ifBlank { "Hardisk-${disks.size + 1}" }
                            val created = HardDisk(
                                id = newId,
                                name = newName,
                                sheetName = newName.replace(Regex("[^A-Za-z0-9_]"), "_").take(28),
                                brand = res.detectedBrand,
                                capacity = res.detectedCapacity,
                                screenshotUri = shotUri?.toString() ?: "",
                                drivePhotoUri = driveUri?.toString() ?: "",
                                folders = res.folders.map { it.copy(parentId = "") },
                                updatedAt = today
                            )
                            persist(disks + created)
                            activeSheetId = newId
                            currentFolderId = ""
                            notify("Sheet '$newName' dibuat dengan ${res.folders.size} folder.")
                        } else {
                            val scopedFolders = res.folders.map { it.copy(parentId = targetParentId) }
                            persist(disks.map {
                                if (it.id == targetId) it.copy(
                                    brand = it.brand.ifBlank { res.detectedBrand },
                                    capacity = it.capacity.ifBlank { res.detectedCapacity },
                                    screenshotUri = shotUri?.toString() ?: it.screenshotUri,
                                    drivePhotoUri = driveUri?.toString() ?: it.drivePhotoUri,
                                    folders = it.folders + scopedFolders,
                                    updatedAt = today
                                ) else it
                            })
                            activeSheetId = targetId
                            currentFolderId = targetParentId
                            notify("${scopedFolders.size} folder ditambahkan.")
                        }
                        currentTab = AppTab.CATALOG
                    }
                )

                AppTab.SPREADSHEET -> SpreadsheetSettingsTab(
                    disks = disks,
                    settings = settings,
                    isSyncing = isSyncingSheets,
                    onSaveSettings = { next ->
                        settings = next
                        repository.saveSettings(next)
                        notify("Pengaturan berhasil disimpan.", false)
                        if (next.autoSyncSheets && next.webhookUrl.trim().startsWith("https://script.google.com/") && disks.isNotEmpty()) {
                            runSync(disks, next, isAuto = true)
                        }
                    },
                    onSyncSheets = {
                        runSync(disks, settings, isAuto = false)
                    }
                )
            }
        }
    }

    if (showAddDisk) {
        AddEditDiskDialog(
            editing = editingDisk,
            onDismiss = { showAddDisk = false },
            onSave = { name, sheetName, brand, capacity, location ->
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val cleanSheet = sheetName.ifBlank { name.replace(Regex("[^A-Za-z0-9_]"), "_").take(28) }
                if (editingDisk == null) {
                    val id = "hdd-${UUID.randomUUID()}"
                    persist(disks + HardDisk(id = id, name = name, sheetName = cleanSheet, brand = brand, capacity = capacity, physicalLocation = location, updatedAt = today))
                    activeSheetId = id
                    notify("Sheet '$name' dibuat.")
                } else {
                    persist(disks.map {
                        if (it.id == editingDisk!!.id) it.copy(name = name, sheetName = cleanSheet, brand = brand, capacity = capacity, physicalLocation = location, updatedAt = today) else it
                    })
                    notify("Info hardisk diperbarui.")
                }
                showAddDisk = false
            }
        )
    }
}

@Composable
private fun AddEditDiskDialog(
    editing: HardDisk?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var sheetName by remember { mutableStateOf(editing?.sheetName ?: "") }
    var brand by remember { mutableStateOf(editing?.brand ?: "") }
    var capacity by remember { mutableStateOf(editing?.capacity ?: "") }
    var location by remember { mutableStateOf(editing?.physicalLocation ?: "") }

    AlertDialog(
        containerColor = Color.White,
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Tambah Sheet Hardisk" else "Edit Info Hardisk", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nama Hardisk *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(sheetName, { sheetName = it }, label = { Text("Nama Tab Sheet") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(brand, { brand = it }, label = { Text("Merek") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(capacity, { capacity = it }, label = { Text("Kapasitas") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(location, { location = it }, label = { Text("Lokasi Fisik") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                onClick = { if (name.isNotBlank()) onSave(name.trim(), sheetName.trim(), brand.trim(), capacity.trim(), location.trim()) }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
internal fun MediaCard(title: String, uri: String, isPhoto: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Slate700)
        Spacer(Modifier.height(6.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(RowAlt)
                .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                .clickable { onClick() }
        ) {
            if (uri.isNotBlank()) {
                AsyncImage(model = uri, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(if (isPhoto) Icons.Outlined.CameraAlt else Icons.Outlined.Image, contentDescription = null, tint = Slate400, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(4.dp))
                    Text("Ketuk unggah", fontSize = 11.sp, color = Slate500)
                }
            }
        }
    }
}

@Composable
private fun SheetTabButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .background(if (selected) Color.White else Color.Transparent, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(label, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, color = if (selected) Slate900 else Slate500, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Box(modifier = Modifier.width(if (selected) 36.dp else 0.dp).height(2.dp).background(if (selected) Emerald600 else Color.Transparent))
    }
}

@Composable
private fun CatalogTab(
    disks: List<HardDisk>,
    activeSheetId: String,
    currentFolderId: String,
    activeDisk: HardDisk?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSelectSheet: (String) -> Unit,
    onOpenFolder: (String, String) -> Unit,
    onAddDisk: () -> Unit,
    onEditDisk: (HardDisk) -> Unit,
    onDeleteDisk: (String) -> Unit,
    onOpenScan: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickScreenshot: () -> Unit,
    onAddFolder: (String, String, String, String) -> Unit,
    onDeleteFolder: (String, String) -> Unit
) {
    var quickFolder by remember { mutableStateOf("") }
    var quickSize by remember { mutableStateOf("") }
    val totalFolders = disks.sumOf { it.folders.size }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Cari folder, subfolder, atau hardisk...", fontSize = 14.sp, color = Slate400) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Hapus", modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White, focusedBorderColor = Emerald600, unfocusedBorderColor = BorderColor),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text("${disks.size} hardisk · $totalFolders folder tercatat", fontSize = 12.sp, color = Slate500)
        }

        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            val matches = disks.flatMap { d ->
                val diskMatch = d.name.lowercase().contains(q) || d.brand.lowercase().contains(q)
                d.folders.filter { diskMatch || it.name.lowercase().contains(q) || it.category.lowercase().contains(q) }.map { f -> d to f }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.dp, BorderColor, RoundedCornerShape(12.dp))
            ) {
                Text("Hasil Pencarian (${matches.size})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Slate900, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                HorizontalDivider(color = BorderColor)
                if (matches.isEmpty()) {
                    Text("Tidak ada folder yang cocok.", fontSize = 13.sp, color = Slate500, modifier = Modifier.padding(20.dp))
                } else {
                    LazyColumn {
                        items(matches) { (disk, folder) ->
                            val parentPath = buildFolderPath(disk.folders, folder.parentId)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOpenFolder(disk.id, folder.parentId)
                                        onSearchChange("")
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = Emerald600, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(folder.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Slate900)
                                        val loc = if (parentPath.isNotBlank()) "${disk.name} / $parentPath" else disk.name
                                        Text(loc, fontSize = 11.sp, color = Slate500, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp))
                            }
                            HorizontalDivider(color = RowAlt)
                        }
                    }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                SheetTabButton("Ringkasan", activeSheetId == "ALL") { onSelectSheet("ALL") }
            }
            HorizontalDivider(color = BorderColor, thickness = 1.dp)

            if (activeSheetId == "ALL" || activeDisk == null) {
                SummarySheetList(disks, onSelectSheet, onAddDisk, onOpenScan)
            } else {
                ActiveDiskSheetBody(
                    activeDisk = activeDisk,
                    currentFolderId = currentFolderId,
                    quickFolder = quickFolder,
                    quickSize = quickSize,
                    onQuickFolderChange = { quickFolder = it },
                    onQuickSizeChange = { quickSize = it },
                    onAddFolder = {
                        if (quickFolder.isNotBlank()) {
                            onAddFolder(activeDisk.id, currentFolderId, quickFolder, quickSize)
                            quickFolder = ""
                            quickSize = ""
                        }
                    },
                    onOpenFolder = { fid -> onOpenFolder(activeDisk.id, fid) },
                    onDeleteFolder = { fid -> onDeleteFolder(activeDisk.id, fid) },
                    onEditDisk = { onEditDisk(activeDisk) },
                    onDeleteDisk = { onDeleteDisk(activeDisk.id) },
                    onBackToSummary = { onSelectSheet("ALL") },
                    onPickPhoto = onPickPhoto,
                    onPickScreenshot = onPickScreenshot
                )
            }
        }
    }
}

@Composable
private fun SummarySheetList(
    disks: List<HardDisk>,
    onSelectSheet: (String) -> Unit,
    onAddDisk: () -> Unit,
    onOpenScan: () -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.dp, BorderColor, RoundedCornerShape(12.dp))) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text("Ringkasan Semua Hardisk", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Slate900)
                    Text("${disks.size} hardisk", fontSize = 12.sp, color = Slate500)
                }
                HorizontalDivider(color = BorderColor)
                if (disks.isEmpty()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp)) {
                        Icon(Icons.Outlined.Storage, contentDescription = null, tint = Color(0xFFCBD5E1), modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Belum ada hardisk tercatat", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Slate900)
                        Spacer(Modifier.height(4.dp))
                        Text("Tambahkan hardisk baru atau gunakan menu Scan AI di bawah.", fontSize = 12.sp, color = Slate500)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onAddDisk, colors = ButtonDefaults.buttonColors(containerColor = Slate900), shape = RoundedCornerShape(8.dp)) { Text("+ Hardisk", fontSize = 13.sp) }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth().background(RowAlt).padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Text("Hardisk", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Slate500, modifier = Modifier.weight(1f))
                        Text("Kapasitas", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Slate500, modifier = Modifier.width(68.dp))
                        Text("Folder", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Slate500, modifier = Modifier.width(46.dp))
                        Spacer(Modifier.width(18.dp))
                    }
                    HorizontalDivider(color = BorderColor)
                    disks.forEachIndexed { idx, d ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (idx % 2 == 1) RowAlt else Color.White)
                                .clickable { onSelectSheet(d.id) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                if (d.drivePhotoUri.isNotBlank()) {
                                    AsyncImage(model = d.drivePhotoUri, contentDescription = d.name, contentScale = ContentScale.Crop, modifier = Modifier.size(38.dp, 30.dp).clip(RoundedCornerShape(5.dp)).border(1.dp, BorderColor, RoundedCornerShape(5.dp)))
                                } else {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(38.dp, 30.dp).clip(RoundedCornerShape(5.dp)).background(RowAlt).border(1.dp, BorderColor, RoundedCornerShape(5.dp))) {
                                        Icon(Icons.Outlined.Storage, contentDescription = null, tint = Slate400, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(d.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Slate900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(d.brand.ifBlank { d.sheetName }, fontSize = 11.sp, color = Slate500, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Text(d.capacity.ifBlank { "—" }, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = Slate700, modifier = Modifier.width(68.dp))
                            Text("${d.folders.size}", fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, color = Emerald700, modifier = Modifier.width(46.dp))
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "Buka", tint = Slate400, modifier = Modifier.size(18.dp))
                        }
                        HorizontalDivider(color = BorderColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveDiskSheetBody(
    activeDisk: HardDisk,
    currentFolderId: String,
    quickFolder: String,
    quickSize: String,
    onQuickFolderChange: (String) -> Unit,
    onQuickSizeChange: (String) -> Unit,
    onAddFolder: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onEditDisk: () -> Unit,
    onDeleteDisk: () -> Unit,
    onBackToSummary: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickScreenshot: () -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val byId = remember(activeDisk.folders) { activeDisk.folders.associateBy { it.id } }
    val breadcrumbs = remember(activeDisk.folders, currentFolderId) {
        val list = mutableListOf<FolderEntry>()
        var cur: String? = currentFolderId.ifBlank { null }
        val seen = mutableSetOf<String>()
        while (!cur.isNullOrBlank() && seen.add(cur)) {
            val f = byId[cur] ?: break
            list.add(f)
            cur = f.parentId
        }
        list.reversed()
    }
    val visibleFolders = remember(activeDisk.folders, currentFolderId) {
        activeDisk.folders.filter { it.parentId == currentFolderId }
    }
    val quickAddIndex = 3 + (if (visibleFolders.isEmpty()) 1 else visibleFolders.size)
    val currentFolderName = byId[currentFolderId]?.name

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    "Ringkasan",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Emerald700,
                    modifier = Modifier.clickable { onBackToSummary() }.padding(vertical = 4.dp, horizontal = 2.dp)
                )
                Text("  /  ", fontSize = 12.sp, color = Slate400)
                Text(
                    activeDisk.name,
                    fontSize = 12.sp,
                    fontWeight = if (breadcrumbs.isEmpty()) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (breadcrumbs.isEmpty()) Slate900 else Emerald700,
                    modifier = Modifier.clickable { onOpenFolder("") }.padding(vertical = 4.dp, horizontal = 2.dp)
                )
                breadcrumbs.forEachIndexed { idx, crumb ->
                    val isLast = idx == breadcrumbs.lastIndex
                    Text("  /  ", fontSize = 12.sp, color = Slate400)
                    Text(
                        crumb.name,
                        fontSize = 12.sp,
                        fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isLast) Slate900 else Emerald700,
                        modifier = Modifier.clickable { onOpenFolder(crumb.id) }.padding(vertical = 4.dp, horizontal = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))

            if (currentFolderId.isBlank()) {
                Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.dp, BorderColor, RoundedCornerShape(12.dp)).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeDisk.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Slate900)
                            Text(listOf("Sheet: ${activeDisk.sheetName}", activeDisk.brand, activeDisk.capacity, activeDisk.physicalLocation).filter { it.isNotBlank() }.joinToString(" · "), fontSize = 12.sp, color = Slate500)
                        }
                        Row {
                            IconButton(onClick = onEditDisk, modifier = Modifier.size(34.dp)) { Icon(Icons.Outlined.Edit, contentDescription = "Edit", tint = Slate500, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = onDeleteDisk, modifier = Modifier.size(34.dp)) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus", tint = Slate500, modifier = Modifier.size(18.dp)) }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MediaCard("Foto Hardisk", activeDisk.drivePhotoUri, true, onPickPhoto, Modifier.weight(1f))
                        MediaCard("Screenshot Isi", activeDisk.screenshotUri, false, onPickScreenshot, Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                    .background(Color.White)
                    .border(1.dp, BorderColor, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (currentFolderId.isNotBlank()) {
                        Icon(
                            Icons.Outlined.ArrowBack,
                            contentDescription = "Naik",
                            tint = Emerald700,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onOpenFolder(byId[currentFolderId]?.parentId ?: "") }
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (currentFolderName != null) "Isi Folder: $currentFolderName" else "Daftar Folder (ketuk buka subfolder)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text("${visibleFolders.size} item", fontSize = 12.sp, color = Slate500)
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RowAlt)
                    .border(width = 1.dp, color = BorderColor)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text("Nama", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Slate500, modifier = Modifier.weight(1f))
                Text("Ukuran", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Slate500, modifier = Modifier.width(60.dp))
                Spacer(Modifier.width(46.dp))
            }
        }

        if (visibleFolders.isEmpty()) {
            item {
                Text(
                    if (currentFolderId.isNotBlank())
                        "Belum ada subfolder di sini. Tambah manual di bawah atau scan screenshot lewat tab Scan AI lalu pilih folder '${currentFolderName ?: ""}'."
                    else
                        "Belum ada folder. Gunakan menu Scan AI di bawah atau tambah manual.",
                    fontSize = 12.sp,
                    color = Slate500,
                    modifier = Modifier.fillMaxWidth().background(Color.White).border(1.dp, BorderColor).padding(18.dp)
                )
            }
        } else {
            items(visibleFolders.size, key = { idx -> visibleFolders[idx].id }) { idx ->
                val folder = visibleFolders[idx]
                val childCount = activeDisk.folders.count { it.parentId == folder.id }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (idx % 2 == 1) RowAlt else Color.White)
                        .border(0.5.dp, BorderColor)
                        .clickable { onOpenFolder(folder.id) }
                        .padding(start = 14.dp, end = 6.dp, top = 9.dp, bottom = 9.dp)
                ) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = Color(0xFF0EA5E9), modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(folder.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Slate900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val subLabel = if (childCount > 0) "$childCount subfolder · ${folder.category.ifBlank { "Lainnya" }}" else folder.category.ifBlank { "Lainnya" }
                        Text(subLabel, fontSize = 11.sp, color = if (childCount > 0) Emerald700 else Slate500)
                    }
                    Text(folder.sizeText.ifBlank { "—" }, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Slate700, modifier = Modifier.width(60.dp))
                    IconButton(onClick = { onDeleteFolder(folder.id) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus", tint = Slate400, modifier = Modifier.size(16.dp))
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Buka subfolder", tint = Slate400, modifier = Modifier.size(18.dp))
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                    .background(RowAlt)
                    .border(1.dp, BorderColor, RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                    .padding(10.dp)
            ) {
                OutlinedTextField(
                    value = quickFolder,
                    onValueChange = onQuickFolderChange,
                    placeholder = {
                        Text(if (currentFolderId.isNotBlank()) "Tambah subfolder..." else "Tambah folder...", fontSize = 12.sp)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAddFolder() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = Emerald600,
                        unfocusedBorderColor = BorderColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { state ->
                            if (state.isFocused) {
                                scope.launch {
                                    delay(250)
                                    listState.animateScrollToItem(quickAddIndex)
                                }
                            }
                        }
                )
                OutlinedTextField(
                    value = quickSize,
                    onValueChange = onQuickSizeChange,
                    placeholder = { Text("GB", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAddFolder() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = Emerald600,
                        unfocusedBorderColor = BorderColor
                    ),
                    modifier = Modifier
                        .width(72.dp)
                        .onFocusChanged { state ->
                            if (state.isFocused) {
                                scope.launch {
                                    delay(250)
                                    listState.animateScrollToItem(quickAddIndex)
                                }
                            }
                        }
                )
                Button(
                    enabled = quickFolder.isNotBlank(),
                    onClick = onAddFolder,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(48.dp)
                ) { Text("+", fontSize = 16.sp) }
            }
        }
    }
}
