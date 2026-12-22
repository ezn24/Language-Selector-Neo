package vegabobo.languageselector.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Section title above a group of cards (DroidCar SectionTitle). */
@Composable
fun Title(title: String, modifier: Modifier = Modifier) {
    SectionTitle(text = title, modifier = modifier)
}
