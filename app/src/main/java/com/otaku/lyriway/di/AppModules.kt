package com.otaku.lyriway.di

import com.otaku.lyriway.feature.lyrics.data.mediaDataModule
import com.otaku.lyriway.feature.lyrics.presentation.lyricsPresentationModule

internal val appModules = listOf(mediaDataModule, lyricsPresentationModule)
