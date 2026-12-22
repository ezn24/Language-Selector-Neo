package vegabobo.languageselector.ui.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** One language row of a connected group: a check mark when selected, a chevron when it opens its regions. */
@Composable
fun LocaleItemList(
    itemText: String,
    first: Boolean = true,
    last: Boolean = true,
    checked: Boolean = false,
    opensRegion: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    SegmentCard(first = first, last = last, onClick = onClick, onLongClick = onLongClick) {
        Row(
            modifier = Modifier
                .heightIn(min = Defaults.TallTouchTarget)
                .padding(horizontal = Defaults.SpaceLarge, vertical = Defaults.SpaceMedium),
            horizontalArrangement = Arrangement.spacedBy(Defaults.SpaceMedium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = keepTail(itemText),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            if (checked) StatusCircleIcon(Icons.Outlined.Check)
            else if (opensRegion) ForwardChevron()
        }
    }
}
