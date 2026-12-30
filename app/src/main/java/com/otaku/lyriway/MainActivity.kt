package com.otaku.lyriway

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.otaku.lyriway.core.designsystem.LyriWayTheme
import com.otaku.lyriway.feature.lyrics.presentation.BootstrapRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LyriWayTheme { BootstrapRoot() }
        }
    }
}
