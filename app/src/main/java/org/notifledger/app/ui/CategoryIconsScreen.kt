package org.notifledger.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import org.notifledger.app.R
import org.notifledger.app.ui.components.AddCategoryDialog
import org.notifledger.app.ui.components.CategoryIcon
import org.notifledger.app.ui.components.IconPickerDialog
import org.notifledger.app.ui.components.NotifLedgerTopAppBar

/** The pane: the categories the user added, each with the icon they chose. */
@Composable
fun CategoryIconsScreen(
    viewModel: CategoryIconsViewModel,
    onBack: () -> Unit,
) {
    val categories by viewModel.trackedCategories.collectAsState()
    val icons by viewModel.categoryIcons.collectAsState()
    val availableCategories by viewModel.availableCategories.collectAsState()
    var pickingAccount by remember { mutableStateOf<String?>(null) }
    var isAddingCategory by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            NotifLedgerTopAppBar(
                title = stringResource(R.string.category_icons),
                onBack = onBack,
            )
        },
    ) { padding ->
        CategoryIconsContent(
            categories = categories,
            icons = icons,
            onAddClick = { isAddingCategory = true },
            onPickAccount = { pickingAccount = it },
            onRemoveAccount = viewModel::removeCategory,
            modifier = Modifier.padding(padding),
        )
    }

    if (isAddingCategory) {
        AddCategoryDialog(
            categories = availableCategories,
            onPick = { account ->
                viewModel.addCategory(account)
                isAddingCategory = false
            },
            onDismiss = { isAddingCategory = false },
        )
    }

    pickingAccount?.let { account ->
        IconPickerDialog(
            selectedIcon = icons[account],
            onPick = { iconId ->
                viewModel.setIcon(account, iconId)
                pickingAccount = null
            },
            onDismiss = { pickingAccount = null },
        )
    }
}

@Composable
private fun CategoryIconsContent(
    categories: List<String>,
    icons: Map<String, String>,
    onAddClick: () -> Unit,
    onPickAccount: (String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        OutlinedButton(onClick = onAddClick) {
            Text(stringResource(R.string.add_icon_to_category))
        }

        Spacer(Modifier.height(12.dp))

        if (categories.isEmpty()) {
            Text(
                text = stringResource(R.string.category_icons_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn {
                items(categories) { account ->
                    CategoryIconRow(
                        account = account,
                        iconId = icons[account],
                        onClick = { onPickAccount(account) },
                        onRemove = { onRemoveAccount(account) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryIconRow(
    account: String,
    iconId: String?,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = account,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(vertical = 16.dp),
            )
            CategoryIcon(
                iconId = iconId,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            IconButton(onClick = onRemove) {
                Icon(Lucide.X, contentDescription = stringResource(R.string.remove))
            }
        }
    }
}
