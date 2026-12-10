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

/**
 * A Material assist chip that opens a menu — the M3 pattern for a compact
 * control whose label carries the current choice. [menu] is handed a dismiss
 * callback so that picking an item closes the menu again.
 *
 * [contentDescription] replaces the label for screen readers, for labels that
 * only read as a value next to their neighbours (a bare page size, say).
 *
 * [fillWidth] stretches the chip to the width its modifier is given, with the
 * chevron parked at the far end; without it the chip hugs its label.
 */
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
                    // The chevron travels inside the label here: a chip-level
                    // trailing icon would be measured after a label that
                    // already took the whole row, leaving it no width.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ChipLabel(text = label, modifier = Modifier.weight(1f))
                        ChipChevron()
                    }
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
