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
import androidx.compose.ui.text.style.TextOverflow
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
    var scanError by remember { mutableStateOf("") }
    var scanResult by remember { mutableStateOf<ScanResult?>(null) }
    var selectedFolderIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var reviewDriveName by remember { mutableStateOf("") }
    var sheetPickerOpen by remember { mutableStateOf(false) }
    var folderPickerOpen by remember { mutableStateOf(false) }
    var folderPickerQuery by remember { mutableStateOf("") }

    LaunchedEffect(defaultTargetId, defaultParentFolderId) {
        if (scanResult == null) {
            targetId = defaultTargetId
            targetParentFolderId = defaultParentFolderId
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

    val hasKey = settings.geminiApiKey.isNotBlank() || BuildConfig.GEMINI_API_KEY.isNotBlank()

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Scan Foto & Screenshot AI", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Slate900, letterSpacing = (-0.3).sp)
            Text("Unggah screenshot daftar folder dan foto hardisk, Gemini AI otomatis membaca nama foldernya.", fontSize = 13.sp, color = Slate500, lineHeight = 19.sp)
        }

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
