package vegabobo.languageselector.ui.screen.appinfo

import android.icu.util.ULocale

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.font.FontWeight
import vegabobo.languageselector.ui.components.Defaults
import vegabobo.languageselector.ui.components.StateChip
import vegabobo.languageselector.ui.components.SurfaceCard
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import vegabobo.languageselector.R
import vegabobo.languageselector.ui.components.BackButton
import vegabobo.languageselector.ui.components.LocaleItemList
import vegabobo.languageselector.ui.components.QuickTextButton
import vegabobo.languageselector.ui.components.Title
import vegabobo.languageselector.ui.screen.BaseScreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppInfoScreen(
    appId: String,
    navigateBack: () -> Unit,
    appInfoVm: AppInfoVm = hiltViewModel(),
) {
    val uiState by appInfoVm.uiState.collectAsState()
    val ctx = LocalContext.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    LaunchedEffect(uiState.serviceError) {
        if (uiState.serviceError) {
            Toast.makeText(ctx, R.string.neo_service_error, Toast.LENGTH_LONG).show()
            appInfoVm.clearServiceError()
        }
    }

    fun pinToast(locale: String) {
        val pinTxt =
            ctx.resources.getString(R.string.pinned_ok).format(locale)
        Toast.makeText(ctx, pinTxt, Toast.LENGTH_SHORT).show()
    }

    fun unpinToast(locale: String) {
        val pinTxt =
            ctx.resources.getString(R.string.unpinned).format(locale)
        Toast.makeText(ctx, pinTxt, Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(Unit) {
        if (!appInfoVm.initFromAppId(appId)) {
            navigateBack()
            return@LaunchedEffect
        }
        appInfoVm.updatePinnedLangsFromSP()
    }
    BaseScreen(
        title = stringResource(R.string.app_language),
        navIcon = {
            BackButton { navigateBack() }
        }
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = Defaults.SpaceLarge, vertical = Defaults.SpaceSmall),
            state = listState,
            modifier = Modifier
                .fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = Defaults.ContentMaxWidth).padding(it)
                .animateContentSize(),
        ) {
            item {
                SurfaceCard(shape = RoundedCornerShape(Defaults.CornerExtraLarge)) {
                    Row(
                        modifier = Modifier.padding(Defaults.SpaceExtraLarge - 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(Defaults.SpaceLarge),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            modifier = Modifier.size(64.dp),
                            bitmap = uiState.appIcon?.toBitmap()?.asImageBitmap()
                                ?: BitmapFactory.decodeResource(
                                    ctx.resources, R.drawable.icon_placeholder
                                ).asImageBitmap(),
                            contentDescription = "App icon"
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(text = uiState.appName, style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold)
                            Text(text = uiState.appPackage, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Box(Modifier.padding(top = 6.dp)) {
                                StateChip(
                                    text = uiState.currentLanguage.ifEmpty { stringResource(R.string.system_default) },
                                    container = MaterialTheme.colorScheme.primaryContainer,
                                    content = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Defaults.SpaceMedium),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Defaults.SpaceSmall)
                ) {
                    QuickTextButton(
                        modifier = Modifier.weight(1f),
                        onClick = { appInfoVm.onClickOpen() },
                        icon = Icons.AutoMirrored.Outlined.OpenInNew,
                        text = stringResource(R.string.open)
                    )
                    QuickTextButton(
                        modifier = Modifier.weight(1f),
                        onClick = { appInfoVm.onClickForceClose() },
                        icon = Icons.Outlined.Close,
                        text = stringResource(R.string.close)
                    )
                    QuickTextButton(
                        modifier = Modifier.weight(1f),
                        onClick = { appInfoVm.onClickSettings() },
                        icon = Icons.Outlined.Settings,
                        text = stringResource(R.string.settings)
                    )
                }
            }

            if (uiState.selectedLanguage != -1) {
                item { Title(stringResource(R.string.region)) }
                items(uiState.listOfAllLanguages[uiState.selectedLanguage].locales.size) { index ->
                    val thisLangReg =
                        uiState.listOfAllLanguages[uiState.selectedLanguage].locales[index]
                    LocaleItemList(
                        itemText = thisLangReg.name,
                        first = index == 0, last = index == uiState.listOfAllLanguages[uiState.selectedLanguage].locales.lastIndex,
                        checked = thisLangReg.matchesTag(uiState.currentLanguageTag),
                        onClick = {
                            appInfoVm.onClickLocale(thisLangReg)
                            appInfoVm.onBackWhenSelectedLang()
                            coroutineScope.launch { listState.scrollToItem(0) }
                        },
                        onLongClick = {
                            pinToast(thisLangReg.name)
                            appInfoVm.onPinLang(thisLangReg)
                        }
                    )
                }
            } else {
                if (uiState.listOfPinnedLanguages.size != 0) {
                    item { Title(stringResource(R.string.pinned)) }
                    items(uiState.listOfPinnedLanguages.size) { index ->
                        val thisLanguage = uiState.listOfPinnedLanguages[index]
                        LocaleItemList(
                            itemText = thisLanguage.name,
                            first = index == 0, last = index == uiState.listOfPinnedLanguages.lastIndex,
                            checked = thisLanguage.matchesTag(uiState.currentLanguageTag),
                            onClick = { appInfoVm.onClickLocale(thisLanguage) },
                            onLongClick = {
                                unpinToast(thisLanguage.name)
                                appInfoVm.onRemovePin(thisLanguage)
                            }
                        )
                    }
                }

                item { Title(stringResource(R.string.user_languages)) }
                item {
                    LocaleItemList(stringResource(R.string.system_default), last = uiState.listOfSuggestedLanguages.isEmpty(),
                        checked = uiState.currentLanguage.isEmpty()) { appInfoVm.onClickResetLang() }
                }
                items(uiState.listOfSuggestedLanguages.size) { index ->
                    val thisLanguage = uiState.listOfSuggestedLanguages[index]
                    LocaleItemList(
                        itemText = thisLanguage.name,
                        first = false, last = index == uiState.listOfSuggestedLanguages.lastIndex,
                        checked = thisLanguage.matchesTag(uiState.currentLanguageTag),
                        onClick = { appInfoVm.onClickLocale(thisLanguage) },
                        onLongClick = {
                            pinToast(thisLanguage.name)
                            appInfoVm.onPinLang(thisLanguage)
                        }
                    )
                }

                item { Title(stringResource(R.string.all_languages)) }
                items(uiState.listOfAllLanguages.size) { index ->
                    val thisLanguage = uiState.listOfAllLanguages[index]
                    val onlyLocale = thisLanguage.locales.singleOrNull()
                    LocaleItemList(
                        itemText = onlyLocale?.name ?: thisLanguage.language,
                        first = index == 0,
                        last = index == uiState.listOfAllLanguages.lastIndex,
                        checked = onlyLocale?.matchesTag(uiState.currentLanguageTag) == true,
                        opensRegion = thisLanguage.locales.size > 1,
                        onLongClick = onlyLocale?.let { locale ->
                            { pinToast(locale.name); appInfoVm.onPinLang(locale) }
                        }
                    ) {
                        if (onlyLocale != null) appInfoVm.onClickLocale(onlyLocale)
                        else if (thisLanguage.locales.size > 1) appInfoVm.onClickSingleLanguage(index)
                        coroutineScope.launch { listState.scrollToItem(0) }
                    }
                }
            }
            item { Spacer(modifier = Modifier.padding(it.calculateBottomPadding())) }
        }
    }

    if (uiState.selectedLanguage != -1)
        BackHandler { appInfoVm.onBackWhenSelectedLang() }

}

private fun SingleLocale.matchesTag(currentTag: String?): Boolean {
    if (currentTag == null) return false
    if (languageTag == currentTag) return true
    val option = ULocale.forLanguageTag(languageTag)
    val current = ULocale.forLanguageTag(currentTag)
    // A tag without a region ("zh-Hans") stands for its likely region ("zh-Hans-CN"); one with a region must match it.
    val sameRegion = if (current.country.isEmpty()) true else option.country == current.country
    return option.country.isNotEmpty() && sameRegion &&
        ULocale.addLikelySubtags(option) == ULocale.addLikelySubtags(current)
}
