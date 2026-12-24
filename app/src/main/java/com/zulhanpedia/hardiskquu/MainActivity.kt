package com.zulhanpedia.hardiskquu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.zulhanpedia.hardiskquu.data.DiskRepository
import com.zulhanpedia.hardiskquu.ui.HomeScreen
import com.zulhanpedia.hardiskquu.ui.theme.HardiskQuuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = DiskRepository(applicationContext)
        setContent {
            HardiskQuuTheme {
                HomeScreen(repository = repository)
            }
        }
    }
}
