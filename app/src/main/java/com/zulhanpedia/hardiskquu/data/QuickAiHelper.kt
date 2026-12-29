package com.zulhanpedia.hardiskquu.data

import com.zulhanpedia.hardiskquu.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

data class QuickParsedEntry(
    val name: String,
    val category: String = "Lainnya",
    val sizeText: String = "",
    val itemNote: String = ""
)

object QuickAiHelper {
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

    private fun extractOutputText(bodyText: String): String {
        val rootJson = JSONObject(bodyText)
        return rootJson.optString("output_text").ifBlank {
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
    }

    private fun callTextInteraction(
        apiKey: String,
        model: String,
        prompt: String,
        jsonMode: Boolean
    ): Pair<Int, String> {
        val parts = JSONArray().put(
            JSONObject()
                .put("type", "text")
                .put("text", prompt)
        )
        val payload = JSONObject()
            .put("model", model)
            .put("input", parts)
            .put("store", false)
            .put("generation_config", JSONObject().put("thinking_level", "minimal"))
        if (jsonMode) {
            payload.put(
                "response_format",
                JSONObject()
                    .put("type", "text")
                    .put("mime_type", "application/json")
            )
        }

        val conn = (URL("https://generativelanguage.googleapis.com/v1beta/interactions").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 35000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", apiKey)
            doOutput = true
        }
        conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        val bodyText = stream.bufferedReader().use { it.readText() }
        return code to bodyText
    }

    private fun executeWithFallback(
        settings: AppSettings,
        prompt: String,
        jsonMode: Boolean
    ): String {
        val apiKey = settings.geminiApiKey.trim().ifBlank { BuildConfig.GEMINI_API_KEY.trim() }
        require(apiKey.isNotBlank()) {
            "Gemini API Key belum diatur. Buka tab Spreadsheet di aplikasi terlebih dahulu."
        }
        val primary = settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" }
        val fallback = if (primary == "gemini-3.5-flash-lite") "gemini-helium" else "gemini-3.5-flash-lite"
        var lastError: Throwable? = null
        var lastCode = 0
        var lastBody = ""

        for ((idx, model) in listOf(primary, fallback).withIndex()) {
            try {
                val (code, body) = callTextInteraction(apiKey, model, prompt, jsonMode)
                lastCode = code
                lastBody = body
                if (code in 200..299) {
                    return extractOutputText(body)
                }
                if ((code == 404 || code == 429 || code in 500..599) && idx == 0) continue
                break
            } catch (e: SocketTimeoutException) {
                lastError = e
                if (idx == 0) continue
            } catch (e: Exception) {
                lastError = e
                if (idx == 0) continue
            }
        }
        if (lastError is SocketTimeoutException) error("Koneksi ke Gemini AI timeout.")
        if (lastCode == 401 || lastCode == 403) error("Gemini API Key ditolak (HTTP $lastCode).")
        if (lastCode == 429) error("Kuota Gemini AI penuh (HTTP 429).")
        if (lastError != null && lastCode == 0) error("Gagal menghubungi Gemini AI: ${lastError.message}")
        error("Gemini API error ($lastCode): ${lastBody.take(180)}")
    }

    suspend fun askCatalog(
        question: String,
        disks: List<HardDisk>,
        settings: AppSettings
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val catalog = buildString {
                disks.forEach { d ->
                    appendLine("HARDISK: ${d.name} (${d.brand} ${d.capacity} ${d.physicalLocation})".trim())
                    d.folders.take(120).forEach { f ->
                        val p = buildFolderPath(d.folders, f.parentId)
                        val loc = if (p.isNotBlank()) "$p / ${f.name}" else f.name
                        val meta = listOf(f.category, f.sizeText, f.itemNote).filter { it.isNotBlank() }.joinToString(", ")
                        appendLine("  - $loc" + if (meta.isNotBlank()) " [$meta]" else "")
                    }
                }
            }.take(14000)

            val prompt = "Kamu asisten katalog hardisk HardiskQuu. Jawab singkat dan jelas dalam bahasa Indonesia (maksimal 3 kalimat). " +
                "Sebutkan nama hardisk dan lokasi foldernya berdasarkan data berikut saja.\n\n" +
                "DATA KATALOG:\n$catalog\n\nPERTANYAAN:\n$question"
            executeWithFallback(settings, prompt, jsonMode = false).trim().ifBlank {
                "Tidak ditemukan kecocokan yang jelas di katalog."
            }
        }
    }

    suspend fun parseQuickEntry(
        rawText: String,
        settings: AppSettings
    ): Result<QuickParsedEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val prompt = "Ubah catatan bebas tentang folder/file hardisk menjadi JSON valid dengan key: " +
                "name (nama folder bersih Title Case), category (pilih: Film, Foto, Video, Kerja, Game, Backup, Software, Musik, Dokumen, Lainnya), " +
                "sizeText (mis. '24 GB' atau kosong jika tidak ada), itemNote (catatan singkat atau kosong).\n" +
                "Catatan: $rawText\nBalas HANYA JSON."
            val text = executeWithFallback(settings, prompt, jsonMode = true)
            val json = JSONObject(stripMarkdownJson(text.ifBlank { "{}" }))
            QuickParsedEntry(
                name = json.optString("name").trim().ifBlank { rawText.trim() },
                category = json.optString("category", "Lainnya").trim().ifBlank { "Lainnya" },
                sizeText = json.optString("sizeText").trim(),
                itemNote = json.optString("itemNote").trim()
            )
        }
    }
}
