package org.notifledger.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.BellOff
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.notifledger.app.R
import org.notifledger.app.model.ColorSource
import org.notifledger.app.model.DisplayMode
import org.notifledger.app.ui.components.EditableSettingRow
import org.notifledger.app.ui.components.NotifLedgerTopAppBar
import org.notifledger.app.ui.components.SimulateNotificationDialog
import org.notifledger.app.ui.util.rememberListenerEnabled

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onNavigateToSources: () -> Unit,
    onNavigateToLogs: () -> Unit,
) {
    val context = LocalContext.current
    val defaultAccount by viewModel.defaultAccount.collectAsState()
    val defaultCurrency by viewModel.defaultCurrency.collectAsState()
    val filterLimit by viewModel.filterLimit.collectAsState()
    val undoBufferSize by viewModel.undoBufferSize.collectAsState()
    val journalPath by viewModel.journalPath.collectAsState()
    val displayMode by viewModel.displayMode.collectAsState()
    val colorSource by viewModel.colorSource.collectAsState()
    val blackBackground by viewModel.blackBackground.collectAsState()
    val isListening = rememberListenerEnabled(context)
    var showSimulateDialog by remember { mutableStateOf(false) }

    val pickFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(it, flags)
            viewModel.setJournalPath(it.toString())
        }
    }

    Scaffold(
        topBar = {
            NotifLedgerTopAppBar(
                title = stringResource(R.string.settings),
                onBack = onBack,
            )
        },
    ) { padding ->
        SettingsContent(
            defaultAccount = defaultAccount,
            defaultCurrency = defaultCurrency,
            filterLimit = filterLimit,
            undoBufferSize = undoBufferSize,
            journalPath = journalPath,
            displayMode = DisplayMode.fromValue(displayMode),
            colorSource = ColorSource.fromValue(colorSource),
            blackBackground = blackBackground,
            isListening = isListening,
            onSelectJournalFile = { pickFileLauncher.launch(arrayOf("*/*")) },
            onNavigateToSources = onNavigateToSources,
            onNavigateToLogs = onNavigateToLogs,
            onShowSimulate = { showSimulateDialog = true },
            onSaveDefaultAccount = viewModel::setDefaultAccount,
            onSaveDefaultCurrency = viewModel::setDefaultCurrency,
            onSaveFilterLimit = viewModel::setFilterLimit,
            onSaveUndoBufferSize = viewModel::setUndoBufferSize,
            onDisplayModeChange = viewModel::setDisplayMode,
            onColorSourceChange = viewModel::setColorSource,
            onBlackBackgroundChange = viewModel::setBlackBackground,
            modifier = Modifier.padding(padding),
        )
    }

    if (showSimulateDialog) {
        SimulateNotificationDialog(
            onSimulate = viewModel::simulateNotification,
            onDismiss = { showSimulateDialog = false },
        )
    }
}

@Composable
private fun SettingsContent(
    defaultAccount: String,
    defaultCurrency: String,
    filterLimit: Int,
    undoBufferSize: Int,
    journalPath: String,
    displayMode: DisplayMode,
    colorSource: ColorSource,
    blackBackground: Boolean,
    isListening: Boolean,
    onSelectJournalFile: () -> Unit,
    onNavigateToSources: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onShowSimulate: () -> Unit,
    onSaveDefaultAccount: (String) -> Unit,
    onSaveDefaultCurrency: (String) -> Unit,
    onSaveFilterLimit: (Int) -> Unit,
    onSaveUndoBufferSize: (Int) -> Unit,
    onDisplayModeChange: (DisplayMode) -> Unit,
    onColorSourceChange: (ColorSource) -> Unit,
    onBlackBackgroundChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        ListenerStatusCard(isListening = isListening)

        Spacer(Modifier.height(12.dp))

        JournalFileCard(
            journalPath = journalPath,
            onSelectFile = onSelectJournalFile,
        )

        Spacer(Modifier.height(12.dp))

        DisplayModeSettingRow(
            mode = displayMode,
            onModeChange = onDisplayModeChange,
        )

        Spacer(Modifier.height(12.dp))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ColorSourceSettingRow(
                source = colorSource,
                onSourceChange = onColorSourceChange,
            )

            Spacer(Modifier.height(12.dp))
        }

        DarkThemeSettingRow(
            blackBackground = blackBackground,
            onBlackBackgroundChange = onBlackBackgroundChange,
        )

        Spacer(Modifier.height(12.dp))

        SettingsCard(
            title = stringResource(R.string.notification_sources),
            hint = stringResource(R.string.notif_sources_intro),
            onClick = onNavigateToSources,
        )

        Spacer(Modifier.height(12.dp))

        SettingsCard(
            title = stringResource(R.string.logs),
            hint = stringResource(R.string.logs_hint),
            onClick = onNavigateToLogs,
        )

        Spacer(Modifier.height(12.dp))

        SettingsCard(
            title = stringResource(R.string.test_notification),
            hint = stringResource(R.string.test_notification_hint),
            onClick = onShowSimulate,
            showChevron = false,
        )

        Spacer(Modifier.height(12.dp))

        EditableSettingRow(
            title = stringResource(R.string.default_account),
            value = defaultAccount,
            onSave = onSaveDefaultAccount,
        )

        Spacer(Modifier.height(12.dp))

        EditableSettingRow(
            title = stringResource(R.string.default_currency),
            value = defaultCurrency,
            onSave = onSaveDefaultCurrency,
        )

        Spacer(Modifier.height(12.dp))

        EditableIntSettingRow(
            title = stringResource(R.string.filter_row_limit),
            value = filterLimit,
            onSave = onSaveFilterLimit,
        )

        Spacer(Modifier.height(12.dp))

        EditableIntSettingRow(
            title = stringResource(R.string.undo_buffer_size),
            value = undoBufferSize,
            onSave = onSaveUndoBufferSize,
        )
    }
}

@Composable
private fun JournalFileCard(journalPath: String, onSelectFile: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.journal_file), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (journalPath.isNotBlank()) Uri.decode(journalPath)
                else stringResource(R.string.not_set),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onSelectFile) {
                Text(stringResource(R.string.select_journal_file))
            }
        }
    }
}

/** A settings entry: opens a screen, or runs an action when [showChevron] is false. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsCard(
    title: String,
    hint: String,
    onClick: () -> Unit,
    showChevron: Boolean = true,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (showChevron) {
                Icon(Lucide.ChevronRight, contentDescription = null)
            }
        }
    }
}

/** Journal list or sortable table — one switch, because there are only two views. */
@Composable
private fun DisplayModeSettingRow(mode: DisplayMode, onModeChange: (DisplayMode) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.display_mode), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        if (mode == DisplayMode.Table) R.string.display_mode_table_hint
                        else R.string.display_mode_journal_hint
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = mode == DisplayMode.Table,
                onCheckedChange = { isTable ->
                    onModeChange(if (isTable) DisplayMode.Table else DisplayMode.Journal)
                },
            )
        }
    }
}

/** Pure black or the Material baseline neutrals, whatever the colour source is. */
@Composable
private fun DarkThemeSettingRow(blackBackground: Boolean, onBlackBackgroundChange: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.preferred_dark_theme), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        if (blackBackground) R.string.preferred_dark_theme_black
                        else R.string.preferred_dark_theme_dark
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = blackBackground,
                onCheckedChange = onBlackBackgroundChange,
            )
        }
    }
}

/** Wallpaper colours or the app's own schemes — Android 12 and later only. */
@Composable
private fun ColorSourceSettingRow(source: ColorSource, onSourceChange: (ColorSource) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.color_source), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        if (source == ColorSource.Dynamic) R.string.color_source_dynamic_hint
                        else R.string.color_source_amoled_hint
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = source == ColorSource.Dynamic,
                onCheckedChange = { isDynamic ->
                    onSourceChange(if (isDynamic) ColorSource.Dynamic else ColorSource.BuiltIn)
                },
            )
        }
    }
}

/** A numeric setting: shows its value, and swaps in a field to change it. */
@Composable
private fun EditableIntSettingRow(title: String, value: Int, onSave: (Int) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            if (editing) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { new -> input = new.filter { it.isDigit() } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    TextButton(onClick = { editing = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            val parsed = input.toIntOrNull()
                            if (parsed != null && parsed > 0) {
                                onSave(parsed)
                                editing = false
                            }
                        },
                    ) {
                        Text(stringResource(R.string.save))
                    }
                }
            } else {
                Text(value.toString(), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = {
                    input = value.toString()
                    editing = true
                }) {
                    Text(stringResource(R.string.change))
                }
            }
        }
    }
}

@Composable
private fun ListenerStatusCard(isListening: Boolean) {
    val context = LocalContext.current
    val containerColor = if (isListening)
        MaterialTheme.colorScheme.primaryContainer
    else
        MaterialTheme.colorScheme.errorContainer
    val onContainerColor = if (isListening)
        MaterialTheme.colorScheme.onPrimaryContainer
    else
        MaterialTheme.colorScheme.onErrorContainer

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isListening) Lucide.Bell else Lucide.BellOff,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = onContainerColor,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isListening)
                        stringResource(R.string.listener_status_on)
                    else
                        stringResource(R.string.listener_status_off),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = if (isListening)
                        stringResource(R.string.listener_status_on_hint)
                    else
                        stringResource(R.string.listener_status_off_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!isListening) {
                OutlinedButton(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                        )
                    },
                ) {
                    Text(stringResource(R.string.enable))
                }
            }
        }
    }
}
