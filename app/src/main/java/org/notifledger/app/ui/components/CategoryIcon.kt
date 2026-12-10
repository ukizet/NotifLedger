package org.notifledger.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.LucideIcon
import com.composables.icons.lucide.iconList
import org.notifledger.app.ui.CategoryIcons

/** Test handle for a rendered category icon. */
const val CATEGORY_ICON_TAG = "categoryIcon"

/** The ids this icon library version ships; a stored id can outlive one. */
private val knownIconIds: Set<String> by lazy { Lucide.iconList().toSet() }

/**
 * Builds the Lucide name registry ahead of the first render. Call this off the
 * main thread: the library constructs all ~1,520 ImageVectors in one
 * initializer, which measured ~0.5 s on the JVM.
 */
fun warmCategoryIconRegistry() {
    knownIconIds
}

/**
 * Draws the icon chosen for a category. No icon, or an id this library version
 * no longer ships, falls back to [CategoryIcons.DEFAULT_ICON] — LucideIcon
 * throws on an unknown id, so it must never see one.
 *
 * The tint is explicit because this library, unlike Material's Icon, applies no
 * colour filter at all for Color.Unspecified, which leaves the vector black.
 */
@Composable
fun CategoryIcon(
    iconId: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val resolved = CategoryIcons.resolve(iconId, knownIconIds) ?: return
    LucideIcon(
        id = resolved,
        contentDescription = contentDescription,
        modifier = modifier.testTag(CATEGORY_ICON_TAG),
        tint = tint,
    )
}
