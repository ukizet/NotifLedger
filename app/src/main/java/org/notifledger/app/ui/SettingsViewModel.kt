package org.notifledger.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.notifledger.app.NotifLedgerApp
import org.notifledger.app.log.AppLogger
import org.notifledger.app.model.ColorSource
import org.notifledger.app.model.DisplayMode
import org.notifledger.app.parser.ParserEngine
import org.notifledger.app.settings.SettingsManager

/** State for the settings screen. */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = getApplication<NotifLedgerApp>()

    val defaultAccount = app.settings.defaultAccount.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsManager.DEFAULT_ACCOUNT
    )

    val defaultCurrency = app.settings.defaultCurrency.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsManager.DEFAULT_CURRENCY
    )

    val journalPath = app.settings.journalPath.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), ""
    )

    val filterLimit = app.settings.filterRowLimit.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsManager.DEFAULT_FILTER_ROW_LIMIT
    )

    val displayMode = app.settings.displayMode.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsManager.DEFAULT_DISPLAY_MODE
    )

    val colorSource = app.settings.colorSource.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsManager.DEFAULT_COLOR_SOURCE
    )

    val blackBackground = app.settings.blackBackground.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsManager.DEFAULT_BLACK_BACKGROUND
    )

    val undoBufferSize = app.settings.undoBufferSize.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsManager.DEFAULT_UNDO_BUFFER_SIZE
    )

    fun setJournalPath(path: String) {
        app.writeScope.launch { app.settings.setJournalPath(path) }
    }

    fun setDefaultAccount(account: String) {
        app.writeScope.launch { app.settings.setDefaultAccount(account) }
    }

    fun setDefaultCurrency(currency: String) {
        app.writeScope.launch { app.settings.setDefaultCurrency(currency) }
    }

    fun setFilterLimit(limit: Int) {
        app.writeScope.launch { app.settings.setFilterRowLimit(limit) }
    }

    fun setDisplayMode(mode: DisplayMode) {
        app.writeScope.launch { app.settings.setDisplayMode(DisplayMode.toValue(mode)) }
    }

    fun setColorSource(source: ColorSource) {
        app.writeScope.launch { app.settings.setColorSource(ColorSource.toValue(source)) }
    }

    fun setBlackBackground(enabled: Boolean) {
        app.writeScope.launch { app.settings.setBlackBackground(enabled) }
    }

    fun setUndoBufferSize(size: Int) {
        app.writeScope.launch { app.settings.setUndoBufferSize(size) }
    }

    /**
     * Parses a pasted notification and appends the result, returning what
     * happened so the Test dialog can show it. Lives here because the Test
     * entry moved from the bottom bar into Settings.
     */
    suspend fun simulateNotification(title: String, text: String): String {
        val defaultAccount = app.settings.defaultAccount.first()
        val defaultCurrency = app.settings.defaultCurrency.first()

        AppLogger.info("Simulate", "Simulating notification")

        val result = ParserEngine.parse(title, text, "expenses:unknown", defaultAccount, defaultCurrency)
        if (result == null) {
            AppLogger.warn("Simulate", "No number found")
            return "No number found in notification text."
        }

        val path = app.settings.journalPath.first()
        if (path.isBlank()) {
            AppLogger.warn("Simulate", "No journal file set")
            return "No journal file set."
        }
        val writeResult = app.journalRepository.append(path, result)
        if (writeResult == null) return "Save failed — see Logs"
        app.journalSession.apply(writeResult.entries)
        val message = "Written: ${result.date} ${result.payee} — ${result.postings.firstOrNull()?.let { "${it.amount} ${it.currency}" } ?: ""}"
        AppLogger.info("Simulate", "Notification written ${result.date}")
        return message
    }
}
