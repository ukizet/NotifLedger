package org.notifledger.app.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsCodecsTest {

    @Test
    fun `decode blank returns empty list`() {
        assertEquals(emptyList<String>(), SettingsCodecs.decodeSources(""))
    }

    @Test
    fun `decode whitespace-only returns empty list`() {
        assertEquals(emptyList<String>(), SettingsCodecs.decodeSources("   "))
    }

    @Test
    fun `decode trims whitespace around sources`() {
        assertEquals(
            listOf("no.dnb.mobil", "com.vipps"),
            SettingsCodecs.decodeSources(" no.dnb.mobil , com.vipps "),
        )
    }

    @Test
    fun `decode drops empty entries between separators`() {
        assertEquals(listOf("a", "b"), SettingsCodecs.decodeSources("a,,b"))
        assertEquals(emptyList<String>(), SettingsCodecs.decodeSources(","))
    }

    @Test
    fun `encode empty list returns blank string`() {
        assertEquals("", SettingsCodecs.encodeSources(emptyList()))
    }

    @Test
    fun `encode and decode round-trip preserves sources in order`() {
        val sources = listOf("no.dnb.mobil", "com.vipps", "com.klarna")
        assertEquals(sources, SettingsCodecs.decodeSources(SettingsCodecs.encodeSources(sources)))
    }

    @Test
    fun `decode category icons blank returns empty map`() {
        assertEquals(emptyMap<String, String>(), SettingsCodecs.decodeCategoryIcons(""))
    }

    @Test
    fun `decode category icons keeps every account with its icon`() {
        assertEquals(
            mapOf("expenses:groceries" to "shopping-cart", "expenses:fuel" to "fuel"),
            SettingsCodecs.decodeCategoryIcons("expenses:groceries\tshopping-cart\nexpenses:fuel\tfuel"),
        )
    }

    @Test
    fun `decode category icons drops malformed and blank lines`() {
        val raw = "\nno-tab-here\nexpenses:groceries\tshopping-cart\n\tfuel\n"

        assertEquals(
            mapOf("expenses:groceries" to "shopping-cart"),
            SettingsCodecs.decodeCategoryIcons(raw),
        )
    }

    @Test
    fun `encode category icons sorts by account and round-trips`() {
        val icons = mapOf("expenses:fuel" to "fuel", "expenses:groceries" to "shopping-cart")

        val encoded = SettingsCodecs.encodeCategoryIcons(icons)

        assertEquals("expenses:fuel\tfuel\nexpenses:groceries\tshopping-cart", encoded)
        assertEquals(icons, SettingsCodecs.decodeCategoryIcons(encoded))
    }

    @Test
    fun `decode category icons keeps a category that has no icon yet`() {
        assertEquals(
            mapOf("expenses:fuel" to ""),
            SettingsCodecs.decodeCategoryIcons("expenses:fuel\t"),
        )
    }

    @Test
    fun `encode and decode keep a category with no icon`() {
        val icons = mapOf("expenses:fuel" to "", "expenses:groceries" to "shopping-cart")

        assertEquals(icons, SettingsCodecs.decodeCategoryIcons(SettingsCodecs.encodeCategoryIcons(icons)))
    }

    @Test
    fun `encode category icons empty map returns blank string`() {
        assertEquals("", SettingsCodecs.encodeCategoryIcons(emptyMap()))
    }

    @Test
    fun `normalize filter limit zero becomes one`() {
        assertEquals(1, SettingsCodecs.normalizeFilterLimit(0))
    }

    @Test
    fun `normalize filter limit negative becomes one`() {
        assertEquals(1, SettingsCodecs.normalizeFilterLimit(-5))
    }

    @Test
    fun `normalize filter limit one stays one`() {
        assertEquals(1, SettingsCodecs.normalizeFilterLimit(1))
    }

    @Test
    fun `normalize filter limit above one is unchanged`() {
        assertEquals(5, SettingsCodecs.normalizeFilterLimit(5))
    }
}
