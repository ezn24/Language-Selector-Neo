package vegabobo.languageselector.ui.screen.main

import android.app.Application
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.topjohnwu.superuser.Shell
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import rikka.shizuku.Shizuku
import vegabobo.languageselector.BuildConfig
import vegabobo.languageselector.RootReceivedListener
import vegabobo.languageselector.dao.AppInfoDb
import vegabobo.languageselector.service.UserServiceProvider
import java.io.File
import javax.inject.Inject


@HiltViewModel
class MainScreenVm @Inject constructor(
    val app: Application,
    appInfoDb: AppInfoDb,
    private val sharedPreferences: SharedPreferences
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        MainScreenState(
            isShowSystemAppsHome = sharedPreferences.getBoolean(PREF_SHOW_SYSTEM_APPS_HOME, false)
        )
    )
    val uiState: StateFlow<MainScreenState> = _uiState.asStateFlow()
    var lastSelectedApp: AppInfo? = null
    val dao = appInfoDb.appInfoDao()
    private var localeScanJob: Job? = null
    private var loadJob: Job? = null
    private var reloadJob: Job? = null
    private val shizukuPermissionResultListener =
        Shizuku.OnRequestPermissionResultListener { _, grantResult ->
            _uiState.update {
                it.copy(
                    operationMode = if (grantResult == PackageManager.PERMISSION_GRANTED) {
                        OperationMode.SHIZUKU
                    } else {
                        OperationMode.NONE
                    }
                )
            }
        }

    fun getIndexFromAppInfoItem(): Int {
        return _uiState.value.listOfApps.indexOfFirst { it.pkg == lastSelectedApp?.pkg }
    }

    fun loadOperationMode() {
        if (Shell.getShell().isAlive)
            Shell.getShell().close()
        Shell.getShell()
        if (Shell.isAppGrantedRoot() == true) {
            _uiState.update { it.copy(operationMode = OperationMode.ROOT) }
            RootReceivedListener.onRootReceived()
            return
        }

        val isAvail = Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        if (isAvail) {
            _uiState.update { it.copy(operationMode = OperationMode.SHIZUKU) }
            return
        }

        _uiState.update { it.copy(operationMode = OperationMode.NONE) }
    }

    init {
        Shizuku.addRequestPermissionResultListener(shizukuPermissionResultListener)
        fillListOfApps()
    }

    override fun onCleared() {
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionResultListener)
        super.onCleared()
    }

    fun parseBasicAppInfo(a: ApplicationInfo): AppInfo {
        val isSystemApp = (a.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val labels = arrayListOf<AppLabels>()
        if (isSystemApp)
            labels.add(AppLabels.SYSTEM_APP)
        return AppInfo(
            name = app.packageManager.getLabel(a),
            pkg = a.packageName,
            labels = labels,
            iconVersion = runCatching { File(a.sourceDir).lastModified() }.getOrDefault(0L),
        )
    }

    private suspend fun parseAppInfo(a: ApplicationInfo): AppInfo? {
        val basicAppInfo = parseBasicAppInfo(a)
        val service = UserServiceProvider.getServiceOrNull() ?: return null
        val languagePreferences = service.getApplicationLocales(a.packageName)
        val labels = basicAppInfo.labels.toMutableList()
        if (!languagePreferences.isEmpty)
            labels.add(AppLabels.MODIFIED)
        return basicAppInfo.copy(labels = labels)
    }

    fun fillListOfApps() {
        loadJob?.cancel()
        localeScanJob?.cancel()
        loadJob = viewModelScope.launch(Dispatchers.IO) {
            val cachedApps = loadCachedAppList()
            val showedCachedApps = displayCachedAppList(cachedApps)
            val cachedModifiedPackages = cachedApps
                .filter { it.isModified() }
                .mapTo(mutableSetOf()) { it.pkg }
            if (_uiState.value.operationMode == OperationMode.CHECKING)
                loadOperationMode()
            val packages = getInstalledPackages()
            val basicList = packages.map { packageInfo ->
                parseBasicAppInfo(packageInfo).let { appInfo ->
                    if (appInfo.pkg in cachedModifiedPackages) {
                        appInfo.copy(labels = appInfo.labels + AppLabels.MODIFIED)
                    } else {
                        appInfo
                    }
                }
            }.sortedWith(
                compareByDescending<AppInfo> { it.isModified() }
                    .thenBy { it.name.lowercase() }
            )
            replaceAppLists(basicList)
            saveCachedAppList(basicList)
            if (!showedCachedApps) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
            scanLanguageStates(packages)
        }
    }

    private fun scanLanguageStates(packages: List<ApplicationInfo>) {
        localeScanJob = viewModelScope.launch(Dispatchers.IO) {
            UserServiceProvider.connection.binder.collectLatest { service ->
                if (service != null) scanConnectedPackages(packages, service)
            }
        }
    }

    private suspend fun scanConnectedPackages(packages: List<ApplicationInfo>, service: vegabobo.languageselector.IUserService) {
        val modifiedPackages = mutableSetOf<String>()
        for ((index, info) in packages.withIndex()) {
            currentCoroutineContext().ensureActive()
            val locales = try {
                service.getApplicationLocales(info.packageName) ?: return
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                return
            }
            if (!locales.isEmpty) modifiedPackages.add(info.packageName)
            if ((index + 1) % LOCALE_SCAN_COOPERATIVE_YIELD_SIZE == 0) delay(2)
        }

        val apps = _uiState.value.listOfApps
        val sorted = withContext(Dispatchers.Default) {
            apps.map { app ->
                val modified = app.pkg in modifiedPackages
                if (app.isModified() == modified) app
                else app.copy(labels = if (modified) app.labels + AppLabels.MODIFIED else app.labels - AppLabels.MODIFIED)
            }.sortedWith(appOrder)
        }
        if (replaceAppLists(sorted, expected = apps)) saveCachedAppList(sorted)
    }

    private suspend fun displayCachedAppList(cachedApps: List<AppInfo>): Boolean {
        if (cachedApps.isEmpty()) {
            return false
        }
        replaceAppLists(cachedApps)
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(isLoading = false) }
        }
        return true
    }

    private fun loadCachedAppList(): List<AppInfo> {
        val raw = sharedPreferences.getString(PREF_APP_LIST_CACHE, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            val apps = ArrayList<AppInfo>(array.length())
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val pkg = item.optString("pkg")
                if (pkg.isBlank() || pkg == BuildConfig.APPLICATION_ID) continue

                val labels = arrayListOf<AppLabels>()
                if (item.optBoolean("system", false)) labels.add(AppLabels.SYSTEM_APP)
                if (item.optBoolean("modified", false)) labels.add(AppLabels.MODIFIED)
                apps.add(
                    AppInfo(
                        name = item.optString("name", pkg),
                        pkg = pkg,
                        labels = labels,
                        iconVersion = item.optLong("iconVersion", 0L),
                    )
                )
            }
            apps
        }.getOrDefault(emptyList())
    }

    private fun saveCachedAppList(apps: List<AppInfo>) {
        val array = JSONArray()
        for (appInfo in apps) {
            array.put(
                JSONObject()
                    .put("pkg", appInfo.pkg)
                    .put("name", appInfo.name)
                    .put("system", appInfo.isSystemApp())
                    .put("modified", appInfo.isModified())
                    .put("iconVersion", appInfo.iconVersion)
            )
        }
        sharedPreferences.edit()
            .putString(PREF_APP_LIST_CACHE, array.toString())
            .apply()
    }

    private suspend fun replaceAppLists(apps: List<AppInfo>, expected: List<AppInfo>? = null): Boolean =
        withContext(Dispatchers.Main) {
            val state = _uiState.value
            if ((expected != null && state.listOfApps !== expected) || state.listOfApps == apps) {
                return@withContext false
            }
            _uiState.update { it.copy(listOfApps = apps) }
            if (state.isExpanded) launchSearch(state.searchTextFieldValue, debounce = false)
            true
        }

    fun getInstalledPackages(): List<ApplicationInfo> {
        return app.packageManager.getInstalledApplications(
            PackageManager.ApplicationInfoFlags.of(0)
        ).mapNotNull {
            if (!it.enabled || BuildConfig.APPLICATION_ID == it.packageName)
                null
            else
                it
        }
    }

    fun toggleDropdown() {
        val newDropdownVisibility = !uiState.value.isDropdownVisible
        _uiState.update { it.copy(isDropdownVisible = newDropdownVisibility) }
    }

    fun toggleSystemAppsVisibility() {
        val newShowSystemApps = !uiState.value.isShowSystemAppsHome
        sharedPreferences.edit()
            .putBoolean(PREF_SHOW_SYSTEM_APPS_HOME, newShowSystemApps)
            .apply()
        _uiState.update {
            it.copy(
                isLoading = true,
                isShowSystemAppsHome = newShowSystemApps
            )
        }
        fillListOfApps()
        toggleDropdown()
    }

    fun onClickProceedShizuku() {
        loadOperationMode()
    }

    private var searchJob: Job? = null

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 120L
        private val appOrder = compareByDescending<AppInfo> { it.isModified() }.thenBy { it.name.lowercase() }
        private const val LOCALE_SCAN_COOPERATIVE_YIELD_SIZE = 40
        private const val PREF_SHOW_SYSTEM_APPS_HOME = "show_system_apps_home"
        private const val PREF_APP_LIST_CACHE = "app_list_cache"
    }

    fun onSearchTextFieldChange(newText: String) {
        val normalized = newText.replace(Regex("[\r\n]"), "")
        val triggeredByImeSearch = newText.any { it == '\n' || it == '\r' }
        val previousValue = _uiState.value.searchTextFieldValue
        if (!triggeredByImeSearch && previousValue == normalized) {
            return
        }

        _uiState.update { it.copy(searchTextFieldValue = normalized) }
        launchSearch(normalized, debounce = !triggeredByImeSearch)
    }

    fun onSearchConfirmed(query: String) {
        val normalized = query.replace(Regex("[\r\n]"), "")
        _uiState.update { it.copy(searchTextFieldValue = normalized) }
        launchSearch(normalized, debounce = false)
    }

    private fun launchSearch(query: String, debounce: Boolean) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (debounce) {
                delay(SEARCH_DEBOUNCE_MS)
            }

            val appsSnapshot = _uiState.value.listOfApps
            val selectedLabels = _uiState.value.selectLabels.toList()
            val results = withContext(Dispatchers.Default) {
                filterApps(appsSnapshot, query, selectedLabels)
            }

            _uiState.update { it.copy(searchResults = results) }
        }
    }

    fun onSearchExpandedChange() {
        val isExpanded = !uiState.value.isExpanded
        _uiState.update { it.copy(isExpanded = isExpanded) }
        if (isExpanded)
            launchSearch(_uiState.value.searchTextFieldValue, debounce = false)
        else {
            searchJob?.cancel()
            _uiState.update { it.copy(searchTextFieldValue = "") }
        }
    }

    fun onSelectedLabelChange(label: AppLabels) {
        val lb = _uiState.value.selectLabels
        if (lb.contains(label))
            lb.remove(label)
        else
            lb.add(label)
        launchSearch(_uiState.value.searchTextFieldValue, debounce = false)
    }

    fun updateHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val appInfoList = dao.getHistory().map { it.pkg }
            val history = appInfoList.mapNotNull { pkg ->
                val listOfApps = _uiState.value.listOfApps
                val idx = listOfApps.indexOfFirst { it.pkg == pkg }
                if (idx == -1)
                    null
                else
                    listOfApps[idx]
            }
            _uiState.value.history.clear()
            _uiState.value.history.addAll(history)
        }
    }

    fun addAppToHistory(ai: AppInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            if (dao.findByPkg(ai.pkg) == null) {
                dao.insert(ai.toAppInfoEntity())
            }
            dao.setLastSelected(ai.pkg, System.currentTimeMillis())
            updateHistory()
        }
    }

    fun onClickClear() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.cleanLastSelectedAll()
            updateHistory()
        }
    }

    fun reloadLastSelectedItem() {
        val selected = lastSelectedApp ?: return
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            val updatedAi = withContext(Dispatchers.IO) {
                try {
                    val pkg = app.packageManager.getApplicationInfo(selected.pkg, 0)
                    parseAppInfo(pkg)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            } ?: return@launch
            val apps = _uiState.value.listOfApps
            val idx = apps.indexOfFirst { it.pkg == updatedAi.pkg }
            if (idx != -1 && updatedAi.labels != apps[idx].labels) {
                val sorted = withContext(Dispatchers.Default) {
                    apps.map { if (it.pkg == updatedAi.pkg) updatedAi else it }.sortedWith(appOrder)
                }
                if (_uiState.value.listOfApps !== apps) return@launch
                replaceAppLists(sorted)
                _uiState.update {
                    it.copy(
                        snackBarDisplay = if (updatedAi.isModified()) {
                            SnackBarDisplay.MOVED_TO_TOP
                        } else {
                            SnackBarDisplay.MOVED_TO_BOTTOM
                        }
                    )
                }
                withContext(Dispatchers.IO) { saveCachedAppList(sorted) }
            }
        }
    }

    fun resetSnackBarDisplay() = _uiState.update { it.copy(snackBarDisplay = SnackBarDisplay.NONE) }

    fun onClickApp(ai: AppInfo) {
        lastSelectedApp = ai
        addAppToHistory(ai)
    }
}
