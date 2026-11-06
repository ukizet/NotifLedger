package org.notifledger.app

import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.notification.NotificationHelper
import org.notifledger.app.settings.SettingsManager
import org.notifledger.app.settings.dataStore
import org.notifledger.app.testing.GrantNotificationPermissionRule

/**
 * The two Android services the app leans on but cannot fake on the JVM:
 * DataStore Preferences and the NotificationManager. Both are exercised
 * through the app's real instances, and every value this test changes is put
 * back afterwards — it runs against the developer's own installed app.
 */
@RunWith(AndroidJUnit4::class)
class SettingsAndNotificationInstrumentedTest {

    @get:Rule
    val notifications = GrantNotificationPermissionRule()

    private lateinit var app: NotifLedgerApp

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        runBlocking {
            val settings = SettingsManager(app.dataStore)
            settings.setJournalPath("")
            settings.setDefaultAccount(SettingsManager.DEFAULT_ACCOUNT)
            settings.setDefaultCurrency(SettingsManager.DEFAULT_CURRENCY)
            settings.setFilterRowLimit(SettingsManager.DEFAULT_FILTER_ROW_LIMIT)
            settings.setNotificationSources(emptyList())
        }
    }

    @Test
    fun settingsSurviveANewManagerInstance() {
        runBlocking {
            val settings = SettingsManager(app.dataStore)
            settings.setJournalPath("content://org.notifledger.test.journal/journal")
            settings.setDefaultAccount("assets:cash")
            settings.setNotificationSources(listOf("no.dnb.mobil", "com.vipps"))

            val reopened = SettingsManager(app.dataStore)

            assertEquals(
                "content://org.notifledger.test.journal/journal",
                reopened.journalPath.first(),
            )
            assertEquals("assets:cash", reopened.defaultAccount.first())
            assertEquals(listOf("no.dnb.mobil", "com.vipps"), reopened.notificationSources.first())
        }
    }

    @Test
    fun filterRowLimitIsNormalizedWhenStored() {
        runBlocking {
            SettingsManager(app.dataStore).setFilterRowLimit(0)

            assertEquals(1, SettingsManager(app.dataStore).filterRowLimit.first())
        }
    }

    @Test
    fun theListeningNotificationIsPostedWithItsChannel() {
        val manager = app.getSystemService(NotificationManager::class.java)

        NotificationHelper.showListeningNotification(app)

        assertTrue(manager.activeNotifications.isNotEmpty())
        assertNotNull(manager.getNotificationChannel("notifledger_listener"))
    }

    @Test
    fun hidingTheListeningNotificationRemovesIt() {
        val manager = app.getSystemService(NotificationManager::class.java)
        NotificationHelper.showListeningNotification(app)

        NotificationHelper.hideListeningNotification(app)

        assertFalse(manager.activeNotifications.isNotEmpty())
    }
}
