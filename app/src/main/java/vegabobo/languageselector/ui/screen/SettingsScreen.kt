package vegabobo.languageselector.ui.screen

import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.saveable.rememberSaveable
import vegabobo.languageselector.ui.theme.Appearance
import vegabobo.languageselector.ui.theme.ThemeMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.hazeSource
import vegabobo.languageselector.ui.components.Defaults
import vegabobo.languageselector.ui.components.MorpheDialog
import vegabobo.languageselector.ui.components.cardFill
import vegabobo.languageselector.ui.components.ForwardChevron
import vegabobo.languageselector.ui.components.PageHeading
import vegabobo.languageselector.ui.components.SectionTitle
import vegabobo.languageselector.ui.components.SegmentGap
import vegabobo.languageselector.ui.components.SettingsItem
import vegabobo.languageselector.ui.components.SettingsSwitchItem
import vegabobo.languageselector.ui.components.StatusCircleIcon
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku
import vegabobo.languageselector.MainActivity
import vegabobo.languageselector.R
import vegabobo.languageselector.backup.LanguageBackup
import vegabobo.languageselector.service.UserServiceProvider
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(tabClearance: androidx.compose.ui.unit.Dp, appearance: Appearance,
                   onAppearanceChange: (Appearance) -> Unit, onRestored: () -> Unit, about: () -> Unit,
                   backdropHaze: dev.chrisbanes.haze.HazeState? = null) {
    val c = LocalContext.current
    val resources = LocalResources.current
    var showThemePicker by rememberSaveable { mutableStateOf(false) }
    val prefs = remember { LanguageBackup.prefs(c) }
    val service by UserServiceProvider.connection.binder.collectAsState()
    val scope = rememberCoroutineScope()
    var revision by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<LanguageBackup.Preview?>(null) }
    DisposableEffect(Unit) {
        val pref = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> revision++ }
        val received = Shizuku.OnBinderReceivedListener { revision++ }
        val dead = Shizuku.OnBinderDeadListener { revision++ }
        val result = Shizuku.OnRequestPermissionResultListener { _, _ -> revision++ }
        prefs.registerOnSharedPreferenceChangeListener(pref)
        Shizuku.addBinderReceivedListenerSticky(received)
        Shizuku.addBinderDeadListener(dead)
        Shizuku.addRequestPermissionResultListener(result)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(pref)
            Shizuku.removeBinderReceivedListener(received)
            Shizuku.removeBinderDeadListener(dead)
            Shizuku.removeRequestPermissionResultListener(result)
        }
    }
    val running = remember(revision, service) { Shizuku.pingBinder() }
    val granted = remember(revision, service) { running && runCatching {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false) }
    val folder = remember(revision) { prefs.getString("tree", null) }
    val connected = service != null && UserServiceProvider.isConnected()
    fun perform(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try { notice = ""; block() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { notice = resources.getString(R.string.neo_failed, e.localizedMessage ?: e.javaClass.simpleName) }
            finally { busy = false }
        }
    }
    val output = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) perform {
            LanguageBackup.export(c, checkNotNull(service), uri)
            notice = resources.getString(R.string.neo_exported)
        }
    }
    val input = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) perform { preview = LanguageBackup.preview(c, uri) }
    }
    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    val tree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) perform {
            c.contentResolver.takePersistableUriPermission(uri, flags)
            prefs.edit().putString("tree", uri.toString()).remove("last").remove("error").apply()
            if (service != null) LanguageBackup.autoIfDue(c, checkNotNull(service))
        }
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        .then(if (backdropHaze != null) Modifier.hazeSource(backdropHaze) else Modifier).statusBarsPadding()
        .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = Defaults.ContentMaxWidth).fillMaxWidth()
        .verticalScroll(rememberScrollState()).padding(horizontal = Defaults.SpaceLarge),
        verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
        PageHeading(stringResource(R.string.neo_settings))
        SectionTitle(stringResource(R.string.neo_appearance))
        SettingsItem(
            title = stringResource(R.string.neo_theme), subtitle = stringResource(appearance.mode.label()),
            icon = Icons.Outlined.Palette, last = false, onClick = { showThemePicker = true })
        SettingsSwitchItem(
            title = stringResource(R.string.neo_pure_black), subtitle = stringResource(R.string.neo_pure_black_hint),
            icon = Icons.Outlined.DarkMode, first = false, checked = appearance.pureBlack,
            onToggle = { onAppearanceChange(appearance.copy(pureBlack = it)) })
        SectionTitle(stringResource(R.string.neo_permissions))
        val state = when {
            connected -> R.string.neo_connected
            !running -> R.string.neo_offline
            !granted -> R.string.neo_denied
            else -> R.string.neo_waiting
        }
        SettingsItem(
            title = "Shizuku / Root", subtitle = stringResource(state), icon = Icons.Outlined.Security,
            trailing = if (connected) ({ StatusCircleIcon(Icons.Outlined.Check) }) else ({ ForwardChevron() }),
            onClick = if (connected) null else {
                {
                    perform {
                        when {
                            !running -> {
                                val intent = c.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                                if (intent != null) c.startActivity(intent) else notice = resources.getString(R.string.shizuku_required)
                            }
                            granted -> (c as? MainActivity)?.bindShizuku()
                            Shizuku.shouldShowRequestPermissionRationale() -> {
                                val manager = c.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                                if (manager != null) c.startActivity(manager) else notice = resources.getString(R.string.shizuku_required)
                            }
                            else -> Shizuku.requestPermission(1)
                        }
                    }
                }
            })
        SectionTitle(stringResource(R.string.neo_backup))
        SettingsItem(
            title = stringResource(R.string.neo_export), icon = Icons.Outlined.Upload,
            enabled = connected && !busy, last = false,
            onClick = { output.launch("Language-Selector-Neo.json") })
        SettingsItem(
            title = stringResource(R.string.neo_restore), icon = Icons.Outlined.Download,
            enabled = connected && !busy, first = false, last = false,
            onClick = { input.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) })
        val last = prefs.getLong("last", 0)
        SettingsSwitchItem(
            title = stringResource(R.string.neo_auto), icon = Icons.Outlined.Schedule, first = false,
            enabled = !busy, checked = folder != null,
            subtitle = listOfNotNull(stringResource(R.string.neo_auto_hint),
                folder?.let { Uri.decode(Uri.parse(it).lastPathSegment) },
                if (last > 0) DateFormat.getDateTimeInstance().format(Date(last)) else null,
                prefs.getString("error", null)).joinToString("\n"),
            onToggle = {
                if (it) tree.launch(null) else {
                    prefs.edit().remove("tree").remove("last").remove("error").apply()
                    folder?.let { old -> runCatching { c.contentResolver.releasePersistableUriPermission(Uri.parse(old), flags) } }
                }
            })
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = Defaults.SpaceSmall))
        if (notice.isNotEmpty()) Text(notice, Modifier.padding(Defaults.SpaceMedium), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        SectionTitle(stringResource(R.string.about))
        SettingsItem(title = stringResource(R.string.about), icon = Icons.Outlined.Info, onClick = about)
        Spacer(Modifier.navigationBarsPadding().height(tabClearance + 12.dp))
    }
    if (showThemePicker) {
        MorpheDialog(onDismissRequest = { showThemePicker = false },
            title = stringResource(R.string.neo_theme),
            confirmButton = { TextButton(onClick = { showThemePicker = false }) { Text(stringResource(android.R.string.cancel)) } }) {
            Column(Modifier.selectableGroup()) {
                for (mode in ThemeMode.entries) {
                    val selected = mode == appearance.mode
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(selected, role = Role.RadioButton, onClick = {
                            onAppearanceChange(appearance.copy(mode = mode))
                            showThemePicker = false
                        }),
                        verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selected, onClick = null)
                        Text(stringResource(mode.label()), Modifier.padding(start = 16.dp))
                    }
                }
            }
        }
    }
    preview?.let { plan ->
        MorpheDialog(onDismissRequest = { preview = null }, title = stringResource(R.string.neo_restore),
            dismissButton = { TextButton(onClick = { preview = null }) { Text(stringResource(android.R.string.cancel)) } },
            confirmButton = { TextButton(enabled = connected && plan.applicable.isNotEmpty(), onClick = {
                preview = null
                perform {
                    var count = 0
                    try { LanguageBackup.restore(checkNotNull(service), plan) { count++ } }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) { notice = resources.getString(R.string.neo_partial, count); return@perform }
                    finally { if (count > 0) onRestored() }
                    notice = resources.getString(R.string.neo_restored, count)
                }
            }) { Text(stringResource(R.string.neo_restore)) } }) {
            Text(stringResource(R.string.neo_preview, plan.applicable.size, plan.skipped),
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun ThemeMode.label(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.neo_theme_system
    ThemeMode.LIGHT -> R.string.neo_theme_light
    ThemeMode.DARK -> R.string.neo_theme_dark
}
