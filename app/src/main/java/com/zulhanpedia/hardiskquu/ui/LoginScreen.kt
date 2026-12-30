package com.zulhanpedia.hardiskquu.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulhanpedia.hardiskquu.data.AppSettings
import com.zulhanpedia.hardiskquu.data.AuthBundleResult
import com.zulhanpedia.hardiskquu.data.CloudAuthService
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    initialSettings: AppSettings,
    onAuthenticated: (AuthBundleResult, Boolean) -> Unit,
    onSkipOffline: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var webhookUrl by remember { mutableStateOf(initialSettings.webhookUrl) }
    var showServerField by remember { mutableStateOf(initialSettings.webhookUrl.isBlank()) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isRegisterMode by remember { mutableStateOf(false) }
    var checkedStatus by remember { mutableStateOf(false) }
    var checkingStatus by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val url = webhookUrl.trim()
        if (url.startsWith("https://script.google.com/")) {
            checkingStatus = true
            CloudAuthService.checkStatus(url)
                .onSuccess { status ->
                    checkedStatus = true
                    isRegisterMode = !status.hasAccount
                    if (status.hasAccount && status.username.isNotBlank() && username.isBlank()) {
                        username = status.username
                    }
                }
                .onFailure {
                    checkedStatus = false
                }
            checkingStatus = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Emerald600),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        AppIcons.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    "HardiskQuu",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
                Text(
                    if (isRegisterMode) {
                        "Buat akun pertama Anda untuk menyimpan semua data & pengaturan."
                    } else {
                        "Masuk untuk mengisi otomatis Google Sheets, API Key & semua folder."
                    },
                    fontSize = 13.sp,
                    color = Slate500
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                if (checkingStatus) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Emerald600)
                        Text("Menghubungkan ke server...", fontSize = 12.sp, color = Slate500)
                    }
                }

                if (showServerField) {
                    OutlinedTextField(
                        value = webhookUrl,
                        onValueChange = {
                            webhookUrl = it
                            errorMsg = ""
                        },
                        label = { Text("URL Web App Apps Script") },
                        placeholder = { Text("https://script.google.com/macros/s/...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = SurfaceSoft,
                            focusedBorderColor = Emerald600,
                            unfocusedBorderColor = BorderColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        errorMsg = ""
                    },
                    label = { Text("Email / Username") },
                    leadingIcon = { Icon(AppIcons.Person, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = SurfaceSoft,
                        focusedBorderColor = Emerald600,
                        unfocusedBorderColor = BorderColor
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMsg = ""
                    },
                    label = { Text("Kata Sandi") },
                    leadingIcon = { Icon(AppIcons.Lock, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) AppIcons.VisibilityOff else AppIcons.Visibility,
                                contentDescription = "Tampilkan sandi"
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = SurfaceSoft,
                        focusedBorderColor = Emerald600,
                        unfocusedBorderColor = BorderColor
                    ),
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isRegisterMode) {
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            errorMsg = ""
                        },
                        label = { Text("Ulangi Kata Sandi") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (errorMsg.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFEF2F2))
                            .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text(errorMsg, fontSize = 12.sp, color = Color(0xFFB91C1C))
                    }
                }

                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        val cleanUrl = webhookUrl.trim()
                        val cleanUser = username.trim()
                        when {
                            !cleanUrl.startsWith("https://script.google.com/") -> {
                                showServerField = true
                                errorMsg = "Isi URL Web App Apps Script yang valid terlebih dahulu."
                            }
                            cleanUser.length < 3 -> {
                                errorMsg = "Email / username minimal 3 karakter."
                            }
                            password.length < 6 -> {
                                errorMsg = "Kata sandi minimal 6 karakter."
                            }
                            isRegisterMode && password != confirmPassword -> {
                                errorMsg = "Konfirmasi kata sandi tidak sama."
                            }
                            else -> {
                                isSubmitting = true
                                errorMsg = ""
                                scope.launch {
                                    val result = if (isRegisterMode) {
                                        CloudAuthService.register(cleanUrl, cleanUser, password, initialSettings)
                                    } else {
                                        CloudAuthService.login(cleanUrl, cleanUser, password, initialSettings)
                                    }
                                    isSubmitting = false
                                    result.onSuccess { bundle ->
                                        onAuthenticated(bundle, isRegisterMode)
                                    }.onFailure { err ->
                                        val msg = err.message ?: "Gagal menghubungkan ke akun."
                                        errorMsg = msg
                                        if (msg.contains("Buat akun pertama", ignoreCase = true)) {
                                            isRegisterMode = true
                                        }
                                    }
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isRegisterMode) "Membuat Akun..." else "Memeriksa...", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    } else {
                        Text(
                            if (isRegisterMode) "Buat Akun & Aktifkan Sinkron" else "Masuk & Sinkronkan Otomatis",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!checkedStatus) {
                        Text(
                            if (isRegisterMode) "Sudah punya akun? Masuk" else "Belum ada akun? Buat baru",
                            fontSize = 12.sp,
                            color = Emerald700,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable {
                                isRegisterMode = !isRegisterMode
                                errorMsg = ""
                            }
                        )
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    Text(
                        if (showServerField) "Sembunyikan URL" else "Atur URL server",
                        fontSize = 12.sp,
                        color = Slate500,
                        modifier = Modifier.clickable { showServerField = !showServerField }
                    )
                }
            }

            TextButton(onClick = onSkipOffline) {
                Text("Lewati, gunakan mode lokal saja", fontSize = 12.sp, color = Slate500)
            }
        }
    }
}
