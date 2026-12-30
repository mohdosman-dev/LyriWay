package com.otaku.lyriway.feature.lyrics.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.otaku.lyriway.core.designsystem.LyriWayTheme
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun BootstrapRoot(viewModel: BootstrapViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BootstrapScreen(state)
}

@Composable
private fun BootstrapScreen(state: BootstrapState) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.Center) {
            Text(stringResource(state.titleRes), style = MaterialTheme.typography.headlineLarge)
        }
    }
}

@Preview
@Composable
private fun BootstrapPreview() {
    LyriWayTheme { BootstrapScreen(BootstrapState()) }
}
