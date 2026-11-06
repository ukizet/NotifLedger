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

/**
 * Properties of the categorization-rule file.
 *
 * A rule's pattern is a user-written regex and its account is a user-written
 * account name; both are stored as YAML and both decide where a captured
 * payment is booked. Order matters (first match wins), so the file has to keep
 * it.
 */
class RuleIOPropertyTest {

    @get:Rule
    val folder = TemporaryFolder()

    /**
     * [arbYamlHostileText] is never blank, and that is the precondition this
     * property needs: RuleIO omits a blank `match` from the file and loads a
     * missing one back as "". An empty match still round-trips (it is omitted
     * and comes back empty), but a blank-but-not-empty one ("   ") cannot.
     */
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
