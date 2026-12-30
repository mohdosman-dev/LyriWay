package com.otaku.lyriway.feature.lyrics.presentation

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import com.otaku.lyriway.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

internal val lyricsPresentationModule = module {
    viewModelOf(::BootstrapViewModel)
}

internal data class BootstrapState(@StringRes val titleRes: Int = R.string.app_name)

internal class BootstrapViewModel : ViewModel() {
    val state = MutableStateFlow(BootstrapState()).asStateFlow()
}
