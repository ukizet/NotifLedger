package org.notifledger.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import org.notifledger.app.R
import org.notifledger.app.model.FilterMode
import org.notifledger.app.model.TransactionFilter

@Composable
fun FilterRow(
    filters: List<TransactionFilter>,
    maxFilters: Int,
    accountSuggestions: List<String>,
    onAdd: (String) -> Unit,
    onRename: (Int, String) -> Unit,
    onChangeCategory: (Int, String) -> Unit,
    onDelete: (Int) -> Unit,
    onToggle: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var renameIndex by remember { mutableStateOf(-1) }
    var changeIndex by remember { mutableStateOf(-1) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (filters.size < maxFilters) {
            AddFilterButton(
                isFirst = filters.isEmpty(),
                onClick = { showAddDialog = true },
                modifier = Modifier.weight(1f),
            )
        }
        filters.forEachIndexed { index, filter ->
            FilterChipItem(
                label = filter.label,
                mode = filter.mode,
                onToggle = { onToggle(index) },
                onRename = { renameIndex = index },
                onChangeCategory = { changeIndex = index },
                onDelete = { onDelete(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }

    FilterDialogs(
        filters = filters,
        accountSuggestions = accountSuggestions,
        showAddDialog = showAddDialog,
        renameIndex = renameIndex,
        changeIndex = changeIndex,
        onAdd = onAdd,
        onRename = onRename,
        onChangeCategory = onChangeCategory,
        onDismissAdd = { showAddDialog = false },
        onDismissRename = { renameIndex = -1 },
        onDismissChange = { changeIndex = -1 },
    )
}

@Composable
private fun AddFilterButton(
    isFirst: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isFirst) {
        Button(onClick = onClick, modifier = modifier) {
            AddFilterLabel()
        }
    } else {
        FilledTonalButton(onClick = onClick, modifier = modifier) {
            AddFilterLabel()
        }
    }
}

@Composable
private fun RowScope.AddFilterLabel() {
    Icon(
        Lucide.Plus,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
    )
    Spacer(Modifier.width(4.dp))
    Text(
        text = stringResource(R.string.filter_add),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun FilterDialogs(
    filters: List<TransactionFilter>,
    accountSuggestions: List<String>,
    showAddDialog: Boolean,
    renameIndex: Int,
    changeIndex: Int,
    onAdd: (String) -> Unit,
    onRename: (Int, String) -> Unit,
    onChangeCategory: (Int, String) -> Unit,
    onDismissAdd: () -> Unit,
    onDismissRename: () -> Unit,
    onDismissChange: () -> Unit,
) {
    if (showAddDialog) {
        AccountFilterDialog(
            title = stringResource(R.string.filter_add_title),
            confirmLabel = stringResource(R.string.filter_add),
            initialQuery = "",
            accountSuggestions = accountSuggestions,
            usedAccounts = filters.map { it.account },
            onConfirm = {
                onAdd(it)
                onDismissAdd()
            },
            onDismiss = onDismissAdd,
        )
    }

    if (renameIndex in filters.indices) {
        RenameFilterDialog(
            initialLabel = filters[renameIndex].label,
            onConfirm = {
                onRename(renameIndex, it)
                onDismissRename()
            },
            onDismiss = onDismissRename,
        )
    }

    if (changeIndex in filters.indices) {
        AccountFilterDialog(
            title = stringResource(R.string.filter_change_title),
            confirmLabel = stringResource(R.string.save),
            initialQuery = filters[changeIndex].account,
            accountSuggestions = accountSuggestions,
            usedAccounts = filters.filterIndexed { i, _ -> i != changeIndex }.map { it.account },
            onConfirm = {
                onChangeCategory(changeIndex, it)
                onDismissChange()
            },
            onDismiss = onDismissChange,
        )
    }
}

@Composable
private fun FilterChipItem(
    label: String,
    mode: FilterMode,
    onToggle: () -> Unit,
    onRename: () -> Unit,
    onChangeCategory: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val stateLabel = filterChipStateLabel(mode)

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        FilterChip(
            selected = mode != FilterMode.OFF,
            onClick = onToggle,
            label = {
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = { FilterChipLeadingIcon(mode) },
            colors = filterChipColors(mode),
            modifier = Modifier
                .weight(1f)
                .semantics { stateDescription = stateLabel },
        )
        Icon(
            imageVector = Lucide.ChevronDown,
            contentDescription = stringResource(R.string.filter_options),
            modifier = Modifier
                .size(FilterChipDefaults.IconSize)
                .pointerInput(Unit) {
                    detectTapGestures { menuExpanded = true }
                },
        )
        FilterChipMenu(
            expanded = menuExpanded,
            onDismiss = { menuExpanded = false },
            onRename = onRename,
            onChangeCategory = onChangeCategory,
            onDelete = onDelete,
        )
    }
}

@Composable
private fun FilterChipLeadingIcon(mode: FilterMode) {
    val icon = when (mode) {
        FilterMode.INCLUDE -> Lucide.Check
        FilterMode.EXCLUDE -> Lucide.Minus
        FilterMode.OFF -> null
    }
    if (icon != null) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(FilterChipDefaults.IconSize),
        )
    }
}

@Composable
private fun filterChipColors(mode: FilterMode): SelectableChipColors {
    val isExcluded = mode == FilterMode.EXCLUDE
    return FilterChipDefaults.filterChipColors(
        selectedContainerColor = if (isExcluded) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        selectedLabelColor = if (isExcluded) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
        selectedLeadingIconColor = if (isExcluded) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
    )
}

@Composable
private fun filterChipStateLabel(mode: FilterMode): String = stringResource(
    when (mode) {
        FilterMode.INCLUDE -> R.string.filter_state_include
        FilterMode.EXCLUDE -> R.string.filter_state_exclude
        FilterMode.OFF -> R.string.filter_state_off
    }
)

@Composable
private fun FilterChipMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onChangeCategory: () -> Unit,
    onDelete: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.filter_menu_rename)) },
            onClick = {
                onDismiss()
                onRename()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.filter_menu_change)) },
            onClick = {
                onDismiss()
                onChangeCategory()
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    stringResource(R.string.filter_menu_delete),
                    color = MaterialTheme.colorScheme.error,
                )
            },
            onClick = {
                onDismiss()
                onDelete()
            },
        )
    }
}

@Composable
private fun AccountFilterDialog(
    title: String,
    confirmLabel: String,
    initialQuery: String,
    accountSuggestions: List<String>,
    usedAccounts: List<String>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf(initialQuery) }
    val trimmedQuery = query.trim()
    val matchedAccount = accountSuggestions.firstOrNull { it == trimmedQuery }
    val isDuplicate = matchedAccount != null && matchedAccount in usedAccounts
    val canConfirm = matchedAccount != null && !isDuplicate
    val supportingText = when {
        trimmedQuery.isEmpty() -> null
        matchedAccount == null -> stringResource(R.string.filter_account_invalid)
        isDuplicate -> stringResource(R.string.filter_account_duplicate)
        else -> null
    }
    val suggestions = accountSuggestions
        .filter { it.contains(trimmedQuery, ignoreCase = true) && it !in usedAccounts }
        .take(6)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            AccountFilterContent(
                query = query,
                onQueryChange = { query = it },
                supportingText = supportingText,
                suggestions = suggestions,
                onSuggestionClick = { query = it },
            )
        },
        confirmButton = {
            TextButton(
                onClick = { matchedAccount?.let(onConfirm) },
                enabled = canConfirm,
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun AccountFilterContent(
    query: String,
    onQueryChange: (String) -> Unit,
    supportingText: String?,
    suggestions: List<String>,
    onSuggestionClick: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text(stringResource(R.string.filter_account_label)) },
            singleLine = true,
            supportingText = if (supportingText != null) {
                { Text(supportingText) }
            } else {
                null
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (suggestions.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                suggestions.forEach { suggestion ->
                    AccountSuggestionItem(suggestion) { onSuggestionClick(suggestion) }
                }
            }
        }
    }
}

@Composable
private fun AccountSuggestionItem(suggestion: String, onClick: () -> Unit) {
    Text(
        text = suggestion,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    )
}

@Composable
private fun RenameFilterDialog(
    initialLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var label by remember { mutableStateOf(initialLabel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.filter_rename_title)) },
        text = {
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text(stringResource(R.string.filter_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(label.trim()) },
                enabled = label.isNotBlank(),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
