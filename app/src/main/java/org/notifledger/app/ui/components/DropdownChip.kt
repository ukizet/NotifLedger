package org.notifledger.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Lucide

private val chipIconSize = 18.dp

@Composable
internal fun DropdownChip(
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    contentDescription: String? = null,
    fillWidth: Boolean = false,
    menu: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    var isExpanded by remember { mutableStateOf(false) }
    val dismiss = { isExpanded = false }

    Box(modifier = modifier) {
        AssistChip(
            onClick = { isExpanded = true },
            label = {
                if (fillWidth) {
                    ChipLabelWithChevron(label)
                } else {
                    ChipLabel(text = label)
                }
            },
            leadingIcon = if (leadingIcon != null) {
                { Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(chipIconSize)) }
            } else {
                null
            },
            trailingIcon = if (fillWidth) {
                null
            } else {
                { ChipChevron() }
            },
            modifier = contentDescription?.let { description ->
                Modifier.semantics { this.contentDescription = description }
            } ?: Modifier,
        )
        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = dismiss,
        ) {
            menu(dismiss)
        }
    }
}

@Composable
private fun ChipLabelWithChevron(label: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChipLabel(text = label, modifier = Modifier.weight(1f))
        ChipChevron()
    }
}

@Composable
private fun ChipLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun ChipChevron() {
    Icon(Lucide.ChevronDown, contentDescription = null, modifier = Modifier.size(chipIconSize))
}
