package com.zulhanpedia.hardiskquu.data

import android.content.Context
import com.zulhanpedia.hardiskquu.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class DiskRepository(private val context: Context) {
    private val dataFile = File(context.filesDir, "hardiskquu_disks.json")
    private val prefs = context.getSharedPreferences("hardiskquu_settings", Context.MODE_PRIVATE)

    private fun cleanSheetId(raw: String): String {
        val trimmed = raw.trim()
        return Regex("/spreadsheets/d/([a-zA-Z0-9_-]+)").find(trimmed)?.groupValues?.getOrNull(1) ?: trimmed
    }

    fun loadSettings(): AppSettings = AppSettings(
        spreadsheetName = prefs.getString("spreadsheetName", BuildConfig.DEFAULT_SPREADSHEET_NAME) ?: "HardiskQuu_Database",
        spreadsheetId = cleanSheetId(prefs.getString("spreadsheetId", BuildConfig.DEFAULT_SPREADSHEET_ID) ?: ""),
        webhookUrl = prefs.getString("webhookUrl", BuildConfig.DEFAULT_WEBHOOK_URL) ?: "",
        sheetNamePrefix = prefs.getString("sheetNamePrefix", "") ?: "",
        includeIndexSheet = prefs.getBoolean("includeIndexSheet", true),
        namingStyle = prefs.getString("namingStyle", "clean_title") ?: "clean_title",
        geminiApiKey = prefs.getString("geminiApiKey", "") ?: "",
        geminiModel = prefs.getString("geminiModel", "gemini-3.5-flash-lite") ?: "gemini-3.5-flash-lite",
        autoSyncSheets = prefs.getBoolean("autoSyncSheets", true),
        geminiCustomPrompt = prefs.getString(
            "geminiCustomPrompt",
            "Prioritaskan folder utama, abaikan folder sistem seperti \$RECYCLE.BIN."
        ) ?: ""
    )

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString("spreadsheetName", settings.spreadsheetName)
            .putString("spreadsheetId", cleanSheetId(settings.spreadsheetId))
            .putString("webhookUrl", settings.webhookUrl)
            .putString("sheetNamePrefix", settings.sheetNamePrefix)
            .putBoolean("includeIndexSheet", settings.includeIndexSheet)
            .putString("namingStyle", settings.namingStyle)
            .putString("geminiApiKey", settings.geminiApiKey.trim())
            .putString("geminiModel", settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" })
            .putBoolean("autoSyncSheets", settings.autoSyncSheets)
            .putString("geminiCustomPrompt", settings.geminiCustomPrompt)
            .apply()
    }

    fun loadAuthSession(): CloudAuthSession = CloudAuthSession(
        token = prefs.getString("authSessionToken", "") ?: "",
        username = prefs.getString("authUsername", "") ?: ""
    )

    fun saveAuthSession(session: CloudAuthSession) {
        prefs.edit()
            .putString("authSessionToken", session.token.trim())
            .putString("authUsername", session.username.trim())
            .putBoolean("skippedLogin", false)
            .apply()
    }

    fun clearAuthSession() {
        prefs.edit()
            .remove("authSessionToken")
            .remove("authUsername")
            .apply()
    }

    fun loadSkippedLogin(): Boolean = prefs.getBoolean("skippedLogin", false)

    fun saveSkippedLogin(skipped: Boolean) {
        prefs.edit().putBoolean("skippedLogin", skipped).apply()
    }

    fun loadLastSyncedAt(): String = prefs.getString("lastSyncedAt", "") ?: ""

    fun saveLastSyncedAt(value: String) {
        prefs.edit().putString("lastSyncedAt", value).apply()
    }

    fun loadFolderViewMode(): String = prefs.getString("folderViewMode", "tree") ?: "tree"

    fun saveFolderViewMode(mode: String) {
        prefs.edit().putString("folderViewMode", mode).apply()
    }

    fun loadDarkMode(): Boolean = prefs.getBoolean("darkMode", false)

    fun saveDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean("darkMode", enabled).apply()
    }

    fun loadRecentSearches(): List<String> {
        val raw = prefs.getString("recentSearches", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i -> arr.optString(i).trim() }.filter { it.isNotBlank() }.take(5)
        }.getOrDefault(emptyList())
    }

    fun saveRecentSearches(list: List<String>) {
        val arr = JSONArray()
        list.map { it.trim() }.filter { it.length >= 2 }.distinctBy { it.lowercase() }.take(5).forEach { arr.put(it) }
        prefs.edit().putString("recentSearches", arr.toString()).apply()
    }

    fun loadPendingDeletedSheets(): List<String> {
        val raw = prefs.getString("pendingDeletedSheets", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i -> arr.optString(i).trim() }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun savePendingDeletedSheets(list: List<String>) {
        val arr = JSONArray()
        list.map { it.trim() }.filter { it.isNotBlank() }.distinct().forEach { arr.put(it) }
        prefs.edit().putString("pendingDeletedSheets", arr.toString()).apply()
    }

    fun exportDisksJson(): String {
        return if (dataFile.exists()) dataFile.readText() else "[]"
    }

    fun importDisksJson(raw: String): Result<List<HardDisk>> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.startsWith("[")) { "Format JSON tidak valid. Harus diawali tanda '['." }
        val arr = JSONArray(trimmed)
        val parsed = parseDisks(arr.toString())
        require(parsed.isNotEmpty() || arr.length() == 0) { "Data JSON kosong atau tidak dapat dibaca." }
        parsed
    }

    fun loadDisks(): List<HardDisk> {
        val raw = if (dataFile.exists()) {
            dataFile.readText()
        } else {
            runCatching {
                context.assets.open("initial_disks.json").bufferedReader().use { it.readText() }
            }.getOrDefault("[]")
        }
        return parseDisks(raw)
    }

    fun saveDisks(disks: List<HardDisk>) {
        val arr = JSONArray()
        disks.forEach { d ->
            val obj = JSONObject()
                .put("id", d.id)
                .put("name", d.name)
                .put("sheetName", d.sheetName)
                .put("brand", d.brand)
                .put("capacity", d.capacity)
                .put("physicalLocation", d.physicalLocation)
                .put("connectionType", d.connectionType)
                .put("notes", d.notes)
                .put("drivePhotoUri", d.drivePhotoUri)
                .put("screenshotUri", d.screenshotUri)
                .put("updatedAt", d.updatedAt)
            val fArr = JSONArray()
            d.folders.forEach { f ->
                fArr.put(
                    JSONObject()
                        .put("id", f.id)
                        .put("name", f.name)
                        .put("rawName", f.rawName)
                        .put("category", f.category)
                        .put("sizeText", f.sizeText)
                        .put("itemNote", f.itemNote)
                        .put("addedVia", f.addedVia)
                        .put("addedAt", f.addedAt)
                        .put("parentId", f.parentId)
                )
            }
            obj.put("folders", fArr)
            arr.put(obj)
        }
        dataFile.writeText(arr.toString())
        com.zulhanpedia.hardiskquu.widget.HardiskQuuWidget.refreshAll(context)
    }

    private fun parseDisks(raw: String): List<HardDisk> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            val fArr = obj.optJSONArray("folders") ?: JSONArray()
            val folders = List(fArr.length()) { j ->
                val f = fArr.getJSONObject(j)
                FolderEntry(
                    id = f.optString("id", "f-$i-$j"),
                    name = f.optString("name"),
                    rawName = f.optString("rawName", f.optString("name")),
                    category = f.optString("category", "Lainnya"),
                    sizeText = f.optString("sizeText"),
                    itemNote = f.optString("itemNote"),
                    addedVia = f.optString("addedVia", "manual"),
                    addedAt = f.optString("addedAt"),
                    parentId = f.optString("parentId", "")
                )
            }
            HardDisk(
                id = obj.optString("id", "hdd-$i"),
                name = obj.optString("name"),
                sheetName = obj.optString("sheetName", obj.optString("name")),
                brand = obj.optString("brand"),
                capacity = obj.optString("capacity"),
                physicalLocation = obj.optString("physicalLocation"),
                connectionType = obj.optString("connectionType", "USB 3.0"),
                notes = obj.optString("notes"),
                drivePhotoUri = obj.optString("drivePhotoUri"),
                screenshotUri = obj.optString("screenshotUri"),
                updatedAt = obj.optString("updatedAt"),
                folders = folders
            )
        }
    }.getOrDefault(emptyList())
}
