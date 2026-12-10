package org.notifledger.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.iconList
import org.notifledger.app.R

private val gridHeight = 320.dp
private val choiceIconSize = 24.dp
private const val gridColumns = 4

/**
 * The whole Lucide catalogue as a searchable grid. Picking an icon returns its
 * id; picking "Default" returns null so the account inherits its parent's icon.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IconPickerDialog(
    selectedIcon: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val allIcons = remember { Lucide.iconList() }
    var query by remember { mutableStateOf("") }
    val icons = remember(query, allIcons) { filterIcons(allIcons, query) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.choose_icon)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    leadingIcon = { Icon(Lucide.Search, contentDescription = null) },
                    placeholder = { Text(stringResource(R.string.icon_search)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    modifier = Modifier.fillMaxWidth().height(gridHeight),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    item {
                        IconChoice(
                            iconId = null,
                            label = stringResource(R.string.icon_default),
                            selected = selectedIcon == null,
                            onPick = onPick,
                        )
                    }
                    items(icons, key = { it }) { iconId ->
                        IconChoice(
                            iconId = iconId,
                            label = iconId,
                            selected = iconId == selectedIcon,
                            onPick = onPick,
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** Icon over name: the picture is what the user picks, the name is the caption. */
@Composable
private fun IconChoice(
    iconId: String?,
    label: String,
    selected: Boolean,
    onPick: (String?) -> Unit,
) {
    val background = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable { onPick(iconId) }
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CategoryIcon(
            iconId = iconId,
            contentDescription = null,
            modifier = Modifier.size(choiceIconSize),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

private fun filterIcons(icons: List<String>, query: String): List<String> {
    val needle = query.trim().replace(' ', '-').lowercase()
    return if (needle.isEmpty()) icons else icons.filter { it.contains(needle) }
}
