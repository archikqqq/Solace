package com.v2nox.app.ui.designsystem.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.v2nox.app.ui.designsystem.SolacePreview
import com.v2nox.app.ui.designsystem.SolacePreviews

@Composable
fun SolaceSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        action?.invoke()
    }
}

@SolacePreviews
@Composable
private fun SolaceSectionHeaderPreview() = SolacePreview {
    SolaceSectionHeader("Profiles") {
        TextButton(onClick = {}) { Text("View all") }
    }
}
