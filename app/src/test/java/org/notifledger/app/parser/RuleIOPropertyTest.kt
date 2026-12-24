package org.notifledger.app.parser

import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.list
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.notifledger.app.model.CategorizationRule
import org.notifledger.app.testing.arbYamlHostileText

class RuleIOPropertyTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `saved rules load back in order with the same values`() {
        runBlocking {
            checkAll(Arb.list(arbRule, 0..4)) { rules ->
                RuleIO.saveCategorizationRules(folder.root, rules)

                assertEquals(rules, RuleIO.loadCategorizationRules(folder.root))
            }
        }
    }

    private val arbRule: Arb<CategorizationRule> =
        Arb.bind(arbYamlHostileText, arbYamlHostileText) { match, account ->
            CategorizationRule(match = match, account = account)
        }
}
