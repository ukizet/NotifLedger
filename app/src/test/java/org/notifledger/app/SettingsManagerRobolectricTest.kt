package org.notifledger.app

import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.settings.SettingsManager
import org.notifledger.app.settings.dataStore

/**
 * [SettingsManager] on the app's real DataStore, not a hand-built one: the
 * defaults and the set-then-read round trips go through the same instance
 * [NotifLedgerApp] wires up.
 */
@RunWith(AndroidJUnit4::class)
class SettingsManagerRobolectricTest {

    private lateinit var app: NotifLedgerApp
    private lateinit var settings: SettingsManager

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<NotifLedgerApp>()
        // preferencesDataStore caches one instance per process, so values
        // written by an earlier test would otherwise leak into this one.
        clearStoredSettings()
        settings = SettingsManager(app.dataStore)
    }

    @Test
    fun `unset settings fall back to their defaults`() {
        runBlocking {
            assertEquals("", settings.journalPath.first())
            assertEquals("assets:bank:checking", settings.defaultAccount.first())
            assertEquals("NOK", settings.defaultCurrency.first())
            assertEquals("journal", settings.displayMode.first())
            assertEquals("newest_first", settings.sortOrder.first())
            assertEquals(20, settings.pageLimit.first())
            assertEquals(5, settings.filterRowLimit.first())
            assertEquals(emptyList<String>(), settings.notificationSources.first())
            assertEquals("", settings.processedNotificationIds.first())
        }
    }

    @Test
    fun `every setting round-trips through its own key`() {
        runBlocking {
            settings.setJournalPath("content://com.android.providers.downloads.documents/document/42")
            settings.setDefaultAccount("assets:bank:savings")
            settings.setDefaultCurrency("EUR")
            settings.setDisplayMode("table")
            settings.setSortOrder("payee_ascending")
            settings.setPageLimit(50)
            settings.setFilterRowLimit(7)
            settings.setNotificationSources(listOf("no.dnb.mobil", "com.vipps"))
            settings.setProcessedNotificationIds("1|a\n2|b")

            assertEquals(
                "content://com.android.providers.downloads.documents/document/42",
                settings.journalPath.first(),
            )
            assertEquals("assets:bank:savings", settings.defaultAccount.first())
            assertEquals("EUR", settings.defaultCurrency.first())
            assertEquals("table", settings.displayMode.first())
            assertEquals("payee_ascending", settings.sortOrder.first())
            assertEquals(50, settings.pageLimit.first())
            assertEquals(7, settings.filterRowLimit.first())
            assertEquals(listOf("no.dnb.mobil", "com.vipps"), settings.notificationSources.first())
            assertEquals("1|a\n2|b", settings.processedNotificationIds.first())
        }
    }

    @Test
    fun `filter row limit is normalized to at least one`() {
        runBlocking {
            settings.setFilterRowLimit(0)
            assertEquals(1, settings.filterRowLimit.first())

            settings.setFilterRowLimit(-3)
            assertEquals(1, settings.filterRowLimit.first())
        }
    }

    @Test
    fun `no notification sources decode to an empty list`() {
        runBlocking {
            settings.setNotificationSources(listOf("no.dnb.mobil"))
            settings.setNotificationSources(emptyList())

            assertEquals(emptyList<String>(), settings.notificationSources.first())
        }
    }

    private fun clearStoredSettings() {
        runBlocking { app.dataStore.edit { it.clear() } }
    }
}
