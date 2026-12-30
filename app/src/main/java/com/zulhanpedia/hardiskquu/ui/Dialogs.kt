package com.zulhanpedia.hardiskquu.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zulhanpedia.hardiskquu.data.FolderEntry
import com.zulhanpedia.hardiskquu.data.HardDisk
import com.zulhanpedia.hardiskquu.data.buildFolderPath

internal val DefaultCategories = listOf(
    "Film", "Foto", "Video", "Kerja", "Game", "Backup", "Software", "Musik", "Dokumen", "Lainnya"
)

internal fun collectDescendantIds(folders: List<FolderEntry>, rootId: String): Set<String> {
    val result = mutableSetOf(rootId)
    var added = true
    while (added) {
        added = false
        folders.forEach { f ->
            if (f.parentId in result && result.add(f.id)) {
                added = true
            }
        }
    }
    return result
}

internal fun extractSpreadsheetId(raw: String): String {
    val trimmed = raw.trim()
    val match = Regex("/spreadsheets/d/([a-zA-Z0-9_-]+)").find(trimmed)
    return match?.groupValues?.getOrNull(1) ?: trimmed
}

internal fun parseSizeToMb(sizeText: String): Double {
    val cleaned = sizeText.trim().uppercase().replace(",", ".")
    val match = Regex("([0-9]+(?:\\.[0-9]+)?)\\s*(TB|GB|MB|KB|B)?").find(cleaned) ?: return -1.0
    val num = match.groupValues[1].toDoubleOrNull() ?: return -1.0
    return when (match.groupValues[2]) {
        "TB" -> num * 1024.0 * 1024.0
        "GB" -> num * 1024.0
        "MB" -> num
        "KB" -> num / 1024.0
        "B" -> num / (1024.0 * 1024.0)
        else -> num * 1024.0
    }
}

internal fun formatDiskShareText(disk: HardDisk): String {
    val sb = StringBuilder()
    sb.appendLine("Hardisk: ${disk.name}")
    val meta = listOf(disk.brand, disk.capacity, disk.physicalLocation).filter { it.isNotBlank() }
    if (meta.isNotEmpty()) sb.appendLine(meta.joinToString(" · "))
    sb.appendLine("Total folder: ${disk.folders.size}")
    if (disk.notes.isNotBlank()) sb.appendLine("Catatan: ${disk.notes}")
    sb.appendLine()
    val sorted = disk.folders.sortedBy { buildFolderPath(disk.folders, it.id).lowercase() }
    sorted.forEach { f ->
        val path = buildFolderPath(disk.folders, f.id)
        val sizePart = if (f.sizeText.isNotBlank()) " (${f.sizeText})" else ""
        val catPart = if (f.category.isNotBlank() && f.category != "Lainnya") " [${f.category}]" else ""
        sb.appendLine("- $path$sizePart$catPart")
    }
    return sb.toString().trim()
}

internal fun formatAllDisksShareText(disks: List<HardDisk>): String {
    val totalFolders = disks.sumOf { it.folders.size }
    val sb = StringBuilder()
    sb.appendLine("Ringkasan HardiskQuu")
    sb.appendLine("${disks.size} hardisk · $totalFolders folder tercatat")
    sb.appendLine()
    disks.forEach { d ->
        sb.appendLine(formatDiskShareText(d))
        sb.appendLine("--------------------")
    }
    return sb.toString().trim()
}

@Composable
internal fun AddEditDiskDialog(
    editing: HardDisk?,
    onDismiss: () -> Unit,
    onSave: (name: String, sheetName: String, brand: String, capacity: String, location: String, notes: String) -> Unit
) {
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var sheetName by remember { mutableStateOf(editing?.sheetName ?: "") }
    var brand by remember { mutableStateOf(editing?.brand ?: "") }
    var capacity by remember { mutableStateOf(editing?.capacity ?: "") }
    var location by remember { mutableStateOf(editing?.physicalLocation ?: "") }
    var notes by remember { mutableStateOf(editing?.notes ?: "") }

    AlertDialog(
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (editing == null) "Tambah Sheet Hardisk" else "Edit Info Hardisk",
                fontWeight = FontWeight.Bold,
                color = Slate900
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Hardisk *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sheetName,
                    onValueChange = { sheetName = it },
                    label = { Text("Nama Tab Sheet (opsional)") },
                    placeholder = { Text("Otomatis dari nama hardisk", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Merek") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = capacity,
                        onValueChange = { capacity = it },
                        label = { Text("Kapasitas") },
                        placeholder = { Text("1TB", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Lokasi Fisik") },
                    placeholder = { Text("Laci meja / rak buku", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (opsional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), sheetName.trim(), brand.trim(), capacity.trim(), location.trim(), notes.trim())
                    }
                }
            ) { Text("Simpan", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = Slate500) } }
    )
}

@Composable
internal fun EditFolderDialog(
    folder: FolderEntry,
    allFolders: List<FolderEntry>,
    onDismiss: () -> Unit,
    onSave: (name: String, category: String, sizeText: String, itemNote: String, newParentId: String) -> Unit
) {
    var name by remember { mutableStateOf(folder.name) }
    var category by remember { mutableStateOf(folder.category.ifBlank { "Lainnya" }) }
    var sizeText by remember { mutableStateOf(folder.sizeText) }
    var itemNote by remember { mutableStateOf(folder.itemNote) }
    var selectedParentId by remember { mutableStateOf(folder.parentId) }

    val blockedIds = remember(allFolders, folder.id) { collectDescendantIds(allFolders, folder.id) }
    val moveTargets = remember(allFolders, blockedIds) {
        allFolders.filter { it.id !in blockedIds }
            .sortedBy { buildFolderPath(allFolders, it.id).lowercase() }
    }

    AlertDialog(
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        onDismissRequest = onDismiss,
        title = { Text("Edit / Pindah Folder", fontWeight = FontWeight.Bold, color = Slate900) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Folder *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sizeText,
                    onValueChange = { sizeText = it },
                    label = { Text("Ukuran (opsional)") },
                    placeholder = { Text("Contoh: 24.5 GB", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Kategori:", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Slate700)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    DefaultCategories.forEach { cat ->
                        val selected = category == cat
                        FilterChip(
                            selected = selected,
                            onClick = { category = cat },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFECFDF5),
                                selectedLabelColor = Emerald700
                            ),
                            label = { Text(cat, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = itemNote,
                    onValueChange = { itemNote = it },
                    label = { Text("Catatan isi (opsional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = BorderColor, modifier = Modifier.padding(vertical = 2.dp))
                Text("Lokasi Folder (Pindahkan):", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Slate700)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = selectedParentId.isBlank(),
                        onClick = { selectedParentId = "" },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFECFDF5),
                            selectedLabelColor = Emerald700
                        ),
                        label = { Text("Folder Utama (Root)", fontSize = 11.sp) }
                    )
                    moveTargets.forEach { target ->
                        val path = buildFolderPath(allFolders, target.id).ifBlank { target.name }
                        FilterChip(
                            selected = selectedParentId == target.id,
                            onClick = { selectedParentId = target.id },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFECFDF5),
                                selectedLabelColor = Emerald700
                            ),
                            label = { Text(path, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), category.trim().ifBlank { "Lainnya" }, sizeText.trim(), itemNote.trim(), selectedParentId)
                    }
                }
            ) { Text("Simpan", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = Slate500) } }
    )
}

@Composable
internal fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "Hapus",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        onDismissRequest = onDismiss,
        icon = {
            Icon(AppIcons.DeleteOutline, contentDescription = null, tint = Color(0xFFDC2626))
        },
        title = { Text(title, fontWeight = FontWeight.Bold, color = Slate900) },
        text = { Text(message, fontSize = 13.sp, color = Slate700) },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                onClick = onConfirm
            ) { Text(confirmLabel, color = Color.White, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = Slate500) }
        }
    )
}

@Composable
internal fun ImagePreviewDialog(
    title: String,
    uri: String,
    onDismiss: () -> Unit,
    onReplace: () -> Unit,
    onRemove: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Slate900)
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(AppIcons.Close, contentDescription = "Tutup", tint = Slate700)
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 220.dp, max = 460.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0F172A))
            ) {
                LocalUriImage(
                    uri = uri,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    maxDim = 1024,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        onRemove()
                        onDismiss()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(AppIcons.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hapus", fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        onDismiss()
                        onReplace()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(AppIcons.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ganti Foto", fontSize = 12.sp)
                }
            }
        }
    }
}
