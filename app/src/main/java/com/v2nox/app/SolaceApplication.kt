package com.v2nox.app

import android.app.Application
import android.content.res.Configuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class SolaceApplication : Application() {
    private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        SolaceLogBuffer.initialize(this)
        widgetScope.launch { SolaceLogBuffer.previousExit(this@SolaceApplication) }
        widgetScope.launch { SubscriptionRepository(this@SolaceApplication).restoreAutoUpdates() }
        val repository = ServerRepository(this)
        widgetScope.launch {
            combine(VpnStateHolder.status, repository.activeServer, ServerRepository.lastPing) { state, server, ping ->
                Triple(state, server, ping?.takeIf { it.first.id == server?.id }?.second)
            }.distinctUntilChanged().collect {
                SolaceWidgetProvider.requestRefresh(this@SolaceApplication)
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        SolaceWidgetProvider.requestRefresh(this)
    }
}
