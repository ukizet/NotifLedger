package org.notifledger.app.settings

import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Properties of the settings codecs.
 *
 * These strings are the whole stored form of two settings, so a lossy decode
 * silently forgets a source or resets a page size instead of failing loudly.
 */
class SettingsCodecsPropertyTest {

    @Test
    fun `encodable sources round-trip in order`() {
        runBlocking {
            checkAll(Arb.list(arbSource, 0..5)) { sources ->
                assertEquals(sources, SettingsCodecs.decodeSources(SettingsCodecs.encodeSources(sources)))
            }
        }
    }

    @Test
    fun `decoding any stored string yields trimmed non-blank sources and is idempotent`() {
        runBlocking {
            checkAll(Arb.string(0, 40)) { raw ->
                val decoded = SettingsCodecs.decodeSources(raw)

                assertTrue("blank entry in $decoded", decoded.none { it.isBlank() })
                assertTrue("untrimmed entry in $decoded", decoded.all { it.trim() == it })
                assertEquals(decoded, SettingsCodecs.decodeSources(SettingsCodecs.encodeSources(decoded)))
            }
        }
    }

    @Test
    fun `encodable category icons round-trip`() {
        runBlocking {
            checkAll(Arb.map(arbAccount, arbIconId)) { icons ->
                assertEquals(icons, SettingsCodecs.decodeCategoryIcons(SettingsCodecs.encodeCategoryIcons(icons)))
            }
        }
    }

    @Test
    fun `the filter limit is never below one`() {
        runBlocking {
            checkAll(Arb.int()) { limit ->
                val normalized = SettingsCodecs.normalizeFilterLimit(limit)

                assertTrue("normalized $limit to $normalized", normalized >= 1)
                if (limit >= 1) assertEquals(limit, normalized)
            }
        }
    }

    /**
     * The format's precondition: a stored source is non-blank, trimmed and
     * comma-free. "," separates sources and the decoder trims and drops blanks,
     * so a source outside that domain cannot come back unchanged — which is why
     * the round-trip property above only claims it.
     */
    private val arbSource: Arb<String> =
        Arb.bind(Arb.string(1, 12), Arb.string(1, 12)) { name, domain ->
            "$name.$domain".replace(",", "").trim()
        }

    /**
     * The icon format's precondition: neither side may contain the tab or
     * newline that separate entries, so a value outside that domain cannot
     * come back unchanged — which is why the round-trip property claims it.
     */
    private val arbAccount: Arb<String> =
        Arb.bind(Arb.string(1, 8), Arb.string(1, 8)) { head, tail ->
            "expenses:$head:$tail".replace("\t", "").replace("\n", "")
        }

    private val arbIconId: Arb<String> =
        Arb.bind(Arb.string(1, 8), Arb.string(1, 8)) { head, tail ->
            "$head-$tail".replace("\t", "").replace("\n", "")
        }
}
