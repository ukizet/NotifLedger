package org.notifledger.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.input.KeyboardType
import org.notifledger.app.R
import org.notifledger.app.ui.components.DropdownChip

/** Page sizes the size menu offers; every other size goes through the dialog. */
private val pageSizePresets = listOf(10, 20, 50, 100)

/**
 * The page-size chip beside the pager. Only the number fits on the chip, so
 * the menu spells the choices out.
 */
@Composable
internal fun PageSizeMenu(
    pageLimit: Int,
    onPageLimitChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isChoosingCustomSize by remember { mutableStateOf(false) }

    DropdownChip(
        label = pageLimit.toString(),
        contentDescription = stringResource(R.string.page_size_value, pageLimit),
        modifier = modifier,
    ) { dismiss ->
        pageSizePresets.forEach { size ->
            DropdownMenuItem(
                text = { Text(stringResource(R.string.page_per_page, size)) },
                onClick = {
                    onPageLimitChange(size)
                    dismiss()
                },
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.page_size_custom)) },
            onClick = {
                isChoosingCustomSize = true
                dismiss()
            },
        )
    }

    if (isChoosingCustomSize) {
        PageSizeDialog(
            initialLimit = pageLimit,
            onConfirm = {
                onPageLimitChange(it)
                isChoosingCustomSize = false
            },
            onDismiss = { isChoosingCustomSize = false },
        )
    }
}

@Composable
private fun PageSizeDialog(
    initialLimit: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var sizeInput by remember { mutableStateOf(initialLimit.toString()) }
    val newLimit = sizeInput.toIntOrNull()?.takeIf { it > 0 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.page_size)) },
        text = {
            OutlinedTextField(
                value = sizeInput,
                onValueChange = { sizeInput = it.filter(Char::isDigit) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { newLimit?.let(onConfirm) },
                enabled = newLimit != null,
            ) {
                Text(stringResource(R.string.done))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
