package org.notifledger.app.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import org.notifledger.app.journal.JournalHistory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsManager(private val dataStore: DataStore<Preferences>) {

    val journalPath: Flow<String>
        get() = dataStore.data.map { prefs ->
            prefs[JOURNAL_PATH] ?: ""
        }

    val defaultAccount: Flow<String>
        get() = dataStore.data.map { prefs ->
            prefs[DEFAULT_ACCOUNT_KEY] ?: DEFAULT_ACCOUNT
        }

    val defaultCurrency: Flow<String>
        get() = dataStore.data.map { prefs ->
            prefs[DEFAULT_CURRENCY_KEY] ?: DEFAULT_CURRENCY
        }

    val displayMode: Flow<String>
        get() = dataStore.data.map { prefs ->
            prefs[DISPLAY_MODE] ?: DEFAULT_DISPLAY_MODE
        }

    val colorSource: Flow<String>
        get() = dataStore.data.map { prefs ->
            prefs[COLOR_SOURCE] ?: DEFAULT_COLOR_SOURCE
        }

    val undoBufferSize: Flow<Int>
        get() = dataStore.data.map { prefs ->
            prefs[UNDO_BUFFER_SIZE] ?: DEFAULT_UNDO_BUFFER_SIZE
        }

    val blackBackground: Flow<Boolean>
        get() = dataStore.data.map { prefs ->
            prefs[BLACK_BACKGROUND] ?: DEFAULT_BLACK_BACKGROUND
        }

    val sortOrder: Flow<String>
        get() = dataStore.data.map { prefs ->
            prefs[SORT_ORDER] ?: "newest_first"
        }

    val pageLimit: Flow<Int>
        get() = dataStore.data.map { prefs ->
            prefs[PAGE_LIMIT] ?: 20
        }

    val filterRowLimit: Flow<Int>
        get() = dataStore.data.map { prefs ->
            prefs[FILTER_ROW_LIMIT] ?: DEFAULT_FILTER_ROW_LIMIT
        }

    val categoryIcons: Flow<Map<String, String>>
        get() = dataStore.data.map { prefs ->
            SettingsCodecs.decodeCategoryIcons(prefs[CATEGORY_ICONS] ?: "")
        }

    val notificationSources: Flow<List<String>>
        get() = dataStore.data.map { prefs ->
            SettingsCodecs.decodeSources(prefs[NOTIF_SOURCES] ?: "")
        }

    val processedNotificationIds: Flow<String>
        get() = dataStore.data.map { prefs ->
            prefs[PROCESSED_NOTIFICATION_IDS] ?: ""
        }

    suspend fun setJournalPath(path: String) {
        dataStore.edit { prefs ->
            prefs[JOURNAL_PATH] = path
        }
    }

    suspend fun setDefaultAccount(account: String) {
        dataStore.edit { prefs ->
            prefs[DEFAULT_ACCOUNT_KEY] = account
        }
    }

    suspend fun setDefaultCurrency(currency: String) {
        dataStore.edit { prefs ->
            prefs[DEFAULT_CURRENCY_KEY] = currency
        }
    }

    suspend fun setDisplayMode(mode: String) {
        dataStore.edit { prefs ->
            prefs[DISPLAY_MODE] = mode
        }
    }

    suspend fun setColorSource(source: String) {
        dataStore.edit { prefs ->
            prefs[COLOR_SOURCE] = source
        }
    }

    suspend fun setBlackBackground(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[BLACK_BACKGROUND] = enabled
        }
    }

    suspend fun setUndoBufferSize(size: Int) {
        dataStore.edit { prefs ->
            prefs[UNDO_BUFFER_SIZE] = SettingsCodecs.normalizeUndoBufferSize(size)
        }
    }

    suspend fun setSortOrder(order: String) {
        dataStore.edit { prefs ->
            prefs[SORT_ORDER] = order
        }
    }

    suspend fun setPageLimit(limit: Int) {
        dataStore.edit { prefs ->
            prefs[PAGE_LIMIT] = limit
        }
    }

    suspend fun setFilterRowLimit(limit: Int) {
        dataStore.edit { prefs ->
            prefs[FILTER_ROW_LIMIT] = SettingsCodecs.normalizeFilterLimit(limit)
        }
    }

    suspend fun setCategoryIcon(account: String, iconId: String?) {
        dataStore.edit { prefs ->
            val current = SettingsCodecs.decodeCategoryIcons(prefs[CATEGORY_ICONS] ?: "")
            prefs[CATEGORY_ICONS] = SettingsCodecs.encodeCategoryIcons(current + (account to iconId.orEmpty()))
        }
    }

    suspend fun removeCategoryIcon(account: String) {
        dataStore.edit { prefs ->
            val current = SettingsCodecs.decodeCategoryIcons(prefs[CATEGORY_ICONS] ?: "")
            prefs[CATEGORY_ICONS] = SettingsCodecs.encodeCategoryIcons(current - account)
        }
    }

    suspend fun setNotificationSources(sources: List<String>) {
        dataStore.edit { prefs ->
            prefs[NOTIF_SOURCES] = SettingsCodecs.encodeSources(sources)
        }
    }

    suspend fun setProcessedNotificationIds(raw: String) {
        dataStore.edit { prefs ->
            prefs[PROCESSED_NOTIFICATION_IDS] = raw
        }
    }

    companion object {
        private val JOURNAL_PATH = stringPreferencesKey("journal_path")
        private val DEFAULT_ACCOUNT_KEY = stringPreferencesKey("default_account")
        private val DEFAULT_CURRENCY_KEY = stringPreferencesKey("default_currency")
        private val NOTIF_SOURCES = stringPreferencesKey("notification_sources")
        private val DISPLAY_MODE = stringPreferencesKey("display_mode")
        private val COLOR_SOURCE = stringPreferencesKey("color_source")
        private val BLACK_BACKGROUND = booleanPreferencesKey("black_background")
        private val UNDO_BUFFER_SIZE = intPreferencesKey("undo_buffer_size")
        private val SORT_ORDER = stringPreferencesKey("sort_order")
        private val PAGE_LIMIT = intPreferencesKey("page_limit")
        private val FILTER_ROW_LIMIT = intPreferencesKey("filter_row_limit")
        private val CATEGORY_ICONS = stringPreferencesKey("category_icons")
        private val PROCESSED_NOTIFICATION_IDS = stringPreferencesKey("processed_notification_ids")

        const val DEFAULT_FILTER_ROW_LIMIT = 5
        const val DEFAULT_DISPLAY_MODE = "journal"
        const val DEFAULT_COLOR_SOURCE = "dynamic"
        const val DEFAULT_BLACK_BACKGROUND = true
        const val DEFAULT_UNDO_BUFFER_SIZE = JournalHistory.DEFAULT_LIMIT
        const val DEFAULT_ACCOUNT = "assets:bank:checking"
        const val DEFAULT_CURRENCY = "NOK"
    }
}
