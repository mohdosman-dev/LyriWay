package com.otaku.lyriway

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.otaku.lyriway.di.appModules
import com.otaku.lyriway.feature.lyrics.presentation.BootstrapViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.koin.dsl.koinApplication

@OptIn(ExperimentalCoroutinesApi::class)
class BootstrapViewModelTest {
    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `app graph provides a screen with the app name`() = runTest {
        val application = koinApplication { modules(appModules) }
        try {
            application.koin.get<BootstrapViewModel>().state.test {
                assertThat(awaitItem().titleRes).isEqualTo(R.string.app_name)
                expectNoEvents()
            }
        } finally {
            application.close()
        }
    }
}
