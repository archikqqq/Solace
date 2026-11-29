package com.v2nox.app.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.designsystem.SolacePreview
import com.v2nox.app.ui.designsystem.SolacePreviews
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceExtendedColors
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceSpacing
import com.v2nox.app.ui.designsystem.tokens.SolaceShapes
import com.v2nox.app.ui.designsystem.tokens.SolaceSignalColor
import com.v2nox.app.ui.designsystem.tokens.SolaceTypography

enum class SolaceConnectionState { Connected, Connecting, Disconnected, Error }

enum class SolacePingQuality { Good, Medium, Bad }

@Composable
fun SolaceStatusBadge(
    state: SolaceConnectionState,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalSolaceExtendedColors.current
    val role = when (state) {
        SolaceConnectionState.Connected -> colors.connected
        SolaceConnectionState.Connecting -> colors.connecting
        SolaceConnectionState.Disconnected -> colors.disconnected
        SolaceConnectionState.Error -> colors.error
    }
    Badge(label, role, MaterialTheme.typography.labelMedium, modifier)
}

@Composable
fun SolaceStatusBadge(
    quality: SolacePingQuality,
    label: String,
    qualityDescription: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalSolaceExtendedColors.current
    val role = when (quality) {
        SolacePingQuality.Good -> colors.pingGood
        SolacePingQuality.Medium -> colors.pingMedium
        SolacePingQuality.Bad -> colors.pingBad
    }
    Badge(label, role, SolaceTypography.ping, modifier.semantics(mergeDescendants = true) {
        contentDescription = qualityDescription
    })
}

@Composable
private fun Badge(
    label: String,
    role: SolaceSignalColor,
    style: TextStyle,
    modifier: Modifier,
) {
    Surface(
        modifier = modifier,
        shape = SolaceShapes.pill,
        color = role.container,
        contentColor = role.content,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(6.dp).background(role.content, SolaceShapes.pill))
            Text(label, style = style)
        }
    }
}

@SolacePreviews
@Composable
private fun SolaceStatusBadgePreview() = SolacePreview {
    Row(horizontalArrangement = Arrangement.spacedBy(LocalSolaceSpacing.current.chipGap)) {
        SolaceStatusBadge(SolaceConnectionState.Connected, "Connected")
        SolaceStatusBadge(SolacePingQuality.Good, "24 ms", "Good latency")
    }
}
