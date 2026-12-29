package com.zulhanpedia.hardiskquu.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.zulhanpedia.hardiskquu.data.AppSettings
import com.zulhanpedia.hardiskquu.data.GeminiScannerService
import com.zulhanpedia.hardiskquu.data.ScanResult
import kotlinx.coroutines.launch

@Composable
fun ScanDialog(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    onScanned: (ScanResult, Uri?, Uri?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var shotUri by remember { mutableStateOf<Uri?>(null) }
    var driveUri by remember { mutableStateOf<Uri?>(null) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val pickShot = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { shotUri = it }
    val pickDrive = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { driveUri = it }

    val hasKey = settings.geminiApiKey.isNotBlank() || com.zulhanpedia.hardiskquu.BuildConfig.GEMINI_API_KEY.isNotBlank()

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = { Text("Scan Screenshot dengan Gemini AI") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!hasKey) {
                    Text(
                        "Gemini API Key belum diatur. Isi dulu di Pengaturan agar bisa membaca screenshot otomatis.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = onOpenSettings) {
                        Text("Buka Pengaturan API Key")
                    }
                }
                OutlinedButton(onClick = { pickShot.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (shotUri != null) "Screenshot Dipilih ✓" else "Pilih Screenshot Isi Folder")
                }
                OutlinedButton(onClick = { pickDrive.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (driveUri != null) "Foto Hardisk Dipilih ✓" else "Pilih Foto Fisik Hardisk (Opsional)")
                }
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = !loading && (shotUri != null || driveUri != null),
                onClick = {
                    loading = true
                    errorMsg = null
                    scope.launch {
                        val result = GeminiScannerService.scanImages(context, shotUri, driveUri, settings)
                        loading = false
                        result.onSuccess { onScanned(it, shotUri, driveUri) }
                            .onFailure { errorMsg = it.message ?: "Gagal memindai gambar." }
                    }
                }
            ) { Text("Mulai Scan") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !loading) { Text("Batal") } }
    )
}
