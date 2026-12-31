package com.zulhanpedia.hardiskquu.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.util.ArrayDeque
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class DirectScanFolder(
    val id: String,
    val name: String,
    val parentId: String,
    val parentPath: String,
    val depth: Int
)

data class DirectScanResult(
    val rootName: String,
    val folders: List<DirectScanFolder>,
    val elapsedMs: Long,
    val truncated: Boolean,
    val aborted: Boolean
)

data class DiskSimilarityMatch(
    val disk: HardDisk,
    val matchedCount: Int,
    val existingCount: Int,
    val scannedCount: Int,
    val overlapPercent: Int,
    val jaccardPercent: Int
)

data class RescanDiff(
    val addedCount: Int,
    val keptCount: Int,
    val removedCount: Int,
    val existingCount: Int,
    val removedFolders: List<FolderEntry>
)

internal object DirectFolderScanner {
    const val MAX_FOLDERS = 2000

    private val SYSTEM_NAMES = setOf(
        "\$recycle.bin",
        "system volume information",
        ".trashes",
        ".spotlight-v100",
        ".fseventsd",
        ".temporaryitems",
        ".thumbnails",
        "lost.dir",
        "android"
    )

    fun folderKey(parentPath: String, name: String): String =
        "${parentPath.trim().lowercase(Locale.ROOT)}|${name.trim().lowercase(Locale.ROOT)}"

    private fun extractRootName(context: Context, treeUri: Uri, rootDocId: String): String {
        val docUri = runCatching { DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId) }.getOrNull()
        if (docUri != null) {
            runCatching {
                context.contentResolver.query(
                    docUri,
                    arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val name = cursor.getString(0)?.trim().orEmpty()
                        if (name.isNotBlank() && !name.equals("primary", ignoreCase = true)) {
                            return name
                        }
                    }
                }
            }
        }
        val afterColon = rootDocId.substringAfter(':', rootDocId).trim('/')
        val candidate = afterColon.substringAfterLast('/').trim()
        if (candidate.isNotBlank()) return candidate
        return "Hardisk USB"
    }

    private data class QueueNode(
        val docId: String,
        val parentFolderId: String,
        val parentPath: String,
        val depth: Int
    )

    fun scanTree(
        context: Context,
        treeUri: Uri,
        maxDepth: Int,
        skipSystemFolders: Boolean,
        cancelled: AtomicBoolean,
        onProgress: (count: Int, currentPath: String) -> Unit
    ): DirectScanResult {
        val startMs = System.currentTimeMillis()
        val resolver = context.contentResolver
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootName = extractRootName(context, treeUri, rootDocId)

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )

        val results = mutableListOf<DirectScanFolder>()
        val queue = ArrayDeque<QueueNode>()
        queue.add(QueueNode(docId = rootDocId, parentFolderId = "", parentPath = "", depth = 1))

        var truncated = false
        var aborted = false
        var lastEmitMs = 0L

        while (queue.isNotEmpty()) {
            if (cancelled.get()) {
                aborted = true
                break
            }
            if (results.size >= MAX_FOLDERS) {
                truncated = true
                break
            }

            val node = queue.removeFirst()
            val childrenUri = runCatching {
                DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, node.docId)
            }.getOrNull() ?: continue

            val childDirs = mutableListOf<Pair<String, String>>()
            runCatching {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    while (cursor.moveToNext()) {
                        if (cancelled.get()) {
                            aborted = true
                            break
                        }
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                        if (mime != DocumentsContract.Document.MIME_TYPE_DIR) continue
                        val childId = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                        if (childId.isBlank() || name.isBlank()) continue
                        if (skipSystemFolders) {
                            val low = name.lowercase(Locale.ROOT)
                            if (low.startsWith(".") || low in SYSTEM_NAMES) continue
                        }
                        childDirs.add(childId to name)
                    }
                }
            }

            childDirs.sortBy { it.second.lowercase(Locale.ROOT) }
            for ((childDocId, childName) in childDirs) {
                if (results.size >= MAX_FOLDERS) {
                    truncated = true
                    break
                }
                val newId = "f-${UUID.randomUUID()}"
                results.add(
                    DirectScanFolder(
                        id = newId,
                        name = childName,
                        parentId = node.parentFolderId,
                        parentPath = node.parentPath,
                        depth = node.depth
                    )
                )
                val fullPath = if (node.parentPath.isBlank()) childName else "${node.parentPath}/$childName"
                val now = System.currentTimeMillis()
                if (now - lastEmitMs >= 120L || results.size <= 5) {
                    lastEmitMs = now
                    onProgress(results.size, fullPath)
                }
                val canDescend = maxDepth == 0 || node.depth < maxDepth
                if (canDescend) {
                    queue.add(
                        QueueNode(
                            docId = childDocId,
                            parentFolderId = newId,
                            parentPath = fullPath,
                            depth = node.depth + 1
                        )
                    )
                }
            }
        }

        val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        onProgress(results.size, "")
        return DirectScanResult(
            rootName = rootName,
            folders = results,
            elapsedMs = elapsed,
            truncated = truncated,
            aborted = aborted
        )
    }

    fun buildParentPathsById(folders: List<FolderEntry>): Map<String, String> {
        val byId = folders.associateBy { it.id }
        val cache = mutableMapOf<String, String>()
        fun resolve(parentId: String, depth: Int): String {
            if (parentId.isBlank() || depth > 24) return ""
            cache[parentId]?.let { return it }
            val node = byId[parentId] ?: return ""
            val up = resolve(node.parentId, depth + 1)
            val full = if (up.isBlank()) node.name.trim() else "$up/${node.name.trim()}"
            cache[parentId] = full
            return full
        }
        val out = mutableMapOf<String, String>()
        for (f in folders) {
            out[f.id] = resolve(f.parentId, 0)
        }
        return out
    }

    fun computeSimilarity(
        scanned: List<DirectScanFolder>,
        disks: List<HardDisk>
    ): List<DiskSimilarityMatch> {
        val scannedKeys = scanned
            .filter { it.name.isNotBlank() }
            .map { folderKey(it.parentPath, it.name) }
            .toSet()
        val scannedCount = scannedKeys.size
        if (scannedCount == 0 || disks.isEmpty()) return emptyList()

        val matches = mutableListOf<DiskSimilarityMatch>()
        for (disk in disks) {
            val realExisting = disk.folders.filter { it.addedVia != "auto_parent" && it.name.isNotBlank() }
            if (realExisting.isEmpty()) continue
            val pathById = buildParentPathsById(disk.folders)
            val existingKeys = realExisting.map { folderKey(pathById[it.id].orEmpty(), it.name) }.toSet()
            val existingCount = existingKeys.size
            if (existingCount == 0) continue

            var matched = 0
            for (k in scannedKeys) {
                if (k in existingKeys) matched += 1
            }
            val unionCount = existingCount + scannedCount - matched
            val overlapPct = ((matched.toDouble() / existingCount.toDouble()) * 100.0).toInt()
            val jaccardPct = if (unionCount > 0) ((matched.toDouble() / unionCount.toDouble()) * 100.0).toInt() else 0
            matches.add(
                DiskSimilarityMatch(
                    disk = disk,
                    matchedCount = matched,
                    existingCount = existingCount,
                    scannedCount = scannedCount,
                    overlapPercent = overlapPct,
                    jaccardPercent = jaccardPct
                )
            )
        }

        return matches.sortedWith(
            compareByDescending<DiskSimilarityMatch> { it.jaccardPercent }
                .thenByDescending { it.overlapPercent }
                .thenByDescending { it.matchedCount }
        )
    }

    fun computeDiff(
        existingFolders: List<FolderEntry>,
        scanned: List<DirectScanFolder>
    ): RescanDiff {
        val realExisting = existingFolders.filter { it.addedVia != "auto_parent" && it.name.isNotBlank() }
        val pathById = buildParentPathsById(existingFolders)
        val existingKeys = realExisting.map { folderKey(pathById[it.id].orEmpty(), it.name) }.toSet()
        val scannedKeys = scanned.filter { it.name.isNotBlank() }.map { folderKey(it.parentPath, it.name) }.toSet()

        var kept = 0
        var added = 0
        for (k in scannedKeys) {
            if (k in existingKeys) kept += 1 else added += 1
        }
        val removed = realExisting.filter { folderKey(pathById[it.id].orEmpty(), it.name) !in scannedKeys }
        return RescanDiff(
            addedCount = added,
            keptCount = kept,
            removedCount = removed.size,
            existingCount = realExisting.size,
            removedFolders = removed
        )
    }

    fun toNewEntries(scanned: List<DirectScanFolder>, today: String): List<FolderEntry> {
        val validIds = scanned.map { it.id }.toSet()
        return scanned.map { sf ->
            FolderEntry(
                id = sf.id,
                name = sf.name.trim(),
                rawName = sf.name.trim(),
                category = "Lainnya",
                addedVia = "direct_read",
                addedAt = today,
                parentId = if (sf.parentId in validIds) sf.parentId else ""
            )
        }
    }

    /**
     * Merges a fresh direct scan into an existing disk in RESCAN mode:
     * - Replaces folder tree with scanned truth (removing folders gone from disk)
     * - Preserves existing folder id, category, sizeText, itemNote, and addedAt for unchanged folders
     */
    fun mergeRescan(
        existingFolders: List<FolderEntry>,
        scanned: List<DirectScanFolder>,
        today: String
    ): Pair<List<FolderEntry>, Triple<Int, Int, Int>> {
        val realExisting = existingFolders.filter { it.addedVia != "auto_parent" && it.name.isNotBlank() }
        val pathById = buildParentPathsById(existingFolders)
        val existingByKey = mutableMapOf<String, FolderEntry>()
        for (ef in realExisting) {
            existingByKey[folderKey(pathById[ef.id].orEmpty(), ef.name)] = ef
        }

        val scanIdToFinalId = mutableMapOf<String, String>()
        val seenKeys = mutableSetOf<String>()
        val ordered = mutableListOf<Pair<DirectScanFolder, FolderEntry?>>()
        var added = 0
        var kept = 0

        for (sf in scanned) {
            val clean = sf.name.trim()
            if (clean.isBlank()) continue
            val key = folderKey(sf.parentPath, clean)
            if (!seenKeys.add(key)) continue
            val prev = existingByKey[key]
            val finalId = prev?.id ?: sf.id
            scanIdToFinalId[sf.id] = finalId
            if (prev != null) kept += 1 else added += 1
            ordered.add(sf to prev)
        }

        val merged = ordered.map { (sf, prev) ->
            val finalParentId = scanIdToFinalId[sf.parentId].orEmpty()
            if (prev != null) {
                prev.copy(
                    name = sf.name.trim(),
                    parentId = finalParentId
                )
            } else {
                FolderEntry(
                    id = sf.id,
                    name = sf.name.trim(),
                    rawName = sf.name.trim(),
                    category = "Lainnya",
                    addedVia = "direct_read",
                    addedAt = today,
                    parentId = finalParentId
                )
            }
        }

        val removed = realExisting.count { folderKey(pathById[it.id].orEmpty(), it.name) !in seenKeys }
        return merged to Triple(added, kept, removed)
    }

    /**
     * Appends only NEW folders (deduped by parentPath + name) while preserving parent links.
     */
    fun mergeAppend(
        existingFolders: List<FolderEntry>,
        scanned: List<DirectScanFolder>,
        today: String
    ): Pair<List<FolderEntry>, Pair<Int, Int>> {
        val pathById = buildParentPathsById(existingFolders)
        val keyToId = mutableMapOf<String, String>()
        for (ef in existingFolders) {
            if (ef.name.isNotBlank()) {
                keyToId[folderKey(pathById[ef.id].orEmpty(), ef.name)] = ef.id
            }
        }

        val scanIdToFinalId = mutableMapOf<String, String>()
        val addedList = mutableListOf<FolderEntry>()
        var skipped = 0

        for (sf in scanned) {
            val clean = sf.name.trim()
            if (clean.isBlank()) continue
            val key = folderKey(sf.parentPath, clean)
            val existingId = keyToId[key]
            if (existingId != null) {
                scanIdToFinalId[sf.id] = existingId
                skipped += 1
            } else {
                val finalParentId = scanIdToFinalId[sf.parentId].orEmpty()
                val entry = FolderEntry(
                    id = sf.id,
                    name = clean,
                    rawName = clean,
                    category = "Lainnya",
                    addedVia = "direct_read",
                    addedAt = today,
                    parentId = finalParentId
                )
                keyToId[key] = entry.id
                scanIdToFinalId[sf.id] = entry.id
                addedList.add(entry)
            }
        }

        return (existingFolders + addedList) to (addedList.size to skipped)
    }
}
