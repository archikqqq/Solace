package com.v2nox.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.components.SegmentedListItem
import com.v2nox.app.ui.components.contentSurface
import com.v2nox.app.ui.components.LocalSolaceHaze
import com.v2nox.app.ui.components.modalGlass
import com.v2nox.app.ui.components.segmentedItemShape
import com.v2nox.app.ui.theme.SolaceStandardMotion

internal fun Context.copyProfile(name: String, payload: String) {
    val clip = ClipData.newPlainText(name, payload)
    clip.description.extras = PersistableBundle().apply {
        putBoolean("android.content.extra.IS_SENSITIVE", true)
    }
    getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProfileCard(
    config: ServerConfig,
    index: Int,
    count: Int,
    selected: Boolean,
    pingMs: Long?,
    pinging: Boolean,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onPing: () -> Unit = {},
    onEditConfig: () -> Unit = {},
    onShowQr: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = SolaceStandardMotion.fastSpatialSpec(),
        label = "profileCardScale",
    )
    val container by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer else scheme.surfaceContainer,
        animationSpec = SolaceStandardMotion.defaultEffectsSpec(),
        label = "profileSelection",
    )
    val contentColor = if (selected) scheme.onPrimaryContainer else scheme.onSurface
    val details = remember(config) { profileBadges(config) }
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        onClick = onSelect,
        shape = segmentedItemShape(index, count),
        interactionSource = interactionSource,
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = contentColor,
        ),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(Modifier.contentSurface(segmentedItemShape(index, count), container, selected))
            .semantics {
                this.selected = selected
                role = Role.RadioButton
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = if (selected) CircleShape else RoundedCornerShape(14.dp),
                color = if (selected) scheme.primary else scheme.surfaceContainerHigh,
                contentColor = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.Check else Icons.Rounded.Dns,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = config.name,
                    style = if (selected) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    (listOf(config.protocol.uppercase()) + details).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) contentColor else scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (pinging) CircularWavyProgressIndicator(Modifier.size(18.dp))
            else if (pingMs != null) Text(
                if (pingMs < 0) "Ошибка" else "$pingMs мс",
                color = when {
                    pingMs < 0 || pingMs >= 300 -> scheme.error
                    selected -> contentColor
                    pingMs >= 150 -> scheme.onSurfaceVariant
                    else -> scheme.tertiary
                },
                style = MaterialTheme.typography.labelLargeEmphasized,
            )
            IconButton(onClick = { menuExpanded = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Действия для ${config.name}")
            }
        }
    }

    if (menuExpanded) {
        val payload = config.rawUrl ?: config.fullConfigJson ?: config.outboundJson.orEmpty()
        ModalBottomSheet(
            onDismissRequest = { menuExpanded = false },
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
            containerColor = if (LocalSolaceHaze.current == null) scheme.surfaceContainerHigh else Color.Transparent,
            modifier = if (LocalSolaceHaze.current == null) Modifier else
                Modifier.modalGlass(androidx.compose.material3.BottomSheetDefaults.ExpandedShape),
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(config.name, style = MaterialTheme.typography.headlineMediumEmphasized)
                Text("${config.protocol} · ${config.address}:${config.port}", Modifier.padding(bottom = 16.dp),
                    color = scheme.onSurfaceVariant)
                @Composable
                fun Action(index: Int, title: String, icon: ImageVector, action: () -> Unit) {
                    SegmentedListItem(
                        headline = title, index = index, count = 6,
                        enabled = index != 2 || payload.isNotBlank(),
                        contentColor = if (index == 5) scheme.error else scheme.onSurface,
                        leadingContent = { Icon(icon, null, tint = if (index == 5) scheme.error else scheme.primary) },
                        onClick = { menuExpanded = false; action() },
                    )
                }
                Action(0, "Показать QR-код", Icons.Rounded.QrCode2, onShowQr)
                Action(1, "Изменить профиль", Icons.Rounded.Edit, onEditConfig)
                Action(2, if (config.rawUrl != null) "Скопировать ссылку" else "Скопировать JSON", Icons.Rounded.ContentCopy) {
                    context.copyProfile(config.name, payload)
                }
                Action(3, "Переименовать", Icons.Rounded.DriveFileRenameOutline, onRename)
                Action(4, "Проверить пинг", Icons.Rounded.NetworkCheck, onPing)
                Action(5, "Удалить профиль", Icons.Rounded.DeleteOutline, onDelete)
            }
        }
    }
}
