package vegabobo.languageselector.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import vegabobo.languageselector.R
import vegabobo.languageselector.ui.screen.main.AppLabels

/** The expanded search: filter pills over a pill-shaped field on the card fill, floating above the keyboard. */
@Composable
fun AppSearchBar(
    modifier: Modifier = Modifier,
    placeholder: String = "",
    query: String,
    onUpdatedValue: (String) -> Unit,
    onSearch: (String) -> Unit,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    selectedLabels: List<AppLabels>,
    onSelectedLabelsChange: (AppLabels) -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            focus.requestFocus()
            keyboard?.show()
        } else {
            keyboard?.hide()
            focusManager.clearFocus()
        }
    }
    Column(
        modifier = Modifier
            .semantics { isTraversalGroup = true }
            .then(modifier),
    ) {
        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = Defaults.SpaceSmall),
                horizontalArrangement = Arrangement.spacedBy(Defaults.SpaceSmall),
            ) {
                FilterPill(
                    text = stringResource(id = R.string.filter_show_system),
                    onClick = { onSelectedLabelsChange(AppLabels.SYSTEM_APP) },
                    selected = selectedLabels.contains(AppLabels.SYSTEM_APP),
                )
                FilterPill(
                    text = stringResource(id = R.string.filter_show_modified),
                    onClick = { onSelectedLabelsChange(AppLabels.MODIFIED) },
                    selected = selectedLabels.contains(AppLabels.MODIFIED),
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            color = cardFill(),
            border = cardBorder(),
            shadowElevation = 4.dp,
        ) {
            val colors = MaterialTheme.colorScheme
            val textStyle = MaterialTheme.typography.bodyLarge
            Row(
                Modifier.fillMaxWidth().heightIn(min = Defaults.TallTouchTarget + 4.dp).padding(start = Defaults.SpaceLarge, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null, modifier = Modifier.size(22.dp),
                    tint = colors.primary,
                )
                BasicTextField(
                    modifier = Modifier.weight(1f).padding(horizontal = Defaults.SpaceMedium, vertical = Defaults.SpaceMedium)
                        .focusRequester(focus),
                    value = query,
                    onValueChange = onUpdatedValue,
                    singleLine = true,
                    enabled = isExpanded,
                    textStyle = textStyle.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query); keyboard?.hide() }),
                    decorationBox = { input ->
                        Box {
                            if (query.isEmpty()) Text(placeholder, style = textStyle, color = colors.onSurfaceVariant)
                            input()
                        }
                    },
                )
                actions()
            }
        }
    }

    BackHandler(enabled = isExpanded) {
        onExpandedChange(false)
    }
}
