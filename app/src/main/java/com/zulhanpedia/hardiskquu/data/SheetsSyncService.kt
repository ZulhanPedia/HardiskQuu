package com.zulhanpedia.hardiskquu.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

object SheetsSyncService {
    suspend fun syncAllDisks(
        disks: List<HardDisk>,
        settings: AppSettings,
        sessionToken: String = "",
        deletedSheetNames: List<String> = emptyList()
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val webhook = settings.webhookUrl.trim()
            require(webhook.startsWith("https://script.google.com/")) {
                "Isi URL Web App Google Apps Script di Pengaturan Spreadsheet."
            }

            val cleanSheetId = Regex("/spreadsheets/d/([a-zA-Z0-9_-]+)")
                .find(settings.spreadsheetId.trim())?.groupValues?.getOrNull(1)
                ?: settings.spreadsheetId.trim()

            val payload = JSONObject()
                .put("app", "HardiskQuu")
                .put("spreadsheetName", settings.spreadsheetName)
                .put("spreadsheetId", cleanSheetId)
                .put("includeIndexSheet", settings.includeIndexSheet)
            val cleanPrefix = settings.sheetNamePrefix.trim().trimEnd('_')
            if (deletedSheetNames.isNotEmpty()) {
                val delArr = JSONArray()
                val expandedDeletes = linkedSetOf<String>()
                deletedSheetNames.forEach { rawDel ->
                    val trimmed = rawDel.trim()
                    if (trimmed.isNotBlank()) {
                        expandedDeletes.add(trimmed)
                        val base = trimmed.trimStart('_')
                        if (cleanPrefix.isNotBlank() && !base.startsWith("${cleanPrefix}_")) {
                            expandedDeletes.add("${cleanPrefix}_$base")
                        }
                    }
                }
                expandedDeletes.forEach { delArr.put(it) }
                payload.put("deletedSheetNames", delArr)
            }
            if (sessionToken.isNotBlank()) {
                payload.put("sessionToken", sessionToken)
            }

            val disksArr = JSONArray()
            disks.forEach { d ->
                val fArr = JSONArray()
                d.folders.forEach { f ->
                    val parentPath = buildFolderPath(d.folders, f.parentId)
                    fArr.put(
                        JSONObject()
                            .put("name", f.name)
                            .put("rawName", f.rawName)
                            .put("category", f.category)
                            .put("sizeText", f.sizeText)
                            .put("itemNote", f.itemNote)
                            .put("addedVia", f.addedVia)
                            .put("addedAt", f.addedAt)
                            .put("parentPath", parentPath)
                    )
                }
                val cleanBase = d.sheetName.trim().trimStart('_')
                val fullSheetName = if (cleanPrefix.isNotBlank()) "${cleanPrefix}_$cleanBase" else cleanBase
                disksArr.put(
                    JSONObject()
                        .put("name", d.name)
                        .put("sheetName", fullSheetName)
                        .put("brand", d.brand)
                        .put("capacity", d.capacity)
                        .put("physicalLocation", d.physicalLocation)
                        .put("connectionType", d.connectionType)
                        .put("notes", d.notes)
                        .put("hasDrivePhoto", d.drivePhotoUri.isNotBlank())
                        .put("hasScreenshot", d.screenshotUri.isNotBlank())
                        .put("updatedAt", d.updatedAt)
                        .put("folders", fArr)
                )
            }
            payload.put("disks", disksArr)

            val conn = (URL(webhook).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = false
                connectTimeout = 20000
                readTimeout = 30000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                doOutput = true
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

            var code = conn.responseCode
            var responseBody = ""
            if (code in listOf(301, 302, 303, 307, 308)) {
                val redirectUrl = conn.getHeaderField("Location")
                conn.disconnect()
                if (!redirectUrl.isNullOrBlank()) {
                    val getConn = (URL(redirectUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        instanceFollowRedirects = true
                        connectTimeout = 20000
                        readTimeout = 30000
                    }
                    code = getConn.responseCode
                    val stream = if (code in 200..299) getConn.inputStream else (getConn.errorStream ?: getConn.inputStream)
                    responseBody = stream?.bufferedReader()?.use { it.readText() } ?: ""
                    getConn.disconnect()
                }
            } else {
                val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
                responseBody = stream?.bufferedReader()?.use { it.readText() } ?: ""
                conn.disconnect()
            }

            if (code !in 200..299) {
                error("Google Sheets menolak (HTTP $code). Pastikan Web App di-deploy dengan akses Anyone.")
            }

            val trimmed = responseBody.trim()
            if (trimmed.startsWith("{")) {
                val json = JSONObject(trimmed)
                if (json.has("ok") && !json.optBoolean("ok", false)) {
                    error(json.optString("error", "Apps Script mengembalikan error."))
                }
            } else if (trimmed.contains("<!DOCTYPE", ignoreCase = true) || trimmed.contains("<html", ignoreCase = true)) {
                error("Apps Script belum diatur ke akses 'Siapa saja (Anyone)'. Deploy ulang Web App Anda.")
            }

            "Tersinkron ${disks.size} sheet ke Google Sheets."
        }
    }

    suspend fun pullAllDisks(
        settings: AppSettings,
        sessionToken: String = ""
    ): Result<List<HardDisk>> = withContext(Dispatchers.IO) {
        runCatching {
            val webhook = settings.webhookUrl.trim()
            require(webhook.startsWith("https://script.google.com/")) {
                "Isi URL Web App Google Apps Script terlebih dahulu."
            }
            val cleanSheetId = Regex("/spreadsheets/d/([a-zA-Z0-9_-]+)")
                .find(settings.spreadsheetId.trim())?.groupValues?.getOrNull(1)
                ?: settings.spreadsheetId.trim()
            val sep = if (webhook.contains("?")) "&" else "?"
            val idParam = if (cleanSheetId.isNotBlank()) {
                "&spreadsheetId=" + URLEncoder.encode(cleanSheetId, "UTF-8")
            } else ""
            val tokenParam = if (sessionToken.isNotBlank()) {
                "&sessionToken=" + URLEncoder.encode(sessionToken.trim(), "UTF-8")
            } else ""
            val targetUrl = "$webhook${sep}action=export$idParam$tokenParam&_t=${System.currentTimeMillis()}"

            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("Pragma", "no-cache")
                connectTimeout = 20000
                readTimeout = 30000
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            conn.disconnect()

            if (code !in 200..299) {
                error("Gagal mengambil data (HTTP $code). Pastikan Web App di-deploy ulang dengan akses Anyone.")
            }
            val trimmed = body.trim()
            if (trimmed.contains("<!DOCTYPE", ignoreCase = true) || trimmed.contains("<html", ignoreCase = true)) {
                error("Apps Script belum diatur ke akses 'Siapa saja (Anyone)'. Deploy ulang Web App Anda.")
            }
            val json = JSONObject(trimmed)
            if (!json.optBoolean("ok", false)) {
                error(json.optString("error", "Apps Script mengembalikan error saat mengambil data."))
            }
            val disksArr = json.optJSONArray("disks") ?: error("Apps Script versi lama belum mendukung fitur Ambil Data. Perbarui Code.gs & Deploy New version.")
            val prefixTrim = settings.sheetNamePrefix.trim().trimEnd('_')

            List(disksArr.length()) { i ->
                val d = disksArr.getJSONObject(i)
                val rawSheet = d.optString("sheetName", d.optString("name"))
                val cleanSheet = if (prefixTrim.isNotBlank() && rawSheet.startsWith("${prefixTrim}_")) {
                    rawSheet.removePrefix("${prefixTrim}_")
                } else rawSheet
                val fArr = d.optJSONArray("folders") ?: JSONArray()

                val rawItems = List(fArr.length()) { j -> fArr.getJSONObject(j) }
                val pathToId = mutableMapOf<String, String>()
                val generated = rawItems.mapIndexed { j, obj ->
                    val fName = obj.optString("name").trim()
                    val pPath = obj.optString("parentPath").trim()
                    val fid = "f-${UUID.randomUUID()}"
                    val fullPathKey = if (pPath.isNotBlank()) "$pPath / $fName".lowercase() else fName.lowercase()
                    pathToId[fullPathKey] = fid
                    Triple(fid, pPath.lowercase(), obj)
                }
                val folders = generated.map { (fid, pPathKey, obj) ->
                    val fName = obj.optString("name").trim()
                    val parentId = if (pPathKey.isNotBlank()) pathToId[pPathKey] ?: "" else ""
                    FolderEntry(
                        id = fid,
                        name = fName,
                        rawName = obj.optString("rawName", fName).ifBlank { fName },
                        category = obj.optString("category", "Lainnya").ifBlank { "Lainnya" },
                        sizeText = obj.optString("sizeText"),
                        itemNote = obj.optString("itemNote"),
                        addedVia = obj.optString("addedVia", "sheets_pull"),
                        addedAt = obj.optString("addedAt"),
                        parentId = parentId
                    )
                }

                val rawName = d.optString("name", cleanSheet).ifBlank { cleanSheet }.trim()
                val cleanDisplayName = cleanIsoDateName(rawName, cleanSheet)

                HardDisk(
                    id = "hdd-${UUID.randomUUID()}",
                    name = cleanDisplayName,
                    sheetName = cleanSheet.ifBlank { "Hardisk_${i + 1}" },
                    brand = d.optString("brand"),
                    capacity = d.optString("capacity"),
                    physicalLocation = d.optString("physicalLocation"),
                    connectionType = d.optString("connectionType", "USB 3.0"),
                    updatedAt = d.optString("updatedAt"),
                    folders = folders
                )
            }
        }
    }

    internal fun cleanIsoDateName(rawName: String, cleanSheet: String): String {
        val trimmed = rawName.trim()
        val monthsId = listOf("Januari","Februari","Maret","April","Mei","Juni","Juli","Agustus","September","Oktober","November","Desember")
        val isoMatch = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").find(trimmed) ?: return trimmed
        val strippedSheet = cleanSheet.replace(Regex("^(?:HD|HDD|DISK)_+", RegexOption.IGNORE_CASE), "").replace("_", " ").trim()
        return if (strippedSheet.isNotBlank() && !Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(strippedSheet)) {
            strippedSheet
        } else {
            val mIdx = isoMatch.groupValues[2].toIntOrNull()?.minus(1) ?: -1
            if (mIdx in 0..11) "${monthsId[mIdx]} ${isoMatch.groupValues[1]}" else trimmed
        }
    }
}
