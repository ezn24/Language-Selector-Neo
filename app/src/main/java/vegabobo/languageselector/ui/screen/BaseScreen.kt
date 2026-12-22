package vegabobo.languageselector.ui.screen

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.foundation.shape.RoundedCornerShape
import vegabobo.languageselector.ui.components.Defaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BaseScreen(
    modifier: Modifier = Modifier,
    title: String? = null,
    snackBarHost: SnackbarHostState = SnackbarHostState(),
    snackBarHostModifier: Modifier = Modifier,
    topBar: (@Composable (TopAppBarScrollBehavior) -> Unit)? = null,
    navIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val defScrollBehavior = topBar != null || title?.isNotEmpty() == true
    val scrollBehavior =
        if (defScrollBehavior)
            TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
        else
            null

    val sbMod =
        if (defScrollBehavior)
            Modifier.nestedScroll(scrollBehavior!!.nestedScrollConnection)
        else
            Modifier

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .then(sbMod)
            .then(modifier),
        snackbarHost = {
            SnackbarHost(
                hostState = snackBarHost,
                modifier = snackBarHostModifier,
            ) { data ->
                Snackbar(
                    data,
                    shape = RoundedCornerShape(Defaults.CornerLarge),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    actionColor = MaterialTheme.colorScheme.primary,
                )
            }
        },
        topBar = {
            if (topBar != null) {
                topBar(scrollBehavior!!)
            } else if (title?.isNotEmpty() == true) {
                MediumTopAppBar(
                    scrollBehavior = scrollBehavior,
                    navigationIcon = { navIcon?.invoke() },
                    title = { Text(title, fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.background,
                    ),
                    actions = { actions(this) }
                )
            }
        },
        content = { content(it) }
    )
}
