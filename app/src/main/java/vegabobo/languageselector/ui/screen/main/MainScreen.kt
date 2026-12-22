package vegabobo.languageselector.ui.screen.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.flow.collectLatest
import vegabobo.languageselector.R
import vegabobo.languageselector.service.UserServiceProvider
import vegabobo.languageselector.ui.components.AppListItem
import vegabobo.languageselector.ui.components.AppSearchBar
import vegabobo.languageselector.ui.components.Defaults
import vegabobo.languageselector.ui.components.PageHeading
import vegabobo.languageselector.ui.components.SectionTitle
import vegabobo.languageselector.ui.components.glassSurface
import vegabobo.languageselector.ui.components.pressClickable
import vegabobo.languageselector.ui.screen.BaseScreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MainScreen(
    tabClearance: Dp,
    mainScreenVm: MainScreenVm = hiltViewModel(),
    navigateToAppScreen: (String) -> Unit,
    navigateToSettings: () -> Unit,
    backdropHaze: dev.chrisbanes.haze.HazeState? = null,
) {
    val uiState by mainScreenVm.uiState.collectAsState()
    val sb = remember { SnackbarHostState() }
    val lazyListState = rememberLazyListState()
    val modifiedMovedUpMessage = stringResource(id = R.string.snackbar_modified_moved_up)
    val unmodifiedMovedDownMessage = stringResource(id = R.string.snackbar_unmodified_moved_down)
    val navigateActionLabel = stringResource(id = R.string.snackbar_action_navigate)
    val displayedApps by remember {
        derivedStateOf {
            when {
                uiState.isExpanded -> uiState.searchResults
                uiState.isShowSystemAppsHome -> uiState.listOfApps
                else -> uiState.listOfApps.filter { !it.isSystemApp() || it.isModified() }
            }
        }
    }

    LaunchedEffect(Unit) {
        mainScreenVm.reloadLastSelectedItem()
        mainScreenVm.uiState.collectLatest {
            when (it.snackBarDisplay) {
                SnackBarDisplay.MOVED_TO_TOP -> {
                    val r = sb.showSnackbar(
                        message = modifiedMovedUpMessage,
                        actionLabel = navigateActionLabel
                    )
                    if (r == SnackbarResult.ActionPerformed) {
                        val i = displayedApps.indexOfFirst { it.pkg == mainScreenVm.lastSelectedApp?.pkg }
                        if (i >= 0) lazyListState.animateScrollToItem(i + 1)
                    }
                }

                SnackBarDisplay.MOVED_TO_BOTTOM -> {
                    val r = sb.showSnackbar(
                        message = unmodifiedMovedDownMessage,
                        actionLabel = navigateActionLabel
                    )
                    if (r == SnackbarResult.ActionPerformed) {
                        val i = displayedApps.indexOfFirst { it.pkg == mainScreenVm.lastSelectedApp?.pkg }
                        if (i >= 0) lazyListState.animateScrollToItem(i + 1)
                    }
                }

                else -> {}
            }
            mainScreenVm.resetSnackBarDisplay()
        }
    }
    BaseScreen(
        snackBarHost = sb,
        snackBarHostModifier = Modifier.padding(bottom = tabClearance + if (uiState.isExpanded) 100.dp else 12.dp),
    ) {
        if (uiState.isLoading)
            Box(modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        else {
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .semantics { isTraversalGroup = true }) {

                LazyColumn(
                    state = lazyListState,
                    contentPadding = PaddingValues(horizontal = Defaults.SpaceLarge),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(SegmentGapValue),
                    modifier = Modifier.align(Alignment.TopCenter).widthIn(max = Defaults.ContentMaxWidth).fillMaxSize()
                        .then(if (backdropHaze != null) Modifier.hazeSource(backdropHaze) else Modifier)
                        .then(if (uiState.isExpanded) Modifier.navigationBarsPadding().imePadding()
                            .padding(bottom = tabClearance + 116.dp) else Modifier)
                        .semantics { traversalIndex = 1f }
                ) {
                    item {
                        Column(Modifier.statusBarsPadding()) {
                            if (!uiState.isExpanded) {
                                val context = LocalContext.current
                                val icon = remember(context) {
                                    runCatching {
                                        context.packageManager.getAppIcon(context.applicationInfo)
                                            .toBitmap(width = 96, height = 96).asImageBitmap()
                                    }.getOrNull()
                                }
                                PageHeading(stringResource(R.string.neo_page_title), mark = icon?.let {
                                    { Image(it, null, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))) }
                                })
                            }
                            SectionTitle(
                                text = "App · " + displayedApps.size,
                                trailing = if (uiState.isExpanded) null else {
                                    {
                                        SearchBarActions(
                                            isDropdownVisible = uiState.isDropdownVisible,
                                            isShowingSystemApps = uiState.isShowSystemAppsHome,
                                            onClickToggleDropdown = mainScreenVm::toggleDropdown,
                                            onToggleDropdown = mainScreenVm::toggleDropdown,
                                            onClickToggleSystemApps = mainScreenVm::toggleSystemAppsVisibility)
                                    }
                                })
                        }
                    }
                    items(displayedApps.size, key = { displayedApps[it].pkg }) {
                        val thisApp = displayedApps[it]
                        AppListItem(
                            first = it == 0,
                            last = it == displayedApps.lastIndex,
                            app = thisApp,
                            onClickApp = {
                                mainScreenVm.onClickApp(thisApp)
                                if (UserServiceProvider.isConnected()) navigateToAppScreen(it)
                                else navigateToSettings()
                            }
                        )
                    }
                    if (!uiState.isExpanded) item {
                        Spacer(
                            Modifier.navigationBarsPadding().imePadding()
                                .height(tabClearance + 72.dp)
                        )
                    }
                }

                val compactBottom = if (maxWidth < 352.dp) tabClearance + 8.dp else 32.dp
                val searchBottom by animateDpAsState(
                    if (uiState.isExpanded) tabClearance + 8.dp else compactBottom,
                    spring(dampingRatio = .85f, stiffness = 450f), label = "search position")
                AnimatedContent(
                    targetState = uiState.isExpanded,
                    modifier = Modifier.align(Alignment.BottomEnd)
                        .navigationBarsPadding().imePadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = searchBottom)
                        .widthIn(max = 720.dp).semantics { traversalIndex = 0f },
                    contentAlignment = Alignment.BottomEnd,
                    transitionSpec = {
                        (fadeIn(tween(160, delayMillis = 45)) togetherWith fadeOut(tween(90)))
                            .using(SizeTransform { _, _ -> spring(dampingRatio = .9f, stiffness = 500f) })
                    },
                    label = "search expansion"
                ) { expanded ->
                    if (!expanded) {
                        SearchAction(backdropHaze) { if (!uiState.isExpanded) mainScreenVm.onSearchExpandedChange() }
                    } else AppSearchBar(
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = stringResource(R.string.search),
                        onUpdatedValue = { mainScreenVm.onSearchTextFieldChange(it) },
                        onSearch = { mainScreenVm.onSearchConfirmed(it) },
                        query = uiState.searchTextFieldValue,
                        isExpanded = uiState.isExpanded,
                        onExpandedChange = { expanded ->
                            if (!expanded && uiState.isExpanded) {
                                mainScreenVm.onSearchExpandedChange()
                            }
                        },
                        selectedLabels = uiState.selectLabels,
                        onSelectedLabelsChange = { mainScreenVm.onSelectedLabelChange(it) },
                        actions = {
                            IconButton(onClick = { if (uiState.isExpanded) mainScreenVm.onSearchExpandedChange() }) {
                                Icon(Icons.Outlined.Close, stringResource(android.R.string.cancel))
                            }
                        }
                    )
                }
            }
        }
    }
}

private val SegmentGapValue = 3.dp

/** Collapsed search: a round glass button that opens the pill search (DroidCar press answer). */
@Composable
private fun SearchAction(haze: dev.chrisbanes.haze.HazeState?, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(Defaults.TallTouchTarget + 4.dp)
            .glassSurface(CircleShape, haze)
            .pressClickable(CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Search, stringResource(R.string.search), Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.primary)
    }
}
