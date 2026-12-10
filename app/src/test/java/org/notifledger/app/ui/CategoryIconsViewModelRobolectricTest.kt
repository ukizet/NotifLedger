package org.notifledger.app.ui

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.NotifLedgerApp
import org.notifledger.app.model.CategorizationRule
import org.notifledger.app.parser.RuleIO
import java.io.File

/** The pane's list is curated: categories are added, given an icon, and removed. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class CategoryIconsViewModelRobolectricTest {

    private lateinit var app: NotifLedgerApp

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        app = ApplicationProvider.getApplicationContext()
        clearState()
    }

    @After
    fun tearDown() {
        clearState()
        Dispatchers.resetMain()
    }

    @Test
    fun `adding a category tracks it without an icon`() = runBlocking {
        val viewModel = CategoryIconsViewModel(app)

        viewModel.addCategory("expenses:fuel")

        val icons = withTimeout(5_000) { viewModel.categoryIcons.first { "expenses:fuel" in it } }
        assertEquals("", icons["expenses:fuel"])
        assertEquals(
            listOf("expenses:fuel"),
            withTimeout(5_000) { viewModel.trackedCategories.first { it.isNotEmpty() } },
        )
    }

    @Test
    fun `setting and clearing an icon keeps the category tracked`() = runBlocking {
        val viewModel = CategoryIconsViewModel(app)
        viewModel.addCategory("expenses:fuel")
        withTimeout(5_000) { viewModel.categoryIcons.first { "expenses:fuel" in it } }

        viewModel.setIcon("expenses:fuel", "fuel")
        assertEquals(
            "fuel",
            withTimeout(5_000) { viewModel.categoryIcons.first { it["expenses:fuel"] == "fuel" } }["expenses:fuel"],
        )

        viewModel.setIcon("expenses:fuel", null)
        val cleared = withTimeout(5_000) { viewModel.categoryIcons.first { it["expenses:fuel"] == "" } }
        assertFalse(cleared.isEmpty())
    }

    @Test
    fun `a tracked category is no longer offered for adding`() {
        runBlocking {
            RuleIO.saveCategorizationRules(
                rulesDir(),
                listOf(CategorizationRule(match = "REMA", account = "expenses:groceries")),
            )
            val viewModel = CategoryIconsViewModel(app)
            withTimeout(5_000) { viewModel.availableCategories.first { "expenses:groceries" in it } }

            viewModel.addCategory("expenses:groceries")

            withTimeout(5_000) { viewModel.availableCategories.first { "expenses:groceries" !in it } }
        }
    }

    @Test
    fun `removing a category drops it from the pane`() {
        runBlocking {
            val viewModel = CategoryIconsViewModel(app)
            viewModel.addCategory("expenses:fuel")
            withTimeout(5_000) { viewModel.categoryIcons.first { "expenses:fuel" in it } }

            viewModel.removeCategory("expenses:fuel")

            withTimeout(5_000) { viewModel.categoryIcons.first { "expenses:fuel" !in it } }
        }
    }

    private fun clearState() {
        runBlocking {
            app.settings.removeCategoryIcon("expenses:fuel")
            app.settings.removeCategoryIcon("expenses:groceries")
        }
        rulesDir().deleteRecursively()
    }

    private fun rulesDir(): File = File(app.filesDir, "rules")
}
