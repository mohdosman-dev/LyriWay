package com.otaku.lyriway

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.otaku.lyriway.core.designsystem.LyriWayTheme
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.otaku.lyriway.feature.lyrics.presentation.NowPlayingRoute
import com.otaku.lyriway.feature.lyrics.presentation.lyricsGraph

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LyriWayTheme {
                NavHost(rememberNavController(), startDestination = NowPlayingRoute) { lyricsGraph() }
            }
        }
    }
}
