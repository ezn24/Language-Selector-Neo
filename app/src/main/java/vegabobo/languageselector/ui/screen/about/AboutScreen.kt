package vegabobo.languageselector.ui.screen.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import vegabobo.languageselector.ui.components.Defaults
import vegabobo.languageselector.ui.components.SettingsItem
import vegabobo.languageselector.ui.components.SurfaceCard
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import vegabobo.languageselector.R
import vegabobo.languageselector.ui.components.BackButton
import vegabobo.languageselector.ui.components.Title
import vegabobo.languageselector.ui.screen.BaseScreen
import vegabobo.languageselector.ui.screen.main.getAppIcon
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.util.withJson
import vegabobo.languageselector.BuildConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    navigateBack: () -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val libraries = remember(context) {
        Libs.Builder()
            .withJson(context, R.raw.aboutlibraries)
            .build()
            .libraries
    }

    BaseScreen(
        title = stringResource(R.string.about),
        navIcon = { BackButton { navigateBack() } }
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = Defaults.SpaceLarge, vertical = Defaults.SpaceSmall),
            modifier = Modifier
                .fillMaxSize()
                .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = Defaults.ContentMaxWidth).padding(it)
        ) {
            item {
                SurfaceCard(shape = RoundedCornerShape(Defaults.CornerExtraLarge)) {
                    Column(
                        modifier = Modifier.padding(Defaults.SpaceExtraLarge),
                        verticalArrangement = Arrangement.spacedBy(Defaults.SpaceSmall),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            modifier = Modifier.size(96.dp),
                            bitmap = context.packageManager
                                .getAppIcon(context.applicationInfo)
                                .toBitmap().asImageBitmap(),
                            contentDescription = "App icon"
                        )
                        Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Text(
                            stringResource(R.string.version).format(
                                BuildConfig.VERSION_NAME,
                                BuildConfig.VERSION_CODE
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                Title(stringResource(id = R.string.app))
                PreferenceItem(
                    title = stringResource(R.string.ghrepo),
                    description = stringResource(R.string.view_source)
                ) {
                    uriHandler.openUri("https://github.com/ezn24/Language-Selector-Neo")
                }
            }
            item { Title(stringResource(R.string.deps_libs)) }
            items(libraries.size) {
                val thisLibrary = libraries[it]
                val name = thisLibrary.name
                val licenses = thisLibrary.licenses.joinToString(" · ") { license -> license.name }
                val urlToOpen = thisLibrary.website ?: ""
                PreferenceItem(
                    title = name,
                    description = licenses,
                    first = it == 0, last = it == libraries.lastIndex, enabled = urlToOpen.isNotEmpty(),
                    onClick = {
                        if (urlToOpen.isNotEmpty()) {
                            uriHandler.openUri(urlToOpen)
                        }
                    },
                )
            }
            item { Spacer(modifier = Modifier.padding(bottom = it.calculateBottomPadding())) }
        }
    }

}

@Composable
fun PreferenceItem(
    title: String,
    description: String,
    icon: ImageVector? = null,
    first: Boolean = true,
    last: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    SettingsItem(
        title = title,
        subtitle = description,
        icon = icon,
        first = first,
        last = last,
        enabled = enabled,
        onClick = if (enabled) onClick else null,
        trailing = if (enabled) ({
            Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        }) else null,
    )
}
