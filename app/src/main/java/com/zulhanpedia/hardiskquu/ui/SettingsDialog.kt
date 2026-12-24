package com.zulhanpedia.hardiskquu.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.zulhanpedia.hardiskquu.data.AppSettings

@Composable
fun SettingsDialog(
    initial: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    var apiKey by remember { mutableStateOf(initial.geminiApiKey) }
    var showKey by remember { mutableStateOf(false) }
    var sheetName by remember { mutableStateOf(initial.spreadsheetName) }
    var sheetId by remember { mutableStateOf(initial.spreadsheetId) }
    var webhook by remember { mutableStateOf(initial.webhookUrl) }
    var prefix by remember { mutableStateOf(initial.sheetNamePrefix) }
    var prompt by remember { mutableStateOf(initial.geminiCustomPrompt) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pengaturan Spreadsheet & Gemini AI") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Gemini API Key") },
                    placeholder = { Text("Tempel API key dari aistudio.google.com") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "Tampilkan/Sembunyikan Key"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Disimpan lokal di HP ini (opsional jika sudah diisi di GitHub Secrets).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                OutlinedTextField(sheetName, { sheetName = it }, label = { Text("Nama Database") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(sheetId, { sheetId = it }, label = { Text("Google Sheet ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(webhook, { webhook = it }, label = { Text("URL Web App Apps Script") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(prefix, { prefix = it }, label = { Text("Awalan Nama Sheet") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(prompt, { prompt = it }, label = { Text("Aturan Gemini Penamaan Folder") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        geminiApiKey = apiKey.trim(),
                        spreadsheetName = sheetName.trim(),
                        spreadsheetId = sheetId.trim(),
                        webhookUrl = webhook.trim(),
                        sheetNamePrefix = prefix.trim(),
                        geminiCustomPrompt = prompt.trim()
                    )
                )
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
