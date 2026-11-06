package org.notifledger.app.filters

import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.of
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.notifledger.app.model.FilterMode
import org.notifledger.app.model.TransactionFilter
import org.notifledger.app.testing.arbYamlHostileText

/**
 * Properties of the filter file.
 *
 * Filters are user-typed text stored as YAML, so any string that survives YAML
 * quoting has to come back as the same string in the same order — a dropped
 * filter changes which entries the main list hides.
 */
class FilterIOPropertyTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `saved filters load back in order with the same values`() {
        runBlocking {
            checkAll(Arb.list(arbFilter, 0..4)) { filters ->
                assertEquals(filters, saveAndLoad(filters))
            }
        }
    }

    @Test
    fun `every filter mode survives the round trip`() {
        FilterMode.entries.forEach { mode ->
            val filters = listOf(TransactionFilter(label = "Groceries", account = "expenses:groceries", mode = mode))

            assertEquals(filters, saveAndLoad(filters))
        }
    }

    private fun saveAndLoad(filters: List<TransactionFilter>): List<TransactionFilter> {
        FilterIO.saveFilters(folder.root, filters)
        return FilterIO.loadFilters(folder.root)
    }

    private val arbFilter: Arb<TransactionFilter> =
        Arb.bind(arbYamlHostileText, arbYamlHostileText, Arb.of(FilterMode.INCLUDE, FilterMode.EXCLUDE, FilterMode.OFF)) { label, account, mode ->
            TransactionFilter(label = label, account = account, mode = mode)
        }
}
