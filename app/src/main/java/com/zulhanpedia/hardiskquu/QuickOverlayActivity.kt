package com.zulhanpedia.hardiskquu

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulhanpedia.hardiskquu.data.*
import com.zulhanpedia.hardiskquu.ui.*
import com.zulhanpedia.hardiskquu.ui.theme.HardiskQuuTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class QuickOverlayActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialMode = intent?.getStringExtra("extra_mode") ?: "search"
        val repo = DiskRepository(applicationContext)

        setContent {
            HardiskQuuTheme {
                QuickOverlayContent(
                    repository = repo,
                    initialMode = initialMode,
                    onClose = { finish() },
                    onOpenInApp = { tab, diskId, folderId, highlightId ->
                        val intent = Intent(this, MainActivity::class.java).apply {
                            putExtra("extra_tab", tab)
                            putExtra("extra_disk_id", diskId)
                            putExtra("extra_folder_id", folderId)
                            putExtra("extra_highlight_folder_id", highlightId)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        }
                        startActivity(intent)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
private fun QuickOverlayContent(
    repository: DiskRepository,
    initialMode: String,
    onClose: () -> Unit,
    onOpenInApp: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(if (initialMode == "add") "add" else "search") }
    var disks by remember { mutableStateOf(repository.loadDisks()) }
    val settings = remember { repository.loadSettings() }

    // Search state
    var query by remember { mutableStateOf("") }
    var aiLoading by remember { mutableStateOf(false) }
    var aiAnswer by remember { mutableStateOf("") }
    var aiError by remember { mutableStateOf("") }

    // Quick Add state
    var selectedDiskId by remember { mutableStateOf(disks.firstOrNull()?.id ?: "") }
    var selectedParentId by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var sizeInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("Lainnya") }
    var parsingAi by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var addStatus by remember { mutableStateOf("") }

    BackHandler { onClose() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClose() }
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 28.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text("HardiskQuu Cepat", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Slate900)
                    Text("${disks.size} hardisk · ${disks.sumOf { it.folders.size }} folder", fontSize = 11.sp, color = Slate500)
                }
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(AppIcons.Close, contentDescription = "Tutup", tint = Slate700, modifier = Modifier.size(18.dp))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = mode == "search",
                    onClick = { mode = "search" },
                    leadingIcon = { Icon(AppIcons.Search, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFECFDF5),
                        selectedLabelColor = Emerald700,
                        selectedLeadingIconColor = Emerald700
                    ),
                    label = { Text("Cari Cepat", fontSize = 12.sp) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = mode == "add",
                    onClick = { mode = "add" },
                    leadingIcon = { Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFECFDF5),
                        selectedLabelColor = Emerald700,
                        selectedLeadingIconColor = Emerald700
                    ),
                    label = { Text("Catat Cepat", fontSize = 12.sp) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (mode == "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        aiAnswer = ""
                        aiError = ""
                    },
                    placeholder = { Text("Ketik nama folder atau pertanyaan...", fontSize = 13.sp, color = Slate400) },
                    singleLine = true,
                    leadingIcon = { Icon(AppIcons.Search, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {}),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                val q = query.trim().lowercase()
                val matches = remember(disks, q) {
                    if (q.isBlank()) {
                        disks.flatMap { d -> d.folders.take(4).map { f -> d to f } }.take(6)
                    } else {
                        disks.flatMap { d ->
                            val dMatch = d.name.lowercase().contains(q) || d.brand.lowercase().contains(q)
                            d.folders.filter { f ->
                                dMatch || f.name.lowercase().contains(q) || f.rawName.lowercase().contains(q) ||
                                    f.category.lowercase().contains(q) || f.itemNote.lowercase().contains(q)
                            }.map { f -> d to f }
                        }.take(20)
                    }
                }

                if (q.isNotBlank()) {
                    Button(
                        enabled = !aiLoading && disks.isNotEmpty(),
                        onClick = {
                            aiLoading = true
                            aiError = ""
                            aiAnswer = ""
                            scope.launch {
                                val res = QuickAiHelper.askCatalog(query.trim(), disks, settings)
                                aiLoading = false
                                res.onSuccess { aiAnswer = it }
                                    .onFailure { aiError = it.message ?: "Gagal bertanya ke Gemini AI." }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    ) {
                        if (aiLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("Mencari dengan Gemini AI...", fontSize = 12.sp)
                        } else {
                            Icon(AppIcons.DocumentScanner, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tanya Gemini AI", fontSize = 12.sp)
                        }
                    }
                }

                if (aiAnswer.isNotBlank()) {
                    Text(
                        aiAnswer,
                        fontSize = 12.sp,
                        color = Emerald700,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFECFDF5))
                            .border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    )
                } else if (aiError.isNotBlank()) {
                    Text(
                        aiError,
                        fontSize = 12.sp,
                        color = Color(0xFFB91C1C),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFEF2F2))
                            .padding(10.dp)
                    )
                }

                if (matches.isEmpty()) {
                    Text(
                        if (disks.isEmpty()) "Belum ada hardisk tercatat." else "Tidak ada hasil lokal. Coba tombol Tanya Gemini AI di atas.",
                        fontSize = 12.sp,
                        color = Slate500,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, BorderColor, RoundedCornerShape(10.dp))
                    ) {
                        items(matches, key = { (d, f) -> "${d.id}-${f.id}" }) { (disk, folder) ->
                            val parentPath = buildFolderPath(disk.folders, folder.parentId)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenInApp("CATALOG", disk.id, folder.parentId, folder.id) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Icon(AppIcons.Folder, contentDescription = null, tint = Emerald600, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Slate900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val loc = if (parentPath.isNotBlank()) "${disk.name} / $parentPath" else disk.name
                                    Text(loc, fontSize = 11.sp, color = Slate500, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (folder.sizeText.isNotBlank()) {
                                    Text(folder.sizeText, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Slate700)
                                }
                                Icon(AppIcons.ChevronRight, contentDescription = null, tint = Slate400, modifier = Modifier.size(16.dp))
                            }
                            HorizontalDivider(color = RowAlt)
                        }
                    }
                }
            } else {
                if (disks.isEmpty()) {
                    Text("Belum ada hardisk. Buat hardisk pertama dari aplikasi terlebih dahulu.", fontSize = 12.sp, color = Slate500)
                    Button(
                        onClick = { onOpenInApp("CATALOG", "", "", "") },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Buka Aplikasi", fontSize = 13.sp) }
                } else {
                    Text("Pilih Hardisk:", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Slate700)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        disks.forEach { d ->
                            FilterChip(
                                selected = selectedDiskId == d.id,
                                onClick = {
                                    selectedDiskId = d.id
                                    selectedParentId = ""
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFFECFDF5),
                                    selectedLabelColor = Emerald700
                                ),
                                label = { Text(d.name, fontSize = 11.sp) }
                            )
                        }
                    }

                    val targetDisk = disks.find { it.id == selectedDiskId } ?: disks.first()
                    if (targetDisk.folders.isNotEmpty()) {
                        Text("Lokasi (opsional subfolder):", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Slate700)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            FilterChip(
                                selected = selectedParentId.isBlank(),
                                onClick = { selectedParentId = "" },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFFECFDF5),
                                    selectedLabelColor = Emerald700
                                ),
                                label = { Text("Utama (Root)", fontSize = 11.sp) }
                            )
                            targetDisk.folders.take(25).forEach { f ->
                                val path = buildFolderPath(targetDisk.folders, f.id).ifBlank { f.name }
                                FilterChip(
                                    selected = selectedParentId == f.id,
                                    onClick = { selectedParentId = f.id },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFECFDF5),
                                        selectedLabelColor = Emerald700
                                    ),
                                    label = { Text(path, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Nama folder atau catatan bebas") },
                        placeholder = { Text("Mis: video wedding budi 24gb", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = sizeInput,
                            onValueChange = { sizeInput = it },
                            label = { Text("Ukuran") },
                            placeholder = { Text("24 GB", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            enabled = !parsingAi && noteInput.isNotBlank(),
                            onClick = {
                                parsingAi = true
                                addStatus = ""
                                scope.launch {
                                    val res = QuickAiHelper.parseQuickEntry(noteInput, settings)
                                    parsingAi = false
                                    res.onSuccess { parsed ->
                                        noteInput = parsed.name
                                        if (parsed.sizeText.isNotBlank()) sizeInput = parsed.sizeText
                                        categoryInput = parsed.category
                                        addStatus = "Dirapikan AI: ${parsed.category}"
                                    }.onFailure {
                                        addStatus = it.message ?: "Gagal merapikan dengan AI."
                                    }
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(54.dp)
                        ) {
                            Text(if (parsingAi) "AI..." else "Rapikan AI", fontSize = 12.sp)
                        }
                    }
                    if (addStatus.isNotBlank()) {
                        Text(addStatus, fontSize = 11.sp, color = Emerald700)
                    }

                    Button(
                        enabled = !saving && noteInput.isNotBlank(),
                        onClick = {
                            saving = true
                            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            val entry = FolderEntry(
                                id = "f-${UUID.randomUUID()}",
                                name = noteInput.trim(),
                                rawName = noteInput.trim(),
                                category = categoryInput,
                                sizeText = sizeInput.trim(),
                                addedVia = "widget",
                                addedAt = today,
                                parentId = selectedParentId
                            )
                            val updated = disks.map {
                                if (it.id == targetDisk.id) it.copy(folders = it.folders + entry, updatedAt = today) else it
                            }
                            disks = updated
                            repository.saveDisks(updated)
                            scope.launch {
                                if (settings.autoSyncSheets && settings.webhookUrl.trim().startsWith("https://script.google.com/")) {
                                    SheetsSyncService.syncAllDisks(updated, settings)
                                }
                                Toast.makeText(context, "Tersimpan ke ${targetDisk.name}", Toast.LENGTH_SHORT).show()
                                saving = false
                                onClose()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text(if (saving) "Menyimpan & Sync..." else "Simpan ke ${targetDisk.name}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = { onOpenInApp("SCAN", selectedDiskId, selectedParentId, "") },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                ) {
                    Text("Scan AI", fontSize = 12.sp, color = Emerald700, fontWeight = FontWeight.Medium)
                }
                TextButton(
                    onClick = { onOpenInApp("CATALOG", "", "", "") },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                ) {
                    Text("Buka HardiskQuu", fontSize = 12.sp, color = Slate700, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
