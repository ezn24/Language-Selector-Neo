package vegabobo.languageselector.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vegabobo.languageselector.R
import vegabobo.languageselector.ui.screen.main.AppInfo


@Composable
fun AppListItem(
    modifier: Modifier = Modifier,
    app: AppInfo,
    first: Boolean = true,
    last: Boolean = true,
    onClickApp: (String) -> Unit
) {
    SegmentCard(modifier = modifier, first = first, last = last, onClick = { onClickApp(app.pkg) }) {
        Row(
            modifier = Modifier.padding(horizontal = Defaults.SpaceLarge, vertical = Defaults.SpaceMedium),
            horizontalArrangement = Arrangement.spacedBy(Defaults.SpaceMedium + 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(app = app)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(app.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.pkg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (app.isSystemApp() || app.isModified()) {
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (app.isSystemApp()) {
                            StateChip(
                                stringResource(id = R.string.system_app_label),
                                MaterialTheme.colorScheme.surfaceContainerHighest,
                                MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (app.isModified()) {
                            StateChip(stringResource(id = R.string.label_modified))
                        }
                    }
                }
            }
            ForwardChevron()
        }
    }
}

@Composable
private fun AppIcon(app: AppInfo) {
    val context = LocalContext.current
    val cacheKey = "${app.pkg}:${app.iconVersion}"
    val bitmap by produceState(
        initialValue = AppIconMemoryCache.get(cacheKey),
        key1 = cacheKey,
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                AppIconMemoryCache.get(cacheKey) ?: runCatching {
                    val applicationInfo = context.packageManager.getApplicationInfo(app.pkg, 0)
                    context.packageManager.getApplicationIcon(applicationInfo).toBitmap(
                        width = APP_ICON_BITMAP_SIZE,
                        height = APP_ICON_BITMAP_SIZE,
                    )
                }.getOrNull()?.also { AppIconMemoryCache.put(cacheKey, it) }
            }
        }
    }

    val loadedBitmap = bitmap
    if (loadedBitmap == null) {
        Image(
            modifier = Modifier.size(40.dp),
            painter = painterResource(R.drawable.icon_placeholder),
            contentDescription = null,
            contentScale = ContentScale.Fit,
        )
    } else {
        Image(
            modifier = Modifier.size(40.dp),
            bitmap = loadedBitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
        )
    }
}

private object AppIconMemoryCache : LruCache<String, Bitmap>(APP_ICON_CACHE_SIZE_KB) {
    override fun sizeOf(key: String, value: Bitmap): Int {
        return value.allocationByteCount / 1024
    }
}

private const val APP_ICON_BITMAP_SIZE = 96
private const val APP_ICON_CACHE_SIZE_KB = 8 * 1024
