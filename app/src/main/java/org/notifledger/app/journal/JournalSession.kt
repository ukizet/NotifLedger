package org.notifledger.app.journal

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.notifledger.app.NotifLedgerApp

class JournalSession(private val app: NotifLedgerApp) {

    private val _entries = MutableStateFlow<List<JournalEntry>>(emptyList())
    val entries: StateFlow<List<JournalEntry>> = _entries.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    suspend fun refresh(): Boolean {
        val path = app.settings.journalPath.first()
        if (path.isBlank()) {
            _entries.value = emptyList()
            _isLoading.value = false
            return true
        }
        val content = app.journalRepository.read(path)
        if (content == null) {
            _isLoading.value = false
            return false
        }
        _entries.value = withContext(Dispatchers.Default) { JournalWriter.readAll(content) }
        _isLoading.value = false
        return true
    }

    fun apply(entries: List<JournalEntry>) {
        _entries.value = entries
    }
}
