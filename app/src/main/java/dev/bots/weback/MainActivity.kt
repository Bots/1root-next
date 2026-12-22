package dev.bots.weback

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.bots.weback.ui.WeBackApp
import dev.bots.weback.ui.WeBackTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WeBackTheme {
                WeBackApp()
            }
        }
    }
}
