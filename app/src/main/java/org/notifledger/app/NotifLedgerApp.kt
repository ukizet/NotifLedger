package org.notifledger.app

import android.app.Application
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.notifledger.app.journal.JournalHistory
import org.notifledger.app.journal.JournalRepository
import org.notifledger.app.journal.JournalSession
import org.notifledger.app.log.AppLogger
import org.notifledger.app.model.CategorizationRule
import org.notifledger.app.notification.NotificationHelper
import org.notifledger.app.parser.RuleIO
import org.notifledger.app.settings.SettingsManager
import org.notifledger.app.settings.dataStore
import org.notifledger.app.ui.components.warmCategoryIconRegistry
import java.io.File

class NotifLedgerApp : Application() {

    lateinit var settings: SettingsManager
        private set

    val journalHistory = JournalHistory()

    val journalRepository = JournalRepository(this, journalHistory)

    val journalSession = JournalSession(this)

    val writeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var cachedRules: List<CategorizationRule> = emptyList()

    override fun onCreate() {
        super.onCreate()
        val logDir = File(filesDir, "logs")
        logDir.mkdirs()
        AppLogger.initLogFile(File(logDir, "notifledger.log"))
        AppLogger.info("App", "Application starting")
        AppLogger.info("App", "File logging started")
        settings = SettingsManager(dataStore)
        cachedRules = loadRules()
        NotificationHelper.showListeningNotification(this)
        writeScope.launch { warmCategoryIconRegistry() }
        AppLogger.info("App", "Application started")
    }

    private fun loadRules(): List<CategorizationRule> {
        val dir = File(filesDir, "rules")
        dir.mkdirs()
        return RuleIO.loadCategorizationRules(dir)
    }

    fun getCategorizationRules(): List<CategorizationRule> = cachedRules

    suspend fun getJournalUri(): Uri? {
        val path = try {
            settings.journalPath.first().takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            AppLogger.warn("App", "Failed to read journal path: ${e.message}")
            null
        } ?: return null
        return try {
            Uri.parse(path)
        } catch (e: Exception) {
            AppLogger.warn("App", "Failed to parse journal path '$path': ${e.message}")
            null
        }
    }

    suspend fun getDefaultAccount(): String = try {
        settings.defaultAccount.first()
    } catch (e: Exception) {
        AppLogger.warn("App", "Failed to read default account: ${e.message}")
        SettingsManager.DEFAULT_ACCOUNT
    }

    suspend fun getDefaultCurrency(): String = try {
        settings.defaultCurrency.first()
    } catch (e: Exception) {
        AppLogger.warn("App", "Failed to read default currency: ${e.message}")
        SettingsManager.DEFAULT_CURRENCY
    }

    suspend fun getAllowedNotificationPackages(): Set<String> = try {
        settings.notificationSources.first().toSet()
    } catch (e: Exception) {
        AppLogger.warn("App", "Failed to read notification sources: ${e.message}")
        emptySet()
    }

    suspend fun getProcessedNotificationIds(): String = try {
        settings.processedNotificationIds.first()
    } catch (e: Exception) {
        AppLogger.warn("App", "Failed to read processed notification ids: ${e.message}")
        ""
    }
}
