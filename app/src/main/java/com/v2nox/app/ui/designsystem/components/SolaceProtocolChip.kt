package com.v2nox.app.ui.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.designsystem.SolacePreview
import com.v2nox.app.ui.designsystem.SolacePreviews
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceSpacing
import com.v2nox.app.ui.designsystem.tokens.SolaceShapes

enum class SolaceProtocol(val label: String) {
    VLESS("VLESS"),
    VMess("VMess"),
    Trojan("Trojan"),
    Shadowsocks("Shadowsocks"),
    WireGuard("WireGuard"),
    Hysteria2("Hysteria2"),
}

@Composable
fun SolaceProtocolChip(protocol: SolaceProtocol, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(SolaceShapes.chip),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = protocol.label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@SolacePreviews
@Composable
private fun SolaceProtocolChipPreview() = SolacePreview {
    Row(horizontalArrangement = Arrangement.spacedBy(LocalSolaceSpacing.current.chipGap)) {
        SolaceProtocolChip(SolaceProtocol.VLESS)
        SolaceProtocolChip(SolaceProtocol.WireGuard)
    }
}
