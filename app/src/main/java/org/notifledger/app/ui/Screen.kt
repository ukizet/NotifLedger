package org.notifledger.app.ui

sealed class Screen(val route: String) {
    data object Main : Screen("main")
    data object QuickAdd : Screen("quick_add")
    data object RawJournal : Screen("raw_journal")
    data object CategorizationRules : Screen("categorization_rules")
    data object NotificationSources : Screen("notification_sources")
    data object Logs : Screen("logs")
    data object Statistics : Screen("statistics")
    data object Settings : Screen("settings")
    data object CategoryIcons : Screen("category_icons")
}
