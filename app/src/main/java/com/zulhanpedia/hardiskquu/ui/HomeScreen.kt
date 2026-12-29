package com.zulhanpedia.hardiskquu.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulhanpedia.hardiskquu.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

private enum class SearchScope(val label: String) {
    ALL("Semua"),
    FOLDER("Folder"),
    DISK("Hardisk")
}

private enum class FolderSort(val label: String) {
    NAME("Nama A-Z"),
    SIZE("Ukuran"),
    RECENT("Terbaru")
}

internal fun sharePlainText(context: Context, title: String, body: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}

@Composable
fun HomeScreen(
    repository: DiskRepository,
    initialTab: String = "",
    initialDiskId: String = "",
    initialFolderId: String = "",
    initialHighlightFolderId: String = "",
    launchNonce: Int = 0
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(AppTab.CATALOG) }
    var disks by remember { mutableStateOf(repository.loadDisks()) }
    var settings by remember { mutableStateOf(repository.loadSettings()) }
    var authSession by remember { mutableStateOf(repository.loadAuthSession()) }
    var showLoginScreen by remember {
        mutableStateOf(!repository.loadAuthSession().isLoggedIn && !repository.loadSkippedLogin() && disks.isEmpty())
    }
    var lastSyncedAt by remember { mutableStateOf(repository.loadLastSyncedAt()) }
    var activeSheetId by remember { mutableStateOf("ALL") }
    var currentFolderId by remember { mutableStateOf("") }
    var highlightedFolderId by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDisk by remember { mutableStateOf(false) }
    var editingDisk by remember { mutableStateOf<HardDisk?>(null) }
    var editingFolder by remember { mutableStateOf<Pair<String, FolderEntry>?>(null) }
    var confirmDeleteDisk by remember { mutableStateOf<HardDisk?>(null) }
    var confirmDeleteFolder by remember { mutableStateOf<Pair<String, FolderEntry>?>(null) }
    var previewMedia by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }
    var snackbarIsError by remember { mutableStateOf(false) }
    var isSyncingSheets by remember { mutableStateOf(false) }
    var isPullingSheets by remember { mutableStateOf(false) }
    var pendingPullDisks by remember { mutableStateOf<List<HardDisk>?>(null) }
    var syncError by remember { mutableStateOf("") }
    var pendingSync by remember { mutableStateOf<Pair<List<HardDisk>, AppSettings>?>(null) }

    val activeDisk = disks.find { it.id == activeSheetId }

    LaunchedEffect(launchNonce) {
        if (launchNonce > 0) {
            disks = repository.loadDisks()
            when (initialTab.uppercase()) {
                "SCAN" -> currentTab = AppTab.SCAN
                "SPREADSHEET" -> currentTab = AppTab.SPREADSHEET
                "CATALOG" -> currentTab = AppTab.CATALOG
            }
            if (initialDiskId.isNotBlank() && disks.any { it.id == initialDiskId }) {
                activeSheetId = initialDiskId
                currentFolderId = initialFolderId
                highlightedFolderId = initialHighlightFolderId
                searchQuery = ""
            }
        }
    }

    // Tangani tombol kembali (hardware / gesture) agar tidak langsung menutup aplikasi
    BackHandler(
        enabled = searchQuery.isNotBlank() ||
            currentTab != AppTab.CATALOG ||
            currentFolderId.isNotBlank() ||
            activeSheetId != "ALL"
    ) {
        when {
            searchQuery.isNotBlank() -> {
                searchQuery = ""
                focusManager.clearFocus()
            }
            currentTab != AppTab.CATALOG -> {
                currentTab = AppTab.CATALOG
            }
            currentFolderId.isNotBlank() -> {
                highlightedFolderId = ""
                currentFolderId = activeDisk?.folders?.find { it.id == currentFolderId }?.parentId ?: ""
            }
            activeSheetId != "ALL" -> {
                highlightedFolderId = ""
                activeSheetId = "ALL"
            }
        }
    }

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
        syncError = ""
        scope.launch {
            val res = SheetsSyncService.syncAllDisks(targetDisks, targetSettings, authSession.token)
            isSyncingSheets = false
            res.onSuccess {
                val stamp = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date())
                lastSyncedAt = stamp
                syncError = ""
                repository.saveLastSyncedAt(stamp)
                notify(if (isAuto) "Auto-sync: tersimpan di Google Sheets." else it, false)
            }.onFailure {
                val errMsg = it.message ?: "Gagal sync ke Google Sheets."
                syncError = errMsg
                notify(
                    (if (isAuto) "Auto-sync gagal: " else "") + errMsg,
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

    fun runPull(targetSettings: AppSettings, silentIfEmpty: Boolean = false) {
        val webhook = targetSettings.webhookUrl.trim()
        if (!webhook.startsWith("https://script.google.com/")) {
            if (!silentIfEmpty) notify("Isi URL Web App Google Apps Script terlebih dahulu.", true)
            return
        }
        if (isPullingSheets) return
        isPullingSheets = true
        syncError = ""
        scope.launch {
            val res = SheetsSyncService.pullAllDisks(targetSettings, authSession.token)
            isPullingSheets = false
            res.onSuccess { pulled ->
                if (pulled.isEmpty()) {
                    if (!silentIfEmpty) notify("Belum ada tab hardisk di Google Sheets.", false)
                    return@onSuccess
                }
                if (disks.isEmpty()) {
                    persist(pulled, autoSync = false)
                    val stamp = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date())
                    lastSyncedAt = stamp
                    repository.saveLastSyncedAt(stamp)
                    activeSheetId = "ALL"
                    currentFolderId = ""
                    notify("Berhasil mengambil ${pulled.size} hardisk dari Google Sheets.")
                } else {
                    pendingPullDisks = pulled
                }
            }.onFailure {
                val errMsg = it.message ?: "Gagal mengambil data dari Google Sheets."
                syncError = errMsg
                if (!silentIfEmpty) notify(errMsg, true)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (authSession.isLoggedIn && settings.webhookUrl.trim().startsWith("https://script.google.com/")) {
            if (disks.isEmpty()) {
                CloudAuthService.pullWithSession(settings.webhookUrl, authSession.token, settings)
                    .onSuccess { bundle ->
                        settings = bundle.settings
                        repository.saveSettings(bundle.settings)
                        if (bundle.disks.isNotEmpty()) {
                            persist(bundle.disks, autoSync = false)
                        }
                    }
            } else if (settings.autoSyncSheets) {
                runSync(disks, settings, isAuto = true)
            }
        } else if (settings.autoSyncSheets && settings.webhookUrl.trim().startsWith("https://script.google.com/") && disks.isNotEmpty()) {
            runSync(disks, settings, isAuto = true)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val diskSnapshot = activeDisk
        if (uri != null && diskSnapshot != null) {
            scope.launch {
                val savedUri = withContext(Dispatchers.IO) { saveImageLocally(context, uri, "drive") }
                if (savedUri != null) {
                    if (diskSnapshot.drivePhotoUri.isNotBlank() && diskSnapshot.drivePhotoUri != savedUri) {
                        deleteLocalImageIfOwned(context, diskSnapshot.drivePhotoUri)
                    }
                    persist(disks.map { if (it.id == diskSnapshot.id) it.copy(drivePhotoUri = savedUri) else it })
                    notify("Foto hardisk tersimpan permanen.")
                } else {
                    notify("Gagal menyimpan foto hardisk.", true)
                }
            }
        }
    }

    val screenshotPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val diskSnapshot = activeDisk
        if (uri != null && diskSnapshot != null) {
            scope.launch {
                val savedUri = withContext(Dispatchers.IO) { saveImageLocally(context, uri, "shot") }
                if (savedUri != null) {
                    if (diskSnapshot.screenshotUri.isNotBlank() && diskSnapshot.screenshotUri != savedUri) {
                        deleteLocalImageIfOwned(context, diskSnapshot.screenshotUri)
                    }
                    persist(disks.map { if (it.id == diskSnapshot.id) it.copy(screenshotUri = savedUri) else it })
                    notify("Screenshot isi folder tersimpan permanen.")
                } else {
                    notify("Gagal menyimpan screenshot.", true)
                }
            }
        }
    }

    if (showLoginScreen) {
        LoginScreen(
            initialSettings = settings,
            onAuthenticated = { bundle, isRegister ->
                authSession = bundle.session
                repository.saveAuthSession(bundle.session)
                settings = bundle.settings
                repository.saveSettings(bundle.settings)
                if (bundle.disks.isNotEmpty() && (disks.isEmpty() || !isRegister)) {
                    persist(bundle.disks, autoSync = false)
                } else if (isRegister && disks.isNotEmpty()) {
                    runSync(disks, bundle.settings, isAuto = true)
                }
                val stamp = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date())
                lastSyncedAt = stamp
                repository.saveLastSyncedAt(stamp)
                showLoginScreen = false
                activeSheetId = "ALL"
                currentFolderId = ""
                notify(
                    if (isRegister) "Akun dibuat! Pengaturan & data siap disinkronkan."
                    else "Selamat datang! Pengaturan & ${bundle.disks.size} hardisk terisi otomatis.",
                    false
                )
            },
            onSkipOffline = {
                repository.saveSkippedLogin(true)
                showLoginScreen = false
            }
        )
        return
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
                                AppTab.CATALOG -> AppIcons.Storage
                                AppTab.SCAN -> AppIcons.DocumentScanner
                                AppTab.SPREADSHEET -> AppIcons.TableChart
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.weight(1f).fillMaxHeight().clickable {
                                    focusManager.clearFocus()
                                    currentTab = tab
                                }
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
                    highlightedFolderId = highlightedFolderId,
                    searchQuery = searchQuery,
                    lastSyncedAt = lastSyncedAt,
                    onSearchChange = { searchQuery = it },
                    onSelectSheet = { id ->
                        focusManager.clearFocus()
                        activeSheetId = id
                        currentFolderId = ""
                        highlightedFolderId = ""
                    },
                    onOpenFolder = { diskId, folderId, highlightId ->
                        focusManager.clearFocus()
                        activeSheetId = diskId
                        currentFolderId = folderId
                        highlightedFolderId = highlightId
                    },
                    onAddDisk = { editingDisk = null; showAddDisk = true },
                    onEditDisk = { d -> editingDisk = d; showAddDisk = true },
                    onRequestDeleteDisk = { d -> confirmDeleteDisk = d },
                    onShareAll = {
                        sharePlainText(context, "Ringkasan HardiskQuu", formatAllDisksShareText(disks))
                    },
                    onShareDisk = { d ->
                        sharePlainText(context, "Isi Hardisk ${d.name}", formatDiskShareText(d))
                    },
                    onPhotoClick = {
                        val uri = activeDisk?.drivePhotoUri ?: ""
                        if (uri.isNotBlank()) previewMedia = Triple("Foto Hardisk", uri, true)
                        else photoPicker.launch("image/*")
                    },
                    onScreenshotClick = {
                        val uri = activeDisk?.screenshotUri ?: ""
                        if (uri.isNotBlank()) previewMedia = Triple("Screenshot Isi", uri, false)
                        else screenshotPicker.launch("image/*")
                    },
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
                        notify("Folder '${entry.name}' ditambahkan.")
                    },
                    onEditFolder = { diskId, folder ->
                        editingFolder = diskId to folder
                    },
                    onRequestDeleteFolder = { diskId, folder ->
                        confirmDeleteFolder = diskId to folder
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
                        val pickedShot = shotUri
                        val pickedDrive = driveUri
                        currentTab = AppTab.CATALOG
                        scope.launch {
                            val savedShot = if (pickedShot != null) {
                                withContext(Dispatchers.IO) { saveImageLocally(context, pickedShot, "shot") }.orEmpty()
                            } else ""
                            val savedDrive = if (pickedDrive != null) {
                                withContext(Dispatchers.IO) { saveImageLocally(context, pickedDrive, "drive") }.orEmpty()
                            } else ""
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
                                    screenshotUri = savedShot,
                                    drivePhotoUri = savedDrive,
                                    folders = res.folders.map { it.copy(parentId = "") },
                                    updatedAt = today
                                )
                                persist(disks + created)
                                activeSheetId = newId
                                currentFolderId = ""
                                notify("Sheet '$newName' dibuat dengan ${res.folders.size} folder.")
                            } else {
                                val scopedFolders = res.folders.map { it.copy(parentId = targetParentId) }
                                val destDisk = disks.find { it.id == targetId }
                                val destPath = destDisk?.let { buildFolderPath(it.folders, targetParentId) }.orEmpty()
                                if (destDisk != null) {
                                    if (savedShot.isNotBlank() && destDisk.screenshotUri.isNotBlank() && destDisk.screenshotUri != savedShot) {
                                        deleteLocalImageIfOwned(context, destDisk.screenshotUri)
                                    }
                                    if (savedDrive.isNotBlank() && destDisk.drivePhotoUri.isNotBlank() && destDisk.drivePhotoUri != savedDrive) {
                                        deleteLocalImageIfOwned(context, destDisk.drivePhotoUri)
                                    }
                                }
                                persist(disks.map {
                                    if (it.id == targetId) it.copy(
                                        brand = it.brand.ifBlank { res.detectedBrand },
                                        capacity = it.capacity.ifBlank { res.detectedCapacity },
                                        screenshotUri = savedShot.ifBlank { it.screenshotUri },
                                        drivePhotoUri = savedDrive.ifBlank { it.drivePhotoUri },
                                        folders = it.folders + scopedFolders,
                                        updatedAt = today
                                    ) else it
                                })
                                activeSheetId = targetId
                                currentFolderId = targetParentId
                                val label = if (destPath.isNotBlank()) " ke '$destPath'" else ""
                                notify("${scopedFolders.size} folder ditambahkan$label.")
                            }
                        }
                    }
                )

                AppTab.SPREADSHEET -> SpreadsheetSettingsTab(
                    disks = disks,
                    settings = settings,
                    authSession = authSession,
                    isSyncing = isSyncingSheets,
                    isPulling = isPullingSheets,
                    syncError = syncError,
                    lastSyncedAt = lastSyncedAt,
                    onOpenLogin = { showLoginScreen = true },
                    onLogout = {
                        val oldToken = authSession.token
                        val oldWebhook = settings.webhookUrl
                        authSession = CloudAuthSession()
                        repository.clearAuthSession()
                        scope.launch { CloudAuthService.logout(oldWebhook, oldToken) }
                        notify("Berhasil keluar dari akun.", false)
                    },
                    onChangePassword = { oldP, newP, cb ->
                        scope.launch {
                            CloudAuthService.changePassword(settings.webhookUrl, authSession.token, oldP, newP)
                                .onSuccess { newToken ->
                                    val updated = authSession.copy(token = newToken)
                                    authSession = updated
                                    repository.saveAuthSession(updated)
                                    cb(true, "")
                                }
                                .onFailure { err ->
                                    cb(false, err.message ?: "Gagal mengganti kata sandi.")
                                }
                        }
                    },
                    onExportJson = { repository.exportDisksJson() },
                    onImportJson = { rawJson ->
                        repository.importDisksJson(rawJson).onSuccess { imported ->
                            persist(imported, autoSync = true)
                            activeSheetId = "ALL"
                            currentFolderId = ""
                            notify("Berhasil mengimpor ${imported.size} hardisk dari JSON.")
                        }.onFailure {
                            notify(it.message ?: "Format JSON tidak valid.", true)
                        }
                    },
                    onPullSheets = {
                        runPull(settings, silentIfEmpty = false)
                    },
                    onNotify = { m, e -> notify(m, e) },
                    onSaveSettings = { next ->
                        settings = next
                        repository.saveSettings(next)
                        val validWebhook = next.webhookUrl.trim().startsWith("https://script.google.com/")
                        if (validWebhook && authSession.isLoggedIn) {
                            scope.launch {
                                CloudAuthService.saveConfig(next.webhookUrl, authSession.token, next)
                                    .onSuccess {
                                        notify("Pengaturan tersimpan ke akun & perangkat.", false)
                                    }
                                    .onFailure {
                                        notify("Tersimpan lokal (gagal ke akun: ${it.message})", true)
                                    }
                            }
                        } else {
                            notify("Pengaturan berhasil disimpan.", false)
                        }
                        if (validWebhook) {
                            if (disks.isEmpty()) {
                                runPull(next, silentIfEmpty = true)
                            } else if (next.autoSyncSheets) {
                                runSync(disks, next, isAuto = true)
                            }
                        }
                    },
                    onSyncSheets = {
                        runSync(disks, settings, isAuto = false)
                    }
                )
            }
        }
    }

    pendingPullDisks?.let { pulled ->
        ConfirmDeleteDialog(
            title = "Ganti Data dari Google Sheets?",
            message = "Ditemukan ${pulled.size} hardisk (${pulled.sumOf { it.folders.size }} folder) di Google Sheets. Data lokal di HP ini akan diperbarui mengikuti isi Sheets.",
            confirmLabel = "Ambil & Ganti",
            onDismiss = { pendingPullDisks = null },
            onConfirm = {
                persist(pulled, autoSync = false)
                val stamp = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date())
                lastSyncedAt = stamp
                repository.saveLastSyncedAt(stamp)
                activeSheetId = "ALL"
                currentFolderId = ""
                pendingPullDisks = null
                notify("Berhasil mengambil ${pulled.size} hardisk dari Google Sheets.")
            }
        )
    }

    if (showAddDisk) {
        AddEditDiskDialog(
            editing = editingDisk,
            onDismiss = { showAddDisk = false },
            onSave = { name, sheetName, brand, capacity, location, notes ->
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val cleanSheet = sheetName.ifBlank { name.replace(Regex("[^A-Za-z0-9_]"), "_").take(28) }
                if (editingDisk == null) {
                    val id = "hdd-${UUID.randomUUID()}"
                    persist(
                        disks + HardDisk(
                            id = id,
                            name = name,
                            sheetName = cleanSheet,
                            brand = brand,
                            capacity = capacity,
                            physicalLocation = location,
                            notes = notes,
                            updatedAt = today
                        )
                    )
                    activeSheetId = id
                    currentFolderId = ""
                    notify("Sheet '$name' dibuat.")
                } else {
                    persist(disks.map {
                        if (it.id == editingDisk!!.id) it.copy(
                            name = name,
                            sheetName = cleanSheet,
                            brand = brand,
                            capacity = capacity,
                            physicalLocation = location,
                            notes = notes,
                            updatedAt = today
                        ) else it
                    })
                    notify("Info hardisk diperbarui.")
                }
                showAddDisk = false
            }
        )
    }

    editingFolder?.let { (diskId, folder) ->
        val owner = disks.find { it.id == diskId }
        if (owner != null) {
            EditFolderDialog(
                folder = folder,
                allFolders = owner.folders,
                onDismiss = { editingFolder = null },
                onSave = { newName, newCategory, newSize, newNote, newParentId ->
                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    val moved = newParentId != folder.parentId
                    persist(disks.map { d ->
                        if (d.id != diskId) d else d.copy(
                            updatedAt = today,
                            folders = d.folders.map { f ->
                                if (f.id == folder.id) f.copy(
                                    name = newName,
                                    category = newCategory,
                                    sizeText = newSize,
                                    itemNote = newNote,
                                    parentId = newParentId
                                ) else f
                            }
                        )
                    })
                    editingFolder = null
                    notify(if (moved) "Folder '$newName' diperbarui & dipindahkan." else "Folder '$newName' diperbarui.")
                }
            )
        } else {
            editingFolder = null
        }
    }

    confirmDeleteDisk?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Hardisk?",
            message = "Sheet '${target.name}' beserta ${target.folders.size} folder di dalamnya akan dihapus dari katalog.",
            onDismiss = { confirmDeleteDisk = null },
            onConfirm = {
                deleteLocalImageIfOwned(context, target.drivePhotoUri)
                deleteLocalImageIfOwned(context, target.screenshotUri)
                val next = disks.filterNot { it.id == target.id }
                persist(next)
                activeSheetId = "ALL"
                currentFolderId = ""
                confirmDeleteDisk = null
                notify("Sheet hardisk '${target.name}' dihapus.")
            }
        )
    }

    confirmDeleteFolder?.let { (diskId, folder) ->
        val owner = disks.find { it.id == diskId }
        val toRemove = owner?.let { collectDescendantIds(it.folders, folder.id) } ?: setOf(folder.id)
        val subCount = (toRemove.size - 1).coerceAtLeast(0)
        val msg = if (subCount > 0) {
            "Folder '${folder.name}' beserta $subCount subfolder di dalamnya akan dihapus."
        } else {
            "Folder '${folder.name}' akan dihapus dari hardisk."
        }
        ConfirmDeleteDialog(
            title = "Hapus Folder?",
            message = msg,
            onDismiss = { confirmDeleteFolder = null },
            onConfirm = {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                persist(disks.map { d ->
                    if (d.id != diskId) d else d.copy(
                        updatedAt = today,
                        folders = d.folders.filterNot { it.id in toRemove }
                    )
                })
                if (currentFolderId in toRemove) {
                    currentFolderId = folder.parentId
                }
                confirmDeleteFolder = null
                notify("Folder '${folder.name}' dihapus.")
            }
        )
    }

    previewMedia?.let { (title, uri, isPhoto) ->
        ImagePreviewDialog(
            title = title,
            uri = uri,
            onDismiss = { previewMedia = null },
            onReplace = {
                if (isPhoto) photoPicker.launch("image/*") else screenshotPicker.launch("image/*")
            },
            onRemove = {
                if (activeDisk != null) {
                    val oldUri = if (isPhoto) activeDisk.drivePhotoUri else activeDisk.screenshotUri
                    deleteLocalImageIfOwned(context, oldUri)
                    persist(disks.map {
                        if (it.id != activeDisk.id) it else {
                            if (isPhoto) it.copy(drivePhotoUri = "") else it.copy(screenshotUri = "")
                        }
                    })
                    notify("$title dihapus.")
                }
            }
        )
    }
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
                LocalUriImage(uri = uri, contentDescription = title, contentScale = ContentScale.Crop, maxDim = 480, modifier = Modifier.fillMaxSize())
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(if (isPhoto) AppIcons.CameraAlt else AppIcons.Image, contentDescription = null, tint = Slate400, modifier = Modifier.size(22.dp))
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
    highlightedFolderId: String,
    searchQuery: String,
    lastSyncedAt: String,
    onSearchChange: (String) -> Unit,
    onSelectSheet: (String) -> Unit,
    onOpenFolder: (String, String, String) -> Unit,
    onAddDisk: () -> Unit,
    onEditDisk: (HardDisk) -> Unit,
    onRequestDeleteDisk: (HardDisk) -> Unit,
    onShareAll: () -> Unit,
    onShareDisk: (HardDisk) -> Unit,
    onPhotoClick: () -> Unit,
    onScreenshotClick: () -> Unit,
    onAddFolder: (String, String, String, String) -> Unit,
    onEditFolder: (String, FolderEntry) -> Unit,
    onRequestDeleteFolder: (String, FolderEntry) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var quickFolder by remember { mutableStateOf("") }
    var quickSize by remember { mutableStateOf("") }
    var searchScope by remember { mutableStateOf(SearchScope.ALL) }
    val totalFolders = disks.sumOf { it.folders.size }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Cari folder, subfolder, atau hardisk...", fontSize = 14.sp, color = Slate400) },
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = {
                            onSearchChange("")
                            focusManager.clearFocus()
                        }) {
                            Icon(AppIcons.Close, contentDescription = "Hapus", modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Emerald600,
                    unfocusedBorderColor = BorderColor
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("${disks.size} hardisk · $totalFolders folder tercatat", fontSize = 12.sp, color = Slate500)
                if (searchQuery.isNotBlank()) {
                    Text(
                        "Tekan kembali untuk batal",
                        fontSize = 11.sp,
                        color = Slate400
                    )
                }
            }
            if (searchQuery.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    SearchScope.entries.forEach { scope ->
                        FilterChip(
                            selected = searchScope == scope,
                            onClick = { searchScope = scope },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFECFDF5),
                                selectedLabelColor = Emerald700
                            ),
                            label = { Text(scope.label, fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            val diskMatches = if (searchScope == SearchScope.ALL || searchScope == SearchScope.DISK) {
                disks.filter {
                    it.name.lowercase().contains(q) ||
                        it.brand.lowercase().contains(q) ||
                        it.capacity.lowercase().contains(q) ||
                        it.physicalLocation.lowercase().contains(q) ||
                        it.notes.lowercase().contains(q)
                }
            } else emptyList()

            val folderMatches = if (searchScope == SearchScope.ALL || searchScope == SearchScope.FOLDER) {
                disks.flatMap { d ->
                    val diskMatch = searchScope == SearchScope.ALL && (
                        d.name.lowercase().contains(q) || d.brand.lowercase().contains(q)
                    )
                    d.folders.filter { f ->
                        diskMatch ||
                            f.name.lowercase().contains(q) ||
                            f.rawName.lowercase().contains(q) ||
                            f.category.lowercase().contains(q) ||
                            f.itemNote.lowercase().contains(q)
                    }.map { f -> d to f }
                }
            } else emptyList()

            val totalMatches = diskMatches.size + folderMatches.size

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text("Hasil Pencarian ($totalMatches)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Slate900)
                    TextButton(
                        onClick = {
                            onSearchChange("")
                            focusManager.clearFocus()
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text("Tutup", fontSize = 12.sp, color = Emerald700)
                    }
                }
                HorizontalDivider(color = BorderColor)
                if (totalMatches == 0) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(28.dp)
                    ) {
                        Icon(AppIcons.SearchOff, contentDescription = null, tint = Slate400, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Tidak ada hasil untuk '$searchQuery'.", fontSize = 13.sp, color = Slate500)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                onSearchChange("")
                                searchScope = SearchScope.ALL
                                focusManager.clearFocus()
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Reset Pencarian", fontSize = 12.sp, color = Slate900)
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        if (diskMatches.isNotEmpty()) {
                            item {
                                Text(
                                    "Hardisk (${diskMatches.size})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Slate500,
                                    modifier = Modifier.fillMaxWidth().background(RowAlt).padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            items(diskMatches, key = { "disk-${it.id}" }) { disk ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectSheet(disk.id)
                                            onSearchChange("")
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp)
                                ) {
                                    Icon(AppIcons.Storage, contentDescription = null, tint = Slate900, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(disk.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Slate900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val meta = listOf(disk.brand, disk.capacity, "${disk.folders.size} folder").filter { it.isNotBlank() }.joinToString(" · ")
                                        Text(meta, fontSize = 11.sp, color = Slate500, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(AppIcons.ChevronRight, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp))
                                }
                                HorizontalDivider(color = RowAlt)
                            }
                        }

                        if (folderMatches.isNotEmpty()) {
                            item {
                                Text(
                                    "Folder & Subfolder (${folderMatches.size})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Slate500,
                                    modifier = Modifier.fillMaxWidth().background(RowAlt).padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            items(folderMatches, key = { (d, f) -> "f-${d.id}-${f.id}" }) { (disk, folder) ->
                                val parentPath = buildFolderPath(disk.folders, folder.parentId)
                                val childCount = disk.folders.count { it.parentId == folder.id }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onOpenFolder(disk.id, folder.parentId, folder.id)
                                            onSearchChange("")
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(AppIcons.Folder, contentDescription = null, tint = Emerald600, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(folder.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Slate900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            val loc = if (parentPath.isNotBlank()) "${disk.name} / $parentPath" else disk.name
                                            val extra = if (childCount > 0) " · $childCount subfolder" else ""
                                            Text("$loc$extra", fontSize = 11.sp, color = Slate500, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    if (folder.sizeText.isNotBlank()) {
                                        Text(folder.sizeText, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Slate700, modifier = Modifier.padding(end = 6.dp))
                                    }
                                    Icon(AppIcons.ChevronRight, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp))
                                }
                                HorizontalDivider(color = RowAlt)
                            }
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
                SummarySheetList(disks, lastSyncedAt, onSelectSheet, onAddDisk, onShareAll)
            } else {
                ActiveDiskSheetBody(
                    activeDisk = activeDisk,
                    currentFolderId = currentFolderId,
                    highlightedFolderId = highlightedFolderId,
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
                    onOpenFolder = { fid -> onOpenFolder(activeDisk.id, fid, "") },
                    onEditFolder = { f -> onEditFolder(activeDisk.id, f) },
                    onDeleteFolder = { f -> onRequestDeleteFolder(activeDisk.id, f) },
                    onEditDisk = { onEditDisk(activeDisk) },
                    onDeleteDisk = { onRequestDeleteDisk(activeDisk) },
                    onShareDisk = { onShareDisk(activeDisk) },
                    onBackToSummary = { onSelectSheet("ALL") },
                    onPhotoClick = onPhotoClick,
                    onScreenshotClick = onScreenshotClick
                )
            }
        }
    }
}

@Composable
private fun SummarySheetList(
    disks: List<HardDisk>,
    lastSyncedAt: String,
    onSelectSheet: (String) -> Unit,
    onAddDisk: () -> Unit,
    onShareAll: () -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text("Ringkasan Semua Hardisk", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Slate900)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${disks.size} hardisk", fontSize = 12.sp, color = Slate500)
                        if (disks.isNotEmpty()) {
                            Spacer(Modifier.width(4.dp))
                            IconButton(onClick = onShareAll, modifier = Modifier.size(30.dp)) {
                                Icon(AppIcons.Share, contentDescription = "Bagikan ringkasan", tint = Slate500, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
                HorizontalDivider(color = BorderColor)
                if (disks.isEmpty()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp)) {
                        Icon(AppIcons.Storage, contentDescription = null, tint = Color(0xFFCBD5E1), modifier = Modifier.size(44.dp))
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
                                    LocalUriImage(uri = d.drivePhotoUri, contentDescription = d.name, contentScale = ContentScale.Crop, maxDim = 160, modifier = Modifier.size(38.dp, 30.dp).clip(RoundedCornerShape(5.dp)).border(1.dp, BorderColor, RoundedCornerShape(5.dp)))
                                } else {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(38.dp, 30.dp).clip(RoundedCornerShape(5.dp)).background(RowAlt).border(1.dp, BorderColor, RoundedCornerShape(5.dp))) {
                                        Icon(AppIcons.Storage, contentDescription = null, tint = Slate400, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(d.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Slate900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        listOf(d.brand, d.physicalLocation).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { d.sheetName },
                                        fontSize = 11.sp,
                                        color = Slate500,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(d.capacity.ifBlank { "—" }, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = Slate700, modifier = Modifier.width(68.dp))
                            Text("${d.folders.size}", fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, color = Emerald700, modifier = Modifier.width(46.dp))
                            Icon(AppIcons.ChevronRight, contentDescription = "Buka", tint = Slate400, modifier = Modifier.size(18.dp))
                        }
                        HorizontalDivider(color = BorderColor)
                    }
                    if (lastSyncedAt.isNotBlank()) {
                        Text(
                            "Terakhir sync Google Sheets: $lastSyncedAt",
                            fontSize = 11.sp,
                            color = Slate500,
                            modifier = Modifier.fillMaxWidth().background(RowAlt).padding(horizontal = 14.dp, vertical = 8.dp)
                        )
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
    highlightedFolderId: String,
    quickFolder: String,
    quickSize: String,
    onQuickFolderChange: (String) -> Unit,
    onQuickSizeChange: (String) -> Unit,
    onAddFolder: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onEditFolder: (FolderEntry) -> Unit,
    onDeleteFolder: (FolderEntry) -> Unit,
    onEditDisk: () -> Unit,
    onDeleteDisk: () -> Unit,
    onShareDisk: () -> Unit,
    onBackToSummary: () -> Unit,
    onPhotoClick: () -> Unit,
    onScreenshotClick: () -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var sortMode by remember { mutableStateOf(FolderSort.NAME) }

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
    val visibleFolders = remember(activeDisk.folders, currentFolderId, sortMode) {
        val filtered = activeDisk.folders.filter { it.parentId == currentFolderId }
        when (sortMode) {
            FolderSort.NAME -> filtered.sortedBy { it.name.lowercase() }
            FolderSort.SIZE -> filtered.sortedByDescending { parseSizeToMb(it.sizeText) }
            FolderSort.RECENT -> filtered.reversed()
        }
    }
    val quickAddIndex = 4 + (if (visibleFolders.isEmpty()) 1 else visibleFolders.size)
    val currentFolderName = byId[currentFolderId]?.name

    LaunchedEffect(highlightedFolderId, visibleFolders) {
        if (highlightedFolderId.isNotBlank()) {
            val targetIdx = visibleFolders.indexOfFirst { it.id == highlightedFolderId }
            if (targetIdx >= 0) {
                delay(120)
                listState.animateScrollToItem(4 + targetIdx)
            }
        }
    }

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
                            Text(
                                listOf("Sheet: ${activeDisk.sheetName}", activeDisk.brand, activeDisk.capacity, activeDisk.physicalLocation)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                fontSize = 12.sp,
                                color = Slate500
                            )
                            if (activeDisk.notes.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(activeDisk.notes, fontSize = 11.sp, color = Slate700)
                            }
                        }
                        Row {
                            IconButton(onClick = onShareDisk, modifier = Modifier.size(34.dp)) {
                                Icon(AppIcons.Share, contentDescription = "Bagikan", tint = Slate500, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = onEditDisk, modifier = Modifier.size(34.dp)) {
                                Icon(AppIcons.Edit, contentDescription = "Edit", tint = Slate500, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = onDeleteDisk, modifier = Modifier.size(34.dp)) {
                                Icon(AppIcons.DeleteOutline, contentDescription = "Hapus", tint = Slate500, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MediaCard("Foto Hardisk", activeDisk.drivePhotoUri, true, onPhotoClick, Modifier.weight(1f))
                        MediaCard("Screenshot Isi", activeDisk.screenshotUri, false, onScreenshotClick, Modifier.weight(1f))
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
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (currentFolderId.isNotBlank()) {
                        Icon(
                            AppIcons.ArrowBack,
                            contentDescription = "Naik",
                            tint = Emerald700,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onOpenFolder(byId[currentFolderId]?.parentId ?: "") }
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (currentFolderName != null) "Isi: $currentFolderName" else "Daftar Folder",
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .border(0.5.dp, BorderColor)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Urut:", fontSize = 11.sp, color = Slate500)
                FolderSort.entries.forEach { mode ->
                    val active = sortMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) Color(0xFFECFDF5) else RowAlt)
                            .border(1.dp, if (active) Color(0xFFA7F3D0) else BorderColor, RoundedCornerShape(6.dp))
                            .clickable { sortMode = mode }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(mode.label, fontSize = 11.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, color = if (active) Emerald700 else Slate700)
                    }
                }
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
                Text("Ukuran", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Slate500, modifier = Modifier.width(58.dp))
                Spacer(Modifier.width(72.dp))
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
                val isHighlighted = highlightedFolderId.isNotBlank() && folder.id == highlightedFolderId
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .background(
                            when {
                                isHighlighted -> Color(0xFFECFDF5)
                                idx % 2 == 1 -> RowAlt
                                else -> Color.White
                            }
                        )
                        .border(
                            width = if (isHighlighted) 1.5.dp else 0.5.dp,
                            color = if (isHighlighted) Color(0xFF10B981) else BorderColor
                        )
                        .clickable { onOpenFolder(folder.id) }
                ) {
                    if (isHighlighted) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .fillMaxHeight()
                                .background(Emerald600)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (isHighlighted) 10.dp else 14.dp,
                                end = 6.dp,
                                top = 9.dp,
                                bottom = 9.dp
                            )
                    ) {
                        Icon(
                            AppIcons.Folder,
                            contentDescription = null,
                            tint = if (isHighlighted) Emerald600 else Color(0xFF0EA5E9),
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    folder.name,
                                    fontSize = 13.sp,
                                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isHighlighted) Color(0xFF064E3B) else Slate900,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isHighlighted) {
                                    Text(
                                        "Ditemukan",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Emerald700,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFFD1FAE5))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            val subLabel = if (childCount > 0) "$childCount subfolder · ${folder.category.ifBlank { "Lainnya" }}" else folder.category.ifBlank { "Lainnya" }
                            Text(subLabel, fontSize = 11.sp, color = if (childCount > 0 || isHighlighted) Emerald700 else Slate500, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (folder.itemNote.isNotBlank()) {
                                Text(folder.itemNote, fontSize = 11.sp, color = Slate400, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Text(folder.sizeText.ifBlank { "—" }, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Slate700, modifier = Modifier.width(58.dp))
                        IconButton(onClick = { onEditFolder(folder) }, modifier = Modifier.size(28.dp)) {
                            Icon(AppIcons.Edit, contentDescription = "Edit atau pindah", tint = Slate400, modifier = Modifier.size(15.dp))
                        }
                        IconButton(onClick = { onDeleteFolder(folder) }, modifier = Modifier.size(28.dp)) {
                            Icon(AppIcons.DeleteOutline, contentDescription = "Hapus", tint = Slate400, modifier = Modifier.size(16.dp))
                        }
                        Icon(AppIcons.ChevronRight, contentDescription = "Buka subfolder", tint = if (isHighlighted) Emerald600 else Slate400, modifier = Modifier.size(18.dp))
                    }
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
