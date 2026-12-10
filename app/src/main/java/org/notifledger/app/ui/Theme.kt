package org.notifledger.app.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import org.notifledger.app.model.ColorSource

/** The pure-black canvas and the container tones that carry its elevation. */
private val AmoledBlack = Color(0xFF000000)
private val AmoledBright = Color(0xFF3A383D)
private val AmoledContainerLow = Color(0xFF121014)
private val AmoledContainer = Color(0xFF1A181C)
private val AmoledContainerHigh = Color(0xFF242226)
private val AmoledContainerHighest = Color(0xFF2E2C31)

/**
 * AMOLED-friendly dark scheme: background and surface are pure black so the app
 * blends into OLED panels, which means the container roles carry all the
 * elevation. Every role material3 1.5 defines is set, including the
 * surfaceContainer* and surfaceDim/Bright family that 1.1.2 did not expose.
 */
private val AmoledDarkColorScheme = darkColorScheme(
    primary = Color(0xFF90CAF9),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = Color(0xFFD1E4FF),
    inversePrimary = Color(0xFF006494),
    secondary = Color(0xFF80CBC4),
    onSecondary = Color(0xFF003733),
    secondaryContainer = Color(0xFF00504B),
    onSecondaryContainer = Color(0xFFA7F0E9),
    tertiary = Color(0xFFCE93D8),
    onTertiary = Color(0xFF3B1046),
    tertiaryContainer = Color(0xFF54285F),
    onTertiaryContainer = Color(0xFFF3D4FA),
    error = Color(0xFFEF9A9A),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = AmoledBlack,
    onBackground = Color(0xFFE6E1E5),
    surface = AmoledBlack,
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = Color(0xFF49454F),
    onSurfaceVariant = Color(0xFFCAC4D0),
    surfaceTint = Color(0xFF90CAF9),
    inverseSurface = Color(0xFFE6E1E5),
    inverseOnSurface = Color(0xFF1C1B1F),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F),
    scrim = AmoledBlack,
    surfaceBright = AmoledBright,
    surfaceDim = AmoledBlack,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = AmoledContainerLow,
    surfaceContainer = AmoledContainer,
    surfaceContainerHigh = AmoledContainerHigh,
    surfaceContainerHighest = AmoledContainerHighest,
    primaryFixed = Color(0xFFD1E4FF),
    primaryFixedDim = Color(0xFF90CAF9),
    onPrimaryFixed = Color(0xFF001E31),
    onPrimaryFixedVariant = Color(0xFF00497D),
    secondaryFixed = Color(0xFFA7F0E9),
    secondaryFixedDim = Color(0xFF80CBC4),
    onSecondaryFixed = Color(0xFF00201E),
    onSecondaryFixedVariant = Color(0xFF00504B),
    tertiaryFixed = Color(0xFFF3D4FA),
    tertiaryFixedDim = Color(0xFFCE93D8),
    onTertiaryFixed = Color(0xFF330A3F),
    onTertiaryFixedVariant = Color(0xFF54285F),
)

/**
 * The same brand dark scheme on the Material baseline neutrals instead of black,
 * for anyone who prefers elevated greys over an OLED-black canvas.
 */
private val DarkColorScheme = AmoledDarkColorScheme.copy(
    background = Color(0xFF141218),
    surface = Color(0xFF141218),
    surfaceDim = Color(0xFF141218),
    surfaceBright = Color(0xFF3B383E),
    surfaceContainerLowest = Color(0xFF0F0D13),
    surfaceContainerLow = Color(0xFF1D1B20),
    surfaceContainer = Color(0xFF211F26),
    surfaceContainerHigh = Color(0xFF2B2930),
    surfaceContainerHighest = Color(0xFF36343B),
)

/** Keeps a scheme's accents but swaps its neutrals for the pure-black set. */
private fun ColorScheme.withAmoledSurfaces(): ColorScheme = copy(
    background = AmoledBlack,
    surface = AmoledBlack,
    surfaceDim = AmoledBlack,
    surfaceBright = AmoledBright,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = AmoledContainerLow,
    surfaceContainer = AmoledContainer,
    surfaceContainerHigh = AmoledContainerHigh,
    surfaceContainerHighest = AmoledContainerHighest,
    surfaceTint = primary,
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF006494),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1E4FF),
    onPrimaryContainer = Color(0xFF001E31),
    inversePrimary = Color(0xFF90CAF9),
    secondary = Color(0xFF006B64),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFA7F0E9),
    onSecondaryContainer = Color(0xFF00201E),
    tertiary = Color(0xFF7C4F88),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF3D4FA),
    onTertiaryContainer = Color(0xFF330A3F),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFDFBFF),
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFDFBFF),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = Color(0xFF49454F),
    surfaceTint = Color(0xFF006494),
    inverseSurface = Color(0xFF313033),
    inverseOnSurface = Color(0xFFF4EFF4),
    outline = Color(0xFF7A757F),
    outlineVariant = Color(0xFFCAC4D0),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFBFF),
    surfaceDim = Color(0xFFDED8E1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFF3EDF7),
    surfaceContainerHigh = Color(0xFFECE6F0),
    surfaceContainerHighest = Color(0xFFE6E0E9),
    primaryFixed = Color(0xFFD1E4FF),
    primaryFixedDim = Color(0xFF90CAF9),
    onPrimaryFixed = Color(0xFF001E31),
    onPrimaryFixedVariant = Color(0xFF00497D),
    secondaryFixed = Color(0xFFA7F0E9),
    secondaryFixedDim = Color(0xFF80CBC4),
    onSecondaryFixed = Color(0xFF00201E),
    onSecondaryFixedVariant = Color(0xFF00504B),
    tertiaryFixed = Color(0xFFF3D4FA),
    tertiaryFixedDim = Color(0xFFCE93D8),
    onTertiaryFixed = Color(0xFF330A3F),
    onTertiaryFixedVariant = Color(0xFF54285F),
)

/**
 * [colorSource] defaults to the built-in schemes and [blackBackground] to the
 * AMOLED canvas, so tests and previews keep the app's own look; the app passes
 * the stored settings, and dynamic colour is ignored below Android 12.
 */
@Composable
fun NotifLedgerTheme(
    colorSource: ColorSource = ColorSource.BuiltIn,
    blackBackground: Boolean = true,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val useDynamic = colorSource == ColorSource.Dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when {
        useDynamic && darkTheme && blackBackground ->
            dynamicDarkColorScheme(context).withAmoledSurfaces()
        useDynamic && darkTheme -> dynamicDarkColorScheme(context)
        useDynamic -> dynamicLightColorScheme(context)
        darkTheme && blackBackground -> AmoledDarkColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
