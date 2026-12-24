package com.zulhanpedia.hardiskquu.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.zulhanpedia.hardiskquu.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object GeminiScannerService {
    suspend fun scanImages(
        context: Context,
        screenshotUri: Uri?,
        drivePhotoUri: Uri?,
        settings: AppSettings
    ): Result<ScanResult> = withContext(Dispatchers.IO) {
        runCatching {
            val apiKey = BuildConfig.GEMINI_API_KEY
            require(apiKey.isNotBlank()) {
                "GEMINI_API_KEY belum diisi di local.properties atau GitHub Secrets."
            }
            require(screenshotUri != null || drivePhotoUri != null) {
                "Pilih minimal satu screenshot isi folder atau foto hardisk."
            }

            val namingRule = when (settings.namingStyle) {
                "original" -> "Pertahankan nama folder persis seperti tertulis di gambar."
                "snake_numbered" -> "Format dengan nomor urut dan underscore, contoh 01_Wedding_2025."
                "kebab_lowercase" -> "Format huruf kecil dengan strip, contoh wedding-2025."
                else -> "Rapikan menjadi Title Case yang bersih dan mudah dibaca."
            }

            val parts = JSONArray()
            screenshotUri?.let { uri ->
                val bytes = context.contentResolver.openInputStream(uri)?.readBytes() ?: error("Gagal baca screenshot")
                parts.put(JSONObject().put("type", "image").put("mime_type", "image/jpeg").put("data", Base64.encodeToString(bytes, Base64.NO_WRAP)))
            }
            drivePhotoUri?.let { uri ->
                val bytes = context.contentResolver.openInputStream(uri)?.readBytes() ?: error("Gagal baca foto hardisk")
                parts.put(JSONObject().put("type", "image").put("mime_type", "image/jpeg").put("data", Base64.encodeToString(bytes, Base64.NO_WRAP)))
            }
            parts.put(
                JSONObject()
                    .put("type", "text")
                    .put(
                        "text",
                        "Baca semua nama folder dari screenshot hardisk dan label/merek/kapasitas dari foto hardisk jika ada. " +
                            "Aturan penamaan: $namingRule ${settings.geminiCustomPrompt} " +
                            "Balas JSON valid dengan key: detectedDriveName, detectedBrand, detectedCapacity, summary, dan folders (array berisi name, rawName, category, sizeText, itemNote)."
                    )
            )

            val payload = JSONObject()
                .put("model", "gemini-helium")
                .put("input", parts)
                .put("store", false)
                .put("response_format", JSONObject().put("type", "text").put("mime_type", "application/json"))

            val url = URL("https://generativelanguage.googleapis.com/v1beta/interactions?key=$apiKey")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bodyText = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) error("Gemini API error ($code): $bodyText")

            val rootJson = JSONObject(bodyText)
            val outputText = rootJson.optString("output_text", "{}")
            val parsed = JSONObject(outputText)
            val arr = parsed.optJSONArray("folders") ?: JSONArray()
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

            val folders = List(arr.length()) { i ->
                val item = arr.getJSONObject(i)
                FolderEntry(
                    id = "f-${UUID.randomUUID()}",
                    name = item.optString("name", item.optString("rawName")),
                    rawName = item.optString("rawName", item.optString("name")),
                    category = item.optString("category", "Lainnya"),
                    sizeText = item.optString("sizeText"),
                    itemNote = item.optString("itemNote"),
                    addedVia = "gemini",
                    addedAt = today
                )
            }

            ScanResult(
                detectedDriveName = parsed.optString("detectedDriveName"),
                detectedBrand = parsed.optString("detectedBrand"),
                detectedCapacity = parsed.optString("detectedCapacity"),
                summary = parsed.optString("summary", "Pemindaian selesai."),
                folders = folders
            )
        }
    }
}
