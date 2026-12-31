package com.zulhanpedia.hardiskquu.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.zulhanpedia.hardiskquu.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

internal object AppThemeState {
    var isDark by mutableStateOf(false)
}

internal val CardBg: Color get() = if (AppThemeState.isDark) Color(0xFF111C2E) else Color.White
internal val CanvasBg: Color get() = if (AppThemeState.isDark) Color(0xFF0B1220) else Color(0xFFF4F7F9)
internal val SurfaceSoft: Color get() = if (AppThemeState.isDark) Color(0xFF162235) else Color(0xFFF8FAFC)
internal val SurfaceMuted: Color get() = if (AppThemeState.isDark) Color(0xFF1E2D45) else Color(0xFFF1F5F9)
internal val TrackMuted: Color get() = if (AppThemeState.isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
internal val Slate900: Color get() = if (AppThemeState.isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
internal val Slate700: Color get() = if (AppThemeState.isDark) Color(0xFFCBD5E1) else Color(0xFF334155)
internal val Slate500: Color get() = if (AppThemeState.isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
internal val Slate400: Color get() = if (AppThemeState.isDark) Color(0xFF64748B) else Color(0xFF94A3B8)
internal val DarkPillBg: Color = Color(0xFF0F172A)
internal val BorderColor: Color get() = if (AppThemeState.isDark) Color(0xFF26354D) else Color(0xFFE3EAF0)
internal val RowAlt: Color get() = if (AppThemeState.isDark) Color(0xFF162235) else Color(0xFFF8FAFC)
internal val Emerald600 = Color(0xFF0D9488)
internal val Emerald700: Color get() = if (AppThemeState.isDark) Color(0xFF5EEAD4) else Color(0xFF0F766E)
internal val MintSoft: Color get() = if (AppThemeState.isDark) Color(0xFF132D30) else Color(0xFFE6F7F4)
internal val MintPill: Color get() = if (AppThemeState.isDark) Color(0xFF134E4A) else Color(0xFFCCFBF1)
internal val MintBorder: Color get() = if (AppThemeState.isDark) Color(0xFF1F6E6A) else Color(0xFFA7F3D0)
internal val MintCardBg: Color get() = if (AppThemeState.isDark) Color(0xFF12282B) else Color(0xFFF2FBF9)
internal val SkySoft: Color get() = if (AppThemeState.isDark) Color(0xFF122B3F) else Color(0xFFE0F2FE)
internal val Sky600: Color get() = if (AppThemeState.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
internal val LavenderSoft: Color get() = if (AppThemeState.isDark) Color(0xFF261E40) else Color(0xFFEDE9FE)
internal val LavenderBorder: Color get() = if (AppThemeState.isDark) Color(0xFF5B4B8A) else Color(0xFFC4B5FD)
internal val Lavender700: Color get() = if (AppThemeState.isDark) Color(0xFFC4B5FD) else Color(0xFF6D28D9)
internal val AmberSoft: Color get() = if (AppThemeState.isDark) Color(0xFF2F2411) else Color(0xFFFFFBEB)
internal val AmberPill: Color get() = if (AppThemeState.isDark) Color(0xFF452E0D) else Color(0xFFFEF3C7)
internal val DangerSoft: Color get() = if (AppThemeState.isDark) Color(0xFF3A181D) else Color(0xFFFEF2F2)
internal val SuccessSoft: Color get() = if (AppThemeState.isDark) Color(0xFF112E25) else Color(0xFFECFDF5)
internal val SummaryGradEnd: Color get() = if (AppThemeState.isDark) Color(0xFF132A33) else Color(0xFFEDF7F6)
internal val SummaryGradBorder: Color get() = if (AppThemeState.isDark) Color(0xFF224249) else Color(0xFFD5E9E6)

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

private enum class FolderViewMode(val key: String, val label: String) {
    TREE("tree", "Daftar"),
    GRID("grid", "Ikon")
}

private enum class SmartMatchKind(val rank: Int) {
    EXACT(0),
    PHONETIC(1),
    FUZZY(2)
}

private data class SmartMatchResult(
    val kind: SmartMatchKind,
    val score: Int
)

private object SmartSearch {
    private const val SEPARATORS = "_/\\-.,()[]{}:;+"

    fun normalize(raw: String): String {
        val sb = StringBuilder(raw.length)
        var lastWasSpace = true
        for (ch in raw.lowercase(Locale.ROOT)) {
            val isSep = ch.isWhitespace() || SEPARATORS.indexOf(ch) >= 0
            if (isSep) {
                if (!lastWasSpace) {
                    sb.append(' ')
                    lastWasSpace = true
                }
            } else {
                sb.append(ch)
                lastWasSpace = false
            }
        }
        return sb.toString().trim()
    }

    private fun collapseRepeats(value: String): String {
        if (value.length <= 1) return value
        val sb = StringBuilder(value.length)
        var prev = '\u0000'
        for (ch in value) {
            if (ch != prev) {
                sb.append(ch)
                prev = ch
            }
        }
        return sb.toString()
    }

    fun phoneticKey(token: String): String {
        val s = normalize(token).replace(" ", "")
        if (s.isEmpty()) return ""
        val mapped = s.replace("oe", "u")
            .replace("dj", "j")
            .replace("tj", "c")
            .replace("sh", "s")
            .replace("sy", "s")
            .replace("kh", "k")
            .replace("ch", "k")
            .replace("ph", "f")
            .replace("v", "f")
            .replace("q", "k")
            .replace("z", "s")
            .replace("y", "i")
        return collapseRepeats(mapped)
    }

    fun levenshteinWithin(a: String, b: String, maxDist: Int): Int {
        val n = a.length
        val m = b.length
        if (kotlin.math.abs(n - m) > maxDist) return maxDist + 1
        if (n == 0) return m
        if (m == 0) return n
        var prev = IntArray(m + 1) { it }
        var curr = IntArray(m + 1)
        for (i in 1..n) {
            curr[0] = i
            var rowMin = curr[0]
            val ca = a[i - 1]
            for (j in 1..m) {
                val cost = if (ca == b[j - 1]) 0 else 1
                val v = minOf(prev[j] + 1, curr[j - 1] + 1, prev[j - 1] + cost)
                curr[j] = v
                if (v < rowMin) rowMin = v
            }
            if (rowMin > maxDist) return maxDist + 1
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[m]
    }

    private fun matchToken(
        token: String,
        joined: String,
        words: List<String>,
        phonWords: List<String>
    ): SmartMatchKind? {
        if (joined.contains(token)) return SmartMatchKind.EXACT
        val qPhon = phoneticKey(token)
        if (qPhon.length >= 2 && phonWords.any { it.contains(qPhon) }) {
            return SmartMatchKind.PHONETIC
        }
        if (token.length >= 4) {
            val maxDist = if (qPhon.length >= 7) 2 else 1
            for (i in words.indices) {
                val w = words[i]
                val wp = phonWords[i]
                if (levenshteinWithin(qPhon, wp, maxDist) <= maxDist) return SmartMatchKind.FUZZY
                if (levenshteinWithin(token, w, maxDist) <= maxDist) return SmartMatchKind.FUZZY
                if (wp.length > qPhon.length && levenshteinWithin(qPhon, wp.substring(0, qPhon.length), 1) <= 1) {
                    return SmartMatchKind.FUZZY
                }
                if (w.length > token.length && levenshteinWithin(token, w.substring(0, token.length), 1) <= 1) {
                    return SmartMatchKind.FUZZY
                }
            }
        }
        return null
    }

    fun match(query: String, vararg fields: String): SmartMatchResult? {
        val normQ = normalize(query)
        if (normQ.isEmpty()) return null
        val tokens = normQ.split(" ").filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null
        val joined = fields.map { normalize(it) }.filter { it.isNotEmpty() }.joinToString(" ")
        if (joined.isEmpty()) return null
        if (joined.contains(normQ)) return SmartMatchResult(SmartMatchKind.EXACT, 100)
        val words = joined.split(" ").filter { it.isNotEmpty() }
        val phonWords = words.map { phoneticKey(it) }
        var worst = SmartMatchKind.EXACT
        var score = 0
        for (tok in tokens) {
            val kind = matchToken(tok, joined, words, phonWords) ?: return null
            when (kind) {
                SmartMatchKind.EXACT -> score += 30
                SmartMatchKind.PHONETIC -> {
                    score += 20
                    if (worst == SmartMatchKind.EXACT) worst = SmartMatchKind.PHONETIC
                }
                SmartMatchKind.FUZZY -> {
                    score += 10
                    worst = SmartMatchKind.FUZZY
                }
            }
        }
        return SmartMatchResult(worst, score)
    }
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
    val view = LocalView.current
    val isDark = AppThemeState.isDark
    SideEffect {
        val activity = view.context as? Activity
        if (activity != null) {
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    var currentTab by remember { mutableStateOf(AppTab.CATALOG) }
    var disks by remember { mutableStateOf(repository.loadDisks()) }
    var settings by remember { mutableStateOf(repository.loadSettings()) }
    var authSession by remember { mutableStateOf(repository.loadAuthSession()) }
    var showLoginScreen by remember {
        mutableStateOf(!repository.loadAuthSession().isLoggedIn && !repository.loadSkippedLogin() && disks.isEmpty())
    }
    var lastSyncedAt by remember { mutableStateOf(repository.loadLastSyncedAt()) }
    var folderViewMode by remember { mutableStateOf(repository.loadFolderViewMode()) }
    var activeSheetId by remember { mutableStateOf("ALL") }
    var currentFolderId by remember { mutableStateOf("") }
    var highlightedFolderId by remember { mutableStateOf("") }
    var foundBanner by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var scanStatusNotice by remember { mutableStateOf("") }
    var scanLockedDiskId by remember { mutableStateOf("") }
    var scanInitialMode by remember { mutableStateOf("append") }
    var searchQuery by remember { mutableStateOf("") }
    var recentSearches by remember { mutableStateOf(repository.loadRecentSearches()) }
    var showAddDisk by remember { mutableStateOf(false) }
    var editingDisk by remember { mutableStateOf<HardDisk?>(null) }
    var editingFolder by remember { mutableStateOf<Pair<String, FolderEntry>?>(null) }
    var confirmDeleteDisk by remember { mutableStateOf<HardDisk?>(null) }
    var confirmDeleteFolder by remember { mutableStateOf<Pair<String, FolderEntry>?>(null) }
    var previewMedia by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }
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
                foundBanner = null
                activeSheetId = "ALL"
            }
        }
    }

    fun notify(@Suppress("UNUSED_PARAMETER") msg: String, @Suppress("UNUSED_PARAMETER") error: Boolean = false) {
        // Popup snackbar dinonaktifkan; status sync & error tampil inline di halaman.
    }

    var pendingDeletedSheets by remember { mutableStateOf(repository.loadPendingDeletedSheets()) }
    var lastAutoPullMs by remember { mutableStateOf(0L) }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun updatePendingDeletes(next: List<String>) {
        val clean = next.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        pendingDeletedSheets = clean
        repository.savePendingDeletedSheets(clean)
    }

    fun runSync(targetDisks: List<HardDisk>, targetSettings: AppSettings, isAuto: Boolean, extraDeleted: List<String> = emptyList()) {
        val webhook = targetSettings.webhookUrl.trim()
        if (!webhook.startsWith("https://script.google.com/")) {
            if (!isAuto) notify("Isi URL Web App Google Apps Script terlebih dahulu.", true)
            return
        }
        val toDelete = (pendingDeletedSheets + extraDeleted).map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (extraDeleted.isNotEmpty()) {
            updatePendingDeletes(toDelete)
        }
        if (isSyncingSheets) {
            pendingSync = targetDisks to targetSettings
            return
        }
        isSyncingSheets = true
        syncError = ""
        scope.launch {
            val res = SheetsSyncService.syncAllDisks(targetDisks, targetSettings, authSession.token, toDelete)
            isSyncingSheets = false
            res.onSuccess {
                updatePendingDeletes(pendingDeletedSheets.filterNot { it in toDelete })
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

    fun persist(next: List<HardDisk>, autoSync: Boolean = true, deletedSheets: List<String> = emptyList()) {
        disks = next
        repository.saveDisks(next)
        if (autoSync && settings.autoSyncSheets && settings.webhookUrl.trim().startsWith("https://script.google.com/")) {
            runSync(next, settings, isAuto = true, extraDeleted = deletedSheets)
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

    fun mergePulledKeepingLocalMedia(current: List<HardDisk>, pulled: List<HardDisk>): List<HardDisk> {
        val byKey = mutableMapOf<String, HardDisk>()
        current.forEach { d ->
            byKey[d.sheetName.lowercase()] = d
            byKey[d.name.lowercase()] = d
        }
        return pulled.map { p ->
            val old = byKey[p.sheetName.lowercase()] ?: byKey[p.name.lowercase()]
            if (old != null) {
                val mergedPhoto = if (p.drivePhotoUri.startsWith("http://", true) || p.drivePhotoUri.startsWith("https://", true)) {
                    p.drivePhotoUri
                } else old.drivePhotoUri
                val mergedShot = if (p.screenshotUri.startsWith("http://", true) || p.screenshotUri.startsWith("https://", true)) {
                    p.screenshotUri
                } else old.screenshotUri
                p.copy(
                    id = old.id,
                    drivePhotoUri = mergedPhoto,
                    screenshotUri = mergedShot,
                    notes = p.notes.ifBlank { old.notes }
                )
            } else {
                p
            }
        }
    }

    val latestDisks by rememberUpdatedState(disks)
    val latestSettings by rememberUpdatedState(settings)
    val latestAuth by rememberUpdatedState(authSession)
    val latestIsSyncing by rememberUpdatedState(isSyncingSheets)
    val latestIsPulling by rememberUpdatedState(isPullingSheets)
    val latestPendingDeleted by rememberUpdatedState(pendingDeletedSheets)

    fun applyPulledDisks(pulled: List<HardDisk>) {
        if (pulled.isEmpty()) return
        val blocked = latestPendingDeleted.map { it.lowercase() }.toSet()
        val filtered = if (blocked.isNotEmpty()) {
            pulled.filterNot { it.sheetName.lowercase() in blocked || it.name.lowercase() in blocked }
        } else pulled
        val merged = mergePulledKeepingLocalMedia(latestDisks, filtered)
        persist(merged, autoSync = false)
        if (activeSheetId != "ALL" && merged.none { it.id == activeSheetId }) {
            activeSheetId = "ALL"
            currentFolderId = ""
        }
        val stamp = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date())
        lastSyncedAt = stamp
        syncError = ""
        repository.saveLastSyncedAt(stamp)
    }

    fun pullLatestSilently(force: Boolean = false) {
        val curSettings = latestSettings
        val curAuth = latestAuth
        val hasWebhook = curSettings.webhookUrl.trim().startsWith("https://script.google.com/")
        if (!hasWebhook || latestIsSyncing || latestIsPulling) return
        if (latestPendingDeleted.isNotEmpty()) {
            runSync(latestDisks, curSettings, isAuto = true)
            return
        }
        val now = System.currentTimeMillis()
        if (!force && now - lastAutoPullMs < 5000L) return
        lastAutoPullMs = now
        isPullingSheets = true

        scope.launch {
            try {
                var pulledOk = false
                if (curAuth.isLoggedIn) {
                    val authRes = CloudAuthService.pullWithSession(curSettings.webhookUrl, curAuth.token, curSettings)
                    authRes.onSuccess { bundle ->
                        pulledOk = true
                        settings = bundle.settings
                        repository.saveSettings(bundle.settings)
                        if (bundle.disks.isNotEmpty()) {
                            applyPulledDisks(bundle.disks)
                        }
                    }
                }
                if (!pulledOk) {
                    val fallbackRes = SheetsSyncService.pullAllDisks(curSettings, curAuth.token)
                    fallbackRes.onSuccess { pulled ->
                        pulledOk = true
                        if (pulled.isNotEmpty()) {
                            applyPulledDisks(pulled)
                        }
                    }
                }
                if (!pulledOk) {
                    lastAutoPullMs = System.currentTimeMillis() - 3000L
                }
            } finally {
                isPullingSheets = false
            }
        }
    }

    LaunchedEffect(settings.webhookUrl, authSession.isLoggedIn) {
        pullLatestSilently(force = true)
    }

    LaunchedEffect(currentTab) {
        if (currentTab == AppTab.CATALOG) {
            pullLatestSilently(force = false)
        }
    }

    LaunchedEffect(lifecycleOwner, currentTab, settings.webhookUrl, authSession.isLoggedIn) {
        if (!settings.webhookUrl.trim().startsWith("https://script.google.com/")) return@LaunchedEffect
        while (true) {
            delay(20_000L)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && currentTab == AppTab.CATALOG) {
                pullLatestSilently(force = false)
            }
        }
    }

    DisposableEffect(lifecycleOwner, settings.webhookUrl, authSession.isLoggedIn) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                pullLatestSilently(force = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showPhotoSourceDialog by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraDiskId by remember { mutableStateOf("") }

    fun saveAndUploadDrivePhoto(uri: Uri, diskSnapshot: HardDisk) {
        scope.launch {
            val savedUri = withContext(Dispatchers.IO) { saveImageLocally(context, uri, "drive") }
            if (savedUri != null) {
                if (diskSnapshot.drivePhotoUri.isNotBlank() && diskSnapshot.drivePhotoUri != savedUri) {
                    deleteLocalImageIfOwned(context, diskSnapshot.drivePhotoUri)
                }
                persist(
                    latestDisks.map { if (it.id == diskSnapshot.id) it.copy(drivePhotoUri = savedUri) else it },
                    autoSync = false
                )
                if (latestSettings.webhookUrl.trim().startsWith("https://script.google.com/")) {
                    val upRes = SheetsSyncService.uploadDiskPhoto(
                        context = context,
                        sheetName = diskSnapshot.sheetName,
                        diskName = diskSnapshot.name,
                        kind = "drive",
                        localUriString = savedUri,
                        clear = false,
                        settings = latestSettings,
                        sessionToken = latestAuth.token
                    )
                    upRes.onSuccess { cloudUrl ->
                        if (cloudUrl.isNotBlank()) {
                            persist(
                                latestDisks.map { if (it.id == diskSnapshot.id) it.copy(drivePhotoUri = cloudUrl) else it },
                                autoSync = false
                            )
                        }
                    }.onFailure { err ->
                        syncError = err.message ?: "Foto tersimpan lokal (belum tersinkron ke Drive)."
                    }
                }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val diskSnapshot = activeDisk
        if (uri != null && diskSnapshot != null) {
            saveAndUploadDrivePhoto(uri, diskSnapshot)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val capturedUri = pendingCameraUri
        val targetId = pendingCameraDiskId
        pendingCameraUri = null
        pendingCameraDiskId = ""
        if (success && capturedUri != null) {
            val diskSnapshot = latestDisks.find { it.id == targetId } ?: activeDisk
            if (diskSnapshot != null) {
                saveAndUploadDrivePhoto(capturedUri, diskSnapshot)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val targetUri = pendingCameraUri ?: createCameraCaptureUri(context)
            if (targetUri != null) {
                pendingCameraUri = targetUri
                cameraLauncher.launch(targetUri)
            } else {
                syncError = "Gagal menyiapkan penyimpanan sementara kamera."
            }
        } else {
            pendingCameraUri = null
            pendingCameraDiskId = ""
            syncError = "Izin kamera diperlukan untuk memfoto hardisk secara langsung."
        }
    }

    fun launchCameraForDisk(disk: HardDisk) {
        val targetUri = createCameraCaptureUri(context)
        if (targetUri == null) {
            syncError = "Gagal membuka kamera. Periksa penyimpanan perangkat."
            return
        }
        pendingCameraDiskId = disk.id
        pendingCameraUri = targetUri
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            cameraLauncher.launch(targetUri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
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
                    persist(
                        latestDisks.map { if (it.id == diskSnapshot.id) it.copy(screenshotUri = savedUri) else it },
                        autoSync = false
                    )
                    if (latestSettings.webhookUrl.trim().startsWith("https://script.google.com/")) {
                        val upRes = SheetsSyncService.uploadDiskPhoto(
                            context = context,
                            sheetName = diskSnapshot.sheetName,
                            diskName = diskSnapshot.name,
                            kind = "screenshot",
                            localUriString = savedUri,
                            clear = false,
                            settings = latestSettings,
                            sessionToken = latestAuth.token
                        )
                        upRes.onSuccess { cloudUrl ->
                            if (cloudUrl.isNotBlank()) {
                                persist(
                                    latestDisks.map { if (it.id == diskSnapshot.id) it.copy(screenshotUri = cloudUrl) else it },
                                    autoSync = false
                                )
                            }
                        }.onFailure { err ->
                            syncError = err.message ?: "Screenshot tersimpan lokal (belum tersinkron ke Drive)."
                        }
                    }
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
        topBar = {
            Surface(color = CardBg, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .padding(horizontal = 18.dp)
                    ) {
                        Text(
                            "HardiskQuu",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900,
                            letterSpacing = (-0.3).sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val next = !AppThemeState.isDark
                                    AppThemeState.isDark = next
                                    repository.saveDarkMode(next)
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    if (AppThemeState.isDark) AppIcons.Sun else AppIcons.Moon,
                                    contentDescription = if (AppThemeState.isDark) "Ganti ke mode terang" else "Ganti ke mode gelap",
                                    tint = if (AppThemeState.isDark) Color(0xFFFBBF24) else Slate500,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    if (authSession.isLoggedIn) currentTab = AppTab.SPREADSHEET
                                    else showLoginScreen = true
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (authSession.isLoggedIn) MintSoft else SurfaceSoft)
                                        .border(1.5.dp, if (authSession.isLoggedIn) Emerald600 else Slate400, CircleShape)
                                ) {
                                    Icon(
                                        AppIcons.Person,
                                        contentDescription = "Akun Cloud",
                                        tint = if (authSession.isLoggedIn) Emerald700 else Slate500,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = BorderColor.copy(alpha = 0.7f), thickness = 1.dp)
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = CardBg,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth().padding(top = if (currentTab == AppTab.CATALOG) 14.dp else 0.dp)
                ) {
                    Column(modifier = Modifier.navigationBarsPadding()) {
                        HorizontalDivider(color = BorderColor.copy(alpha = 0.8f), thickness = 1.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth().height(64.dp),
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
                                val isRaisedCenter = currentTab == AppTab.CATALOG && tab == AppTab.SCAN
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable {
                                            focusManager.clearFocus()
                                            if (tab == AppTab.SCAN) {
                                                scanLockedDiskId = ""
                                                scanInitialMode = "append"
                                            }
                                            currentTab = tab
                                        }
                                ) {
                                    if (isRaisedCenter) {
                                        Spacer(Modifier.height(26.dp))
                                        Text(
                                            tab.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Slate700
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .width(56.dp)
                                                .height(30.dp)
                                                .clip(RoundedCornerShape(15.dp))
                                                .background(if (selected) MintSoft else Color.Transparent)
                                        ) {
                                            Icon(
                                                icon,
                                                contentDescription = tab.label,
                                                tint = if (selected) Emerald600 else Slate500,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            tab.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (selected) Emerald700 else Slate500
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (currentTab == AppTab.CATALOG) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .shadow(elevation = 6.dp, shape = CircleShape, clip = false)
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF14B8A6), Emerald600)
                                )
                            )
                            .border(2.5.dp, Color.White, CircleShape)
                            .clickable {
                                focusManager.clearFocus()
                                currentTab = AppTab.SCAN
                            }
                    ) {
                        Icon(
                            AppIcons.DocumentScanner,
                            contentDescription = "Scan AI",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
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
                    foundBanner = foundBanner,
                    onDismissFoundBanner = { foundBanner = null },
                    searchQuery = searchQuery,
                    recentSearches = recentSearches,
                    onCommitRecentSearch = { raw ->
                        val clean = raw.trim()
                        if (clean.length >= 2) {
                            val next = (listOf(clean) + recentSearches.filterNot { it.equals(clean, ignoreCase = true) }).take(5)
                            recentSearches = next
                            repository.saveRecentSearches(next)
                        }
                    },
                    onRemoveRecentSearch = { raw ->
                        val next = recentSearches.filterNot { it.equals(raw, ignoreCase = true) }
                        recentSearches = next
                        repository.saveRecentSearches(next)
                    },
                    onClearRecentSearches = {
                        recentSearches = emptyList()
                        repository.saveRecentSearches(emptyList())
                    },
                    lastSyncedAt = lastSyncedAt,
                    isPullingSheets = isPullingSheets,
                    folderViewMode = folderViewMode,
                    onChangeFolderViewMode = { mode ->
                        folderViewMode = mode
                        repository.saveFolderViewMode(mode)
                    },
                    onSearchChange = { searchQuery = it },
                    onSelectSheet = { id ->
                        focusManager.clearFocus()
                        activeSheetId = id
                        currentFolderId = ""
                        highlightedFolderId = ""
                        foundBanner = null
                    },
                    onOpenFolder = { diskId, folderId, highlightId ->
                        focusManager.clearFocus()
                        activeSheetId = diskId
                        currentFolderId = folderId
                        highlightedFolderId = highlightId
                        if (searchQuery.isNotBlank() && highlightId.isNotBlank()) {
                            val foundDisk = disks.find { it.id == diskId }
                            val foundFolder = foundDisk?.folders?.find { it.id == highlightId }
                            foundBanner = if (foundDisk != null && foundFolder != null) {
                                Triple(foundDisk.id, foundFolder.name, foundDisk.name)
                            } else {
                                null
                            }
                        }
                    },
                    scanStatusNotice = scanStatusNotice,
                    onDismissScanStatusNotice = { scanStatusNotice = "" },
                    onRescanDisk = { d ->
                        scanLockedDiskId = d.id
                        scanInitialMode = "rescan"
                        currentTab = AppTab.SCAN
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
                        else showPhotoSourceDialog = true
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
                    defaultTargetId = if (scanLockedDiskId.isNotBlank()) scanLockedDiskId else "NEW",
                    defaultParentFolderId = if (scanLockedDiskId.isNotBlank()) "" else currentFolderId,
                    initialSaveMode = scanInitialMode,
                    lockedDiskId = scanLockedDiskId,
                    onClearScanPreset = {
                        scanLockedDiskId = ""
                        scanInitialMode = "append"
                    },
                    onOpenSettings = { currentTab = AppTab.SPREADSHEET },
                    onNotify = { m, e -> notify(m, e) },
                    onSaveDirectScan = { targetId, scannedFolders, customName, saveMode ->
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        scanLockedDiskId = ""
                        scanInitialMode = "append"
                        currentTab = AppTab.CATALOG
                        if (targetId == "NEW" || disks.none { it.id == targetId }) {
                            val newId = "hdd-${UUID.randomUUID()}"
                            val newName = customName.trim().ifBlank { "Hardisk-${disks.size + 1}" }
                            val entries = DirectFolderScanner.toNewEntries(scannedFolders, today)
                            val created = HardDisk(
                                id = newId,
                                name = newName,
                                sheetName = newName.replace(Regex("[^A-Za-z0-9_]"), "_").take(28),
                                notes = "Dibuat otomatis dari Scan Folder USB di HP.",
                                folders = entries,
                                updatedAt = today
                            )
                            persist(disks + created)
                            activeSheetId = newId
                            currentFolderId = ""
                            highlightedFolderId = ""
                            scanStatusNotice = "Sheet baru '$newName' dibuat dengan ${entries.size} folder."
                        } else if (saveMode == "rescan") {
                            var added = 0
                            var kept = 0
                            var removed = 0
                            var targetName = ""
                            val updatedDisks = disks.map { d ->
                                if (d.id != targetId) d
                                else {
                                    targetName = d.name
                                    val (merged, counts) = DirectFolderScanner.mergeRescan(d.folders, scannedFolders, today)
                                    added = counts.first
                                    kept = counts.second
                                    removed = counts.third
                                    // Preserve disk title, sheetName, brand, capacity, location, notes, drivePhotoUri, screenshotUri
                                    d.copy(folders = merged, updatedAt = today)
                                }
                            }
                            persist(updatedDisks)
                            activeSheetId = targetId
                            currentFolderId = ""
                            highlightedFolderId = ""
                            scanStatusNotice = "Sinkron ulang '$targetName': +$added baru · $kept tetap · -$removed dihapus."
                        } else {
                            var added = 0
                            var skipped = 0
                            var targetName = ""
                            val updatedDisks = disks.map { d ->
                                if (d.id != targetId) d
                                else {
                                    targetName = d.name
                                    val (merged, counts) = DirectFolderScanner.mergeAppend(d.folders, scannedFolders, today)
                                    added = counts.first
                                    skipped = counts.second
                                    d.copy(folders = merged, updatedAt = today)
                                }
                            }
                            persist(updatedDisks)
                            activeSheetId = targetId
                            currentFolderId = ""
                            highlightedFolderId = ""
                            scanStatusNotice = if (added == 0 && skipped > 0) {
                                "Semua $skipped folder sudah ada di '$targetName'."
                            } else if (skipped > 0) {
                                "+$added folder baru ditambahkan ke '$targetName' ($skipped duplikat dilewati)."
                            } else {
                                "+$added folder baru ditambahkan ke '$targetName'."
                            }
                        }
                    },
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
                                    parentId = newParentId,
                                    addedVia = if (f.addedVia == "auto_parent") "manual" else f.addedVia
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
                val extraDeleted = listOf(target.sheetName, target.name)
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                updatePendingDeletes(pendingDeletedSheets + extraDeleted)
                persist(next, autoSync = false)
                runSync(next, settings, isAuto = false, extraDeleted = extraDeleted)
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
                if (isPhoto) showPhotoSourceDialog = true else screenshotPicker.launch("image/*")
            },
            onRemove = {
                val diskSnapshot = activeDisk
                if (diskSnapshot != null) {
                    val oldUri = if (isPhoto) diskSnapshot.drivePhotoUri else diskSnapshot.screenshotUri
                    deleteLocalImageIfOwned(context, oldUri)
                    persist(
                        latestDisks.map {
                            if (it.id != diskSnapshot.id) it else {
                                if (isPhoto) it.copy(drivePhotoUri = "") else it.copy(screenshotUri = "")
                            }
                        },
                        autoSync = false
                    )
                    if (latestSettings.webhookUrl.trim().startsWith("https://script.google.com/")) {
                        scope.launch {
                            SheetsSyncService.uploadDiskPhoto(
                                context = context,
                                sheetName = diskSnapshot.sheetName,
                                diskName = diskSnapshot.name,
                                kind = if (isPhoto) "drive" else "screenshot",
                                localUriString = "",
                                clear = true,
                                settings = latestSettings,
                                sessionToken = latestAuth.token
                            )
                        }
                    }
                }
            }
        )
    }

    if (showPhotoSourceDialog && activeDisk != null) {
        val targetDisk = activeDisk
        AlertDialog(
            onDismissRequest = { showPhotoSourceDialog = false },
            containerColor = CardBg,
            title = {
                Text("Foto Hardisk", fontWeight = FontWeight.Bold, color = Slate900)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Pilih cara menambahkan foto fisik untuk '${targetDisk.name}'.",
                        fontSize = 13.sp,
                        color = Slate500
                    )
                    Button(
                        onClick = {
                            showPhotoSourceDialog = false
                            launchCameraForDisk(targetDisk)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(AppIcons.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ambil Foto (Kamera)", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            showPhotoSourceDialog = false
                            photoPicker.launch("image/*")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(AppIcons.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp), tint = Slate700)
                        Spacer(Modifier.width(8.dp))
                        Text("Pilih dari Galeri", color = Slate900, fontWeight = FontWeight.Medium)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPhotoSourceDialog = false }) {
                    Text("Batal", color = Slate500)
                }
            }
        )
    }
}

@Composable
internal fun MediaCard(title: String, uri: String, isPhoto: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Slate900)
        Spacer(Modifier.height(7.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (uri.isNotBlank()) RowAlt else Color(0xFFFAFCFE))
                .clickable { onClick() }
        ) {
            if (uri.isNotBlank()) {
                LocalUriImage(uri = uri, contentDescription = title, contentScale = ContentScale.Crop, maxDim = 480, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .border(1.dp, BorderColor, RoundedCornerShape(14.dp))
                )
            } else {
                androidx.compose.foundation.Canvas(modifier = Modifier.matchParentSize()) {
                    drawRoundRect(
                        color = Color(0xFFCBD5E1),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 1.4.dp.toPx(),
                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        )
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isPhoto) MintSoft else SkySoft)
                    ) {
                        Icon(
                            if (isPhoto) AppIcons.CameraAlt else AppIcons.Image,
                            contentDescription = null,
                            tint = if (isPhoto) Emerald600 else Sky600,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (!isPhoto) {
                            Icon(AppIcons.Upload, contentDescription = null, tint = Slate500, modifier = Modifier.size(13.dp))
                        }
                        Text("Ketuk unggah", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = Slate500)
                    }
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
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Emerald700 else Slate500,
            maxLines = 1
        )
        Spacer(Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 74.dp else 0.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) Emerald600 else Color.Transparent)
        )
    }
}

@Composable
private fun CatalogTab(
    disks: List<HardDisk>,
    activeSheetId: String,
    currentFolderId: String,
    activeDisk: HardDisk?,
    highlightedFolderId: String,
    foundBanner: Triple<String, String, String>? = null,
    onDismissFoundBanner: () -> Unit = {},
    searchQuery: String,
    recentSearches: List<String> = emptyList(),
    onCommitRecentSearch: (String) -> Unit = {},
    onRemoveRecentSearch: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    lastSyncedAt: String,
    isPullingSheets: Boolean = false,
    folderViewMode: String = "tree",
    onChangeFolderViewMode: (String) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onSelectSheet: (String) -> Unit,
    onOpenFolder: (String, String, String) -> Unit,
    scanStatusNotice: String = "",
    onDismissScanStatusNotice: () -> Unit = {},
    onRescanDisk: (HardDisk) -> Unit = {},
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
    var showScopeFilters by remember { mutableStateOf(false) }
    val totalFolders = disks.sumOf { d -> d.folders.count { it.addedVia != "auto_parent" } }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Cari folder (tahan typo / multi-kata)...", fontSize = 13.5.sp, color = Slate400, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(AppIcons.Search, contentDescription = null, tint = Slate400, modifier = Modifier.size(19.dp)) },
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
                    keyboardActions = KeyboardActions(onSearch = {
                        if (searchQuery.trim().length >= 2) onCommitRecentSearch(searchQuery)
                        focusManager.clearFocus()
                    }),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardBg,
                        unfocusedContainerColor = Color(0xFFFBFCFE),
                        focusedBorderColor = Emerald600,
                        unfocusedBorderColor = BorderColor
                    ),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (showScopeFilters) MintSoft else CardBg)
                        .border(1.dp, if (showScopeFilters) Emerald600 else BorderColor, RoundedCornerShape(14.dp))
                        .clickable { showScopeFilters = !showScopeFilters }
                ) {
                    Icon(
                        AppIcons.Sliders,
                        contentDescription = "Filter pencarian",
                        tint = if (showScopeFilters) Emerald700 else Slate500,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Emerald600)
                    )
                    Text("${disks.size} hardisk · $totalFolders folder tercatat", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = Slate500)
                }
                if (searchQuery.isNotBlank()) {
                    Text(
                        "Tekan kembali untuk batal",
                        fontSize = 11.sp,
                        color = Slate400
                    )
                } else if (isPullingSheets) {
                    Text(
                        "Menyegarkan Sheets...",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Emerald700
                    )
                }
            }
            if (showScopeFilters || searchQuery.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    SearchScope.entries.forEach { scope ->
                        val active = searchScope == scope
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (active) MintSoft else CardBg)
                                .border(1.dp, if (active) Emerald600 else BorderColor, RoundedCornerShape(20.dp))
                                .clickable { searchScope = scope }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                scope.label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) Emerald700 else Slate700
                            )
                        }
                    }
                }
            }
            if (searchQuery.isBlank() && recentSearches.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    Text("Terakhir:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Slate400)
                    recentSearches.forEach { term ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(CardBg)
                                .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                                .clickable { onSearchChange(term) }
                                .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
                        ) {
                            Text(term, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = Slate700)
                            Icon(
                                AppIcons.Close,
                                contentDescription = "Hapus",
                                tint = Slate400,
                                modifier = Modifier
                                    .size(13.dp)
                                    .clickable { onRemoveRecentSearch(term) }
                            )
                        }
                    }
                    Text(
                        "Hapus semua",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Slate400,
                        modifier = Modifier
                            .clickable { onClearRecentSearches() }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (searchQuery.isNotBlank()) {
            val diskMatches = if (searchScope == SearchScope.ALL || searchScope == SearchScope.DISK) {
                disks.mapNotNull { d ->
                    val m = SmartSearch.match(searchQuery, d.name, d.sheetName, d.brand, d.capacity, d.physicalLocation, d.notes)
                    if (m != null) d to m else null
                }.sortedWith(compareBy({ it.second.kind.rank }, { -it.second.score }, { it.first.name.lowercase(Locale.ROOT) }))
            } else emptyList()

            val folderMatches = if (searchScope == SearchScope.ALL || searchScope == SearchScope.FOLDER) {
                disks.flatMap { d ->
                    val diskMatch = if (searchScope == SearchScope.ALL) {
                        SmartSearch.match(searchQuery, d.name, d.sheetName, d.brand)
                    } else null
                    d.folders.filter { it.addedVia != "auto_parent" }.mapNotNull { f ->
                        val pPath = buildFolderPath(d.folders, f.parentId)
                        val fm = SmartSearch.match(searchQuery, f.name, f.rawName, pPath, f.category, f.itemNote, d.name)
                        when {
                            fm != null -> Triple(d, f, fm)
                            diskMatch != null -> Triple(d, f, SmartMatchResult(diskMatch.kind, diskMatch.score - 20))
                            else -> null
                        }
                    }
                }.sortedWith(compareBy({ it.third.kind.rank }, { -it.third.score }, { it.second.name.lowercase(Locale.ROOT) }))
            } else emptyList()

            val totalMatches = diskMatches.size + folderMatches.size

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardBg)
                    .border(1.dp, BorderColor, RoundedCornerShape(18.dp))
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
                            items(diskMatches, key = { "disk-${it.first.id}" }) { (disk, match) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onCommitRecentSearch(searchQuery)
                                            onSelectSheet(disk.id)
                                            onSearchChange("")
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp)
                                ) {
                                    Icon(AppIcons.Storage, contentDescription = null, tint = Slate900, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(disk.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Slate900, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                            if (match.kind != SmartMatchKind.EXACT) {
                                                Text(
                                                    "Mirip",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF92400E),
                                                    modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(AmberPill).padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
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
                            items(folderMatches, key = { (d, f, _) -> "f-${d.id}-${f.id}" }) { (disk, folder, match) ->
                                val parentPath = buildFolderPath(disk.folders, folder.parentId)
                                val childCount = disk.folders.count { it.parentId == folder.id }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onCommitRecentSearch(searchQuery)
                                            onOpenFolder(disk.id, folder.parentId, folder.id)
                                            onSearchChange("")
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(AppIcons.Folder, contentDescription = null, tint = Emerald600, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(folder.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Slate900, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                                if (match.kind != SmartMatchKind.EXACT) {
                                                    Text(
                                                        "Mirip",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFF92400E),
                                                        modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(AmberPill).padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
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
            if (scanStatusNotice.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MintSoft)
                        .border(1.dp, MintBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        AppIcons.Check,
                        contentDescription = null,
                        tint = Emerald700,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        scanStatusNotice,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate900,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismissScanStatusNotice,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            AppIcons.Close,
                            contentDescription = "Tutup",
                            tint = Slate500,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            val activeFound = foundBanner
            if (activeFound != null && activeFound.first == activeSheetId) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberSoft)
                        .border(1.dp, Color(0xFFFCD34D), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        AppIcons.Folder,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Slate900)) {
                                append(activeFound.second)
                            }
                            append(" ditemukan pada hardisk ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Emerald700)) {
                                append(activeFound.third)
                            }
                        },
                        fontSize = 13.sp,
                        color = Slate700,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismissFoundBanner,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            AppIcons.Close,
                            contentDescription = "Tutup",
                            tint = Slate500,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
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
                    folderViewMode = folderViewMode,
                    onChangeFolderViewMode = onChangeFolderViewMode,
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
                    onRescanDisk = { onRescanDisk(activeDisk) },
                    onBackToSummary = { onSelectSheet("ALL") },
                    onPhotoClick = onPhotoClick,
                    onScreenshotClick = onScreenshotClick
                )
            }
        }
    }
}

private fun formatStorageSize(mb: Double): String {
    if (mb <= 0.0) return "0 GB"
    return if (mb >= 1024.0 * 1024.0) {
        val tb = mb / (1024.0 * 1024.0)
        if (kotlin.math.abs(tb - kotlin.math.round(tb)) < 0.05) {
            "${kotlin.math.round(tb).toInt()} TB"
        } else {
            String.format(Locale.US, "%.1f TB", tb)
        }
    } else if (mb >= 1024.0) {
        val gb = mb / 1024.0
        if (kotlin.math.abs(gb - kotlin.math.round(gb)) < 0.05) {
            "${kotlin.math.round(gb).toInt()} GB"
        } else {
            String.format(Locale.US, "%.1f GB", gb)
        }
    } else {
        "${kotlin.math.round(mb).toInt()} MB"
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
    val totalCapacityMb = remember(disks) {
        disks.sumOf { d -> parseSizeToMb(d.capacity).takeIf { it > 0.0 } ?: 0.0 }
    }
    val usedFolderMb = remember(disks) {
        disks.sumOf { d ->
            d.folders.sumOf { f -> parseSizeToMb(f.sizeText).takeIf { it > 0.0 } ?: 0.0 }
        }
    }
    val hasFolderSizes = usedFolderMb > 0.0
    val progress = remember(disks, totalCapacityMb, usedFolderMb) {
        when {
            disks.isEmpty() -> 0f
            hasFolderSizes && totalCapacityMb > 0.0 -> (usedFolderMb / totalCapacityMb).toFloat().coerceIn(0.05f, 1f)
            else -> (disks.count { it.folders.isNotEmpty() }.toFloat() / disks.size.toFloat()).coerceIn(0.08f, 1f)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp), ambientColor = Color(0x140D9488), spotColor = Color(0x140D9488))
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(CardBg, SummaryGradEnd)
                        )
                    )
                    .border(1.dp, SummaryGradBorder, RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Ringkasan Semua Hardisk",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    if (disks.isNotEmpty()) {
                        IconButton(onClick = onShareAll, modifier = Modifier.size(30.dp)) {
                            Icon(AppIcons.Share, contentDescription = "Bagikan ringkasan", tint = Slate500, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (hasFolderSizes && totalCapacityMb > 0.0) {
                            Text(
                                formatStorageSize(usedFolderMb),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900
                            )
                            Text(
                                "/ ${formatStorageSize(totalCapacityMb)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate500,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        } else if (totalCapacityMb > 0.0) {
                            Text(
                                formatStorageSize(totalCapacityMb),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900
                            )
                            Text(
                                "kapasitas total",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate500,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        } else {
                            Text(
                                "${disks.sumOf { it.folders.size }} folder",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFFDFEDF2))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            "${disks.size} Hardisk",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate900
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFFDCE9EA))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF14B8A6), Emerald600)
                                )
                            )
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 2.dp, shape = RoundedCornerShape(18.dp), ambientColor = Color(0x0D0F172A), spotColor = Color(0x0D0F172A))
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardBg)
                    .border(1.dp, BorderColor, RoundedCornerShape(18.dp))
            ) {
                if (disks.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 34.dp)
                    ) {
                        HardDriveBadge(index = 0, modifier = Modifier.size(44.dp, 52.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Belum ada hardisk tercatat", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Slate900)
                        Spacer(Modifier.height(4.dp))
                        Text("Tambahkan hardisk baru atau gunakan tombol Scan AI di bawah.", fontSize = 12.sp, color = Slate500)
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onAddDisk,
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("+ Tambah Hardisk", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceSoft)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text("Hardisk", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Slate500, modifier = Modifier.weight(1f))
                        Text("Kapasitas", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Slate500, modifier = Modifier.width(74.dp))
                        Text("Folder", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Slate500, modifier = Modifier.width(80.dp))
                        Spacer(Modifier.width(16.dp))
                    }
                    HorizontalDivider(color = BorderColor.copy(alpha = 0.7f))
                    disks.forEachIndexed { idx, d ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CardBg)
                                .clickable { onSelectSheet(d.id) }
                                .padding(horizontal = 16.dp, vertical = 13.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                if (d.drivePhotoUri.isNotBlank()) {
                                    LocalUriImage(
                                        uri = d.drivePhotoUri,
                                        contentDescription = d.name,
                                        contentScale = ContentScale.Crop,
                                        maxDim = 160,
                                        modifier = Modifier
                                            .size(36.dp, 40.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .border(1.dp, BorderColor, RoundedCornerShape(7.dp))
                                    )
                                } else {
                                    HardDriveBadge(index = idx)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.padding(end = 6.dp)) {
                                    Text(
                                        d.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Slate900,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        listOf(d.brand, d.physicalLocation).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { d.sheetName },
                                        fontSize = 12.sp,
                                        color = Slate500,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.width(74.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SurfaceMuted)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        d.capacity.ifBlank { "—" },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Slate700,
                                        maxLines = 1
                                    )
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.width(80.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MintPill)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        "${d.folders.count { it.addedVia != "auto_parent" }} folder",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Emerald700,
                                        maxLines = 1
                                    )
                                }
                            }
                            Icon(
                                AppIcons.ChevronRight,
                                contentDescription = "Buka",
                                tint = Slate400,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (idx < disks.lastIndex) {
                            HorizontalDivider(color = BorderColor.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                    if (lastSyncedAt.isNotBlank()) {
                        HorizontalDivider(color = BorderColor.copy(alpha = 0.6f))
                        Text(
                            "Terakhir sync Google Sheets: $lastSyncedAt",
                            fontSize = 11.sp,
                            color = Slate500,
                            modifier = Modifier.fillMaxWidth().background(SurfaceSoft).padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class FlatTreeRow(
    val folder: FolderEntry,
    val visualDepth: Int,
    val directChildCount: Int,
    val totalDescendantCount: Int
)

@Composable
private fun FinderFolderGraphic(
    size: Dp,
    open: Boolean = false,
    hasChildren: Boolean = false,
    isVirtual: Boolean = false,
    modifier: Modifier = Modifier
) {
    val backColor = if (isVirtual) Color(0xFF94A3B8) else Color(0xFF2E8AD6)
    val bodyColor = when {
        isVirtual -> Color(0xFFCBD5E1)
        open -> Color(0xFF6CC0FC)
        else -> Color(0xFF57B0F7)
    }
    val edgeColor = if (isVirtual) Color(0xFFE2E8F0) else Color(0xFF8AD0FF)

    androidx.compose.foundation.Canvas(
        modifier = modifier.size(width = size, height = size * 0.84f)
    ) {
        val sx = this.size.width / 64f
        val sy = this.size.height / 54f
        val backPath = Path().apply {
            moveTo(2f * sx, 8f * sy)
            cubicTo(2f * sx, 4.7f * sy, 4.7f * sx, 2f * sy, 8f * sx, 2f * sy)
            lineTo(21.2f * sx, 2f * sy)
            cubicTo(23.0f * sx, 2f * sy, 24.7f * sx, 2.8f * sy, 25.9f * sx, 4.2f * sy)
            lineTo(28.6f * sx, 7.65f * sy)
            cubicTo(29.4f * sx, 8.6f * sy, 30.5f * sx, 9.15f * sy, 31.7f * sx, 9.15f * sy)
            lineTo(56f * sx, 9.15f * sy)
            cubicTo(59.3f * sx, 9.15f * sy, 62f * sx, 11.8f * sy, 62f * sx, 15.15f * sy)
            lineTo(62f * sx, 45f * sy)
            cubicTo(62f * sx, 48.9f * sy, 58.9f * sx, 52f * sy, 55f * sx, 52f * sy)
            lineTo(9f * sx, 52f * sy)
            cubicTo(5.1f * sx, 52f * sy, 2f * sx, 48.9f * sy, 2f * sx, 45f * sy)
            close()
        }
        drawPath(backPath, color = backColor)

        if (hasChildren) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.88f),
                topLeft = Offset(7f * sx, 12f * sy),
                size = Size(50f * sx, 10f * sy),
                cornerRadius = CornerRadius(2f * sx, 2f * sy)
            )
        }

        if (open) {
            val frontOpen = Path().apply {
                moveTo(1f * sx, 21f * sy)
                cubicTo(1f * sx, 18.2f * sy, 3.2f * sx, 16f * sy, 6f * sx, 16f * sy)
                lineTo(58f * sx, 16f * sy)
                cubicTo(60.8f * sx, 16f * sy, 63f * sx, 18.2f * sy, 63f * sx, 21f * sy)
                lineTo(60.8f * sx, 46.2f * sy)
                cubicTo(60.4f * sx, 49.5f * sy, 57.7f * sx, 52f * sy, 54.3f * sx, 52f * sy)
                lineTo(9.7f * sx, 52f * sy)
                cubicTo(6.3f * sx, 52f * sy, 3.6f * sx, 49.5f * sy, 3.2f * sx, 46.2f * sy)
                close()
            }
            drawPath(frontOpen, color = bodyColor)
            drawLine(
                color = edgeColor.copy(alpha = 0.9f),
                start = Offset(6f * sx, 17.2f * sy),
                end = Offset(58f * sx, 17.2f * sy),
                strokeWidth = 1.6f * sy,
                cap = StrokeCap.Round
            )
        } else {
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(2f * sx, 12f * sy),
                size = Size(60f * sx, 40f * sy),
                cornerRadius = CornerRadius(6f * sx, 6f * sy)
            )
            drawLine(
                color = edgeColor.copy(alpha = 0.9f),
                start = Offset(7f * sx, 13.5f * sy),
                end = Offset(57f * sx, 13.5f * sy),
                strokeWidth = 1.6f * sy,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun ActiveDiskSheetBody(
    activeDisk: HardDisk,
    currentFolderId: String,
    highlightedFolderId: String,
    folderViewMode: String,
    onChangeFolderViewMode: (String) -> Unit,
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
    onRescanDisk: () -> Unit = {},
    onBackToSummary: () -> Unit,
    onPhotoClick: () -> Unit,
    onScreenshotClick: () -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var sortMode by remember { mutableStateOf(FolderSort.NAME) }
    var diskQuery by remember { mutableStateOf("") }
    var expandedIds by remember(activeDisk.id) { mutableStateOf(setOf<String>()) }
    var selectedGridId by remember(activeDisk.id, currentFolderId) { mutableStateOf("") }

    val viewMode = if (folderViewMode == FolderViewMode.GRID.key) FolderViewMode.GRID else FolderViewMode.TREE

    val byId = remember(activeDisk.folders) { activeDisk.folders.associateBy { it.id } }

    // Safe children map: orphans whose parentId doesn't exist are placed under root ""
    val childrenByParent = remember(activeDisk.folders, sortMode) {
        val grouped = activeDisk.folders.groupBy { f ->
            if (f.parentId.isNotBlank() && f.parentId in byId && f.parentId != f.id) f.parentId else ""
        }
        grouped.mapValues { (_, list) ->
            when (sortMode) {
                FolderSort.NAME -> list.sortedBy { it.name.lowercase() }
                FolderSort.SIZE -> list.sortedByDescending { parseSizeToMb(it.sizeText) }
                FolderSort.RECENT -> list.reversed()
            }
        }
    }

    val descendantCounts = remember(childrenByParent) {
        val memo = mutableMapOf<String, Int>()
        fun count(id: String, visiting: MutableSet<String>): Int {
            memo[id]?.let { return it }
            if (!visiting.add(id)) return 0
            val kids = childrenByParent[id].orEmpty()
            var total = 0
            for (k in kids) {
                if (k.addedVia != "auto_parent") total += 1
                total += count(k.id, visiting)
            }
            visiting.remove(id)
            memo[id] = total
            return total
        }
        for (f in activeDisk.folders) {
            count(f.id, mutableSetOf())
        }
        memo
    }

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

    val rootKey = if (currentFolderId.isNotBlank() && currentFolderId in byId) currentFolderId else ""
    val baseChildren = childrenByParent[rootKey].orEmpty()
    val queryTrim = diskQuery.trim().lowercase()

    // Recursive filter: keeps ancestors whenever any descendant matches
    val filterResult = remember(childrenByParent, baseChildren, queryTrim) {
        val keptIds = mutableSetOf<String>()
        val autoExpand = mutableSetOf<String>()
        if (queryTrim.isNotBlank()) {
            fun visit(f: FolderEntry): Boolean {
                val selfMatch =
                    f.name.lowercase().contains(queryTrim) ||
                        f.rawName.lowercase().contains(queryTrim) ||
                        f.category.lowercase().contains(queryTrim) ||
                        f.itemNote.lowercase().contains(queryTrim)
                var childMatched = false
                for (c in childrenByParent[f.id].orEmpty()) {
                    if (visit(c)) childMatched = true
                }
                if (childMatched) autoExpand.add(f.id)
                if (selfMatch || childMatched) {
                    keptIds.add(f.id)
                    return true
                }
                return false
            }
            for (root in baseChildren) {
                visit(root)
            }
        }
        keptIds to autoExpand
    }
    val keptIds = filterResult.first
    val autoExpandIds = filterResult.second

    val expandableIdsInView = remember(childrenByParent, baseChildren, queryTrim, keptIds) {
        val ids = mutableListOf<String>()
        fun walk(list: List<FolderEntry>) {
            for (f in list) {
                if (queryTrim.isNotBlank() && f.id !in keptIds) continue
                val kids = childrenByParent[f.id].orEmpty().filter { queryTrim.isBlank() || it.id in keptIds }
                if (kids.isNotEmpty()) {
                    ids.add(f.id)
                    walk(kids)
                }
            }
        }
        walk(baseChildren)
        ids
    }
    val allExpanded = expandableIdsInView.isNotEmpty() && expandableIdsInView.all { it in expandedIds }

    val treeRows = remember(childrenByParent, baseChildren, expandedIds, queryTrim, keptIds, autoExpandIds, descendantCounts) {
        val rows = mutableListOf<FlatTreeRow>()
        val visited = mutableSetOf<String>()
        fun walk(list: List<FolderEntry>, depth: Int) {
            for (f in list) {
                if (queryTrim.isNotBlank() && f.id !in keptIds) continue
                if (!visited.add(f.id)) continue
                val kids = childrenByParent[f.id].orEmpty()
                rows.add(
                    FlatTreeRow(
                        folder = f,
                        visualDepth = depth,
                        directChildCount = kids.size,
                        totalDescendantCount = descendantCounts[f.id] ?: kids.size
                    )
                )
                val isOpen = f.id in expandedIds || (queryTrim.isNotBlank() && f.id in autoExpandIds)
                if (isOpen && kids.isNotEmpty()) {
                    walk(kids, depth + 1)
                }
            }
        }
        walk(baseChildren, 0)
        rows
    }

    val gridFolders = remember(baseChildren, queryTrim, keptIds) {
        if (queryTrim.isBlank()) baseChildren else baseChildren.filter { it.id in keptIds }
    }
    val gridChunks = remember(gridFolders) { gridFolders.chunked(3) }

    val realTotalCount = remember(activeDisk.folders) { activeDisk.folders.count { it.addedVia != "auto_parent" } }
    val rootFolderCount = remember(childrenByParent) { childrenByParent[""].orEmpty().size }
    val subfolderEntryCount = remember(activeDisk.folders, byId) {
        activeDisk.folders.count { it.addedVia != "auto_parent" && it.parentId.isNotBlank() && it.parentId in byId }
    }

    val currentFolderName = byId[currentFolderId]?.name
    val bodyItemCount = if (viewMode == FolderViewMode.TREE) {
        if (treeRows.isEmpty()) 1 else treeRows.size
    } else {
        if (gridChunks.isEmpty()) 1 else gridChunks.size
    }
    val quickAddIndex = 3 + bodyItemCount
    val latestTreeRows by rememberUpdatedState(treeRows)
    val latestGridChunks by rememberUpdatedState(gridChunks)

    // Auto-expand ancestor path when navigating from global search
    LaunchedEffect(highlightedFolderId, activeDisk.folders) {
        if (highlightedFolderId.isNotBlank() && highlightedFolderId in byId) {
            diskQuery = ""
            val ancestors = mutableSetOf<String>()
            var cur = byId[highlightedFolderId]?.parentId.orEmpty()
            val seen = mutableSetOf<String>()
            while (cur.isNotBlank() && seen.add(cur)) {
                ancestors.add(cur)
                cur = byId[cur]?.parentId.orEmpty()
            }
            if (ancestors.isNotEmpty()) {
                expandedIds = expandedIds + ancestors
            }
            if (viewMode == FolderViewMode.GRID) {
                selectedGridId = highlightedFolderId
            }
            delay(160)
            val targetIdx = if (viewMode == FolderViewMode.TREE) {
                latestTreeRows.indexOfFirst { it.folder.id == highlightedFolderId }
            } else {
                latestGridChunks.indexOfFirst { row -> row.any { it.id == highlightedFolderId } }
            }
            if (targetIdx >= 0) {
                listState.animateScrollToItem(3 + targetIdx)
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
                Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CardBg).border(1.dp, BorderColor, RoundedCornerShape(18.dp)).padding(16.dp)) {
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
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AmberSoft)
                            .border(1.dp, Color(0xFFFCD34D), RoundedCornerShape(12.dp))
                            .clickable { onRescanDisk() }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Icon(AppIcons.DocumentScanner, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(
                            "Scan Ulang Hardisk Ini (USB OTG)",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF92400E)
                        )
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

        // Finder-style Toolbar (Title + Daftar/Ikon switcher + Search + Sort)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(SurfaceSoft)
                    .border(1.dp, BorderColor, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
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
                            if (currentFolderName != null) currentFolderName else "Struktur Folder",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    // Segmented View Mode Toggle: Daftar / Ikon
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(TrackMuted.copy(alpha = 0.7f))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        FolderViewMode.entries.forEach { mode ->
                            val active = viewMode == mode
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (active) CardBg else Color.Transparent)
                                    .clickable { onChangeFolderViewMode(mode.key) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    mode.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) Slate900 else Slate500
                                )
                            }
                        }
                    }
                }

                // Inline Search inside active disk
                OutlinedTextField(
                    value = diskQuery,
                    onValueChange = { diskQuery = it },
                    placeholder = {
                        Text(
                            "Cari folder atau subfolder di sini...",
                            fontSize = 12.sp,
                            color = Slate400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(AppIcons.Search, contentDescription = null, tint = Slate400, modifier = Modifier.size(16.dp))
                    },
                    trailingIcon = {
                        if (diskQuery.isNotBlank()) {
                            IconButton(onClick = { diskQuery = "" }, modifier = Modifier.size(28.dp)) {
                                Icon(AppIcons.Close, contentDescription = "Hapus", modifier = Modifier.size(14.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardBg,
                        unfocusedContainerColor = CardBg,
                        focusedBorderColor = Emerald600,
                        unfocusedBorderColor = BorderColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Sort chips + Expand/Collapse all
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())
                    ) {
                        FolderSort.entries.forEach { mode ->
                            val active = sortMode == mode
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) MintSoft else CardBg)
                                    .border(1.dp, if (active) Emerald600.copy(alpha = 0.5f) else BorderColor, RoundedCornerShape(6.dp))
                                    .clickable { sortMode = mode }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    mode.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) Emerald700 else Slate700
                                )
                            }
                        }
                    }
                    if (viewMode == FolderViewMode.TREE && expandableIdsInView.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (allExpanded) "Tutup semua" else "Buka semua",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Emerald700,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    expandedIds = if (allExpanded) emptySet() else expandableIdsInView.toSet()
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Column header for TREE mode (quiet Finder header)
        item {
            if (viewMode == FolderViewMode.TREE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardBg)
                        .border(width = 0.5.dp, color = BorderColor)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Nama Folder", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Slate500)
                    Text(
                        "$rootFolderCount utama" + if (subfolderEntryCount > 0) " · $subfolderEntryCount sub" else "",
                        fontSize = 11.sp,
                        color = Slate400
                    )
                }
            } else {
                Spacer(Modifier.height(0.dp))
            }
        }

        // BODY: TREE (Nested Finder List) or GRID (Finder Icon Grid)
        if (viewMode == FolderViewMode.TREE) {
            if (treeRows.isEmpty()) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardBg)
                            .border(0.5.dp, BorderColor)
                            .padding(horizontal = 20.dp, vertical = 26.dp)
                    ) {
                        FinderFolderGraphic(size = 38.dp, isVirtual = true)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            when {
                                queryTrim.isNotBlank() -> "Tidak ada folder yang cocok."
                                currentFolderId.isNotBlank() -> "Belum ada subfolder di '${currentFolderName ?: ""}'."
                                else -> "Belum ada folder tercatat."
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Slate700
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Tambahkan manual di bawah atau gunakan tab Scan AI.",
                            fontSize = 11.5.sp,
                            color = Slate500
                        )
                    }
                }
            } else {
                items(treeRows.size, key = { idx -> treeRows[idx].folder.id }) { idx ->
                    val row = treeRows[idx]
                    val folder = row.folder
                    val hasChildren = row.directChildCount > 0
                    val isExpanded = folder.id in expandedIds || (queryTrim.isNotBlank() && folder.id in autoExpandIds)
                    val isHighlighted = highlightedFolderId.isNotBlank() && folder.id == highlightedFolderId
                    val isVirtual = folder.addedVia == "auto_parent"
                    val indentLevels = row.visualDepth.coerceAtMost(5)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .background(
                                when {
                                    isHighlighted -> SuccessSoft
                                    row.visualDepth > 0 -> Color(0xFFFCFDFE)
                                    else -> CardBg
                                }
                            )
                            .border(
                                width = if (isHighlighted) 1.dp else 0.5.dp,
                                color = if (isHighlighted) Emerald600.copy(alpha = 0.6f) else BorderColor.copy(alpha = 0.7f)
                            )
                            .clickable {
                                if (hasChildren) {
                                    expandedIds = if (folder.id in expandedIds) expandedIds - folder.id else expandedIds + folder.id
                                } else {
                                    onOpenFolder(folder.id)
                                }
                            }
                            .padding(end = 4.dp)
                    ) {
                        // Subtle vertical hairline guide bars for nested subfolders
                        if (indentLevels > 0) {
                            Spacer(Modifier.width(10.dp))
                            repeat(indentLevels) {
                                Box(
                                    modifier = Modifier
                                        .width(16.dp)
                                        .fillMaxHeight()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .background(BorderColor)
                                            .align(Alignment.CenterStart)
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.width(10.dp))
                        }

                        // Expand / Collapse disclosure arrow
                        if (hasChildren) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        expandedIds = if (folder.id in expandedIds) expandedIds - folder.id else expandedIds + folder.id
                                    }
                            ) {
                                Icon(
                                    AppIcons.ChevronRight,
                                    contentDescription = if (isExpanded) "Tutup subfolder" else "Buka subfolder",
                                    tint = if (isExpanded) Slate900 else Slate400,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .rotate(if (isExpanded) 90f else 0f)
                                )
                            }
                        } else {
                            Spacer(Modifier.width(20.dp))
                        }

                        FinderFolderGraphic(
                            size = 22.dp,
                            open = isExpanded,
                            hasChildren = hasChildren,
                            isVirtual = isVirtual
                        )

                        Spacer(Modifier.width(9.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 9.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    folder.name,
                                    fontSize = if (row.visualDepth == 0) 13.sp else 12.5.sp,
                                    fontWeight = when {
                                        isHighlighted -> FontWeight.Bold
                                        row.visualDepth == 0 -> FontWeight.SemiBold
                                        else -> FontWeight.Medium
                                    },
                                    fontStyle = if (isVirtual) FontStyle.Italic else FontStyle.Normal,
                                    color = when {
                                        isHighlighted -> Color(0xFF064E3B)
                                        isVirtual -> Slate500
                                        else -> Slate900
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isHighlighted) {
                                    Text(
                                        "· Ditemukan",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Emerald700,
                                        maxLines = 1
                                    )
                                }
                            }
                            val metaParts = buildList {
                                if (hasChildren) {
                                    if (row.totalDescendantCount > row.directChildCount) {
                                        add("${row.directChildCount} sub (${row.totalDescendantCount} total)")
                                    } else {
                                        add("${row.directChildCount} sub")
                                    }
                                }
                                if (isVirtual) {
                                    add("Induk otomatis")
                                } else {
                                    add(folder.category.ifBlank { "Lainnya" })
                                }
                                if (folder.sizeText.isNotBlank()) {
                                    add(folder.sizeText)
                                }
                            }.joinToString(" · ")
                            Text(
                                metaParts,
                                fontSize = 11.sp,
                                color = if (hasChildren || isHighlighted) Emerald700 else Slate500,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (folder.itemNote.isNotBlank()) {
                                Text(
                                    folder.itemNote,
                                    fontSize = 10.5.sp,
                                    color = Slate400,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Compact "Buka" button to drill inside folder like Finder breadcrumb
                        Text(
                            "Buka",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Sky600,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenFolder(folder.id) }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        )
                        IconButton(onClick = { onEditFolder(folder) }, modifier = Modifier.size(28.dp)) {
                            Icon(AppIcons.Edit, contentDescription = "Edit atau pindah", tint = Slate400, modifier = Modifier.size(14.dp))
                        }
                        IconButton(onClick = { onDeleteFolder(folder) }, modifier = Modifier.size(28.dp)) {
                            Icon(AppIcons.DeleteOutline, contentDescription = "Hapus", tint = Slate400, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        } else {
            // GRID MODE (Finder Icons)
            if (gridChunks.isEmpty()) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardBg)
                            .border(0.5.dp, BorderColor)
                            .padding(horizontal = 20.dp, vertical = 28.dp)
                    ) {
                        FinderFolderGraphic(size = 46.dp, isVirtual = true)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (queryTrim.isNotBlank()) "Tidak ada folder yang cocok."
                            else if (currentFolderId.isNotBlank()) "Folder '${currentFolderName ?: ""}' masih kosong."
                            else "Belum ada folder tercatat.",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Slate700
                        )
                    }
                }
            } else {
                items(gridChunks.size, key = { idx -> "grid-${gridChunks[idx].first().id}" }) { rowIdx ->
                    val chunk = gridChunks[rowIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardBg)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        chunk.forEach { folder ->
                            val directKids = childrenByParent[folder.id].orEmpty().size
                            val isSelected = selectedGridId == folder.id
                            val isHighlighted = highlightedFolderId.isNotBlank() && folder.id == highlightedFolderId
                            val isVirtual = folder.addedVia == "auto_parent"
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            isHighlighted -> SuccessSoft
                                            isSelected -> SkySoft.copy(alpha = 0.7f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .border(
                                        width = if (isSelected || isHighlighted) 1.dp else 0.dp,
                                        color = when {
                                            isHighlighted -> Emerald600.copy(alpha = 0.6f)
                                            isSelected -> Sky600.copy(alpha = 0.5f)
                                            else -> Color.Transparent
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        if (isSelected) {
                                            onOpenFolder(folder.id)
                                        } else {
                                            selectedGridId = folder.id
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 10.dp)
                            ) {
                                FinderFolderGraphic(
                                    size = 46.dp,
                                    hasChildren = directKids > 0,
                                    isVirtual = isVirtual
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    folder.name,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected || isHighlighted) FontWeight.SemiBold else FontWeight.Medium,
                                    color = Slate900,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 14.sp
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    if (directKids > 0) "$directKids sub"
                                    else folder.sizeText.ifBlank { folder.category.ifBlank { "Kosong" } },
                                    fontSize = 10.sp,
                                    color = if (directKids > 0) Emerald700 else Slate500,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        repeat(3 - chunk.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Selected item quick bar in GRID mode + quiet footer summary + Contextual Quick-Add
        item {
            val selectedGridFolder = if (viewMode == FolderViewMode.GRID && selectedGridId.isNotBlank()) byId[selectedGridId] else null
            if (selectedGridFolder != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SkySoft)
                        .border(0.5.dp, Color(0xFFBAE6FD))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            selectedGridFolder.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Ketuk lagi atau tekan Buka untuk masuk",
                            fontSize = 10.5.sp,
                            color = Slate500,
                            maxLines = 1
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Buka",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Sky600,
                            modifier = Modifier
                                .clickable { onOpenFolder(selectedGridFolder.id) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                        IconButton(onClick = { onEditFolder(selectedGridFolder) }, modifier = Modifier.size(28.dp)) {
                            Icon(AppIcons.Edit, contentDescription = "Edit", tint = Slate700, modifier = Modifier.size(15.dp))
                        }
                        IconButton(onClick = { onDeleteFolder(selectedGridFolder) }, modifier = Modifier.size(28.dp)) {
                            Icon(AppIcons.DeleteOutline, contentDescription = "Hapus", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Quiet status footer line (Finder style)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardBg)
                    .border(0.5.dp, BorderColor)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    if (currentFolderName != null) {
                        "Di dalam '$currentFolderName' · ${baseChildren.size} item"
                    } else {
                        "$rootFolderCount folder utama · $subfolderEntryCount subfolder · $realTotalCount total"
                    },
                    fontSize = 11.sp,
                    color = Slate500,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            // Contextual Quick-Add Folder / Subfolder Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                    .background(RowAlt)
                    .border(1.dp, BorderColor, RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                    .padding(10.dp)
            ) {
                OutlinedTextField(
                    value = quickFolder,
                    onValueChange = onQuickFolderChange,
                    placeholder = {
                        Text(
                            if (currentFolderName != null) "Subfolder di $currentFolderName..."
                            else "Tambah folder utama...",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (currentFolderId.isNotBlank()) {
                            expandedIds = expandedIds + currentFolderId
                        }
                        onAddFolder()
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardBg,
                        unfocusedContainerColor = CardBg,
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
                    keyboardActions = KeyboardActions(onDone = {
                        if (currentFolderId.isNotBlank()) {
                            expandedIds = expandedIds + currentFolderId
                        }
                        onAddFolder()
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardBg,
                        unfocusedContainerColor = CardBg,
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
                    onClick = {
                        if (currentFolderId.isNotBlank()) {
                            expandedIds = expandedIds + currentFolderId
                        }
                        onAddFolder()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.height(48.dp)
                ) { Text("+", fontSize = 16.sp) }
            }
        }
    }
}
