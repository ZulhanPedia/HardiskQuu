package com.zulhanpedia.hardiskquu.data

import org.json.JSONObject
import java.util.UUID

data class FolderEntry(
    val id: String,
    val name: String,
    val rawName: String = name,
    val category: String = "Lainnya",
    val sizeText: String = "",
    val itemNote: String = "",
    val addedVia: String = "manual",
    val addedAt: String = "",
    val parentId: String = ""
)

private const val PATH_KEY_SEP = "\u001F"
private val ROOT_PATH_MARKERS = setOf("utama", "root", ".")

fun normalizeFolderPathSegments(rawPath: String?): List<String> {
    if (rawPath.isNullOrBlank()) return emptyList()
    val parts = rawPath
        .replace('\\', '/')
        .split('/')
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .toMutableList()
    while (parts.isNotEmpty() && parts.first().lowercase() in ROOT_PATH_MARKERS) {
        parts.removeAt(0)
    }
    return parts
}

private fun makeFolderPathKey(segments: List<String>): String =
    segments.joinToString(PATH_KEY_SEP) { it.trim().lowercase() }

fun reconstructNestedFoldersFromJson(
    rawItems: List<JSONObject>,
    defaultAddedVia: String = "sheets_pull"
): List<FolderEntry> {
    data class ParsedRow(
        val id: String,
        val name: String,
        val parentSegments: List<String>,
        val fullSegments: List<String>,
        val obj: JSONObject
    )

    val pathToId = mutableMapOf<String, String>()
    val parsedRows = mutableListOf<ParsedRow>()

    for (obj in rawItems) {
        val rawName = obj.optString("name").trim()
        if (rawName.isBlank()) continue
        val parentSegments = normalizeFolderPathSegments(obj.optString("parentPath"))
        val fullSegments: List<String>
        val displayName: String
        if (parentSegments.isEmpty() && (rawName.contains(" / ") || rawName.contains('\\'))) {
            val splitName = normalizeFolderPathSegments(rawName)
            if (splitName.size > 1) {
                fullSegments = splitName
                displayName = splitName.last()
            } else {
                fullSegments = listOf(rawName)
                displayName = rawName
            }
        } else {
            fullSegments = parentSegments + rawName
            displayName = rawName
        }

        val effectiveParentSegs = fullSegments.dropLast(1)
        val key = makeFolderPathKey(fullSegments)
        val fid = "f-${UUID.randomUUID()}"
        if (key !in pathToId) {
            pathToId[key] = fid
        }
        parsedRows.add(ParsedRow(fid, displayName, effectiveParentSegs, fullSegments, obj))
    }

    val autoParents = mutableListOf<FolderEntry>()

    fun ensureParentId(segments: List<String>): String {
        if (segments.isEmpty()) return ""
        val key = makeFolderPathKey(segments)
        val existing = pathToId[key]
        if (!existing.isNullOrBlank()) return existing

        val grandParentId = ensureParentId(segments.dropLast(1))
        val parentName = segments.last()
        val syntheticId = "f-auto-${UUID.randomUUID()}"
        pathToId[key] = syntheticId
        autoParents.add(
            FolderEntry(
                id = syntheticId,
                name = parentName,
                rawName = parentName,
                category = "Lainnya",
                addedVia = "auto_parent",
                parentId = grandParentId
            )
        )
        return syntheticId
    }

    val realEntries = parsedRows.map { row ->
        val parentId = ensureParentId(row.parentSegments)
        val obj = row.obj
        FolderEntry(
            id = row.id,
            name = row.name,
            rawName = obj.optString("rawName", row.name).ifBlank { row.name },
            category = obj.optString("category", "Lainnya").ifBlank { "Lainnya" },
            sizeText = obj.optString("sizeText"),
            itemNote = obj.optString("itemNote"),
            addedVia = obj.optString("addedVia", defaultAddedVia).ifBlank { defaultAddedVia },
            addedAt = obj.optString("addedAt"),
            parentId = parentId
        )
    }

    return autoParents + realEntries
}

fun buildFolderPath(folders: List<FolderEntry>, folderId: String): String {
    if (folderId.isBlank()) return ""
    val byId = folders.associateBy { it.id }
    val parts = mutableListOf<String>()
    var cur: String? = folderId
    val seen = mutableSetOf<String>()
    while (!cur.isNullOrBlank() && seen.add(cur)) {
        val f = byId[cur] ?: break
        parts.add(f.name)
        cur = f.parentId
    }
    return parts.reversed().joinToString(" / ")
}

data class HardDisk(
    val id: String,
    val name: String,
    val sheetName: String,
    val brand: String = "",
    val capacity: String = "",
    val physicalLocation: String = "",
    val connectionType: String = "USB 3.0",
    val notes: String = "",
    val drivePhotoUri: String = "",
    val screenshotUri: String = "",
    val updatedAt: String = "",
    val folders: List<FolderEntry> = emptyList()
)

data class AppSettings(
    val spreadsheetName: String = "HardiskQuu_Database",
    val spreadsheetId: String = "",
    val webhookUrl: String = "",
    val sheetNamePrefix: String = "",
    val includeIndexSheet: Boolean = true,
    val namingStyle: String = "clean_title",
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-3.5-flash-lite",
    val autoSyncSheets: Boolean = true,
    val geminiCustomPrompt: String = "Prioritaskan folder utama, abaikan folder sistem seperti \$RECYCLE.BIN."
)

data class ScanResult(
    val detectedDriveName: String = "",
    val detectedBrand: String = "",
    val detectedCapacity: String = "",
    val summary: String = "",
    val folders: List<FolderEntry> = emptyList()
)
