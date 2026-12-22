package vegabobo.languageselector.ui.screen.main

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.compose.runtime.mutableStateListOf
import vegabobo.languageselector.dao.AppInfoEntity

enum class OperationMode {
    CHECKING, NONE, SHIZUKU, ROOT
}

enum class SnackBarDisplay {
    NONE, MOVED_TO_TOP, MOVED_TO_BOTTOM
}

data class MainScreenState(
    val listOfApps: List<AppInfo> = emptyList(),
    val history: MutableList<AppInfo> = mutableStateListOf(),
    val searchResults: List<AppInfo> = emptyList(),
    val operationMode: OperationMode = OperationMode.CHECKING,
    val isDropdownVisible: Boolean = false,
    val isAboutDialogVisible: Boolean = false,
    val isLoading: Boolean = true,
    val isShowSystemAppsHome: Boolean = false,
    val snackBarDisplay: SnackBarDisplay = SnackBarDisplay.NONE,

    /* Search bar */
    val isExpanded: Boolean = false,
    val searchTextFieldValue: String = "",
    val selectLabels: MutableList<AppLabels> = mutableStateListOf()
)

enum class AppLabels {
    SYSTEM_APP, MODIFIED
}

data class AppInfo(
    val name: String,
    val pkg: String,
    val labels: List<AppLabels> = emptyList(),
    val iconVersion: Long = 0L,
) {
    fun isSystemApp() = labels.contains(AppLabels.SYSTEM_APP)
    fun isModified() = labels.contains(AppLabels.MODIFIED)
}

fun AppInfo.toAppInfoEntity(): AppInfoEntity {
    return AppInfoEntity(this.pkg, this.name, System.currentTimeMillis())
}

internal fun filterApps(apps: List<AppInfo>, query: String, labels: List<AppLabels>): List<AppInfo> {
    val queryText = query.trim()
    val showSystem = AppLabels.SYSTEM_APP in labels
    val modifiedOnly = AppLabels.MODIFIED in labels
    return apps.filter { app ->
        (showSystem || !app.isSystemApp()) && (!modifiedOnly || app.isModified()) &&
            (queryText.isEmpty() || app.name.contains(queryText, ignoreCase = true) ||
                app.pkg.contains(queryText, ignoreCase = true))
    }
}

fun PackageManager.getLabel(applicationInfo: ApplicationInfo): String {
    return applicationInfo.loadLabel(this).toString()
}

fun PackageManager.getAppIcon(applicationInfo: ApplicationInfo): Drawable {
    return getApplicationIcon(applicationInfo)
}
