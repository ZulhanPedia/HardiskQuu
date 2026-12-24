package com.zulhanpedia.hardiskquu.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.zulhanpedia.hardiskquu.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object GeminiScannerService {
    private fun compressUriToBase64Jpeg(context: Context, uri: Uri, maxDim: Int = 1400): String {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Gagal membaca file gambar.")
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: return Base64.encodeToString(rawBytes, Base64.NO_WRAP)

        val w = decoded.width
        val h = decoded.height
        val scaled = if (w > maxDim || h > maxDim) {
            if (w >= h) {
                val nh = (h * maxDim) / w
                Bitmap.createScaledBitmap(decoded, maxDim, nh.coerceAtLeast(1), true)
            } else {
                val nw = (w * maxDim) / h
                Bitmap.createScaledBitmap(decoded, nw.coerceAtLeast(1), maxDim, true)
            }
        } else decoded

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun stripMarkdownJson(raw: String): String {
        var text = raw.trim()
        if (text.startsWith("```")) {
            text = text.removePrefix("```json").removePrefix("```").trim()
            if (text.endsWith("```")) text = text.removeSuffix("```").trim()
        }
        val firstBrace = text.indexOf('{')
        val lastBrace = text.lastIndexOf('}')
        return if (firstBrace >= 0 && lastBrace > firstBrace) {
            text.substring(firstBrace, lastBrace + 1)
        } else text
    }

    suspend fun scanImages(
        context: Context,
        screenshotUri: Uri?,
        drivePhotoUri: Uri?,
        settings: AppSettings
    ): Result<ScanResult> = withContext(Dispatchers.IO) {
        runCatching {
            val apiKey = settings.geminiApiKey.trim().ifBlank { BuildConfig.GEMINI_API_KEY.trim() }
            require(apiKey.isNotBlank()) {
                "Gemini API Key belum diisi. Buka Pengaturan (ikon roda gigi) lalu masukkan API Key Anda."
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
                val b64 = compressUriToBase64Jpeg(context, uri)
                parts.put(
                    JSONObject()
                        .put("type", "image")
                        .put("mime_type", "image/jpeg")
                        .put("data", b64)
                )
            }
            drivePhotoUri?.let { uri ->
                val b64 = compressUriToBase64Jpeg(context, uri)
                parts.put(
                    JSONObject()
                        .put("type", "image")
                        .put("mime_type", "image/jpeg")
                        .put("data", b64)
                )
            }
            parts.put(
                JSONObject()
                    .put("type", "text")
                    .put(
                        "text",
                        "Baca semua nama folder dari screenshot hardisk dan label/merek/kapasitas dari foto hardisk jika ada. " +
                            "Aturan penamaan: $namingRule ${settings.geminiCustomPrompt} " +
                            "Balas HANYA JSON valid dengan key: detectedDriveName, detectedBrand, detectedCapacity, summary, dan folders (array berisi name, rawName, category, sizeText, itemNote)."
                    )
            )

            val payload = JSONObject()
                .put("model", "gemini-helium")
                .put("input", parts)
                .put("store", false)
                .put(
                    "response_format",
                    JSONObject()
                        .put("type", "text")
                        .put("mime_type", "application/json")
                )

            val url = URL("https://generativelanguage.googleapis.com/v1beta/interactions")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 25000
                readTimeout = 45000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
                doOutput = true
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val bodyText = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) error("Gemini API error ($code): ${bodyText.take(220)}")

            val rootJson = JSONObject(bodyText)
            val rawOutput = rootJson.optString("output_text").ifBlank {
                val steps = rootJson.optJSONArray("steps")
                var found = ""
                if (steps != null) {
                    for (i in steps.length() - 1 downTo 0) {
                        val s = steps.optJSONObject(i) ?: continue
                        val content = s.optJSONArray("content")
                        if (content != null) {
                            for (j in 0 until content.length()) {
                                val c = content.optJSONObject(j)
                                if (c?.optString("type") == "text") {
                                    found += c.optString("text")
                                }
                            }
                            if (found.isNotBlank()) break
                        }
                    }
                }
                found
            }
            val parsed = JSONObject(stripMarkdownJson(rawOutput.ifBlank { "{}" }))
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
