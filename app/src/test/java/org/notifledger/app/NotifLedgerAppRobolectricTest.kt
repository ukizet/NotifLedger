package org.notifledger.app

import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.log.AppLogger
import org.notifledger.app.settings.dataStore
import java.io.File

/**
 * The real [NotifLedgerApp] booted from the merged manifest: startup side
 * effects, the DataStore-backed settings, and the listener-facing getters.
 */
@RunWith(AndroidJUnit4::class)
class NotifLedgerAppRobolectricTest {

    private lateinit var app: NotifLedgerApp

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<NotifLedgerApp>()
        // Context.dataStore caches one instance per process, so settings a
        // previous test wrote would otherwise survive into this one.
        runBlocking { app.dataStore.edit { it.clear() } }
    }

    @After
    fun tearDown() {
        AppLogger.clear()
    }

    @Test
    fun `onCreate creates the log file and the rules directory`() {
        val logFile = File(app.filesDir, "logs/notifledger.log")
        assertTrue(logFile.isFile)
        assertTrue(logFile.readText().contains("Application starting"))
        assertTrue(File(app.filesDir, "rules").isDirectory)
    }

    @Test
    fun `AppLogger is attached to the app log file`() {
        val logFile = File(app.filesDir, "logs/notifledger.log")
        assertEquals(logFile, AppLogger.logFile())

        AppLogger.info("AppTest", "sink check")

        assertTrue(logFile.readText().contains("sink check"))
    }

    @Test
    fun `settings are initialised and the journal uri is null while no path is set`() {
        assertEquals("", runBlocking { app.settings.journalPath.first() })
        assertNull(runBlocking { app.getJournalUri() })
    }

    @Test
    fun `journal uri is the parsed path once one is set`() {
        val path = "content://com.android.providers.downloads.documents/document/42"
        runBlocking { app.settings.setJournalPath(path) }

        val uri = runBlocking { app.getJournalUri() }

        assertNotNull(uri)
        assertEquals(path, uri!!.toString())
    }

    @Test
    fun `notification getters fall back to their documented defaults`() {
        runBlocking {
            assertEquals("assets:bank:checking", app.getDefaultAccount())
            assertEquals("NOK", app.getDefaultCurrency())
            assertEquals(emptySet<String>(), app.getAllowedNotificationPackages())
            assertEquals("", app.getProcessedNotificationIds())
        }
    }

    @Test
    fun `notification getters return what settings hold`() {
        runBlocking {
            app.settings.setDefaultAccount("assets:bank:savings")
            app.settings.setDefaultCurrency("EUR")
            app.settings.setNotificationSources(listOf("no.dnb.mobil", "com.vipps"))
            app.settings.setProcessedNotificationIds("1|a")

            assertEquals("assets:bank:savings", app.getDefaultAccount())
            assertEquals("EUR", app.getDefaultCurrency())
            assertEquals(setOf("no.dnb.mobil", "com.vipps"), app.getAllowedNotificationPackages())
            assertEquals("1|a", app.getProcessedNotificationIds())
        }
    }
}
