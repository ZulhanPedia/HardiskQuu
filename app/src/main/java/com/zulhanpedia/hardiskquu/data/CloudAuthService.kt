package com.zulhanpedia.hardiskquu.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class CloudAuthSession(
    val token: String = "",
    val username: String = ""
) {
    val isLoggedIn: Boolean get() = token.isNotBlank() && username.isNotBlank()
}

data class AuthStatusResult(
    val hasAccount: Boolean,
    val username: String = ""
)

data class AuthBundleResult(
    val session: CloudAuthSession,
    val settings: AppSettings,
    val disks: List<HardDisk>,
    val spreadsheetName: String = ""
)

object CloudAuthService {
    private fun postJson(webhookUrl: String, payload: JSONObject): JSONObject {
        val webhook = webhookUrl.trim()
        require(webhook.startsWith("https://script.google.com/")) {
            "URL Web App Apps Script harus diawali https://script.google.com/..."
        }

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
        var body = ""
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
                body = stream?.bufferedReader()?.use { it.readText() } ?: ""
                getConn.disconnect()
            }
        } else {
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            conn.disconnect()
        }

        if (code !in 200..299) {
            error("Server menolak (HTTP $code). Pastikan Apps Script sudah di-deploy ulang dengan akses Anyone.")
        }
        val trimmed = body.trim()
        if (trimmed.contains("<!DOCTYPE", ignoreCase = true) || trimmed.contains("<html", ignoreCase = true)) {
            error("Apps Script belum diatur ke akses 'Siapa saja (Anyone)'. Deploy ulang Web App Anda.")
        }
        if (!trimmed.startsWith("{")) {
            error("Respons server tidak valid. Pastikan Code.gs sudah diperbarui.")
        }
        return JSONObject(trimmed)
    }

    private fun cleanSheetId(raw: String): String {
        val trimmed = raw.trim()
        return Regex("/spreadsheets/d/([a-zA-Z0-9_-]+)").find(trimmed)?.groupValues?.getOrNull(1) ?: trimmed
    }

    internal fun settingsToConfigJson(settings: AppSettings): JSONObject = JSONObject()
        .put("spreadsheetName", settings.spreadsheetName.trim())
        .put("spreadsheetId", cleanSheetId(settings.spreadsheetId))
        .put("webhookUrl", settings.webhookUrl.trim())
        .put("sheetNamePrefix", settings.sheetNamePrefix.trim())
        .put("includeIndexSheet", settings.includeIndexSheet)
        .put("namingStyle", settings.namingStyle.trim().ifBlank { "clean_title" })
        .put("geminiApiKey", settings.geminiApiKey.trim())
        .put("geminiModel", settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" })
        .put("autoSyncSheets", settings.autoSyncSheets)
        .put("geminiCustomPrompt", settings.geminiCustomPrompt.trim())

    private fun parseSettings(cfg: JSONObject?, fallbackWebhook: String, current: AppSettings?): AppSettings {
        if (cfg == null) {
            return (current ?: AppSettings()).copy(
                webhookUrl = fallbackWebhook.trim(),
                spreadsheetId = cleanSheetId(current?.spreadsheetId ?: "")
            )
        }
        val remoteWebhook = cfg.optString("webhookUrl").trim()
        return AppSettings(
            spreadsheetName = cfg.optString("spreadsheetName", current?.spreadsheetName ?: "HardiskQuu_Database")
                .ifBlank { current?.spreadsheetName ?: "HardiskQuu_Database" },
            spreadsheetId = cleanSheetId(cfg.optString("spreadsheetId", current?.spreadsheetId ?: "")),
            webhookUrl = remoteWebhook.ifBlank { fallbackWebhook.trim() },
            sheetNamePrefix = cfg.optString("sheetNamePrefix", current?.sheetNamePrefix ?: ""),
            includeIndexSheet = if (cfg.has("includeIndexSheet")) cfg.optBoolean("includeIndexSheet", true) else (current?.includeIndexSheet ?: true),
            namingStyle = cfg.optString("namingStyle", current?.namingStyle ?: "clean_title").ifBlank { "clean_title" },
            geminiApiKey = cfg.optString("geminiApiKey", current?.geminiApiKey ?: ""),
            geminiModel = cfg.optString("geminiModel", current?.geminiModel ?: "gemini-3.5-flash-lite").ifBlank { "gemini-3.5-flash-lite" },
            autoSyncSheets = if (cfg.has("autoSyncSheets")) cfg.optBoolean("autoSyncSheets", true) else (current?.autoSyncSheets ?: true),
            geminiCustomPrompt = cfg.optString("geminiCustomPrompt", current?.geminiCustomPrompt ?: "")
        )
    }

    internal fun parseDisksArray(disksArr: JSONArray?, prefix: String): List<HardDisk> {
        if (disksArr == null) return emptyList()
        val prefixTrim = prefix.trim().trimEnd('_')
        return List(disksArr.length()) { i ->
            val d = disksArr.getJSONObject(i)
            val rawSheet = d.optString("sheetName", d.optString("name"))
            val cleanSheet = if (prefixTrim.isNotBlank() && rawSheet.startsWith("${prefixTrim}_")) {
                rawSheet.removePrefix("${prefixTrim}_")
            } else rawSheet
            val fArr = d.optJSONArray("folders") ?: JSONArray()

            val rawItems = List(fArr.length()) { j -> fArr.getJSONObject(j) }
            val pathToId = mutableMapOf<String, String>()
            val generated = rawItems.map { obj ->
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

            val rawName = d.optString("name", cleanSheet).ifBlank { cleanSheet }
            HardDisk(
                id = "hdd-${UUID.randomUUID()}",
                name = SheetsSyncService.cleanIsoDateName(rawName, cleanSheet),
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

    suspend fun checkStatus(webhookUrl: String): Result<AuthStatusResult> = withContext(Dispatchers.IO) {
        runCatching {
            val res = postJson(webhookUrl, JSONObject().put("action", "auth_status"))
            if (!res.optBoolean("ok", false)) {
                error(res.optString("error", "Gagal mengecek status akun. Perbarui Code.gs & Deploy New version."))
            }
            AuthStatusResult(
                hasAccount = res.optBoolean("hasAccount", false),
                username = res.optString("username")
            )
        }
    }

    suspend fun register(
        webhookUrl: String,
        username: String,
        password: String,
        initialSettings: AppSettings
    ): Result<AuthBundleResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanWebhook = webhookUrl.trim()
            val payload = JSONObject()
                .put("action", "auth_register")
                .put("username", username.trim())
                .put("password", password)
                .put("config", settingsToConfigJson(initialSettings.copy(webhookUrl = cleanWebhook)))
            val res = postJson(cleanWebhook, payload)
            if (!res.optBoolean("ok", false)) {
                error(res.optString("error", "Gagal membuat akun."))
            }
            val parsedSettings = parseSettings(res.optJSONObject("config"), cleanWebhook, initialSettings)
            AuthBundleResult(
                session = CloudAuthSession(res.optString("token"), res.optString("username")),
                settings = parsedSettings,
                disks = parseDisksArray(res.optJSONArray("disks"), parsedSettings.sheetNamePrefix),
                spreadsheetName = res.optString("spreadsheetName")
            )
        }
    }

    suspend fun login(
        webhookUrl: String,
        username: String,
        password: String,
        currentSettings: AppSettings?
    ): Result<AuthBundleResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanWebhook = webhookUrl.trim()
            val payload = JSONObject()
                .put("action", "auth_login")
                .put("username", username.trim())
                .put("password", password)
            val res = postJson(cleanWebhook, payload)
            if (!res.optBoolean("ok", false)) {
                error(res.optString("error", "Username atau kata sandi salah."))
            }
            val parsedSettings = parseSettings(res.optJSONObject("config"), cleanWebhook, currentSettings)
            AuthBundleResult(
                session = CloudAuthSession(res.optString("token"), res.optString("username")),
                settings = parsedSettings,
                disks = parseDisksArray(res.optJSONArray("disks"), parsedSettings.sheetNamePrefix),
                spreadsheetName = res.optString("spreadsheetName")
            )
        }
    }

    suspend fun pullWithSession(
        webhookUrl: String,
        sessionToken: String,
        currentSettings: AppSettings
    ): Result<AuthBundleResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanWebhook = webhookUrl.trim()
            val payload = JSONObject()
                .put("action", "auth_pull")
                .put("sessionToken", sessionToken)
            val res = postJson(cleanWebhook, payload)
            if (!res.optBoolean("ok", false)) {
                error(res.optString("error", "Gagal mengambil data cloud."))
            }
            val parsedSettings = parseSettings(res.optJSONObject("config"), cleanWebhook, currentSettings)
            AuthBundleResult(
                session = CloudAuthSession(sessionToken, res.optString("username")),
                settings = parsedSettings,
                disks = parseDisksArray(res.optJSONArray("disks"), parsedSettings.sheetNamePrefix),
                spreadsheetName = res.optString("spreadsheetName")
            )
        }
    }

    suspend fun saveConfig(
        webhookUrl: String,
        sessionToken: String,
        settings: AppSettings
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("action", "auth_save_config")
                .put("sessionToken", sessionToken)
                .put("config", settingsToConfigJson(settings))
            val res = postJson(webhookUrl, payload)
            if (!res.optBoolean("ok", false)) {
                error(res.optString("error", "Gagal menyimpan pengaturan ke akun cloud."))
            }
        }
    }

    suspend fun changePassword(
        webhookUrl: String,
        sessionToken: String,
        oldPassword: String,
        newPassword: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("action", "auth_change_password")
                .put("sessionToken", sessionToken)
                .put("oldPassword", oldPassword)
                .put("newPassword", newPassword)
            val res = postJson(webhookUrl, payload)
            if (!res.optBoolean("ok", false)) {
                error(res.optString("error", "Gagal mengganti kata sandi."))
            }
            res.optString("token")
        }
    }

    suspend fun logout(webhookUrl: String, sessionToken: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (webhookUrl.trim().startsWith("https://script.google.com/") && sessionToken.isNotBlank()) {
                postJson(
                    webhookUrl,
                    JSONObject()
                        .put("action", "auth_logout")
                        .put("sessionToken", sessionToken)
                )
            }
        }
    }
}
