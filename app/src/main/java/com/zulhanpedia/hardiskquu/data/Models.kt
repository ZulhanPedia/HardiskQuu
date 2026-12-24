package com.zulhanpedia.hardiskquu.data

data class FolderEntry(
    val id: String,
    val name: String,
    val rawName: String = name,
    val category: String = "Lainnya",
    val sizeText: String = "",
    val itemNote: String = "",
    val addedVia: String = "manual",
    val addedAt: String = ""
)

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
