package com.zulhanpedia.hardiskquu.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SheetsSyncService {
    suspend fun syncAllDisks(
        disks: List<HardDisk>,
        settings: AppSettings
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val webhook = settings.webhookUrl.trim()
            require(webhook.startsWith("https://script.google.com/")) {
                "Isi URL Web App Google Apps Script di Pengaturan Spreadsheet."
            }

            val payload = JSONObject()
                .put("app", "HardiskQuu")
                .put("spreadsheetName", settings.spreadsheetName)
                .put("spreadsheetId", settings.spreadsheetId)
                .put("includeIndexSheet", settings.includeIndexSheet)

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
                disksArr.put(
                    JSONObject()
                        .put("name", d.name)
                        .put("sheetName", settings.sheetNamePrefix + d.sheetName)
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
}
