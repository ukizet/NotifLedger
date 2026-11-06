package org.notifledger.app.ui.components

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.model.Posting
import org.notifledger.app.model.Source
import org.notifledger.app.model.Transaction
import org.notifledger.app.ui.NotifLedgerTheme

/**
 * The manual-entry path through the form: what Save hands back, and what the
 * form refuses to save. The payee only exists in the collapsible details
 * section, and quick-add mode adds the payment leg from the default account.
 */
@RunWith(AndroidJUnit4::class)
class TransactionFormRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `save returns the typed payee and amount`() {
        var saved: Transaction? = null
        renderForm(onSave = { saved = it })

        typeAmount("184.50")
        typePayee("Rema 1000")
        clickSave()

        assertNotNull(saved)
        val transaction = saved!!
        assertEquals("Rema 1000", transaction.payee)
        assertEquals(DATE, transaction.date)
        assertEquals(Source.Manual, transaction.source)
        assertEquals(1, transaction.postings.size)
        assertEquals("184.50", transaction.postings[0].amount)
        assertEquals("NOK", transaction.postings[0].currency)
    }

    @Test
    fun `quick add save balances the posting against the default payment account`() {
        var saved: Transaction? = null
        renderForm(defaultPaymentAccount = "assets:bank:checking", onSave = { saved = it })

        typeAmount("184.50")
        typePayee("Rema 1000")
        clickSave()

        assertNotNull(saved)
        val postings = saved!!.postings
        assertEquals(2, postings.size)
        assertEquals("expenses:unknown", postings[0].account)
        assertEquals("assets:bank:checking", postings[1].account)
        assertEquals("-184.50", postings[1].amount)
        assertEquals("NOK", postings[1].currency)
    }

    @Test
    fun `save fills the default currency when the posting has none`() {
        var saved: Transaction? = null
        renderForm(
            initial = initialTransaction(currency = ""),
            defaultCurrency = "EUR",
            onSave = { saved = it },
        )

        typeAmount("184.50")
        clickSave()

        assertNotNull(saved)
        assertEquals("EUR", saved!!.postings[0].currency)
    }

    @Test
    fun `save stays disabled while the date is invalid`() {
        var saves = 0
        renderForm(initial = initialTransaction(amount = "184.50"), onSave = { saves++ })

        compose.onNodeWithText("Date").performScrollTo().performTextClearance()

        compose.onNodeWithText("Save").performScrollTo().assertIsNotEnabled()
        assertEquals(0, saves)
    }

    @Test
    fun `cancel calls onCancel and never onSave`() {
        var cancels = 0
        var saves = 0
        renderForm(
            initial = initialTransaction(amount = "184.50"),
            onSave = { saves++ },
            onCancel = { cancels++ },
        )

        compose.onNodeWithText("Cancel").performScrollTo().performClick()

        assertEquals(1, cancels)
        assertEquals(0, saves)
    }

    private fun renderForm(
        initial: Transaction = initialTransaction(),
        defaultCurrency: String = "NOK",
        defaultPaymentAccount: String? = null,
        onSave: (Transaction) -> Unit = {},
        onCancel: () -> Unit = {},
    ) {
        compose.setContent {
            NotifLedgerTheme {
                TransactionForm(
                    initial = initial,
                    onSave = onSave,
                    onCancel = onCancel,
                    defaultCurrency = defaultCurrency,
                    defaultPaymentAccount = defaultPaymentAccount,
                )
            }
        }
    }

    private fun initialTransaction(
        amount: String = "",
        currency: String = "NOK",
    ) = Transaction(
        date = DATE,
        payee = "",
        postings = listOf(Posting(account = "expenses:unknown", amount = amount, currency = currency)),
        source = Source.Manual,
    )

    // The details section is still collapsed, so the posting amount is the only Amount field.
    private fun typeAmount(amount: String) {
        compose.onNodeWithText("Amount").performScrollTo().performTextInput(amount)
    }

    private fun typePayee(payee: String) {
        compose.onNodeWithText("Show details").performScrollTo().performClick()
        compose.onNodeWithText("Payee").performScrollTo().performTextInput(payee)
    }

    private fun clickSave() {
        compose.onNodeWithText("Save").performScrollTo().performClick()
    }

    private companion object {
        const val DATE = "2026-11-06"
    }
}
