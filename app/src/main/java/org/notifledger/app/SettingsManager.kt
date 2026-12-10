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

/**
 * App settings: journal path, default payment account, notification source apps.
 *
 * Stored in Android's DataStore (key-value, coroutine-based). Takes the
 * DataStore rather than a Context so the key names and defaults stay testable
 * on the JVM.
 */
class SettingsManager(private val dataStore: DataStore<Preferences>) {

    /** The user-selected journal file path. */
    val journalPath: Flow<String>
        get() = dataStore.data.map { prefs ->
            prefs[JOURNAL_PATH] ?: ""
        }

    /** The default payment account for the money-side leg of transactions. */
    val defaultAccount: Flow<String>
        get() = dataStore.data.map { prefs ->
            prefs[DEFAULT_ACCOUNT_KEY] ?: DEFAULT_ACCOUNT
        }

    /** The default currency for new transactions. */
    val defaultCurrency: Flow<String>
        get() = dataStore.data.map { prefs ->
            prefs[DEFAULT_CURRENCY_KEY] ?: DEFAULT_CURRENCY
        }

    /** Whether the main screen shows the journal list or the table. */
    val displayMode: Flow<String>
        get() = dataStore.data.map { prefs ->
            prefs[DISPLAY_MODE] ?: DEFAULT_DISPLAY_MODE
        }

    /** Where the app's colours come from: the wallpaper or the built-in schemes. */
    val colorSource: Flow<String>
        get() = dataStore.data.map { prefs ->
            prefs[COLOR_SOURCE] ?: DEFAULT_COLOR_SOURCE
        }

    /** How many journal writes the undo and redo buttons can step through. */
    val undoBufferSize: Flow<Int>
        get() = dataStore.data.map { prefs ->
            prefs[UNDO_BUFFER_SIZE] ?: DEFAULT_UNDO_BUFFER_SIZE
        }

    /** Whether the dark theme keeps a pure black background. */
    val blackBackground: Flow<Boolean>
        get() = dataStore.data.map { prefs ->
            prefs[BLACK_BACKGROUND] ?: DEFAULT_BLACK_BACKGROUND
        }

    /** How to sort transactions on the main screen. */
    val sortOrder: Flow<String>
        get() = dataStore.data.map { prefs ->
            prefs[SORT_ORDER] ?: "newest_first"
        }

    /** Max transactions to show on the main screen. */
    val pageLimit: Flow<Int>
        get() = dataStore.data.map { prefs ->
            prefs[PAGE_LIMIT] ?: 20
        }

    /** Max filter chips shown on the main screen. */
    val filterRowLimit: Flow<Int>
        get() = dataStore.data.map { prefs ->
            prefs[FILTER_ROW_LIMIT] ?: DEFAULT_FILTER_ROW_LIMIT
        }

    /** Chosen Lucide icon id per account; an account without one inherits its parent's. */
    val categoryIcons: Flow<Map<String, String>>
        get() = dataStore.data.map { prefs ->
            SettingsCodecs.decodeCategoryIcons(prefs[CATEGORY_ICONS] ?: "")
        }

    /** Comma-separated list of allowed notification source package names. */
    val notificationSources: Flow<List<String>>
        get() = dataStore.data.map { prefs ->
            SettingsCodecs.decodeSources(prefs[NOTIF_SOURCES] ?: "")
        }

    /**
     * Internal bookkeeping for notification dedup: the keys of recently
     * processed notifications, so the same event isn't journaled twice.
     */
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

    /**
     * Adds a category to the icon list, or updates its icon. A null or blank
     * [iconId] keeps the category listed with no icon of its own.
     */
    suspend fun setCategoryIcon(account: String, iconId: String?) {
        dataStore.edit { prefs ->
            val current = SettingsCodecs.decodeCategoryIcons(prefs[CATEGORY_ICONS] ?: "")
            prefs[CATEGORY_ICONS] = SettingsCodecs.encodeCategoryIcons(current + (account to iconId.orEmpty()))
        }
    }

    /** Drops a category from the icon list, along with its icon. */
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
