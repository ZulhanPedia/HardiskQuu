package com.zulhanpedia.hardiskquu.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulhanpedia.hardiskquu.BuildConfig
import com.zulhanpedia.hardiskquu.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

@Composable
private fun softFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White,
    unfocusedContainerColor = SurfaceSoft,
    focusedBorderColor = Emerald600,
    unfocusedBorderColor = BorderColor,
    focusedLabelColor = Emerald700,
    unfocusedLabelColor = Slate500
)

@Composable
internal fun ScanTab(
    disks: List<HardDisk>,
    settings: AppSettings,
    defaultTargetId: String,
    defaultParentFolderId: String,
    initialSaveMode: String = "append",
    lockedDiskId: String = "",
    onClearScanPreset: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onNotify: (String, Boolean) -> Unit,
    onSaveDirectScan: (String, List<DirectScanFolder>, String, String) -> Unit = { _, _, _, _ -> },
    onCreateDisk: (String) -> String,
    onSaveResult: (String, String, String, ScanResult, Uri?, Uri?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var scanMode by remember { mutableStateOf("direct") }
    var shotUri by remember { mutableStateOf<Uri?>(null) }
    var driveUri by remember { mutableStateOf<Uri?>(null) }
    var targetId by remember { mutableStateOf(defaultTargetId) }
    var targetParentFolderId by remember { mutableStateOf(defaultParentFolderId) }
    var directSaveMode by remember { mutableStateOf(if (lockedDiskId.isNotBlank()) initialSaveMode else "append") }
    var newSheetName by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf("") }
    var scanResult by remember { mutableStateOf<ScanResult?>(null) }
    var selectedFolderIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var reviewDriveName by remember { mutableStateOf("") }
    var sheetPickerOpen by remember { mutableStateOf(false) }
    var folderPickerOpen by remember { mutableStateOf(false) }
    var folderPickerQuery by remember { mutableStateOf("") }

    // Direct USB OTG Folder Scanner state
    var directMaxDepth by remember { mutableStateOf(if (initialSaveMode == "rescan") 0 else 2) }
    var directSkipSystem by remember { mutableStateOf(true) }
    var directScanning by remember { mutableStateOf(false) }
    var directProgressCount by remember { mutableStateOf(0) }
    var directProgressPath by remember { mutableStateOf("") }
    var directError by remember { mutableStateOf("") }
    var directResult by remember { mutableStateOf<DirectScanResult?>(null) }
    var directSelectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var directNewName by remember { mutableStateOf("") }
    var directFilterQuery by remember { mutableStateOf("") }
    var directShowRemoved by remember { mutableStateOf(false) }
    var directCancelFlag by remember { mutableStateOf(AtomicBoolean(false)) }

    LaunchedEffect(defaultTargetId, defaultParentFolderId, initialSaveMode, lockedDiskId) {
        if (scanResult == null && directResult == null) {
            targetId = defaultTargetId
            targetParentFolderId = defaultParentFolderId
            if (lockedDiskId.isNotBlank() && initialSaveMode == "rescan") {
                scanMode = "direct"
                directSaveMode = "rescan"
                directMaxDepth = 0
            } else {
                directSaveMode = "append"
            }
        }
    }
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
    var showDrivePhotoSource by remember { mutableStateOf(false) }
    var pendingDriveCameraUri by remember { mutableStateOf<Uri?>(null) }

    val driveCameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val captured = pendingDriveCameraUri
        pendingDriveCameraUri = null
        if (ok && captured != null) {
            driveUri = captured
        }
    }

    val driveCameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val uri = pendingDriveCameraUri ?: createCameraCaptureUri(context)
            if (uri != null) {
                pendingDriveCameraUri = uri
                driveCameraLauncher.launch(uri)
            }
        } else {
            pendingDriveCameraUri = null
            onNotify("Izin kamera diperlukan untuk memfoto hardisk.", true)
        }
    }

    fun launchScanCamera() {
        val uri = createCameraCaptureUri(context)
        if (uri == null) {
            onNotify("Gagal menyiapkan kamera.", true)
            return
        }
        pendingDriveCameraUri = uri
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            driveCameraLauncher.launch(uri)
        } else {
            driveCameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val pickTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        if (treeUri != null) {
            runCatching {
                val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            val cancelToken = AtomicBoolean(false)
            directCancelFlag = cancelToken
            directScanning = true
            directError = ""
            directProgressCount = 0
            directProgressPath = "Membaca folder..."
            directResult = null
            directShowRemoved = false
            directFilterQuery = ""
            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
            scope.launch {
                val scanned = runCatching {
                    withContext(Dispatchers.IO) {
                        DirectFolderScanner.scanTree(
                            context = context,
                            treeUri = treeUri,
                            maxDepth = directMaxDepth,
                            skipSystemFolders = directSkipSystem,
                            cancelled = cancelToken,
                            onProgress = { count, path ->
                                mainHandler.post {
                                    directProgressCount = count
                                    directProgressPath = path
                                }
                            }
                        )
                    }
                }
                directScanning = false
                scanned.onSuccess { res ->
                    if (res.folders.isEmpty()) {
                        directError = "Tidak ada subfolder terbaca. Coba pilih folder induk hardisk USB Anda."
                    } else {
                        directResult = res
                        directSelectedIds = res.folders.map { it.id }.toSet()
                        directNewName = res.rootName
                        if (lockedDiskId.isBlank()) {
                            val simTop = DirectFolderScanner.computeSimilarity(res.folders, disks).firstOrNull()
                            if (simTop != null && simTop.matchedCount >= 3 && (simTop.overlapPercent >= 60 || simTop.jaccardPercent >= 50)) {
                                targetId = simTop.disk.id
                                directSaveMode = "rescan"
                            } else {
                                targetId = "NEW"
                                directSaveMode = "append"
                            }
                        }
                    }
                }.onFailure { err ->
                    directError = err.message ?: "Gagal membaca folder dari hardisk eksternal."
                }
            }
        }
    }

    val hasKey = settings.geminiApiKey.isNotBlank() || BuildConfig.GEMINI_API_KEY.isNotBlank()

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                if (scanMode == "direct") "Scan Hardisk Langsung (USB)" else "Scan Foto & Screenshot AI",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Slate900,
                letterSpacing = (-0.3).sp
            )
            Text(
                if (scanMode == "direct")
                    "Pilih langsung hardisk eksternal USB OTG atau folder di HP Anda untuk membaca daftar folder & sinkron ulang."
                else
                    "Unggah screenshot daftar folder dan foto hardisk, Gemini AI otomatis membaca nama foldernya.",
                fontSize = 13.sp,
                color = Slate500,
                lineHeight = 19.sp
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFE2E8F0).copy(alpha = 0.7f))
                .padding(4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (scanMode == "direct") Color.White else Color.Transparent)
                    .clickable { scanMode = "direct" }
                    .padding(vertical = 9.dp)
            ) {
                Text(
                    "Scan Hardisk (USB)",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (scanMode == "direct") Emerald700 else Slate700
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (scanMode == "ai") Color.White else Color.Transparent)
                    .clickable { scanMode = "ai" }
                    .padding(vertical = 9.dp)
            ) {
                Text(
                    "Scan Screenshot AI",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (scanMode == "ai") Emerald700 else Slate700
                )
            }
        }

        if (scanMode == "direct") {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 3.dp, shape = RoundedCornerShape(20.dp), ambientColor = Color(0x0F0F172A), spotColor = Color(0x0F0F172A))
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MintSoft.copy(alpha = 0.6f))
                        .border(1.dp, MintBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    if (directScanning) {
                        CircularProgressIndicator(color = Emerald600, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
                        Text("Membaca folder... ($directProgressCount ditemukan)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Slate900)
                        if (directProgressPath.isNotBlank()) {
                            Text(directProgressPath, fontSize = 11.sp, color = Slate500, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { directCancelFlag.set(true) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Hentikan Scan", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFB91C1C))
                        }
                    } else {
                        Icon(AppIcons.Storage, contentDescription = null, tint = Emerald700, modifier = Modifier.size(32.dp))
                        Text(
                            if (lockedDiskId.isNotBlank() && selectedDisk != null)
                                "Scan Ulang: ${selectedDisk.name}"
                            else
                                "Hubungkan Hardisk Eksternal (USB OTG)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Text(
                            "Hanya nama folder & subfolder yang dibaca langsung di HP — file foto/video tidak diunggah ke server.",
                            fontSize = 11.5.sp,
                            color = Slate500
                        )
                        Button(
                            onClick = { pickTreeLauncher.launch(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Icon(AppIcons.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Pilih Hardisk / Folder USB", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Text("Kedalaman Subfolder", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate900)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(1 to "Lv 1", 2 to "Lv 2", 3 to "Lv 3", 0 to "Semua").forEach { (depthVal, label) ->
                        val active = directMaxDepth == depthVal
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MintSoft else SurfaceSoft)
                                .border(1.dp, if (active) Emerald600 else BorderColor, RoundedCornerShape(10.dp))
                                .clickable { directMaxDepth = depthVal }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Emerald700 else Slate700
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { directSkipSystem = !directSkipSystem }
                ) {
                    Checkbox(
                        checked = directSkipSystem,
                        onCheckedChange = { directSkipSystem = it },
                        colors = CheckboxDefaults.colors(checkedColor = Emerald600)
                    )
                    Text("Abaikan folder sistem (.Trashes, Android, LOST.DIR, dll.)", fontSize = 12.sp, color = Slate700)
                }

                Text("Target Sheet Hardisk", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate900)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceSoft)
                        .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                        .clickable { sheetPickerOpen = !sheetPickerOpen }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        if (targetId == "NEW" || selectedDisk == null)
                            "+ Buat Sheet Baru Otomatis"
                        else
                            "${selectedDisk.name} (${selectedDisk.sheetName})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate900,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(AppIcons.ChevronRight, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp))
                }
                if (sheetPickerOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                            .background(Color.White)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    targetId = "NEW"
                                    directSaveMode = "append"
                                    sheetPickerOpen = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text("+ Buat Sheet Baru Otomatis", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Emerald700)
                        }
                        disks.forEach { d ->
                            HorizontalDivider(color = BorderColor.copy(alpha = 0.6f))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        targetId = d.id
                                        sheetPickerOpen = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(d.name, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = Slate900, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${d.folders.size} folder", fontSize = 11.sp, color = Slate500)
                            }
                        }
                    }
                }

                if (directError.isNotBlank()) {
                    Text(
                        directError,
                        fontSize = 12.sp,
                        color = Color(0xFFB91C1C),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFEF2F2))
                            .padding(10.dp)
                    )
                }
            }

            val dRes = directResult
            if (dRes != null) {
                val chosenFolders = dRes.folders.filter { it.id in directSelectedIds }
                val simMatches = remember(chosenFolders, disks) {
                    DirectFolderScanner.computeSimilarity(chosenFolders, disks)
                }
                val bestSim = simMatches.firstOrNull()
                val activeTargetDisk = if (targetId != "NEW") disks.find { it.id == targetId } else null
                val targetSim = if (activeTargetDisk != null) simMatches.find { it.disk.id == activeTargetDisk.id } else null
                val diff = remember(activeTargetDisk, chosenFolders) {
                    if (activeTargetDisk != null) DirectFolderScanner.computeDiff(activeTargetDisk.folders, chosenFolders) else null
                }
                val wrongDisk = activeTargetDisk != null && bestSim != null &&
                    bestSim.disk.id != activeTargetDisk.id &&
                    bestSim.matchedCount >= 3 &&
                    bestSim.overlapPercent >= 50 &&
                    (targetSim?.overlapPercent ?: 0) < 25

                val partialReasons = mutableListOf<String>()
                if (directSaveMode == "rescan" && diff != null) {
                    if (directMaxDepth != 0) partialReasons.add("kedalaman Lv $directMaxDepth (bukan Semua)")
                    if (dRes.truncated) partialReasons.add("dibatasi 2.000 folder")
                    if (dRes.aborted) partialReasons.add("dihentikan lebih awal")
                    if (diff.existingCount >= 6 && diff.removedCount > diff.existingCount / 2) {
                        partialReasons.add("${diff.removedCount} dari ${diff.existingCount} folder lama akan terhapus")
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(elevation = 3.dp, shape = RoundedCornerShape(20.dp), ambientColor = Color(0x0F0F172A), spotColor = Color(0x0F0F172A))
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hasil Scan (${chosenFolders.size} / ${dRes.folders.size})", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Slate900)
                            Text("Sumber: ${dRes.rootName} · ${dRes.elapsedMs} ms", fontSize = 11.5.sp, color = Slate500)
                        }
                        TextButton(onClick = {
                            directResult = null
                            directSelectedIds = emptySet()
                            onClearScanPreset()
                        }) {
                            Text("Buang", fontSize = 12.sp, color = Color(0xFFB91C1C))
                        }
                    }

                    if (targetId == "NEW" && bestSim != null && bestSim.matchedCount >= 2 && (bestSim.overlapPercent >= 35 || bestSim.jaccardPercent >= 30)) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFFBEB))
                                .border(1.dp, Color(0xFFFCD34D), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                "Isi folder ${bestSim.overlapPercent}% cocok dengan '${bestSim.disk.name}' (${bestSim.matchedCount}/${bestSim.existingCount} sama).",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF92400E)
                            )
                            Button(
                                onClick = {
                                    targetId = bestSim.disk.id
                                    directSaveMode = "rescan"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Sinkronkan ke ${bestSim.disk.name}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (wrongDisk && bestSim != null && activeTargetDisk != null) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFEF2F2))
                                .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                "Kemungkinan salah colok: hanya ${targetSim?.overlapPercent ?: 0}% cocok dengan '${activeTargetDisk.name}', malah ${bestSim.overlapPercent}% cocok dengan '${bestSim.disk.name}'.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF991B1B)
                            )
                            Button(
                                onClick = {
                                    targetId = bestSim.disk.id
                                    directSaveMode = "rescan"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Pindah ke ${bestSim.disk.name}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (activeTargetDisk != null && diff != null) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceSoft)
                                .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (directSaveMode == "rescan") Emerald600 else Color.White)
                                        .border(1.dp, if (directSaveMode == "rescan") Emerald600 else BorderColor, RoundedCornerShape(8.dp))
                                        .clickable { directSaveMode = "rescan" }
                                        .padding(vertical = 7.dp)
                                ) {
                                    Text(
                                        "Sinkronkan Ulang",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (directSaveMode == "rescan") Color.White else Slate700
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (directSaveMode == "append") Slate900 else Color.White)
                                        .border(1.dp, if (directSaveMode == "append") Slate900 else BorderColor, RoundedCornerShape(8.dp))
                                        .clickable { directSaveMode = "append" }
                                        .padding(vertical = 7.dp)
                                ) {
                                    Text(
                                        "Tambah Saja",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (directSaveMode == "append") Color.White else Slate700
                                    )
                                }
                            }
                            Text(
                                if (directSaveMode == "rescan")
                                    "+${diff.addedCount} baru · ${diff.keptCount} tetap · -${diff.removedCount} akan dihapus"
                                else
                                    "+${diff.addedCount} baru · ${diff.keptCount} duplikat dilewati",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate900
                            )
                            Text(
                                "Target: '${activeTargetDisk.name}' — judul, catatan, dan foto hardisk tetap utuh.",
                                fontSize = 11.sp,
                                color = Slate500
                            )
                            if (partialReasons.isNotEmpty()) {
                                Text(
                                    "Perhatian: ${partialReasons.joinToString(" · ")}. Folder yang tidak terbaca akan ikut dihapus.",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF92400E),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFFFFBEB))
                                        .padding(8.dp)
                                )
                            }
                            if (directSaveMode == "rescan" && diff.removedCount > 0) {
                                Text(
                                    if (directShowRemoved) "Sembunyikan ${diff.removedCount} folder yang dihapus" else "Lihat ${diff.removedCount} folder yang akan dihapus",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFB91C1C),
                                    modifier = Modifier.clickable { directShowRemoved = !directShowRemoved }
                                )
                                if (directShowRemoved) {
                                    diff.removedFolders.take(40).forEach { rf ->
                                        Text(
                                            "- ${rf.name}",
                                            fontSize = 11.5.sp,
                                            color = Color(0xFF991B1B),
                                            textDecoration = TextDecoration.LineThrough,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (diff.removedCount > 40) {
                                        Text("... dan ${diff.removedCount - 40} lainnya", fontSize = 11.sp, color = Slate500)
                                    }
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = directNewName,
                            onValueChange = { directNewName = it },
                            label = { Text("Nama Hardisk Baru") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = softFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        enabled = chosenFolders.isNotEmpty(),
                        onClick = {
                            onSaveDirectScan(
                                targetId,
                                chosenFolders,
                                directNewName.ifBlank { dRes.rootName },
                                if (targetId == "NEW") "append" else directSaveMode
                            )
                            directResult = null
                            directSelectedIds = emptySet()
                            directFilterQuery = ""
                            directShowRemoved = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text(
                            if (activeTargetDisk != null && directSaveMode == "rescan")
                                "Sinkronkan Ulang (${chosenFolders.size} folder)"
                            else
                                "Simpan ke Katalog (${chosenFolders.size})",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedTextField(
                        value = directFilterQuery,
                        onValueChange = { directFilterQuery = it },
                        placeholder = { Text("Filter hasil scan...", fontSize = 12.5.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = softFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val filteredDirect = remember(dRes.folders, directFilterQuery) {
                        val fq = directFilterQuery.trim().lowercase(Locale.ROOT)
                        if (fq.isBlank()) dRes.folders
                        else dRes.folders.filter { it.name.lowercase(Locale.ROOT).contains(fq) || it.parentPath.lowercase(Locale.ROOT).contains(fq) }
                    }
                    filteredDirect.take(120).forEach { f ->
                        val checked = f.id in directSelectedIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    directSelectedIds = if (checked) directSelectedIds - f.id else directSelectedIds + f.id
                                }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    directSelectedIds = if (it) directSelectedIds + f.id else directSelectedIds - f.id
                                },
                                colors = CheckboxDefaults.colors(checkedColor = Emerald600)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                if (f.parentPath.isNotBlank()) {
                                    Text("${f.parentPath} /", fontSize = 10.sp, color = Slate400, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(f.name, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = if (checked) Slate900 else Slate400, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (filteredDirect.size > 120) {
                        Text(
                            "Menampilkan 120 dari ${filteredDirect.size} folder (semua tetap ikut disimpan).",
                            fontSize = 11.sp,
                            color = Slate500
                        )
                    }
                }
            }
        }

        if (scanMode == "ai") {
        if (!hasKey) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFEF3C7))
                    .border(1.dp, Color(0xFFFCD34D), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text("Gemini API Key belum diatur.", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF92400E), modifier = Modifier.weight(1f))
                TextButton(onClick = onOpenSettings) {
                    Text("Isi Key", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate900)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 3.dp, shape = RoundedCornerShape(20.dp), ambientColor = Color(0x0F0F172A), spotColor = Color(0x0F0F172A))
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f)) {
                    MediaCard("1. Screenshot Folder", shotUri?.toString() ?: "", false, { pickShot.launch("image/*") }, Modifier.fillMaxWidth())
                    if (shotUri != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 28.dp, end = 6.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Slate900.copy(alpha = 0.85f))
                                .clickable { shotUri = null }
                        ) {
                            Icon(AppIcons.Close, contentDescription = "Hapus screenshot", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    MediaCard("2. Foto Hardisk", driveUri?.toString() ?: "", true, { showDrivePhotoSource = true }, Modifier.fillMaxWidth())
                    if (driveUri != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 28.dp, end = 6.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Slate900.copy(alpha = 0.85f))
                                .clickable { driveUri = null }
                        ) {
                            Icon(AppIcons.Close, contentDescription = "Hapus foto", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            if (showDrivePhotoSource) {
                AlertDialog(
                    onDismissRequest = { showDrivePhotoSource = false },
                    containerColor = Color.White,
                    title = {
                        Text("Foto Hardisk", fontWeight = FontWeight.Bold, color = Slate900)
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Pilih cara menambahkan foto fisik hardisk.",
                                fontSize = 13.sp,
                                color = Slate500
                            )
                            Button(
                                onClick = {
                                    showDrivePhotoSource = false
                                    launchScanCamera()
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
                                    showDrivePhotoSource = false
                                    pickDrive.launch("image/*")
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
                        TextButton(onClick = { showDrivePhotoSource = false }) {
                            Text("Batal", color = Slate500)
                        }
                    }
                )
            }

            Spacer(Modifier.height(18.dp))
            Text("Masukkan ke Sheet", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Slate900)
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (sheetPickerOpen) MintSoft else Color.White)
                    .border(1.dp, if (sheetPickerOpen) Emerald600 else Color(0xFFDCE4EC), RoundedCornerShape(14.dp))
                    .clickable {
                        sheetPickerOpen = !sheetPickerOpen
                        if (sheetPickerOpen) folderPickerOpen = false
                    }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MintSoft)
                    ) {
                        Icon(
                            if (targetId == "NEW") AppIcons.Add else AppIcons.TableChart,
                            contentDescription = null,
                            tint = Emerald600,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            if (targetId == "NEW") "Sheet Baru (Otomatis)" else (selectedDisk?.name ?: "Pilih Sheet"),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (targetId == "NEW") "Buat tab hardisk baru dari hasil scan"
                            else "${selectedDisk?.folders?.size ?: 0} folder tersimpan",
                            fontSize = 12.sp,
                            color = Slate500
                        )
                    }
                }
                Icon(
                    AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = Slate400,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(if (sheetPickerOpen) -90f else 90f)
                )
            }

            if (sheetPickerOpen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.dp, BorderColor, RoundedCornerShape(14.dp))
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    val isNewSelected = targetId == "NEW"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isNewSelected) MintSoft else Color.White)
                            .clickable {
                                targetId = "NEW"
                                targetParentFolderId = ""
                                sheetPickerOpen = false
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(AppIcons.Add, contentDescription = null, tint = Emerald600, modifier = Modifier.size(16.dp))
                            Text("Sheet Baru (Buat otomatis)", fontSize = 13.sp, fontWeight = if (isNewSelected) FontWeight.SemiBold else FontWeight.Medium, color = if (isNewSelected) Emerald700 else Slate900)
                        }
                        if (isNewSelected) Icon(AppIcons.Check, contentDescription = null, tint = Emerald600, modifier = Modifier.size(16.dp))
                    }
                    disks.forEach { d ->
                        val active = targetId == d.id
                        HorizontalDivider(color = BorderColor.copy(alpha = 0.6f))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (active) MintSoft else Color.White)
                                .clickable {
                                    targetId = d.id
                                    targetParentFolderId = ""
                                    sheetPickerOpen = false
                                    folderPickerQuery = ""
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(d.name, fontSize = 13.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = if (active) Emerald700 else Slate900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${d.folders.size} folder" + if (d.capacity.isNotBlank()) " · ${d.capacity}" else "", fontSize = 11.5.sp, color = Slate500)
                            }
                            if (active) Icon(AppIcons.Check, contentDescription = null, tint = Emerald600, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (targetId == "NEW") {
                Spacer(Modifier.height(10.dp))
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
                        shape = RoundedCornerShape(12.dp),
                        colors = softFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val createdId = onCreateDisk(newSheetName)
                            targetId = createdId
                            newSheetName = ""
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Buat Sheet", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text("Kosongkan jika ingin nama hardisk dibaca otomatis dari foto.", fontSize = 11.sp, color = Slate500, modifier = Modifier.padding(top = 4.dp))
            }

            if (selectedDisk != null && selectedDisk.folders.isNotEmpty()) {
                val sortedFolders = remember(selectedDisk.folders) {
                    selectedDisk.folders
                        .map { f -> f to (buildFolderPath(selectedDisk.folders, f.id).ifBlank { f.name }) }
                        .sortedBy { it.second.lowercase() }
                }
                val selectedFolderPath = remember(sortedFolders, targetParentFolderId) {
                    if (targetParentFolderId.isBlank()) "Folder Utama (Root)"
                    else sortedFolders.firstOrNull { it.first.id == targetParentFolderId }?.second ?: "Folder Utama (Root)"
                }

                Spacer(Modifier.height(16.dp))
                Text("Masukkan ke Folder (opsional untuk subfolder)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Slate900)
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (folderPickerOpen) SkySoft.copy(alpha = 0.5f) else Color.White)
                        .border(1.dp, if (folderPickerOpen) Sky600 else Color(0xFFDCE4EC), RoundedCornerShape(14.dp))
                        .clickable {
                            folderPickerOpen = !folderPickerOpen
                            if (folderPickerOpen) sheetPickerOpen = false
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(SkySoft)
                        ) {
                            Icon(AppIcons.Folder, contentDescription = null, tint = Sky600, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text(
                                selectedFolderPath,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Ketuk untuk memilih dari ${selectedDisk.folders.size} folder",
                                fontSize = 12.sp,
                                color = Slate500
                            )
                        }
                    }
                    Icon(
                        AppIcons.ChevronRight,
                        contentDescription = null,
                        tint = Slate400,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(if (folderPickerOpen) -90f else 90f)
                    )
                }

                if (folderPickerOpen) {
                    val q = folderPickerQuery.trim().lowercase()
                    val filteredFolders = sortedFolders.filter { (_, path) ->
                        q.isBlank() || path.lowercase().contains(q)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .border(1.dp, BorderColor, RoundedCornerShape(14.dp))
                    ) {
                        OutlinedTextField(
                            value = folderPickerQuery,
                            onValueChange = { folderPickerQuery = it },
                            placeholder = { Text("Cari folder...", fontSize = 12.5.sp) },
                            leadingIcon = { Icon(AppIcons.Search, contentDescription = null, tint = Slate400, modifier = Modifier.size(16.dp)) },
                            trailingIcon = {
                                if (folderPickerQuery.isNotBlank()) {
                                    IconButton(onClick = { folderPickerQuery = "" }) {
                                        Icon(AppIcons.Close, contentDescription = "Hapus", modifier = Modifier.size(15.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = softFieldColors(),
                            modifier = Modifier.fillMaxWidth().padding(8.dp)
                        )
                        HorizontalDivider(color = BorderColor.copy(alpha = 0.7f))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            val rootSelected = targetParentFolderId.isBlank()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (rootSelected) MintSoft else Color.White)
                                    .clickable {
                                        targetParentFolderId = ""
                                        folderPickerOpen = false
                                        folderPickerQuery = ""
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text("Folder Utama (Root)", fontSize = 13.sp, fontWeight = if (rootSelected) FontWeight.Bold else FontWeight.Medium, color = if (rootSelected) Emerald700 else Slate900)
                                if (rootSelected) Icon(AppIcons.Check, contentDescription = null, tint = Emerald600, modifier = Modifier.size(16.dp))
                            }
                            if (filteredFolders.isEmpty()) {
                                Text("Tidak ada folder yang cocok.", fontSize = 12.sp, color = Slate500, modifier = Modifier.padding(14.dp))
                            } else {
                                filteredFolders.forEach { (folder, fullPath) ->
                                    val active = targetParentFolderId == folder.id
                                    HorizontalDivider(color = BorderColor.copy(alpha = 0.5f))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (active) MintSoft else Color.White)
                                            .clickable {
                                                targetParentFolderId = folder.id
                                                folderPickerOpen = false
                                                folderPickerQuery = ""
                                            }
                                            .padding(horizontal = 14.dp, vertical = 11.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(AppIcons.Folder, contentDescription = null, tint = if (active) Emerald600 else Sky600, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(fullPath, fontSize = 13.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, color = if (active) Emerald700 else Slate900, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (active) Icon(AppIcons.Check, contentDescription = null, tint = Emerald600, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                enabled = !loading && (shotUri != null || driveUri != null),
                onClick = {
                    loading = true
                    scanError = ""
                    sheetPickerOpen = false
                    folderPickerOpen = false
                    scope.launch {
                        val res = GeminiScannerService.scanImages(context, shotUri, driveUri, settings)
                        loading = false
                        res.onSuccess {
                            scanResult = it
                            selectedFolderIds = it.folders.map { f -> f.id }.toSet()
                            reviewDriveName = newSheetName.ifBlank { it.detectedDriveName }
                        }.onFailure {
                            scanError = it.message ?: "Gagal memindai screenshot."
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Emerald600,
                    disabledContainerColor = Emerald600.copy(alpha = 0.45f),
                    disabledContentColor = Color.White.copy(alpha = 0.85f)
                ),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Membaca Screenshot...", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(AppIcons.Sparkles, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Analisa dengan Gemini AI", fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (scanError.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    scanError,
                    fontSize = 12.sp,
                    color = Color(0xFFB91C1C),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFEF2F2))
                        .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                )
            }
            Text(
                "Model aktif: ${settings.geminiModel} (auto-fallback jika sibuk)",
                fontSize = 11.5.sp,
                color = Slate500,
                modifier = Modifier.padding(top = 10.dp)
            )
            if (loading) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)), color = Emerald600, trackColor = MintSoft)
            }
        }

        scanResult?.let { result ->
            val checkedFolders = result.folders.filter { it.id in selectedFolderIds }
            val allChecked = result.folders.isNotEmpty() && selectedFolderIds.size == result.folders.size

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 3.dp, shape = RoundedCornerShape(20.dp), ambientColor = Color(0x0F0F172A), spotColor = Color(0x0F0F172A))
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hasil Pembacaan (${checkedFolders.size}/${result.folders.size})", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
                        val infoMeta = listOf(result.detectedBrand, result.detectedCapacity).filter { it.isNotBlank() }.joinToString(" · ")
                        if (infoMeta.isNotBlank()) Text("Terdeteksi: $infoMeta", fontSize = 11.5.sp, color = Emerald700, fontWeight = FontWeight.SemiBold)
                        if (result.summary.isNotBlank()) Text(result.summary, fontSize = 12.sp, color = Slate500)
                    }
                    Button(
                        enabled = checkedFolders.isNotEmpty(),
                        onClick = {
                            val filteredResult = result.copy(folders = checkedFolders)
                            onSaveResult(
                                targetId,
                                targetParentFolderId,
                                if (targetId == "NEW") reviewDriveName else newSheetName,
                                filteredResult,
                                shotUri,
                                driveUri
                            )
                            scanResult = null
                            selectedFolderIds = emptySet()
                            shotUri = null
                            driveUri = null
                            newSheetName = ""
                            reviewDriveName = ""
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
                    ) { Text("Simpan (${checkedFolders.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                }

                if (targetId == "NEW") {
                    OutlinedTextField(
                        value = reviewDriveName,
                        onValueChange = { reviewDriveName = it },
                        label = { Text("Nama Hardisk Baru") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = softFieldColors(),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().background(SurfaceSoft).padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text("Pilih folder yang ingin disimpan:", fontSize = 11.5.sp, color = Slate500)
                    TextButton(
                        onClick = {
                            selectedFolderIds = if (allChecked) emptySet() else result.folders.map { it.id }.toSet()
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(if (allChecked) "Kosongkan" else "Pilih Semua", fontSize = 11.5.sp, color = Emerald700, fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalDivider(color = BorderColor)

                result.folders.forEachIndexed { idx, f ->
                    val checked = f.id in selectedFolderIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (idx % 2 == 1) SurfaceSoft else Color.White)
                            .clickable {
                                selectedFolderIds = if (checked) selectedFolderIds - f.id else selectedFolderIds + f.id
                            }
                            .padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                selectedFolderIds = if (it) selectedFolderIds + f.id else selectedFolderIds - f.id
                            },
                            colors = CheckboxDefaults.colors(checkedColor = Emerald600)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (checked) Slate900 else Slate400, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (f.sizeText.isNotBlank()) Text(f.sizeText, fontSize = 11.sp, color = Slate500)
                        }
                        Text(f.category, fontSize = 11.sp, color = Slate500)
                    }
                    if (idx < result.folders.lastIndex) HorizontalDivider(color = BorderColor.copy(alpha = 0.6f))
                }
            }
        }
        }
    }
}

@Composable
internal fun SpreadsheetSettingsTab(
    disks: List<HardDisk>,
    settings: AppSettings,
    authSession: CloudAuthSession,
    isSyncing: Boolean,
    isPulling: Boolean,
    syncError: String,
    lastSyncedAt: String,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onChangePassword: (String, String, (Boolean, String) -> Unit) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Unit,
    onPullSheets: () -> Unit,
    onNotify: (String, Boolean) -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onSyncSheets: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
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
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var showChangePassDialog by remember { mutableStateOf(false) }
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var changePassError by remember { mutableStateOf("") }
    var changingPass by remember { mutableStateOf(false) }

    LaunchedEffect(settings) {
        apiKey = settings.geminiApiKey
        geminiModel = settings.geminiModel
        autoSync = settings.autoSyncSheets
        sheetName = settings.spreadsheetName
        sheetId = settings.spreadsheetId
        webhook = settings.webhookUrl
        prefix = settings.sheetNamePrefix
        prompt = settings.geminiCustomPrompt
    }

    val totalFolders = disks.sumOf { it.folders.size }
    val normalizedSheetId = extractSpreadsheetId(sheetId)
    val sheetIdExtractedFromUrl = sheetId.contains("/spreadsheets/d/")
    val webhookInvalid = webhook.isNotBlank() && !webhook.trim().startsWith("https://script.google.com/macros/s/")
    val isKeyValidLook = apiKey.trim().length >= 20

    val hasUnsavedChanges =
        apiKey.trim() != settings.geminiApiKey.trim() ||
            geminiModel != settings.geminiModel ||
            autoSync != settings.autoSyncSheets ||
            sheetName.trim() != settings.spreadsheetName.trim() ||
            normalizedSheetId != settings.spreadsheetId.trim() ||
            webhook.trim() != settings.webhookUrl.trim() ||
            prefix.trim() != settings.sheetNamePrefix.trim() ||
            prompt.trim() != settings.geminiCustomPrompt.trim()

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp)
    ) {
        Text("Pengaturan Spreadsheet & AI", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Slate500)

        // Cloud Account Card
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 3.dp, shape = RoundedCornerShape(20.dp), ambientColor = Color(0x0F0F172A), spotColor = Color(0x0F0F172A))
                .clip(RoundedCornerShape(20.dp))
                .background(if (authSession.isLoggedIn) Color(0xFFF2FBF9) else Color.White)
                .border(1.dp, if (authSession.isLoggedIn) MintBorder else BorderColor, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (authSession.isLoggedIn) Emerald600 else Color(0xFFF1F5F9)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        AppIcons.Person,
                        contentDescription = null,
                        tint = if (authSession.isLoggedIn) Color.White else Slate500,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (authSession.isLoggedIn) authSession.username else "Akun Cloud Belum Login",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (authSession.isLoggedIn) "Semua pengaturan & folder tersinkron ke akun" else "Masuk untuk mengisi otomatis semua pengaturan",
                        fontSize = 12.sp,
                        color = if (authSession.isLoggedIn) Emerald700 else Slate500
                    )
                }
            }
            if (authSession.isLoggedIn) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            oldPass = ""
                            newPass = ""
                            changePassError = ""
                            showChangePassDialog = true
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(AppIcons.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Ganti Sandi", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB91C1C)),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(AppIcons.Logout, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Keluar", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Button(
                    onClick = onOpenLogin,
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(AppIcons.Lock, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Masuk / Buat Akun", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Sync Status Banner
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    when {
                        syncError.isNotBlank() -> Color(0xFFFEF2F2)
                        isSyncing || lastSyncedAt.isNotBlank() -> MintSoft
                        else -> Color.White
                    }
                )
                .border(
                    1.dp,
                    when {
                        syncError.isNotBlank() -> Color(0xFFFECACA)
                        isSyncing || lastSyncedAt.isNotBlank() -> MintBorder
                        else -> BorderColor
                    },
                    RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                when {
                    isSyncing -> {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Emerald600)
                    }
                    syncError.isNotBlank() -> {
                        Icon(AppIcons.Close, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(17.dp))
                    }
                    lastSyncedAt.isNotBlank() -> {
                        Icon(AppIcons.CloudDone, contentDescription = null, tint = Emerald600, modifier = Modifier.size(18.dp))
                    }
                    else -> {
                        Icon(AppIcons.CloudQueue, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    when {
                        isSyncing -> "Sedang menyinkronkan otomatis..."
                        syncError.isNotBlank() -> "Gagal sync: $syncError"
                        lastSyncedAt.isNotBlank() -> "Tersinkron otomatis: $lastSyncedAt"
                        else -> "Belum pernah disinkronkan"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        syncError.isNotBlank() -> Color(0xFFB91C1C)
                        isSyncing || lastSyncedAt.isNotBlank() -> Emerald700
                        else -> Slate500
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            if (syncError.isNotBlank() && !isSyncing) {
                TextButton(
                    onClick = onSyncSheets,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("Coba Lagi", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB91C1C))
                }
            } else {
                Text("${disks.size} HD · $totalFolders folder", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = Slate500)
            }
        }

        // Gemini AI Card
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 3.dp, shape = RoundedCornerShape(20.dp), ambientColor = Color(0x0F0F172A), spotColor = Color(0x0F0F172A))
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(AppIcons.Sparkles, contentDescription = null, tint = Slate500, modifier = Modifier.size(19.dp))
                Text("Kunci & Model Gemini AI", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
            }
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("Gemini API Key") },
                placeholder = { Text("Tempel key dari aistudio.google.com", fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = softFieldColors(),
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        if (isKeyValidLook) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFDCFCE7))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(AppIcons.Check, contentDescription = null, tint = Emerald700, modifier = Modifier.size(12.dp))
                                Text("Valid", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Emerald700)
                            }
                        }
                        IconButton(onClick = { showKey = !showKey }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                if (showKey) AppIcons.VisibilityOff else AppIcons.Visibility,
                                contentDescription = "Tampilkan/Sembunyikan",
                                tint = Slate400,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Text("Model Default:", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Slate900)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                val models = listOf(
                    "gemini-3.5-flash-lite" to "gemini-3.5-flash-lite (Cepat)",
                    "gemini-helium" to "gemini-helium (Flash)"
                )
                models.forEach { (id, label) ->
                    val active = geminiModel == id
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (active) LavenderSoft else Color.White)
                            .border(1.dp, if (active) LavenderBorder else BorderColor, RoundedCornerShape(20.dp))
                            .clickable { geminiModel = id }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        if (active) {
                            Icon(AppIcons.Check, contentDescription = null, tint = Lavender700, modifier = Modifier.size(14.dp))
                        }
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Lavender700 else Slate700
                        )
                    }
                }
            }
            Text("Tersimpan lokal di perangkat ini. Otomatis fallback ke model kedua jika timeout.", fontSize = 11.5.sp, color = Slate500)
        }

        // Google Sheets Connection Card
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 3.dp, shape = RoundedCornerShape(20.dp), ambientColor = Color(0x0F0F172A), spotColor = Color(0x0F0F172A))
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(AppIcons.TableChart, contentDescription = null, tint = Emerald600, modifier = Modifier.size(19.dp))
                Text("Koneksi Google Sheets", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (autoSync) MintSoft else SurfaceSoft)
                    .border(1.dp, if (autoSync) MintBorder else BorderColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("Auto-kirim ke Google Sheets", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
                    Text(
                        if (autoSync) "Aktif: setiap tambah/ubah/hapus langsung dikirim." else "Nonaktif: perubahan tidak dikirim otomatis.",
                        fontSize = 11.5.sp,
                        color = if (autoSync) Emerald700 else Slate500
                    )
                }
                Switch(
                    checked = autoSync,
                    onCheckedChange = { autoSync = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Emerald600
                    )
                )
            }
            if (!autoSync) {
                OutlinedButton(
                    enabled = !isSyncing,
                    onClick = onSyncSheets,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(AppIcons.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSyncing) "Mengirim..." else "Kirim Manual Sekarang", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            OutlinedTextField(
                value = sheetName,
                onValueChange = { sheetName = it },
                label = { Text("Nama Database") },
                trailingIcon = { Icon(AppIcons.Storage, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = softFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = sheetId,
                onValueChange = { sheetId = it },
                label = { Text("Google Sheet ID (atau tempel link)") },
                trailingIcon = { Icon(AppIcons.Link, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp)) },
                supportingText = if (sheetIdExtractedFromUrl) {
                    { Text("ID otomatis diambil: $normalizedSheetId", color = Emerald700, fontSize = 11.sp) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = softFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = webhook,
                onValueChange = { webhook = it },
                label = { Text("URL Web App Apps Script") },
                trailingIcon = { Icon(AppIcons.Code, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp)) },
                isError = webhookInvalid,
                supportingText = if (webhookInvalid) {
                    { Text("URL harus diawali https://script.google.com/macros/s/...", fontSize = 11.sp) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = softFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = prefix,
                onValueChange = { prefix = it },
                label = { Text("Awalan Nama Sheet") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = softFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Aturan Gemini Penamaan Folder") },
                trailingIcon = { Icon(AppIcons.Edit, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp)) },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = softFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val cleanSheetId = extractSpreadsheetId(sheetId)
                    sheetId = cleanSheetId
                    onSaveSettings(
                        settings.copy(
                            geminiApiKey = apiKey.trim(),
                            geminiModel = geminiModel,
                            autoSyncSheets = autoSync,
                            spreadsheetName = sheetName.trim(),
                            spreadsheetId = cleanSheetId,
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
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        justSaved -> Emerald600
                        hasUnsavedChanges -> Slate900
                        else -> Emerald600
                    }
                ),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(
                    if (justSaved) AppIcons.Check else AppIcons.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    when {
                        justSaved -> "Pengaturan Tersimpan"
                        hasUnsavedChanges -> "Simpan Perubahan"
                        else -> "Simpan Pengaturan"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (lastSavedTime != null) {
                Text(
                    "✓ Terakhir disimpan pukul $lastSavedTime",
                    fontSize = 11.5.sp,
                    color = Emerald700,
                    fontWeight = FontWeight.SemiBold
                )
            } else if (hasUnsavedChanges) {
                Text(
                    "Ada perubahan yang belum disimpan.",
                    fontSize = 11.5.sp,
                    color = Color(0xFFB45309),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Multi-device Card
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), ambientColor = Color(0x0D0F172A), spotColor = Color(0x0D0F172A))
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Text("Akses di HP Lain (Multi-Perangkat)", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
            Text(
                "Instal APK HardiskQuu di HP lain, lalu login dengan akun yang sama atau ketuk tombol di bawah untuk mengambil data terbaru dari Sheets.",
                fontSize = 12.sp,
                color = Slate500,
                lineHeight = 18.sp
            )
            OutlinedButton(
                enabled = !isPulling && !isSyncing,
                onClick = onPullSheets,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                if (isPulling) {
                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = Emerald600)
                    Spacer(Modifier.width(8.dp))
                    Text("Mengambil data dari Sheets...", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(AppIcons.CloudDownload, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Ambil Data dari Google Sheets", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Backup Card
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), ambientColor = Color(0x0D0F172A), spotColor = Color(0x0D0F172A))
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Text("Backup & Pindah Data (Offline JSON)", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
            Text("Salin, bagikan, atau impor cadangan JSON seluruh hardisk & folder antar perangkat.", fontSize = 12.sp, color = Slate500)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(onExportJson()))
                        onNotify("Backup JSON disalin ke clipboard.", false)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(AppIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Salin", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        sharePlainText(context, "Backup HardiskQuu JSON", onExportJson())
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(AppIcons.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Bagikan", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        importText = ""
                        showImportDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Impor", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            onDismissRequest = { showImportDialog = false },
            title = { Text("Impor Backup JSON", fontWeight = FontWeight.Bold, color = Slate900) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tempel teks JSON hasil Salin/Bagikan dari HP sebelumnya. Data lokal saat ini akan diganti.", fontSize = 12.sp, color = Slate500)
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        placeholder = { Text("Tempel isi backup JSON di sini...", fontSize = 11.5.sp) },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(12.dp),
                        colors = softFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = importText.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                    onClick = {
                        onImportJson(importText)
                        showImportDialog = false
                    }
                ) { Text("Impor", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Batal", color = Slate500) }
            }
        )
    }

    if (showChangePassDialog) {
        AlertDialog(
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            onDismissRequest = { if (!changingPass) showChangePassDialog = false },
            title = { Text("Ganti Kata Sandi", fontWeight = FontWeight.Bold, color = Slate900) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = oldPass,
                        onValueChange = { oldPass = it; changePassError = "" },
                        label = { Text("Kata Sandi Lama") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = softFieldColors(),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it; changePassError = "" },
                        label = { Text("Kata Sandi Baru (min 6 karakter)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = softFieldColors(),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (changePassError.isNotBlank()) {
                        Text(changePassError, fontSize = 11.5.sp, color = Color(0xFFB91C1C))
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !changingPass && oldPass.isNotBlank() && newPass.length >= 6,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                    onClick = {
                        changingPass = true
                        onChangePassword(oldPass, newPass) { ok, msg ->
                            changingPass = false
                            if (ok) {
                                showChangePassDialog = false
                                onNotify("Kata sandi berhasil diperbarui.", false)
                            } else {
                                changePassError = msg
                            }
                        }
                    }
                ) { Text(if (changingPass) "Menyimpan..." else "Simpan", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(enabled = !changingPass, onClick = { showChangePassDialog = false }) { Text("Batal", color = Slate500) }
            }
        )
    }
}
