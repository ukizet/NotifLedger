package org.notifledger.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.notifledger.app.NotifLedgerApp
import org.notifledger.app.parser.RuleIO
import java.io.File

/** State for the category-icons pane: the tracked categories and their icons. */
class CategoryIconsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = getApplication<NotifLedgerApp>()

    private val ruleAccounts = MutableStateFlow<List<String>>(emptyList())

    /** Every tracked category with its icon; a blank icon means "not chosen yet". */
    val categoryIcons: StateFlow<Map<String, String>> = app.settings.categoryIcons.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap()
    )

    /** The categories the user added to the pane, in the stored order. */
    val trackedCategories: StateFlow<List<String>> = categoryIcons
        .map { it.keys.toList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Categories that can still be added: journal accounts plus rule accounts. */
    val availableCategories: StateFlow<List<String>> =
        combine(app.journalSession.entries, ruleAccounts, categoryIcons) { entries, rules, icons ->
            (entries.accountSuggestions() + rules).distinct().filter { it !in icons }.sorted()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            val rulesDir = File(getApplication<Application>().filesDir, "rules")
            withContext(Dispatchers.IO) {
                ruleAccounts.value = RuleIO.loadCategorizationRules(rulesDir)
                    .map { it.account }
                    .filter { it.isNotBlank() }
            }
        }
    }

    /** Adds a category to the pane, with no icon yet. Never overwrites a tracked icon. */
    fun addCategory(account: String) {
        val trimmed = account.trim()
        if (trimmed.isBlank()) return
        app.writeScope.launch {
            if (trimmed !in app.settings.categoryIcons.first()) {
                app.settings.setCategoryIcon(trimmed, null)
            }
        }
    }

    /** Drops a category from the pane, along with its icon. */
    fun removeCategory(account: String) {
        app.writeScope.launch { app.settings.removeCategoryIcon(account) }
    }

    /** Sets one category's icon, or clears it when [iconId] is null or blank. */
    fun setIcon(account: String, iconId: String?) {
        app.writeScope.launch { app.settings.setCategoryIcon(account, iconId) }
    }
}
