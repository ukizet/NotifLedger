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

const val CATEGORY_ICON_TAG = "categoryIcon"

private val knownIconIds: Set<String> by lazy { Lucide.iconList().toSet() }

fun warmCategoryIconRegistry() {
    knownIconIds
}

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
