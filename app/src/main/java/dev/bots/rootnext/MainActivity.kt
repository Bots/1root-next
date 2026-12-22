package dev.bots.rootnext

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.bots.rootnext.ui.RootNextApp
import dev.bots.rootnext.ui.RootNextTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RootNextTheme {
                RootNextApp()
            }
        }
    }
}
