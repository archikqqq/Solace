package com.v2nox.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SolaceWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) refresh(context) else super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        refresh(context)

    private fun refresh(context: Context) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updates.withLock {
                    val selected = ServerRepository(context).activeServer.first()
                    val status = VpnStateHolder.status.value
                    val server = status.connected ?: selected
                    val ping = ServerRepository.lastPing.value?.takeIf { (measured, _) ->
                        server != null && measured.id == server.id && measured.hasSameTunnelConfig(server)
                    }?.second
                    updateAll(context, status.state, server?.name, server?.protocol, ping)
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val ACTION_REFRESH = "com.v2nox.app.action.REFRESH_WIDGET"
        private val updates = Mutex()

        internal fun requestRefresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SolaceWidgetProvider::class.java)
            if (manager.getAppWidgetIds(component).isNotEmpty()) {
                context.sendBroadcast(Intent(ACTION_REFRESH).setComponent(component))
            }
        }

        private fun updateAll(context: Context, state: VpnState, serverName: String?, protocol: String?, ping: Long?) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, SolaceWidgetProvider::class.java)).forEach { id ->
                val square = views(context, R.layout.solace_widget, state, serverName, protocol, ping)
                val wide = views(context, R.layout.solace_widget_wide, state, serverName, protocol, ping)
                val views = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    RemoteViews(mapOf(SizeF(160f, 180f) to square, SizeF(280f, 110f) to wide))
                } else {
                    val options = manager.getAppWidgetOptions(id)
                    if (options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) >= 280) wide else square
                }
                manager.updateAppWidget(id, views)
            }
        }

        private fun views(context: Context, layout: Int, state: VpnState, serverName: String?, protocol: String?, ping: Long?): RemoteViews {
            val connected = state == VpnState.CONNECTED
            val busy = state.cancellable || state == VpnState.STOPPING
            val status = when (state) {
                VpnState.CONNECTED -> R.string.widget_connected
                VpnState.CONNECTING -> R.string.widget_connecting
                VpnState.STOPPING -> R.string.widget_stopping
                VpnState.DISCONNECTED -> R.string.widget_disconnected
                else -> null
            }
            val foreground = context.getColor(when {
                connected -> R.color.widget_on_primary_container
                busy -> R.color.widget_on_secondary_container
                else -> R.color.widget_on_surface
            })
            return RemoteViews(context.packageName, layout).apply {
                setInt(R.id.widget_root, "setBackgroundResource", when {
                    connected -> R.drawable.widget_container_active
                    busy -> R.drawable.widget_container_busy
                    else -> R.drawable.widget_container
                })
                setTextViewText(R.id.widget_status, status?.let(context::getString) ?: state.label)
                setTextViewText(R.id.widget_server, serverName ?: context.getString(R.string.widget_no_server))
                val protocolLabel = protocol?.uppercase(java.util.Locale.ROOT)
                setTextViewText(R.id.widget_protocol, when {
                    protocolLabel == null -> context.getString(R.string.widget_choose_server)
                    ping != null && ping >= 0 -> context.getString(R.string.widget_protocol_ping, protocolLabel, ping)
                    else -> protocolLabel
                })
                setTextColor(R.id.widget_title, foreground)
                setTextColor(R.id.widget_protocol, foreground)
                setInt(R.id.widget_status, "setBackgroundResource", R.drawable.widget_status_pill)
                setTextColor(R.id.widget_status, foreground)
                setTextColor(R.id.widget_server, foreground)
                setInt(R.id.widget_power, "setBackgroundResource", if (connected) R.drawable.widget_power_active else R.drawable.widget_power)
                setContentDescription(R.id.widget_power, context.getString(
                    if (!state.idle) R.string.widget_turn_off else R.string.widget_turn_on,
                ))
                setBoolean(R.id.widget_power, "setEnabled", state != VpnState.STOPPING)
                setTextViewText(R.id.widget_power, context.getString(
                    if (!state.idle) R.string.widget_turn_off else R.string.widget_turn_on,
                ))
                setTextColor(R.id.widget_power, context.getColor(if (connected) R.color.widget_on_primary_container else R.color.widget_on_primary))
                setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(
                    context, 4101, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ))
                setOnClickPendingIntent(R.id.widget_power, PendingIntent.getForegroundService(
                    context, 4100,
                    Intent(context, V2NoxVpnService::class.java).setAction(
                        if (state.idle) V2NoxVpnService.ACTION_START else V2NoxVpnService.ACTION_STOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ))
            }
        }
    }
}
