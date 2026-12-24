package org.notifledger.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import org.notifledger.app.R

private val listHeight = 320.dp

/** Picks a known category or adds a new account the user types. */
@Composable
fun AddCategoryDialog(
    categories: List<String>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val matches = remember(query, categories) { filterCategories(categories, query) }
    val typedCategory = query.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_icon_to_category)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    leadingIcon = { Icon(Lucide.Search, contentDescription = null) },
                    placeholder = { Text(stringResource(R.string.search_or_enter_category)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                CategoryMatches(matches = matches, onPick = onPick)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onPick(typedCategory) },
                enabled = typedCategory.isNotEmpty(),
            ) {
                Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun CategoryMatches(matches: List<String>, onPick: (String) -> Unit) {
    if (matches.isEmpty()) {
        Text(
            text = stringResource(R.string.no_matching_categories),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }

    LazyColumn(modifier = Modifier.fillMaxWidth().height(listHeight)) {
        items(matches, key = { it }) { account ->
            Text(
                text = account,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(account) }
                    .padding(vertical = 12.dp),
            )
        }
    }
}

private fun filterCategories(categories: List<String>, query: String): List<String> {
    val needle = query.trim()
    return if (needle.isEmpty()) categories else categories.filter { it.contains(needle, ignoreCase = true) }
}
