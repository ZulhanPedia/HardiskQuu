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
                    fArr.put(
                        JSONObject()
                            .put("name", f.name)
                            .put("rawName", f.rawName)
                            .put("category", f.category)
                            .put("sizeText", f.sizeText)
                            .put("itemNote", f.itemNote)
                            .put("addedVia", f.addedVia)
                            .put("addedAt", f.addedAt)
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
                instanceFollowRedirects = true
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            if (code !in 200..399) error("Gagal sync ke Google Sheets ($code)")
            "Berhasil mengirim ${disks.size} sheet hardisk ke Google Sheets."
        }
    }
}
