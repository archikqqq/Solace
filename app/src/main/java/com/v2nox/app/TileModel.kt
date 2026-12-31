package com.v2nox.app

import android.service.quicksettings.Tile

data class TileModel(
    val state: Int,
    val subtitle: String?,
)

fun tileModelFor(state: VpnState, serverName: String?): TileModel = when (state) {
    VpnState.DISCONNECTED, VpnState.ERROR -> TileModel(
        Tile.STATE_INACTIVE, serverName ?: "Выберите сервер",
    )
    VpnState.CONNECTING, VpnState.VERIFYING, VpnState.WAITING_NETWORK, VpnState.DEGRADED, VpnState.RECOVERING -> TileModel(
        Tile.STATE_ACTIVE, state.label,
    )
    VpnState.CONNECTED -> TileModel(
        Tile.STATE_ACTIVE, serverName,
    )
    VpnState.STOPPING -> TileModel(
        Tile.STATE_INACTIVE, "Отключение…",
    )
}
