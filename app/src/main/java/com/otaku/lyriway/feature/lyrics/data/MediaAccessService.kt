package com.otaku.lyriway.feature.lyrics.data

import android.service.notification.NotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import org.koin.android.ext.android.inject

internal class ListenerConnection {
    val connected = MutableStateFlow(false)
}

// Only connection status is needed. Never inspect posted or active notifications.
class MediaAccessService : NotificationListenerService() {
    private val connection by inject<ListenerConnection>()

    override fun onListenerConnected() {
        connection.connected.value = true
    }

    override fun onListenerDisconnected() {
        connection.connected.value = false
    }

    override fun onDestroy() {
        connection.connected.value = false
        super.onDestroy()
    }
}
