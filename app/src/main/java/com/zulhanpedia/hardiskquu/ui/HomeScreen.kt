package com.zulhanpedia.hardiskquu.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import coil.compose.AsyncImage
import com.zulhanpedia.hardiskquu.data.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(repository: DiskRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var disks by remember { mutableStateOf(repository.loadDisks()) }
    var settings by remember { mutableStateOf(repository.loadSettings()) }
    var selectedDiskId by remember { mutableStateOf(disks.firstOrNull()?.id ?: "") }
    var searchQuery by remember { mutableStateOf("") }
    var showScanDialog by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showAddDisk by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val activeDisk = disks.find { it.id == selectedDiskId } ?: disks.firstOrNull()

    fun persist(next: List<HardDisk>) {
        disks = next
        repository.saveDisks(next)
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && activeDisk != null) {
            persist(disks.map { if (it.id == activeDisk.id) it.copy(drivePhotoUri = uri.toString()) else it })
        }
    }

    val screenshotPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && activeDisk != null) {
            persist(disks.map { if (it.id == activeDisk.id) it.copy(screenshotUri = uri.toString()) else it })
        }
    }

    // Direct folder read via Storage Access Framework (Android 10+)
    val folderTreePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri: Uri? ->
        if (treeUri != null && activeDisk != null) {
            val doc = DocumentFile.fromTreeUri(context, treeUri)
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val readFolders = doc?.listFiles()
                ?.filter { it.isDirectory && !it.name.isNullOrBlank() }
                ?.map {
                    FolderEntry(
                        id = "f-${UUID.randomUUID()}",
                        name = it.name!!,
                        rawName = it.name!!,
                        category = "Lainnya",
                        addedVia = "direct_read",
                        addedAt = today
                    )
                }.orEmpty()

            if (readFolders.isNotEmpty()) {
                persist(
                    disks.map { d ->
                        if (d.id == activeDisk.id) {
                            d.copy(folders = d.folders + readFolders, updatedAt = today)
                        } else d
                    }
                )
                statusMessage = "${readFolders.size} folder berhasil dibaca langsung dari penyimpanan."
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("HardiskQuu", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            val res = SheetsSyncService.syncAllDisks(disks, settings)
                            statusMessage = res.getOrElse { it.message ?: "Gagal sync." }
                        }
                    }) { Icon(Icons.Outlined.CloudUpload, contentDescription = "Sync Sheets") }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showScanDialog = true },
                containerColor = Color(0xFF059669),
                contentColor = Color.White,
                icon = { Icon(Icons.Outlined.DocumentScanner, contentDescription = null) },
                text = { Text("Scan AI") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari folder di semua hardisk...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (searchQuery.isNotBlank()) {
                val q = searchQuery.trim().lowercase()
                val matches = disks.flatMap { d ->
                    d.folders.filter {
                        it.name.lowercase().contains(q) ||
                            it.itemNote.lowercase().contains(q) ||
                            d.name.lowercase().contains(q)
                    }.map { f -> d to f }
                }
                Text(
                    "${matches.size} hasil ditemukan",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(matches) { (disk, folder) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedDiskId = disk.id
                                    searchQuery = ""
                                }
                                .padding(14.dp)
                        ) {
                            Column {
                                Text(folder.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${disk.name} · ${folder.category}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                // Separate Sheet Tabs per Hardisk
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(disks) { disk ->
                        val active = disk.id == activeDisk?.id
                        FilterChip(
                            selected = active,
                            onClick = { selectedDiskId = disk.id },
                            label = { Text(disk.sheetName.ifBlank { disk.name }) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { showAddDisk = true },
                            label = { Text("+ Hardisk") }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (activeDisk == null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Storage,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("Belum ada hardisk", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Tambahkan hardisk pertama untuk mulai mencatat daftar folder dan foto.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { showAddDisk = true }) {
                            Text("+ Tambah Hardisk")
                        }
                    }
                } else {
                activeDisk.let { disk ->
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                                    .padding(16.dp)
                            ) {
                                Text(disk.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    listOf(disk.brand, disk.capacity, disk.physicalLocation)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    MediaSlot(
                                        label = "Foto Hardisk",
                                        uri = disk.drivePhotoUri,
                                        onClick = { photoPicker.launch("image/*") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    MediaSlot(
                                        label = "Screenshot Isi",
                                        uri = disk.screenshotUri,
                                        onClick = { screenshotPicker.launch("image/*") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { folderTreePicker.launch(null) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Baca Folder Langsung (OTG/SAF)")
                                }
                            }
                        }

                        item {
                            Text(
                                "Daftar Folder (${disk.folders.size})",
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }

                        items(disk.folders, key = { it.id }) { folder ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(folder.name, fontWeight = FontWeight.Medium)
                                        Text(
                                            listOf(folder.category, folder.sizeText)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" · "),
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        persist(disks.map {
                                            if (it.id == disk.id) it.copy(folders = it.folders.filterNot { f -> f.id == folder.id }) else it
                                        })
                                    }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus")
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }

    if (showScanDialog) {
        ScanDialog(
            settings = settings,
            onDismiss = { showScanDialog = false },
            onOpenSettings = {
                showScanDialog = false
                showSettings = true
            },
            onScanned = { res, shotUri, driveUri ->
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                if (activeDisk == null) {
                    val newId = "hdd-${UUID.randomUUID()}"
                    val newName = res.detectedDriveName.ifBlank { "Hardisk-${disks.size + 1}" }
                    val newDisk = HardDisk(
                        id = newId,
                        name = newName,
                        sheetName = newName.replace(Regex("[^A-Za-z0-9_]"), "_").take(28),
                        brand = res.detectedBrand,
                        capacity = res.detectedCapacity,
                        screenshotUri = shotUri?.toString() ?: "",
                        drivePhotoUri = driveUri?.toString() ?: "",
                        folders = res.folders,
                        updatedAt = today
                    )
                    persist(disks + newDisk)
                    selectedDiskId = newId
                    statusMessage = "Sheet baru '$newName' dibuat dengan ${res.folders.size} folder dari Gemini AI."
                } else {
                    persist(disks.map {
                        if (it.id == activeDisk.id) {
                            it.copy(
                                brand = it.brand.ifBlank { res.detectedBrand },
                                capacity = it.capacity.ifBlank { res.detectedCapacity },
                                screenshotUri = shotUri?.toString() ?: it.screenshotUri,
                                drivePhotoUri = driveUri?.toString() ?: it.drivePhotoUri,
                                folders = it.folders + res.folders,
                                updatedAt = today
                            )
                        } else it
                    })
                    statusMessage = "${res.folders.size} folder ditambahkan dari Gemini AI."
                }
                showScanDialog = false
            }
        )
    }

    if (showSettings) {
        SettingsDialog(
            initial = settings,
            onDismiss = { showSettings = false },
            onSave = { next ->
                settings = next
                repository.saveSettings(next)
                showSettings = false
                statusMessage = "Pengaturan disimpan."
            }
        )
    }

    if (showAddDisk) {
        var newName by remember { mutableStateOf("") }
        var newCap by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDisk = false },
            title = { Text("Tambah Hardisk Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(newName, { newName = it }, label = { Text("Nama Hardisk") }, singleLine = true)
                    OutlinedTextField(newCap, { newCap = it }, label = { Text("Kapasitas (mis. 2 TB)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        val id = "hdd-${UUID.randomUUID()}"
                        val created = HardDisk(
                            id = id,
                            name = newName.trim(),
                            sheetName = newName.trim().replace(Regex("[^A-Za-z0-9_]"), "_").take(28),
                            capacity = newCap.trim(),
                            updatedAt = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        )
                        persist(disks + created)
                        selectedDiskId = id
                        showAddDisk = false
                    }
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddDisk = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun MediaSlot(label: String, uri: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF1F5F9))
            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        if (uri.isNotBlank()) {
            AsyncImage(model = uri, contentDescription = label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Text(label, fontSize = 12.sp, color = Color(0xFF475569))
        }
    }
}
