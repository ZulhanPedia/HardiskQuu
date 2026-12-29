package com.zulhanpedia.hardiskquu

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.zulhanpedia.hardiskquu.data.DiskRepository
import com.zulhanpedia.hardiskquu.ui.HomeScreen
import com.zulhanpedia.hardiskquu.ui.theme.HardiskQuuTheme

class MainActivity : ComponentActivity() {
    private val launchTab = mutableStateOf("")
    private val launchDiskId = mutableStateOf("")
    private val launchFolderId = mutableStateOf("")
    private val launchNonce = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleLaunchIntent(intent)
        val repository = DiskRepository(applicationContext)
        setContent {
            HardiskQuuTheme {
                HomeScreen(
                    repository = repository,
                    initialTab = launchTab.value,
                    initialDiskId = launchDiskId.value,
                    initialFolderId = launchFolderId.value,
                    launchNonce = launchNonce.intValue
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val tab = intent.getStringExtra("extra_tab").orEmpty()
        val diskId = intent.getStringExtra("extra_disk_id").orEmpty()
        val folderId = intent.getStringExtra("extra_folder_id").orEmpty()
        if (tab.isNotBlank() || diskId.isNotBlank() || folderId.isNotBlank()) {
            launchTab.value = tab
            launchDiskId.value = diskId
            launchFolderId.value = folderId
            launchNonce.intValue += 1
        }
    }
}
