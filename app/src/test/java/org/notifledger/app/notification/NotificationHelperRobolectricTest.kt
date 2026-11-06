package org.notifledger.app.notification

import android.app.Notification
import android.app.NotificationManager
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.NotifLedgerApp
import org.notifledger.app.R
import org.notifledger.app.log.AppLogger

/**
 * [NotificationHelper] against the real NotificationManager: the listener-access
 * check, the channel and id of the status notification, and its text.
 */
@RunWith(AndroidJUnit4::class)
class NotificationHelperRobolectricTest {

    private lateinit var app: NotifLedgerApp

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<NotifLedgerApp>()
    }

    @After
    fun tearDown() {
        AppLogger.clear()
    }

    @Test
    fun `listener is disabled while the system setting is unset`() {
        assertFalse(NotificationHelper.isListenerEnabled(app))
    }

    @Test
    fun `listener is enabled when the system setting names our component`() {
        enableListener()

        assertTrue(NotificationHelper.isListenerEnabled(app))
    }

    @Test
    fun `showing the status notification creates the channel and posts id 9001`() {
        NotificationHelper.showListeningNotification(app)

        val posted = manager.activeNotifications.single { it.id == LISTENER_NOTIFICATION_ID }
        assertEquals("org.notifledger.app", posted.packageName)

        val channel = manager.getNotificationChannel(CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel!!.importance)
    }

    @Test
    fun `hiding the status notification removes it`() {
        NotificationHelper.showListeningNotification(app)
        assertTrue(manager.activeNotifications.any { it.id == LISTENER_NOTIFICATION_ID })

        NotificationHelper.hideListeningNotification(app)

        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test
    fun `status notification text follows the listener-enabled state`() {
        NotificationHelper.showListeningNotification(app)
        assertEquals(app.getString(R.string.notif_not_listening_text), postedText())

        enableListener()
        NotificationHelper.showListeningNotification(app)

        assertEquals(app.getString(R.string.notif_listening_text), postedText())
    }

    private fun postedText(): String {
        val posted = manager.activeNotifications.single { it.id == LISTENER_NOTIFICATION_ID }
        return posted.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
    }

    private fun enableListener() {
        Settings.Secure.putString(
            app.contentResolver,
            "enabled_notification_listeners",
            "org.notifledger.app/org.notifledger.app.notification.NotifListener",
        )
    }

    private val manager: NotificationManager
        get() = app.getSystemService(NotificationManager::class.java)

    private companion object {
        private const val CHANNEL_ID = "notifledger_listener"
        private const val LISTENER_NOTIFICATION_ID = 9001
    }
}
