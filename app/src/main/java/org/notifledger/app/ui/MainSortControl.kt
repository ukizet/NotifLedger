package org.notifledger.app.ui

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowUpDown
import com.composables.icons.lucide.Lucide
import org.notifledger.app.R
import org.notifledger.app.model.SortOrder
import org.notifledger.app.ui.components.DropdownChip

/** The sort-order chip above the journal list; its label is the active order. */
@Composable
internal fun SortControl(
    sortOrder: SortOrder,
    onSortOrderChange: (SortOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownChip(
        label = sortLabel(sortOrder),
        leadingIcon = Lucide.ArrowUpDown,
        fillWidth = true,
        modifier = modifier,
    ) { dismiss ->
        SortOrder.entries.forEach { order ->
            DropdownMenuItem(
                text = { Text(sortLabel(order)) },
                onClick = {
                    onSortOrderChange(order)
                    dismiss()
                },
            )
        }
    }
}

@Composable
private fun sortLabel(key: SortOrder): String = when (key) {
    SortOrder.NewestFirst -> stringResource(R.string.sort_newest_first)
    SortOrder.OldestFirst -> stringResource(R.string.sort_oldest_first)
    SortOrder.HighestAmount -> stringResource(R.string.sort_highest_amount)
    SortOrder.LowestAmount -> stringResource(R.string.sort_lowest_amount)
    SortOrder.PayeeAscending -> stringResource(R.string.sort_payee_ascending)
    SortOrder.PayeeDescending -> stringResource(R.string.sort_payee_descending)
    SortOrder.AccountAscending -> stringResource(R.string.sort_account_ascending)
    SortOrder.AccountDescending -> stringResource(R.string.sort_account_descending)
    SortOrder.CurrencyAscending -> stringResource(R.string.sort_currency_ascending)
    SortOrder.CurrencyDescending -> stringResource(R.string.sort_currency_descending)
}
