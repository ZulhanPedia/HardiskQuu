package com.zulhanpedia.hardiskquu.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zulhanpedia.hardiskquu.data.AppSettings

@Composable
fun SettingsDialog(
    initial: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    var sheetName by remember { mutableStateOf(initial.spreadsheetName) }
    var sheetId by remember { mutableStateOf(initial.spreadsheetId) }
    var webhook by remember { mutableStateOf(initial.webhookUrl) }
    var prefix by remember { mutableStateOf(initial.sheetNamePrefix) }
    var prompt by remember { mutableStateOf(initial.geminiCustomPrompt) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pengaturan Spreadsheet & AI") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(sheetName, { sheetName = it }, label = { Text("Nama Database") }, singleLine = true)
                OutlinedTextField(sheetId, { sheetId = it }, label = { Text("Google Sheet ID") }, singleLine = true)
                OutlinedTextField(webhook, { webhook = it }, label = { Text("URL Web App Apps Script") }, singleLine = true)
                OutlinedTextField(prefix, { prefix = it }, label = { Text("Awalan Nama Sheet") }, singleLine = true)
                OutlinedTextField(prompt, { prompt = it }, label = { Text("Aturan Gemini Penamaan Folder") }, maxLines = 3)
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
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
