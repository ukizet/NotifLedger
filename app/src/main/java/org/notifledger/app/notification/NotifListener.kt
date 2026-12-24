package org.notifledger.app.notification

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import org.notifledger.app.NotifLedgerApp
import org.notifledger.app.log.AppLogger

class NotifListener : NotificationListenerService() {

    private val channel = Channel<StatusBarNotification>(Channel.UNLIMITED)
    private lateinit var scope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch { consumeNotifications() }
    }

    private suspend fun consumeNotifications() {
        for (sbn in channel) {
            try {
                handleNotification(sbn)
            } catch (e: Exception) {
                AppLogger.error("Notif", "Handling failed for ${sbn.packageName}: ${e.message}")
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (channel.trySend(sbn).isFailure) {
            AppLogger.error("Notif", "Listener channel closed — dropped ${sbn.packageName}")
        }
    }

    private suspend fun handleNotification(sbn: StatusBarNotification) {
        val app = application as? NotifLedgerApp ?: return

        val allowedPackages = app.getAllowedNotificationPackages()
        if (!NotificationHandler.shouldProcess(sbn.packageName, allowedPackages)) return

        val journalUri = app.getJournalUri()
        if (journalUri == null) {
            AppLogger.warn("Notif", "No journal URI set — cannot write")
            return
        }

        val updatedRaw = NotificationDedup.add(
            app.getProcessedNotificationIds(),
            NotificationDedup.notificationId(sbn.postTime, sbn.key),
        ) ?: return

        val (title, text) = readTitleAndText(sbn) ?: return

        val defaultAccount = app.getDefaultAccount()
        val defaultCurrency = app.getDefaultCurrency()
        val rules = app.getCategorizationRules()

        val tx = NotificationHandler.processNotification(
            title = title,
            text = text,
            defaultAccount = defaultAccount,
            currency = defaultCurrency,
            rules = rules,
        )

        AppLogger.info("Notif", "Notification from ${sbn.packageName}")

        if (!app.journalRepository.appendRaw(journalUri.toString(), tx)) {
            AppLogger.error("Notif", "Failed to write to journal")
            return
        }
        Log.d(TAG, "Transaction written to journal")
        AppLogger.info("Notif", "Transaction written")

        try {
            app.settings.setProcessedNotificationIds(updatedRaw)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist dedup state", e)
            AppLogger.error("Notif", "Failed to persist dedup state: ${e.message}")
        }
    }

    private fun readTitleAndText(sbn: StatusBarNotification): Pair<String, String>? {
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(EXTRA_TITLE)?.toString() ?: return null
        val text = extras.getCharSequence(EXTRA_TEXT)?.toString() ?: ""
        return title to text
    }

    override fun onListenerConnected() {
        Log.d(TAG, "Notification listener connected")
        AppLogger.info("Notif", "Notification listener connected")
        NotificationHelper.showListeningNotification(this)
        scanActiveNotifications()
    }

    private fun scanActiveNotifications() {
        val active = try {
            activeNotifications
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read active notifications", e)
            AppLogger.error("Notif", "Failed to read active notifications: ${e.message}")
            return
        }
        if (active == null || active.isEmpty()) return
        AppLogger.info("Notif", "Scanning ${active.size} active notifications")
        active.sortedBy { it.postTime }.forEach { sbn ->
            if (channel.trySend(sbn).isFailure) {
                AppLogger.error("Notif", "Listener channel closed — dropped ${sbn.packageName}")
            }
        }
    }

    override fun onListenerDisconnected() {
        Log.d(TAG, "Notification listener disconnected")
        AppLogger.warn("Notif", "Notification listener disconnected")
        NotificationHelper.hideListeningNotification(this)
    }

    override fun onDestroy() {
        scope.cancel()
        channel.close()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "NotifLedger"
        private const val EXTRA_TITLE = "android.title"
        private const val EXTRA_TEXT = "android.text"
    }
}
