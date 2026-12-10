package org.notifledger.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.model.ColorSource

/**
 * The dark canvas is a separate choice from the colour source: pure black for
 * OLED, or the Material baseline neutrals.
 */
@RunWith(AndroidJUnit4::class)
class ThemeBlackBackgroundRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `black background keeps the dark surface pure black`() {
        assertEquals(Color(0xFF000000), darkSurface(blackBackground = true))
    }

    @Test
    fun `without black background the dark surface uses the baseline neutral`() {
        assertEquals(Color(0xFF141218), darkSurface(blackBackground = false))
    }

    private fun darkSurface(blackBackground: Boolean): Color {
        var surface: Color? = null
        compose.setContent {
            NotifLedgerTheme(
                colorSource = ColorSource.BuiltIn,
                blackBackground = blackBackground,
                darkTheme = true,
            ) {
                surface = MaterialTheme.colorScheme.surface
            }
        }
        compose.waitForIdle()
        return requireNotNull(surface)
    }
}
